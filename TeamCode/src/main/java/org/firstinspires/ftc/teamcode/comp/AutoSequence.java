package org.firstinspires.ftc.teamcode.comp;

/** Match clock and stage transitions. All times are seconds since START. */
final class AutoSequence {
    enum Stage { PRELOAD, SHOOT, COLLECT, RETURN, PARK, DONE, ABORT }

    static final double FEED_SECONDS = 1.2;
    static final double SHOT_TIMEOUT = 3.5;
    static final double LEG_TIMEOUT = 3;
    static final double END = 29.5;
    static final double PARK_AT = END - LEG_TIMEOUT - 0.25;
    private static final double CYCLE_BUDGET = 2 * LEG_TIMEOUT + SHOT_TIMEOUT;

    Stage stage = Stage.PRELOAD;
    int collected;
    String fault = "";
    private final int cycles;
    private double began, lastUpdate, fed;
    private boolean wasFeeding;

    AutoSequence(int cycles) {
        this.cycles = cycles;
    }

    boolean running() {
        return stage != Stage.DONE && stage != Stage.ABORT;
    }

    private void enter(Stage next, double now) {
        stage = next;
        began = now;
        fed = 0;
        wasFeeding = false;
    }

    private void abort(String reason) {
        fault = stage + " - " + reason;
        stage = Stage.ABORT;
    }

    void update(double now, boolean localized, boolean arrived, boolean canFeed) {
        if (!running()) return;
        if (!localized) {
            abort("Pinpoint lost");
        } else if (now >= END) {
            abort("time limit");
        } else if (stage == Stage.SHOOT) {
            if (wasFeeding) fed += now - lastUpdate;
            wasFeeding = canFeed;
            if (fed >= FEED_SECONDS || now - began >= SHOT_TIMEOUT || now >= PARK_AT) {
                boolean another = fed >= FEED_SECONDS && collected < cycles
                        && now + CYCLE_BUDGET < PARK_AT;
                enter(another ? Stage.COLLECT : Stage.PARK, now);
            }
        } else if (now - began >= (stage == Stage.PRELOAD ? 4 : LEG_TIMEOUT)) {
            abort("drive timeout");
        } else if (arrived) {
            switch (stage) {
                case PRELOAD:
                case RETURN:
                    enter(Stage.SHOOT, now);
                    break;
                case COLLECT:
                    collected++;
                    enter(Stage.RETURN, now);
                    break;
                case PARK:
                    enter(Stage.DONE, now);
                    break;
            }
        }
        lastUpdate = now;
    }
}
