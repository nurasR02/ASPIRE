package org.firstinspires.ftc.teamcode.comp;

import com.pedropathing.api.Paths;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.comp.AutoSequence.Stage;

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

    static final double POSITION_TOLERANCE = 2; // inches
    static final double HEADING_TOLERANCE = 5;  // degrees
    static final double SHOOT_MAX_SPEED = 4;    // inches/s
    static final double SHOOT_MAX_TURN = 10;    // degrees/s

    private Robot robot;
    private Pose target;

    @Override
    public void runOpMode() {
        if (!Robot.AUTO_CONFIGURED) {
            telemetry.addLine("AUTO LOCKED - measure Robot, CompAuto and Pedro settings first.");
            telemetry.update();
            waitForStart();
            return;
        }

        robot = new Robot(blue());
        robot.init(hardwareMap, true);
        AutoSequence sequence = new AutoSequence(Math.min(cycles(), PICKUPS.length / 2));
        try {
            while (opModeInInit()) {
                robot.readPose();
                telemetry.addData("Pinpoint", robot.localized ? "READY" : "WAIT - keep still");
                telemetry.addData("Alliance", blue() ? "BLUE" : "RED");
                telemetry.update();
                idle();
            }
            if (!opModeIsActive()) return;
            ElapsedTime clock = new ElapsedTime();
            robot.readPose();
            if (!robot.localized) {
                sequence.update(clock.seconds(), false, false, false);
                return;
            }
            startPath(sequence);
            while (opModeIsActive() && sequence.running()) {
                Stage previous = sequence.stage;
                robot.updateAuto(previous != Stage.PARK);
                if (!opModeIsActive()) break;
                boolean settled = robot.localized && !robot.follower.following() && atTarget();
                boolean shoot = previous == Stage.SHOOT && settled && robot.ready;
                sequence.update(clock.seconds(), robot.localized, settled, shoot);
                if (!sequence.running()) break;

                if (previous != sequence.stage) startPath(sequence);
                boolean collect = sequence.stage == Stage.COLLECT || sequence.stage == Stage.RETURN;
                robot.feed(sequence.stage == Stage.SHOOT && shoot, collect ? Robot.INTAKE_POWER : 0);
                telemetry.addData("Stage", "%s / %.1f s", sequence.stage, clock.seconds());
                telemetry.addData("Collections", sequence.collected);
                telemetry.addData("Pose", "%.1f, %.1f, %.1f deg", robot.x, robot.y, robot.heading);
                telemetry.addData("Ready", robot.ready);
                telemetry.update();
            }
        } finally {
            robot.stop();
            telemetry.addData("Auto", "%s %s", sequence.stage, sequence.fault);
            telemetry.update();
        }
    }

    private boolean atTarget() {
        return Math.hypot(target.x() - robot.x, target.y() - robot.y) <= POSITION_TOLERANCE
                && Math.abs(Aim.wrap(Math.toDegrees(target.heading()) - robot.heading)) <= HEADING_TOLERANCE
                && robot.follower.velocity().linSpeed() < SHOOT_MAX_SPEED
                && Math.abs(Math.toDegrees(robot.follower.velocity().omega)) < SHOOT_MAX_TURN;
    }

    private Pose pose(double[] p) {
        return new Pose(p[0], robot.mirror(p[1]), Math.toRadians(robot.mirror(p[2])));
    }

    private void startPath(AutoSequence sequence) {
        if (sequence.stage == Stage.SHOOT) return; // Keep holding the previous endpoint.
        Pose from = robot.follower.pose();
        Path path;
        if (sequence.stage == Stage.COLLECT) {
            int i = sequence.collected * 2;
            Pose lineUp = pose(PICKUPS[i]);
            target = pose(PICKUPS[i + 1]);
            path = Paths.path(Paths.line(from, lineUp).linear(from.heading(), lineUp.heading(), 0.7),
                    Paths.line(lineUp, target).constant(target.heading()));
        } else {
            target = pose(sequence.stage == Stage.PARK ? PARK : SHOOT);
            path = Paths.line(from, target).linear(from.heading(), target.heading(), 0.8);
        }
        robot.follower.follow(path);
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
