package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.Servo;

/**
 * Flywheel test and velocity PIDF tuner. Values are not saved: copy them into comp/Robot.java.
 *
 *   A                   flywheel on/off
 *   Y                   switch 1500 / 900 ticks/s
 *   left/right bumper   target -50 / +50
 *   dpad left/right     F down/up
 *   dpad down/up        P down/up
 *   B                   step size
 *   right trigger       hold to shoot (feeds only when at speed)
 *   X / share (hold)    flywheel off only: spin motor 1 / motor 2 slowly to check direction
 */
@TeleOp(name = "Flywheel PIDF Tuner", group = "Tuning")
public class PIDF extends OpMode {
    // Set these to match comp/Robot.java.
    static final double STOPPER_CLOSED = 0.5, STOPPER_OPEN = 0.8, INTAKE_POWER = 1.0;
    static final double READY_TOLERANCE = 40;

    private final double[] stepSizes = {10, 1, 0.1, 0.01};
    private int step = 1;
    private double target = 1500, p = 10, f = 12, volts;
    private boolean on;

    private DcMotorEx flywheel, flywheel2;
    private DcMotor intake;
    private Servo stopper;

    @Override
    public void init() {
        flywheel = hardwareMap.get(DcMotorEx.class, "flywheel");
        flywheel.setDirection(DcMotorSimple.Direction.REVERSE);
        flywheel2 = hardwareMap.get(DcMotorEx.class, "flywheel2");
        flywheel2.setDirection(DcMotorSimple.Direction.FORWARD); // flip if X and share disagree
        for (DcMotorEx m : new DcMotorEx[]{flywheel, flywheel2}) {
            m.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            m.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT); // one motor must not brake the other
        }
        intake = hardwareMap.tryGet(DcMotor.class, "intake");   // optional
        stopper = hardwareMap.tryGet(Servo.class, "stopper");   // optional
        volts = hardwareMap.voltageSensor.iterator().next().getVoltage(); // read while idle
    }

    @Override
    public void loop() {
        if (gamepad1.aWasPressed()) on = !on;
        if (gamepad1.yWasPressed()) target = target == 1500 ? 900 : 1500;
        if (gamepad1.rightBumperWasPressed()) target += 50;
        if (gamepad1.leftBumperWasPressed()) target = Math.max(0, target - 50);
        if (gamepad1.bWasPressed()) step = (step + 1) % stepSizes.length;
        if (gamepad1.dpadRightWasPressed()) f += stepSizes[step];
        if (gamepad1.dpadLeftWasPressed()) f = Math.max(0, f - stepSizes[step]);
        if (gamepad1.dpadUpWasPressed()) p += stepSizes[step];
        if (gamepad1.dpadDownWasPressed()) p = Math.max(0, p - stepSizes[step]);

        for (DcMotorEx m : new DcMotorEx[]{flywheel, flywheel2}) {
            m.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER,
                    new PIDFCoefficients(p, 0, 0, f));
        }
        if (on) {
            flywheel.setVelocity(target);
            flywheel2.setVelocity(target);
        } else {
            flywheel.setPower(gamepad1.x ? 0.2 : 0);
            flywheel2.setPower(gamepad1.share ? 0.2 : 0);
        }

        double velocity = flywheel.getVelocity();
        double velocity2 = flywheel2.getVelocity();
        boolean ready = on && Math.abs(target - velocity) < READY_TOLERANCE
                && Math.abs(target - velocity2) < READY_TOLERANCE;
        boolean shoot = gamepad1.right_trigger > 0.5;
        if (stopper != null) stopper.setPosition(shoot ? STOPPER_OPEN : STOPPER_CLOSED);
        if (intake != null) intake.setPower(shoot && ready ? INTAKE_POWER : 0);

        telemetry.addData("Flywheel", on ? "ON" : "off (press A)");
        telemetry.addData("Target", "%.0f", target);
        telemetry.addData("Current", "%.0f / %.0f", velocity, velocity2);
        telemetry.addData("Error", "%.0f / %.0f", target - velocity, target - velocity2);
        telemetry.addData("Ready", ready);
        telemetry.addData("P / F", "%.2f / %.2f   step %.2f", p, f, stepSizes[step]);
        // Robot.java rescales F by 12.5 / voltage, so store it at 12.5 V.
        telemetry.addData("COPY to Robot.java", "SHOOTER_P = %.2f  SHOOTER_F = %.2f",
                p, f * volts / 12.5);
        telemetry.addData("Battery", "%.1f V", volts);
    }
}
