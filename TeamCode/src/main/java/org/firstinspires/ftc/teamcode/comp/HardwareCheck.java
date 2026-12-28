package org.firstinspires.ftc.teamcode.comp;

import com.pedropathing.revhub.drivetrains.MecanumConfig;
import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Servo;

import org.firstinspires.ftc.teamcode.pedro.Constants;

/** Read-only check. Do not construct Robot or the follower here. */
@TeleOp(name = "ASPIRE Hardware Check", group = "Comp")
public class HardwareCheck extends OpMode {
    private GoBildaPinpointDriver pinpoint;
    private int missing;

    private <T> T check(Class<T> type, String name) {
        T device = hardwareMap.tryGet(type, name);
        if (device == null) missing++;
        telemetry.addData(name, device == null ? "MISSING " + type.getSimpleName() : "OK");
        return device;
    }

    @Override
    public void init() {
        telemetry.setAutoClear(false);
        MecanumConfig drive = Constants.drivetrainConfig;
        check(DcMotorEx.class, drive.frontLeftName.get());
        check(DcMotorEx.class, drive.frontRightName.get());
        check(DcMotorEx.class, drive.backLeftName.get());
        check(DcMotorEx.class, drive.backRightName.get());
        check(DcMotorEx.class, Robot.FLYWHEEL);
        check(DcMotor.class, Robot.INTAKE);
        check(Servo.class, Robot.STOPPER);
        check(Servo.class, Robot.TURRET_1);
        telemetry.addData(Robot.TURRET_2,
                hardwareMap.tryGet(Servo.class, Robot.TURRET_2) == null ? "optional, absent" : "OK");
        pinpoint = check(GoBildaPinpointDriver.class, Constants.localizerConfig.name.get());
        telemetry.addData("Missing required", missing);
        telemetry.addData("Auto configured", Robot.AUTO_CONFIGURED);
        telemetry.addData("Battery", "%.2f V", Robot.batteryVoltage(hardwareMap));
        if (pinpoint != null) {
            telemetry.addData("Pinpoint status", () -> pinpoint.getDeviceStatus().toString());
        }
    }

    @Override public void init_loop() { loop(); }

    @Override public void loop() {
        if (pinpoint != null) pinpoint.update();
    }
}
