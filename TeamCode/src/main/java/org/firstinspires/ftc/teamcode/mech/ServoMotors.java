package org.firstinspires.ftc.teamcode.mech;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.ServoImpl;


public class ServoMotors  {
    private Servo servoFlower;

    private CRServo servoCR;


    public void init(HardwareMap hwMap) {
            servoFlower =  hwMap.get(Servo.class, "servo_pos");
            servoCR =  hwMap.get(CRServo.class, "servo_pos");
            servoFlower.scaleRange(0.5,1.0);
            servoFlower.setDirection(Servo.Direction.REVERSE);
            servoCR.setDirection(DcMotorSimple.Direction.REVERSE);
        }

        public void setServoFlower(double angle){
            servoFlower.setPosition(angle);
        }
        public void setServoCR(double power){
            servoCR.setPower(power);
        }




}
