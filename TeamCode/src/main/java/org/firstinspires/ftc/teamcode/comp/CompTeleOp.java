package org.firstinspires.ftc.teamcode.comp;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

/**
 * Driver 1: sticks drive (field-centric), right trigger slow, options = "I'm facing away from
 *           the driver", share = relocalize (robot parked at RELOCALIZE).
 * Driver 2: A flywheel on/off, right trigger shoot, left bumper intake, right bumper outtake,
 *           Y auto-aim on/off, dpad up/down speed trim, dpad left/right turret trim.
 */
public abstract class CompTeleOp extends LinearOpMode {
    abstract boolean blue();

    @Override
    public void runOpMode() {
        Robot robot = new Robot(blue());
        robot.init(hardwareMap, false); // no reset: pose carries over from auto
        double zero = robot.mirror(Robot.DRIVER_FORWARD_DEG);
        boolean spin = false, aim = true;

        waitForStart();

        while (opModeIsActive()) {
            if (gamepad1.optionsWasPressed()) zero = robot.heading;
            if (gamepad1.shareWasPressed()) robot.relocalize();
            if (gamepad2.aWasPressed()) spin = !spin;
            if (gamepad2.yWasPressed()) aim = !aim;
            if (gamepad2.dpadUpWasPressed()) robot.velocityTrim += 20;
            if (gamepad2.dpadDownWasPressed()) robot.velocityTrim -= 20;
            if (gamepad2.dpadLeftWasPressed()) robot.turretTrim += 2;
            if (gamepad2.dpadRightWasPressed()) robot.turretTrim -= 2;

            robot.update(spin, aim && robot.localized);
            boolean shoot = gamepad2.right_trigger > 0.5;
            double intake = gamepad2.left_bumper ? Robot.INTAKE_POWER
                    : gamepad2.right_bumper ? -Robot.INTAKE_POWER : 0;
            robot.feed(shoot, intake);

            double f = -gamepad1.left_stick_y, s = gamepad1.left_stick_x, turn = gamepad1.right_stick_x;
            double slow = 1 - 0.7 * gamepad1.right_trigger;
            double h = Math.toRadians(robot.heading - zero);
            // Pedro: +lateral is left, +turn is counter-clockwise. Applied on the next update().
            robot.follower.manual((f * Math.cos(h) - s * Math.sin(h)) * slow,
                    -(s * Math.cos(h) + f * Math.sin(h)) * slow, -turn * slow);

            telemetry.addData("Ready", robot.ready());
            telemetry.addData("Flywheel", "%.0f / %.0f (trim %.0f)",
                    robot.velocity(), robot.targetVelocity, robot.velocityTrim);
            telemetry.addData("Distance", "%.1f in", robot.distance);
            telemetry.addData("Turret", "%.1f deg%s (trim %.0f)", robot.turretDeg,
                    robot.inRange ? "" : " OUT OF RANGE", robot.turretTrim);
            telemetry.addData("Pose", "%.1f, %.1f, %.1f deg%s", robot.x, robot.y, robot.heading,
                    robot.localized ? "" : "  PINPOINT NOT READY");
            telemetry.update();
        }
        robot.follower.stop();
        robot.follower.drivetrain.stop();
    }

    @TeleOp(name = "Comp TeleOp RED", group = "Comp")
    public static class Red extends CompTeleOp {
        boolean blue() { return false; }
    }

    @TeleOp(name = "Comp TeleOp BLUE", group = "Comp")
    public static class Blue extends CompTeleOp {
        boolean blue() { return true; }
    }
}
