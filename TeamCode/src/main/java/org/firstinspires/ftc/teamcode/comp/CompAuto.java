package org.firstinspires.ftc.teamcode.comp;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

/**
 * Preload volley, then collect-and-shoot cycles, then park.
 * SOLO aims for 3 tips, DUO for 2 (and runs fewer cycles). The robot cannot sense a tip:
 * set the cycle counts from what you see on the field.
 */
public abstract class CompAuto extends LinearOpMode {
    abstract boolean blue();
    abstract int cycles();

    // ---- MEASURE: {x, y, heading} from the start pose, red side. ----
    static final double[] SHOOT = {12, 0, 0};
    static final double[][] PICKUPS = { // each: {line up}, {drive through with intake on}
            {24, -24, -90}, {24, -40, -90},
            {36, -24, -90}, {36, -40, -90},
            {48, -24, -90}, {48, -40, -90}};
    static final double[] PARK = {12, -18, 0};

    static final double FEED_SECONDS = 1.2;   // feeding time that empties a full load
    static final double CYCLE_SECONDS = 7;    // don't start a cycle with less than this left
    static final double MAX_POWER = 0.6;

    private Robot robot;
    private final ElapsedTime clock = new ElapsedTime();

    @Override
    public void runOpMode() {
        robot = new Robot(blue());
        robot.init(hardwareMap);
        robot.resetPose();
        telemetry.addLine(Robot.AUTO_CONFIGURED ? "Ready. Keep still during init."
                : "NOT CONFIGURED: fill in Robot.java and CompAuto, then set AUTO_CONFIGURED.");
        telemetry.update();
        waitForStart();
        if (!Robot.AUTO_CONFIGURED) return;
        clock.reset();

        goTo(SHOOT, 0, 4);
        shoot();
        for (int i = 0; i < cycles() && 2 * i + 1 < PICKUPS.length
                && clock.seconds() + CYCLE_SECONDS < 27; i++) {
            goTo(PICKUPS[2 * i], 0, 2.5);
            goTo(PICKUPS[2 * i + 1], Robot.INTAKE_POWER, 2);
            goTo(SHOOT, Robot.INTAKE_POWER, 3);
            shoot();
        }
        goTo(PARK, 0, 3);
        robot.update(false, false);
        robot.feed(false, 0);
    }

    private void shoot() {
        robot.drive.stop();
        ElapsedTime total = new ElapsedTime(), loop = new ElapsedTime();
        double fed = 0;
        sleep(150); // let the turret servos settle
        while (opModeIsActive() && fed < FEED_SECONDS && total.seconds() < 3.5
                && clock.seconds() < 28) {
            loop.reset();
            robot.update(true, true);
            if (robot.feed(robot.localized, 0)) { // no blind shots in auto
                sleep(20);
                fed += loop.seconds();
            }
        }
        robot.feed(false, 0);
    }

    /** Drives to a field pose with a P controller. Gives up after `timeout` seconds. */
    private void goTo(double[] target, double intakePower, double timeout) {
        double ty = robot.mirror(target[1]), th = robot.mirror(target[2]);
        ElapsedTime t = new ElapsedTime();
        double lastX = robot.x, lastY = robot.y;
        ElapsedTime dt = new ElapsedTime();
        while (opModeIsActive() && t.seconds() < timeout && clock.seconds() < 29.5) {
            robot.update(true, true);
            robot.feed(false, intakePower);
            if (!robot.localized) { // never drive on a stale pose
                robot.drive.stop();
                continue;
            }
            double ex = target[0] - robot.x, ey = ty - robot.y;
            double eh = Aim.wrap(th - robot.heading);
            double speed = Math.hypot(robot.x - lastX, robot.y - lastY) / Math.max(dt.seconds(), 1e-3);
            lastX = robot.x;
            lastY = robot.y;
            dt.reset();
            if (Math.hypot(ex, ey) < 1.5 && Math.abs(eh) < 3 && speed < 6 && t.seconds() > 0.1) break;

            double h = Math.toRadians(robot.heading);
            double forward = ex * Math.cos(h) + ey * Math.sin(h);
            double right = ex * Math.sin(h) - ey * Math.cos(h);
            // shortcut: P-only with a fixed power cap; move to Pedro Pathing if cycles are too slow.
            robot.drive.drive(clip(forward * 0.07), clip(right * 0.08), clip(-eh * 0.015));
        }
        robot.drive.stop();
    }

    private static double clip(double v) {
        return Math.max(-MAX_POWER, Math.min(MAX_POWER, v));
    }

    @Autonomous(name = "RED Solo (3 tip)", group = "Comp")
    public static class RedSolo extends CompAuto {
        boolean blue() { return false; }
        int cycles() { return 3; }
    }

    @Autonomous(name = "RED Duo (2 tip)", group = "Comp")
    public static class RedDuo extends CompAuto {
        boolean blue() { return false; }
        int cycles() { return 1; }
    }

    @Autonomous(name = "BLUE Solo (3 tip)", group = "Comp")
    public static class BlueSolo extends CompAuto {
        boolean blue() { return true; }
        int cycles() { return 3; }
    }

    @Autonomous(name = "BLUE Duo (2 tip)", group = "Comp")
    public static class BlueDuo extends CompAuto {
        boolean blue() { return true; }
        int cycles() { return 1; }
    }
}
