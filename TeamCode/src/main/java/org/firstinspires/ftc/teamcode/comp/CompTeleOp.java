package org.firstinspires.ftc.teamcode.comp;

import com.pedropathing.drivetrain.DrivePowers;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

/** Driver 1 controls motion, driver 2 controls mechanisms. See TeamCode/README.md. */
public abstract class CompTeleOp extends LinearOpMode {
    abstract boolean blue();

    @Override
    public void runOpMode() {
        Robot robot = new Robot(blue());
        robot.init(hardwareMap, false); // Keep the pose from Auto.
        double zero = robot.mirror(Robot.DRIVER_FORWARD_DEG);
        boolean spin = false, aim = true;
        try {
            while (opModeInInit()) {
                robot.readPose();
                telemetry.addData("Pinpoint", robot.localized ? "READY" : "WAIT");
                telemetry.addData("Heading", "%.1f deg", robot.heading);
                telemetry.addLine("LB = robot-centric | Options = set forward | Share = reset pose");
                telemetry.update();
                idle();
            }
            while (opModeIsActive()) {
                if (gamepad1.shareWasPressed()) robot.relocalize();
                robot.readPose();
                if (gamepad1.optionsWasPressed() && robot.localized) zero = robot.heading;
                boolean relative = gamepad1.left_bumper;
                DrivePowers drive = DriveInput.powers(-gamepad1.left_stick_y, gamepad1.left_stick_x,
                        gamepad1.right_stick_x, gamepad1.right_trigger, robot.heading - zero,
                        robot.localized, relative);
                robot.follower.drivetrain.drive(drive, true);

                if (gamepad2.aWasPressed()) spin = !spin;
                if (!robot.localized || gamepad2.b) spin = false;
                if (gamepad2.yWasPressed()) aim = !aim;
                if (gamepad2.dpadUpWasPressed()) robot.velocityTrim += 20;
                if (gamepad2.dpadDownWasPressed()) robot.velocityTrim -= 20;
                if (gamepad2.dpadLeftWasPressed()) robot.turretTrim += 2;
                if (gamepad2.dpadRightWasPressed()) robot.turretTrim -= 2;
                robot.velocityTrim = Robot.clip(robot.velocityTrim, -200, 200);
                robot.turretTrim = Robot.clip(robot.turretTrim, -Robot.TURRET_LIMIT_DEG,
                        Robot.TURRET_LIMIT_DEG);
                if (gamepad2.xWasPressed()) robot.velocityTrim = robot.turretTrim = 0;

                robot.updateShooter(spin, aim);
                double intake = gamepad2.left_bumper ? Robot.INTAKE_POWER
                        : gamepad2.right_bumper ? -Robot.INTAKE_POWER : 0;
                boolean feeding = robot.feed(!gamepad2.b && gamepad2.right_trigger > 0.5,
                        gamepad2.b ? 0 : intake);

                telemetry.addData("Drive", relative ? "ROBOT" : robot.localized ? "FIELD" : "STOPPED");
                telemetry.addData("Pinpoint", robot.localized ? "READY" : "LOST - hold LB to drive");
                telemetry.addData("Pose", "%.1f, %.1f, %.1f deg", robot.x, robot.y, robot.heading);
                telemetry.addData("Shot", feeding ? "FEED" : robot.ready ? "READY" : "CLOSED");
                telemetry.addData("Flywheel", "%.0f / %.0f (trim %.0f)", robot.measuredVelocity,
                        robot.targetVelocity, robot.velocityTrim);
                telemetry.addData("Aim", "%s %.1f deg (trim %.0f), %.1f in %s", aim ? "AUTO" : "MANUAL",
                        robot.turretDeg, robot.turretTrim, robot.distance, robot.inRange ? "" : "BLOCKED");
                telemetry.update();
            }
        } finally {
            robot.stop();
        }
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
