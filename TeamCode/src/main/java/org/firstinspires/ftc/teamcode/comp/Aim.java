package org.firstinspires.ftc.teamcode.comp;

/** Pure aiming math, no hardware. Run main() with `java -ea` to self-check. */
public final class Aim {
    final double distance, angle;

    Aim(double x, double y, double headingDeg, double pivotFwd, double pivotLeft,
        double goalX, double goalY) {
        double h = Math.toRadians(headingDeg);
        double dx = goalX - (x + pivotFwd * Math.cos(h) - pivotLeft * Math.sin(h));
        double dy = goalY - (y + pivotFwd * Math.sin(h) + pivotLeft * Math.cos(h));
        distance = Math.hypot(dx, dy);
        angle = wrap(Math.toDegrees(Math.atan2(dy, dx)) - headingDeg);
    }

    /** Wraps to -180..180. */
    public static double wrap(double deg) {
        return Math.IEEEremainder(deg, 360.0);
    }

    /** Turret angle from the robot's nose to the goal, degrees, left (CCW) positive. */
    public static double turretAngle(double x, double y, double headingDeg,
                                     double pivotFwd, double pivotLeft,
                                     double goalX, double goalY) {
        return new Aim(x, y, headingDeg, pivotFwd, pivotLeft, goalX, goalY).angle;
    }

    /** Linear interpolation in {distance, value} rows sorted by distance; holds the end values. */
    public static double lookup(double[][] table, double d) {
        if (d <= table[0][0]) return table[0][1];
        for (int i = 1; i < table.length; i++) {
            if (d <= table[i][0]) {
                double t = (d - table[i - 1][0]) / (table[i][0] - table[i - 1][0]);
                return table[i - 1][1] + t * (table[i][1] - table[i - 1][1]);
            }
        }
        return table[table.length - 1][1];
    }

    public static void main(String[] args) {
        assert near(wrap(190), -170) && near(wrap(-190), 170);
        assert near(turretAngle(0, 0, 0, 0, 0, 10, 10), 45);
        assert near(turretAngle(0, 0, 90, 0, 0, 10, 0), -90);
        assert near(turretAngle(0, 0, 90, 5, 0, 10, 5), -90); // pivot 5 in ahead of centre
        double[][] t = {{10, 100}, {20, 200}};
        assert near(lookup(t, 0), 100) && near(lookup(t, 15), 150) && near(lookup(t, 99), 200);
        System.out.println("Aim OK");
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1e-9;
    }
}
