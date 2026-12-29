package org.firstinspires.ftc.teamcode;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.AnalogInput;
import com.qualcomm.robotcore.hardware.PwmControl;
import com.qualcomm.robotcore.hardware.ServoImplEx;
import com.qualcomm.robotcore.util.Range;

@Config
@TeleOp(name = "Axon Servo Test")
public class AxonServoTest extends OpMode {
    // Editable from the dashboard. 0.5 is the middle of travel.
    public static double POSITION = 0.5;
    public static double STEP = 0.02;

    // Full 500-2500 us range is about 350 degrees on a MAX MK2
    public static double TRAVEL_DEGREES = 350;
    public static double SWING_DEGREES = 180;

    private ServoImplEx servo;
    private AnalogInput feedback; // optional, null if not configured

    @Override
    public void init() {
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        servo = hardwareMap.get(ServoImplEx.class, "servo_pos");
        servo.setPwmRange(new PwmControl.PwmRange(500, 2500));

        feedback = hardwareMap.tryGet(AnalogInput.class, "servoEncoder");

        POSITION = 0.5;

        telemetry.addLine("Ready. Servo will move to the middle on START.");
        telemetry.update();
    }

    @Override
    public void loop() {
        // A and Y are SWING_DEGREES apart, centered on the middle
        double halfSwing = SWING_DEGREES / TRAVEL_DEGREES / 2;

        if (gamepad1.aWasPressed()) POSITION = 0.5 - halfSwing;
        if (gamepad1.bWasPressed()) POSITION = 0.5;
        if (gamepad1.yWasPressed()) POSITION = 0.5 + halfSwing;
        if (gamepad1.dpadUpWasPressed()) POSITION += STEP;
        if (gamepad1.dpadDownWasPressed()) POSITION -= STEP;

        POSITION = Range.clip(POSITION, 0.0, 1.0);
        servo.setPosition(POSITION);

        telemetry.addData("commanded position", POSITION);
        if (feedback != null) {
            telemetry.addData("feedback volts", feedback.getVoltage());
        } else {
            telemetry.addLine("feedback not configured");
        }
        telemetry.addLine("A / Y = 180 degree swing, B = middle, dpad up/down = step");
        telemetry.update();
    }
}
