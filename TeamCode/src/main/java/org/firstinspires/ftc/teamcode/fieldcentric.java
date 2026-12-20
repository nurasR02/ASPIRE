package org.firstinspires.ftc.teamcode;

import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.hardware.rev.RevHubOrientationOnRobot;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.IMU;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;

/**
 * Mecanum drivetrain with robot-relative and field-relative driving.
 *
 * Hardware map names (must match the Driver Station config exactly - case matters):
 *   frontLeft, frontRight, backLeft, backRight, imu
 */
public class fieldcentric {

    private DcMotor frontLeftMotor, backLeftMotor, frontRightMotor, backRightMotor;
    private IMU imu;

    /** Last values sent to the motors / read from the IMU, kept for telemetry (no extra hardware reads). */
    private double lastHeadingRad;
    private double flPower, frPower, blPower, brPower;

    public void init(HardwareMap hwMap) {
        // Bulk caching: all encoder/sensor reads in one loop pass cost one hub
        // transaction instead of one each. Auto clears the cache every loop pass.
        for (LynxModule hub : hwMap.getAll(LynxModule.class)) {
            hub.setBulkCachingMode(LynxModule.BulkCachingMode.AUTO);
        }

        frontLeftMotor  = hwMap.get(DcMotor.class, "frontLeft");
        backLeftMotor   = hwMap.get(DcMotor.class, "backLeft");
        frontRightMotor = hwMap.get(DcMotor.class, "frontRight");
        backRightMotor  = hwMap.get(DcMotor.class, "backRight");

        // Left side reversed so positive power drives forward.
        // Same as BioBuzzAuto - keep both files in agreement.
        frontLeftMotor.setDirection(DcMotorSimple.Direction.REVERSE);
        backLeftMotor.setDirection(DcMotorSimple.Direction.REVERSE);
        frontRightMotor.setDirection(DcMotorSimple.Direction.FORWARD);
        backRightMotor.setDirection(DcMotorSimple.Direction.FORWARD);

        // RUN_WITHOUT_ENCODER: power goes straight to the motor, so the drive
        // works whether or not the drive encoder cables are plugged in.
        for (DcMotor m : new DcMotor[]{
                frontLeftMotor, backLeftMotor, frontRightMotor, backRightMotor}) {
            m.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            m.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        }

        imu = hwMap.get(IMU.class, "imu");
        RevHubOrientationOnRobot revOrientation = new RevHubOrientationOnRobot(
                RevHubOrientationOnRobot.LogoFacingDirection.UP,
                RevHubOrientationOnRobot.UsbFacingDirection.FORWARD);
        imu.initialize(new IMU.Parameters(revOrientation));
    }

    /**
     * Robot-relative drive.
     *
     * @param forward +1 = robot's own forward
     * @param strafe  +1 = robot's own right
     * @param rotate  +1 = clockwise seen from above
     */
    public void drive(double forward, double strafe, double rotate) {
        double frontLeftPower  = forward + strafe + rotate;
        double backLeftPower   = forward - strafe + rotate;
        double frontRightPower = forward - strafe - rotate;
        double backRightPower  = forward + strafe - rotate;

        // Start at 1.0 so we only ever scale down, never up. If every power is
        // already inside -1..1 this divides by 1.0 and changes nothing.
        double max = 1.0;
        max = Math.max(max, Math.abs(frontLeftPower));
        max = Math.max(max, Math.abs(backLeftPower));
        max = Math.max(max, Math.abs(frontRightPower));
        max = Math.max(max, Math.abs(backRightPower));

        flPower = frontLeftPower / max;
        blPower = backLeftPower / max;
        frPower = frontRightPower / max;
        brPower = backRightPower / max;

        frontLeftMotor.setPower(flPower);
        backLeftMotor.setPower(blPower);
        frontRightMotor.setPower(frPower);
        backRightMotor.setPower(brPower);
    }

    /**
     * Field-relative drive. "Forward" means away from the driver no matter
     * which way the robot is pointing.
     *
     * Rotates the driver's stick vector by minus the robot's heading, so the
     * robot frame cancels out and what is left is fixed to the field.
     */
    public void driveFieldRelative(double forward, double strafe, double rotate) {
        double heading = getHeadingRadians();
        lastHeadingRad = heading;

        double rotatedStrafe  = strafe * Math.cos(-heading) - forward * Math.sin(-heading);
        double rotatedForward = strafe * Math.sin(-heading) + forward * Math.cos(-heading);

        drive(rotatedForward, rotatedStrafe, rotate);
    }

    /** Old name kept so existing code still compiles. */
    public void driveFieldrelative(double forward, double strafe, double rotate) {
        driveFieldRelative(forward, strafe, rotate);
    }

    /** Heading in radians, increasing counter-clockwise. */
    public double getHeadingRadians() {
        return imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.RADIANS);
    }

    /** Heading used by the most recent driveFieldRelative call, in degrees. No IMU read. */
    public double getLastHeadingDegrees() {
        return Math.toDegrees(lastHeadingRad);
    }

    /** Wheel powers last sent, formatted for telemetry. No hardware read. */
    public String getPowerSummary() {
        return String.format("FL %.2f  FR %.2f  BL %.2f  BR %.2f", flPower, frPower, blPower, brPower);
    }

    /** Heading in degrees, for telemetry. */
    public double getHeadingDegrees() {
        return imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.DEGREES);
    }

    /**
     * Call with the robot pointing away from the driver. Field-relative
     * heading is measured from wherever this was last reset.
     */
    public void resetYaw() {
        imu.resetYaw();
    }

    /** Cut power to all four drive motors. */
    public void stop() {
        flPower = frPower = blPower = brPower = 0;
        frontLeftMotor.setPower(0);
        backLeftMotor.setPower(0);
        frontRightMotor.setPower(0);
        backRightMotor.setPower(0);
    }
}
