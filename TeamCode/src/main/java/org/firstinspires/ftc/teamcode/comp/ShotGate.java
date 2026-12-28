package org.firstinspires.ftc.teamcode.comp;

/** Require continuous speed and a stable turret command before releasing a ball. */
final class ShotGate {
    static final double SETTLE_SECONDS = 0.15;
    private double stableSince = Double.NaN;
    private double lastAngle;
    private double lastTarget;

    double stopperPosition = Robot.STOPPER_CLOSED;
    double intakePower;

    boolean command(boolean shoot, boolean ready, double manualIntake) {
        boolean feeding = shoot && ready;
        stopperPosition = feeding ? Robot.STOPPER_OPEN : Robot.STOPPER_CLOSED;
        intakePower = shoot ? (feeding ? Robot.INTAKE_POWER : 0) : manualIntake;
        return feeding;
    }

    boolean update(double now, boolean allowed, double angle, double target, double measured) {
        if (!allowed || !(target > 0) || !Double.isFinite(angle)
                || !(Math.abs(target - measured) < Robot.READY_TOLERANCE)) {
            stableSince = Double.NaN;
            return false;
        }
        if (Double.isNaN(stableSince) || Math.abs(angle - lastAngle) > 1
                || Math.abs(target - lastTarget) >= Robot.READY_TOLERANCE) {
            stableSince = now;
            lastAngle = angle;
            lastTarget = target;
        }
        return now - stableSince >= SETTLE_SECONDS;
    }
}
