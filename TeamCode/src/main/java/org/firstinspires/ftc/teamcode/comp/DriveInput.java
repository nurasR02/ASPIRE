package org.firstinspires.ftc.teamcode.comp;

import com.pedropathing.drivetrain.DrivePowers;

/** Convert stick coordinates (forward, right, clockwise) into Pedro's robot axes. */
final class DriveInput {
    private static final double DEAD_ZONE = 0.06;

    private static double shape(double input) {
        double t = Math.max(0, Math.abs(input) - DEAD_ZONE) / (1 - DEAD_ZONE);
        return Math.copySign(0.6 * t + 0.4 * t * t * t, input);
    }

    static DrivePowers powers(double forward, double right, double clockwise, double slowTrigger,
                              double headingDeg, boolean localized, boolean robotCentric) {
        if (!robotCentric && !localized) return DrivePowers.zero();
        double h = robotCentric ? 0 : Math.toRadians(headingDeg);
        double f = shape(forward), r = shape(right), turn = -shape(clockwise);
        double axial = f * Math.cos(h) - r * Math.sin(h);
        double left = -r * Math.cos(h) - f * Math.sin(h);
        // Normalize before applying precision mode, including diagonal travel with rotation.
        double maxWheel = Math.abs(axial) + Math.abs(left) + Math.abs(turn);
        double scale = (1 - 0.7 * slowTrigger) / Math.max(1, maxWheel);
        return new DrivePowers(axial * scale, left * scale, turn * scale);
    }
}
