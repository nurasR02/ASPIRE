package org.firstinspires.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.mech.ServoMotors;

public class ServoExapmles extends OpMode {
    ServoMotors bench = new ServoMotors();
    double leftTrigger ,rightTrigger;


    @Override
    public void init() {

        bench.init(hardwareMap);
    }

    @Override
    public void loop() {
        /*if(gamepad1.a){
            bench.setServoFlower(-1.0);
        }
        else {
            bench.setServoFlower(1.0);
        }
        if(gamepad1.b){
            bench.setServoCR(1.0);
        }
        else{
            bench.setServoCR(0);
        }*/
        leftTrigger = gamepad1.left_trigger;
        rightTrigger = gamepad1.right_trigger;

        bench.setServoFlower(leftTrigger);
        bench.setServoCR(rightTrigger);

    }
}




