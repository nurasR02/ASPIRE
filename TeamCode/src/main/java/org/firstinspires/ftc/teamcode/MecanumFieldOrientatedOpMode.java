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

    @Override
    public void runOpMode() {
        drive.init(hardwareMap);

        telemetry.addLine("Point the robot AWAY from the driver, then press START.");
        telemetry.addData("Heading", "%.1f deg", drive.getHeadingDegrees());
        telemetry.update();

        waitForStart();

        boolean optionsWasPressed = false;

        while (opModeIsActive()) {
            // Stick Y reads negative when pushed forward, so negate it to make
            // "push forward" mean "+forward".
            double forward = -gamepad1.left_stick_y;
            double strafe  =  gamepad1.left_stick_x;
            double rotate  =  gamepad1.right_stick_x;

            // Trigger scales speed down smoothly: 0 = full, 1 = MIN_SPEED_SCALE.
            double scale = 1.0 - gamepad1.right_trigger * (1.0 - MIN_SPEED_SCALE);
            forward *= scale;
            strafe  *= scale;
            rotate  *= scale;

            // Rising edge only, so one press is one reset.
            boolean optionsPressed = gamepad1.options;
            if (optionsPressed && !optionsWasPressed) {
                drive.resetYaw();
            }
            optionsWasPressed = optionsPressed;

            drive.driveFieldRelative(forward, strafe, rotate);

            telemetry.addData("Heading", "%.1f deg", drive.getHeadingDegrees());
            telemetry.addData("Stick", "fwd %.2f  strafe %.2f  turn %.2f",
                    forward, strafe, rotate);
            telemetry.addData("Speed scale", "%.2f", scale);
            telemetry.update();
        }

        // Loop has exited, so STOP was pressed. Motors hold their last power
        // until something sets it to zero.
        drive.stop();
    }
}
