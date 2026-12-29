package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;

/**
 * Flywheel velocity tuner. Tune F first (P = 0) until current is near target, then raise P.
 * Values are not saved: copy P and F into the shooter code.
 */
@TeleOp(name = "Flywheel PIDF Tuner", group = "Tuning")
public class PIDF extends OpMode {
    public DcMotorEx flywheelMotor;

   public double highVelocity = 1500;
    public double lowVelocity = 900;

    double curTargetVelocity = highVelocity;

    double F =0;
    double P =0;


    double[] stepSizes = {10.0,1.0,0.1,0.001,0.0001};

    int stepIndex =1;


    @Override
    public void init() {
        flywheelMotor = hardwareMap.get(DcMotorEx.class,"flywheel");
        flywheelMotor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        flywheelMotor.setDirection(DcMotorSimple.Direction.REVERSE);

        PIDFCoefficients pidfCoefficients = new PIDFCoefficients(P,0,0,F);
        flywheelMotor.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER,pidfCoefficients);
        telemetry.addLine("init complete");
    }

    @Override
    public void loop() {

        if (gamepad1.yWasPressed()){
         if(curTargetVelocity== highVelocity) {
             curTargetVelocity = lowVelocity;
         }

         else {curTargetVelocity = highVelocity;}
        }
        if (gamepad1.bWasPressed()){
            stepIndex = (stepIndex+1) % stepSizes.length;
        }

        if (gamepad1.dpadLeftWasPressed()){
            F = Math.max(0, F - stepSizes[stepIndex]);
        }

        if (gamepad1.dpadRightWasPressed()){
            F += stepSizes[stepIndex];
        }

        if (gamepad1.dpadUpWasPressed()){
            P += stepSizes[stepIndex];
        }
        if(gamepad1.dpadDownWasPressed()){
            P = Math.max(0, P - stepSizes[stepIndex]);
        }


        PIDFCoefficients pidfCoefficients = new PIDFCoefficients(P,0,0,F);
        flywheelMotor.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER,pidfCoefficients);

        flywheelMotor.setVelocity(curTargetVelocity);

        double curVelocity = flywheelMotor.getVelocity();
        double error = curTargetVelocity - curVelocity;

        telemetry.addData("target velocity",curTargetVelocity);
        telemetry.addData("current velocity","%.0f",curVelocity);
        telemetry.addData("error","%.0f",error);
        telemetry.addLine("---------------------");
        telemetry.addData("tuning P","%.4f (dpad up/down)",P);
        telemetry.addData("tuning F","%.4f (dpad left/right)",F);
        telemetry.addData("step size","%.4f (b button)",stepSizes[stepIndex]);
    }
}
