package org.firstinspires.ftc.teamcode.comp;

import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose2D;
import org.firstinspires.ftc.teamcode.fieldcentric;

/**
 * All competition hardware and every number you need to tune.
 *
 * Config names: frontLeft frontRight backLeft backRight imu (existing), plus
 * pinpoint, flywheel, intake, stopper, turret1, turret2 (optional second servo).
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

    // Pinpoint: see the SensorGoBildaPinpoint sample for what the signs mean.
    static final double POD_X_OFFSET_MM = -84, POD_Y_OFFSET_MM = -168;
    static final GoBildaPinpointDriver.EncoderDirection X_DIR = GoBildaPinpointDriver.EncoderDirection.FORWARD;
    static final GoBildaPinpointDriver.EncoderDirection Y_DIR = GoBildaPinpointDriver.EncoderDirection.FORWARD;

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

    final fieldcentric drive = new fieldcentric();
    private GoBildaPinpointDriver pinpoint;
    private DcMotorEx flywheel;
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

    void init(HardwareMap hw) {
        drive.init(hw);

        pinpoint = hw.get(GoBildaPinpointDriver.class, "pinpoint");
        pinpoint.setOffsets(POD_X_OFFSET_MM, POD_Y_OFFSET_MM, DistanceUnit.MM);
        pinpoint.setEncoderResolution(GoBildaPinpointDriver.GoBildaOdometryPods.goBILDA_4_BAR_POD);
        pinpoint.setEncoderDirections(X_DIR, Y_DIR);

        flywheel = hw.get(DcMotorEx.class, "flywheel");
        flywheel.setDirection(DcMotorSimple.Direction.REVERSE); // same as the tuner
        flywheel.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        // Scale F for battery voltage so a tired battery still reaches speed.
        double volts = hw.voltageSensor.iterator().next().getVoltage();
        flywheel.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER,
                new PIDFCoefficients(SHOOTER_P, 0, 0, SHOOTER_F * 12.5 / volts));

        intake = hw.get(DcMotor.class, "intake");
        stopper = hw.get(Servo.class, "stopper");
        stopper.setPosition(STOPPER_CLOSED);
        turret1 = hw.get(Servo.class, "turret1");
        turret2 = hw.tryGet(Servo.class, "turret2");
    }

    /** Zeroes pose and Pinpoint IMU. Robot must be still. */
    void resetPose() {
        pinpoint.resetPosAndIMU();
    }

    void relocalize() {
        pinpoint.setPosition(new Pose2D(DistanceUnit.INCH, RELOCALIZE[0], mirror(RELOCALIZE[1]),
                AngleUnit.DEGREES, mirror(RELOCALIZE[2])));
    }

    /** Call once per loop: reads pose, aims the turret, sets flywheel speed. */
    void update(boolean spin, boolean aim) {
        pinpoint.update();
        localized = pinpoint.getDeviceStatus() == GoBildaPinpointDriver.DeviceStatus.READY;
        if (localized) {
            Pose2D p = pinpoint.getPosition();
            x = p.getX(DistanceUnit.INCH);
            y = p.getY(DistanceUnit.INCH);
            heading = p.getHeading(AngleUnit.DEGREES);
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
    }

    double velocity() {
        return flywheel.getVelocity();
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
