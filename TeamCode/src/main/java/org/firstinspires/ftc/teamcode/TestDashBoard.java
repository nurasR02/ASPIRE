package org.firstinspires.ftc.teamcode;

import com.acmerobotics.dashboard.FtcDashboard;
import com.acmerobotics.dashboard.config.Config;
import com.acmerobotics.dashboard.telemetry.MultipleTelemetry;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

@Config
@TeleOp(name = "Dashboard Test")
public class TestDashBoard extends LinearOpMode {
    // static and not final, so the dashboard can edit them
    public static double AMPLITUDE = 1.0;
    public static double PERIOD_SECONDS = 2.0;

    @Override
    public void runOpMode() {
        // Send telemetry to both the Driver Station and the dashboard
        telemetry = new MultipleTelemetry(telemetry, FtcDashboard.getInstance().getTelemetry());

        waitForStart();
        resetRuntime();

        while (opModeIsActive()) {
            double wave = AMPLITUDE * Math.sin(2 * Math.PI * getRuntime() / PERIOD_SECONDS);
            telemetry.addData("wave", wave);
            telemetry.update();
        }
    }
}