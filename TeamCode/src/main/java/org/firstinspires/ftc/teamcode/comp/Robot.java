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
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.pedro.Constants;

/**
 * All competition hardware and every number you need to tune.
 *
 * Drive and Pinpoint settings are in pedro/Constants.java. Other config names:
 * flywheel, intake, stopper, turret1, turret2 (optional second servo).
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

    static final String FLYWHEEL = "flywheel", INTAKE = "intake", STOPPER = "stopper";
    static final String TURRET_1 = "turret1", TURRET_2 = "turret2";

    Follower follower;
    private final ShotGate gate = new ShotGate();
    private final ElapsedTime clock = new ElapsedTime();
    private GoBildaPinpointDriver pinpoint;
    private DcMotorEx flywheel;
    private DcMotor intake;
    private Servo stopper, turret1, turret2;
    private final double side; // +1 red, or the Y/heading flip for blue

    double x, y, heading, distance, targetVelocity, turretDeg;
    double velocityTrim, turretTrim;
    boolean localized, inRange, ready;
    double measuredVelocity;

    Robot(boolean blue) {
        side = blue && ALLIANCE_MIRRORED ? -1 : 1;
    }

    double mirror(double yOrHeading) {
        return side * yOrHeading;
    }

    /** resetPose zeroes pose and Pinpoint IMU (auto). Robot must be still. */
    void init(HardwareMap hw, boolean resetPose) {
        pinpoint = hw.get(GoBildaPinpointDriver.class, Constants.localizerConfig.name.get());
        flywheel = hw.get(DcMotorEx.class, FLYWHEEL);
        intake = hw.get(DcMotor.class, INTAKE);
        stopper = hw.get(Servo.class, STOPPER);
        turret1 = hw.get(Servo.class, TURRET_1);
        turret2 = hw.tryGet(Servo.class, TURRET_2);
        if (resetPose) pinpoint.resetPosAndIMU();
        follower = Constants.create(hw); // waits 0.5 s for the Pinpoint

        stop();
        flywheel.setDirection(DcMotorSimple.Direction.REVERSE); // same as the tuner
        flywheel.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        // Scale F for battery voltage so a tired battery still reaches speed.
        double volts = batteryVoltage(hw);
        flywheel.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER,
                new PIDFCoefficients(SHOOTER_P, 0, 0, scaledF(volts)));
    }

    static double batteryVoltage(HardwareMap hw) {
        for (VoltageSensor sensor : hw.voltageSensor) {
            double v = sensor.getVoltage();
            if (Double.isFinite(v) && v > 0) return v;
        }
        return Double.NaN;
    }

    static double scaledF(double volts) {
        return volts >= 9 && volts <= 15 ? SHOOTER_F * 12.5 / volts : SHOOTER_F;
    }

    void relocalize() {
        follower.setPose(new Pose(RELOCALIZE[0], mirror(RELOCALIZE[1]),
                Math.toRadians(mirror(RELOCALIZE[2]))));
    }

    // TeleOp reads Pinpoint first, then drives directly with this frame's stick input.
    void readPose() {
        follower.localizer.update();
        checkPose();
    }

    void updateAuto(boolean spin) {
        follower.update();
        checkPose();
        if (!localized) {
            stop();
            return;
        }
        updateShooter(spin, spin);
    }

    private void checkPose() {
        Pose p = follower.pose();
        localized = pinpoint.getDeviceStatus() == GoBildaPinpointDriver.DeviceStatus.READY
                && Double.isFinite(p.x()) && Double.isFinite(p.y()) && Double.isFinite(p.heading());
        if (localized) {
            x = p.x();
            y = p.y();
            heading = Math.toDegrees(p.heading());
        }
    }

    void updateShooter(boolean spin, boolean aim) {
        Aim solution = new Aim(x, y, heading, TURRET_FWD_IN, TURRET_LEFT_IN, GOAL_X, mirror(GOAL_Y));
        distance = solution.distance;
        double wanted = turretTrim + (aim ? solution.angle : 0);
        inRange = localized && Math.abs(wanted) <= TURRET_LIMIT_DEG
                && distance >= SHOT_TABLE[0][0] && distance <= SHOT_TABLE[SHOT_TABLE.length - 1][0];
        if (localized) {
            turretDeg = clip(wanted, -TURRET_LIMIT_DEG, TURRET_LIMIT_DEG);
            double pos = clip(0.5 + TURRET_SIGN * turretDeg / TURRET_TRAVEL_DEG, 0, 1);
            turret1.setPosition(pos);
            if (turret2 != null) turret2.setPosition(TURRET2_REVERSED ? 1 - pos : pos);
        }

        targetVelocity = spin && localized ? clip(Aim.lookup(SHOT_TABLE, distance) + velocityTrim,
                0, SHOT_TABLE[SHOT_TABLE.length - 1][1]) : 0;
        flywheel.setVelocity(targetVelocity);
        measuredVelocity = flywheel.getVelocity();
        ready = gate.update(clock.seconds(), inRange, turretDeg, targetVelocity, measuredVelocity);
    }

    static double clip(double value, double low, double high) {
        return Math.max(low, Math.min(high, value));
    }

    boolean feed(boolean shoot, double intakePower) {
        boolean feeding = gate.command(shoot, ready, intakePower);
        stopper.setPosition(gate.stopperPosition);
        intake.setPower(gate.intakePower);
        return feeding;
    }

    void stop() {
        follower.stop();
        follower.drivetrain.stop();
        flywheel.setPower(0);
        ready = false;
        feed(false, 0);
    }
}
