package org.firstinspires.ftc.teamcode.comp;

import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.pedro.Constants;

/**
 * All competition hardware and every number you need to tune.
 *
 * Drive and Pinpoint settings are in pedro/Constants.java. Other config names:
 * flywheel, flywheel2, intake, stopper, turret1, turret2 (optional second servo).
 *
 * Coordinates: origin = where auto starts, X = the way the robot faces then,
 * Y = its left, heading left-positive. Inches and degrees. Written for RED;
 * BLUE flips Y and heading (ALLIANCE_MIRRORED).
 */
public class Robot {
    // ---- MEASURE ALL OF THESE. Every value here is a placeholder. ----

    /** Auto refuses to drive until you set this true, after filling in the values below. */
    static final boolean AUTO_CONFIGURED = false;

    /** true if blue is a mirror image of red; false if the field is the same rotated 180. */
    static final boolean ALLIANCE_MIRRORED = true;

    static final double GOAL_X = 48, GOAL_Y = 24;          // HIVE, from the start pose
    static final double DRIVER_FORWARD_DEG = 90;           // heading that points away from your driver
    static final double[] RELOCALIZE = {0, 0, 0};          // {x, y, heading} of a spot you can return to

    // Turret
    static final double TURRET_TRAVEL_DEG = 300;           // turret degrees for servo position 0 -> 1
    static final double TURRET_LIMIT_DEG = 45;             // widen only after checking wires and hard stops
    static final double TURRET_SIGN = 1;                   // -1 if it turns right when it should turn left
    static final boolean TURRET2_REVERSED = false;         // true if the second servo is mounted mirrored
    static final double TURRET_FWD_IN = 0, TURRET_LEFT_IN = 0; // pivot, from the robot's tracking point

    // Shooter: P and F come from the "Flywheel PIDF Tuner" OpMode, measured at 12-13 V.
    static final double SHOOTER_P = 10, SHOOTER_F = 12;
    static final double READY_TOLERANCE = 40;              // ticks/s
    static final double[][] SHOT_TABLE = {                 // {distance in, ticks/s}
            {24, 1200}, {48, 1400}, {72, 1650}, {96, 1900}};

    static final double STOPPER_CLOSED = 0.5, STOPPER_OPEN = 0.8;
    static final double INTAKE_POWER = 1.0;                // negative if it spits out instead
    // ------------------------------------------------------------------

    Follower follower;
    private GoBildaPinpointDriver pinpoint;
    private DcMotorEx flywheel, flywheel2;
    private DcMotor intake;
    private Servo stopper, turret1, turret2;
    private final double side; // +1 red, or the Y/heading flip for blue

    double x, y, heading, distance, targetVelocity, turretDeg;
    double velocityTrim, turretTrim;
    boolean localized, inRange;

    Robot(boolean blue) {
        side = blue && ALLIANCE_MIRRORED ? -1 : 1;
    }

    double mirror(double yOrHeading) {
        return side * yOrHeading;
    }

    /** resetPose zeroes pose and Pinpoint IMU (auto). Robot must be still. */
    void init(HardwareMap hw, boolean resetPose) {
        pinpoint = hw.get(GoBildaPinpointDriver.class, Constants.localizerConfig.name.get());
        if (resetPose) pinpoint.resetPosAndIMU();
        follower = Constants.create(hw); // waits 0.5 s for the Pinpoint

        flywheel = hw.get(DcMotorEx.class, "flywheel");
        flywheel.setDirection(DcMotorSimple.Direction.REVERSE); // same as the tuner
        flywheel.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        // Scale F for battery voltage so a tired battery still reaches speed.
        double volts = hw.voltageSensor.iterator().next().getVoltage();
        flywheel.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER,
                new PIDFCoefficients(SHOOTER_P, 0, 0, SHOOTER_F * 12.5 / volts));

        flywheel2 = hw.get(DcMotorEx.class, "flywheel2");
        flywheel2.setDirection(DcMotorSimple.Direction.FORWARD); // same as the tuner
        flywheel2.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        flywheel2.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER,
                flywheel.getPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER));

        intake = hw.get(DcMotor.class, "intake");
        stopper = hw.get(Servo.class, "stopper");
        stopper.setPosition(STOPPER_CLOSED);
        turret1 = hw.get(Servo.class, "turret1");
        turret2 = hw.tryGet(Servo.class, "turret2");
    }

    void relocalize() {
        follower.setPose(new Pose(RELOCALIZE[0], mirror(RELOCALIZE[1]),
                Math.toRadians(mirror(RELOCALIZE[2]))));
    }

    /** Call once per loop: runs Pedro, reads pose, aims the turret, sets flywheel speed. */
    void update(boolean spin, boolean aim) {
        follower.update();
        localized = pinpoint.getDeviceStatus() == GoBildaPinpointDriver.DeviceStatus.READY;
        if (localized) {
            Pose p = follower.pose();
            x = p.x();
            y = p.y();
            heading = Math.toDegrees(p.heading());
        } else if (follower.following() || follower.holding()) { // never drive on a stale pose
            follower.stop();
            follower.drivetrain.stop();
        }

        distance = Math.hypot(GOAL_X - x, mirror(GOAL_Y) - y);
        double wanted = turretTrim + (aim ? Aim.turretAngle(x, y, heading,
                TURRET_FWD_IN, TURRET_LEFT_IN, GOAL_X, mirror(GOAL_Y)) : 0);
        inRange = Math.abs(wanted) <= TURRET_LIMIT_DEG;
        turretDeg = Math.max(-TURRET_LIMIT_DEG, Math.min(TURRET_LIMIT_DEG, wanted));
        double pos = 0.5 + TURRET_SIGN * turretDeg / TURRET_TRAVEL_DEG;
        turret1.setPosition(pos);
        if (turret2 != null) turret2.setPosition(TURRET2_REVERSED ? 1 - pos : pos);

        targetVelocity = spin ? Aim.lookup(SHOT_TABLE, distance) + velocityTrim : 0;
        flywheel.setVelocity(targetVelocity);
        flywheel2.setVelocity(targetVelocity);
    }

    double velocity() {
        return (flywheel.getVelocity() + flywheel2.getVelocity()) / 2;
    }

    boolean ready() {
        return inRange && targetVelocity > 0
                && Math.abs(targetVelocity - velocity()) < READY_TOLERANCE;
    }

    /**
     * Shooting: stopper opens and the intake feeds only while the flywheel is at speed,
     * so it recovers between balls. Returns true while actually feeding.
     * Not shooting: stopper closed, intake follows intakePower.
     */
    boolean feed(boolean shoot, double intakePower) {
        stopper.setPosition(shoot ? STOPPER_OPEN : STOPPER_CLOSED);
        boolean feeding = shoot && ready();
        intake.setPower(shoot ? (feeding ? INTAKE_POWER : 0) : intakePower);
        return feeding;
    }
}
