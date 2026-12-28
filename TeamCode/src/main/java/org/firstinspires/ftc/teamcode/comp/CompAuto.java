package org.firstinspires.ftc.teamcode.comp;

import com.pedropathing.api.Paths;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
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
    static final double[][] PICKUPS = { // each: {line up}, {where the drive-through ends}
            {24, -24, -90}, {24, -40, -90},
            {36, -24, -90}, {36, -40, -90},
            {48, -24, -90}, {48, -40, -90}};
    static final double[] PARK = {12, -18, 0};

    static final double FEED_SECONDS = 1.2;     // feeding time that empties a full load
    static final double CYCLE_SECONDS = 6;      // don't start a cycle with less than this left
    static final double SHOOT_MAX_SPEED = 4;    // in/s; don't fire while still moving faster

    private Robot robot;
    private final ElapsedTime clock = new ElapsedTime();

    @Override
    public void runOpMode() {
        robot = new Robot(blue());
        robot.init(hardwareMap, true);
        telemetry.addLine(Robot.AUTO_CONFIGURED ? "Ready. Keep still during init."
                : "NOT CONFIGURED: tune Pedro, fill in Robot and CompAuto, set AUTO_CONFIGURED.");
        telemetry.update();
        waitForStart();
        if (!Robot.AUTO_CONFIGURED) return;
        clock.reset();
        robot.update(true, true);

        drive(line(SHOOT), 0, 4);
        shoot();
        for (int i = 0; i < cycles() && 2 * i + 1 < PICKUPS.length
                && clock.seconds() + CYCLE_SECONDS < 28; i++) {
            Pose lineUp = pose(PICKUPS[2 * i]), end = pose(PICKUPS[2 * i + 1]);
            // One motion in: turn on the way to the line-up point, then sweep through.
            drive(Paths.path(
                    Paths.line(robot.follower.pose(), lineUp)
                            .linear(robot.follower.pose().heading(), lineUp.heading(), 0.7),
                    Paths.line(lineUp, end).constant(end.heading())), Robot.INTAKE_POWER, 3);
            drive(line(SHOOT), Robot.INTAKE_POWER, 3);
            shoot();
        }
        drive(line(PARK), 0, 3);
        robot.follower.stop();
        robot.update(false, false);
        robot.feed(false, 0);
    }

    private Pose pose(double[] p) {
        return new Pose(p[0], robot.mirror(p[1]), Math.toRadians(robot.mirror(p[2])));
    }

    /** Straight line from wherever the robot is now, turning as it goes. */
    private Path line(double[] target) {
        Pose from = robot.follower.pose(), to = pose(target);
        return Paths.line(from, to).linear(from.heading(), to.heading(), 0.8);
    }

    /** Follows a path until Pedro reaches its end (it then holds that pose) or time runs out. */
    private void drive(Path path, double intakePower, double timeout) {
        if (!opModeIsActive() || !robot.localized || clock.seconds() > 29) return;
        robot.follower.follow(path);
        ElapsedTime t = new ElapsedTime();
        while (opModeIsActive() && robot.follower.following()
                && t.seconds() < timeout && clock.seconds() < 29.5) {
            robot.update(true, true);
            robot.feed(false, intakePower);
        }
        if (robot.follower.following()) robot.follower.hold(path.endPose());
    }

    private void shoot() {
        ElapsedTime total = new ElapsedTime(), loop = new ElapsedTime();
        double fed = 0;
        boolean feeding = false;
        while (opModeIsActive() && fed < FEED_SECONDS && total.seconds() < 3.5
                && clock.seconds() < 28) {
            double dt = loop.seconds();
            loop.reset();
            if (feeding) fed += dt;
            robot.update(true, true);
            boolean settled = robot.localized
                    && robot.follower.velocity().linSpeed() < SHOOT_MAX_SPEED;
            feeding = robot.feed(settled, 0); // no blind shots in auto
        }
        robot.feed(false, 0);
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
