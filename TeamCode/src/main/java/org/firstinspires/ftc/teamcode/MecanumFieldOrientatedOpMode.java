package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

/**
 * BIOBUZZ - Field-centric mecanum TeleOp.
 *
 * Driver 1:
 *   left stick        drive, field-relative (up = away from driver)
 *   right stick X     turn
 *   right trigger     slow mode, squeezed harder = slower
 *   options           reset heading (point robot away from driver first)
 *
 * Heading is measured from wherever the IMU was last reset, which is at INIT.
 * So place the robot pointing away from the driver before pressing INIT, or
 * press options once it is lined up.
 */
@TeleOp(name = "BIOBUZZ Field-Centric TeleOp", group = "BIOBUZZ")
public class MecanumFieldOrientatedOpMode extends LinearOpMode {

    private final fieldcentric drive = new fieldcentric();

    /** Slow mode floor. Full trigger leaves this fraction of normal speed. */
    private static final double MIN_SPEED_SCALE = 0.3;

    /** Stick values smaller than this are treated as zero, so stick drift cannot creep the robot. */
    private static final double DEADZONE = 0.05;

    /** 1.0 = linear sticks. 2.0 = finer control near center, full power still at full stick. */
    private static final double INPUT_CURVE = 2.0;

    /** Removes the deadzone, rescales so the output still reaches +-1, then applies the curve. */
    static double shape(double v) {
        double mag = Math.abs(v);
        if (mag < DEADZONE) return 0.0;
        mag = (mag - DEADZONE) / (1.0 - DEADZONE);
        return Math.signum(v) * Math.pow(mag, INPUT_CURVE);
    }

    @Override
    public void runOpMode() {
        drive.init(hardwareMap);

        // Instead of a blocking waitForStart(), keep the heading live during INIT
        // so the driver can see the IMU is alive and lined up before pressing START.
        while (!isStarted() && !isStopRequested()) {
            telemetry.addLine("Point the robot AWAY from the driver, then press START.");
            telemetry.addData("Heading", "%.1f deg", drive.getHeadingDegrees());
            telemetry.update();
            sleep(50);
        }
        if (isStopRequested()) return;

        while (opModeIsActive()) {
            // Stick Y reads negative when pushed forward, so negate it to make
            // "push forward" mean "+forward".
            double forward = shape(-gamepad1.left_stick_y);
            double strafe  = shape( gamepad1.left_stick_x);
            double rotate  = shape( gamepad1.right_stick_x);

            // Trigger scales speed down smoothly: 0 = full, 1 = MIN_SPEED_SCALE.
            double scale = 1.0 - gamepad1.right_trigger * (1.0 - MIN_SPEED_SCALE);
            forward *= scale;
            strafe  *= scale;
            rotate  *= scale;

            // wasPressed is true once per press (rising edge), so one press is one reset.
            if (gamepad1.optionsWasPressed()) {
                drive.resetYaw();
            }

            drive.driveFieldRelative(forward, strafe, rotate);

            // Heading comes from the value the drive just used: no second IMU read.
            telemetry.addData("Heading", "%.1f deg", drive.getLastHeadingDegrees());
            telemetry.addData("Stick", "fwd %.2f  strafe %.2f  turn %.2f",
                    forward, strafe, rotate);
            telemetry.addData("Speed scale", "%.2f", scale);
            telemetry.addData("Wheels", drive.getPowerSummary());
            telemetry.update();
        }

        // Loop has exited, so STOP was pressed. Motors hold their last power
        // until something sets it to zero.
        drive.stop();
    }
}
