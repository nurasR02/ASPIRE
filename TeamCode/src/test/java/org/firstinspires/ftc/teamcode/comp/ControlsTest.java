package org.firstinspires.ftc.teamcode.comp;

import com.pedropathing.drivetrain.DrivePowers;
import org.junit.Test;
import static org.junit.Assert.*;

public class ControlsTest {
    private static final double EPS = 1e-8;

    @Test public void forwardWhenFacingLeftRequiresRobotRight() {
        DrivePowers p = DriveInput.powers(1, 0, 0, 0, 90, true, false);
        assertEquals(0, p.forward(), EPS);
        assertEquals(-1, p.strafe(), EPS);
    }

    @Test public void diagonalWithTurnRespectsSlowMode() {
        DrivePowers p = DriveInput.powers(1, 1, 1, 1, 45, true, false);
        assertTrue(p.turn() < 0);
        assertEquals(0.3, Math.abs(p.forward()) + Math.abs(p.strafe()) + Math.abs(p.turn()), EPS);
    }

    @Test public void driftProducesNoCommand() {
        DrivePowers p = DriveInput.powers(.03, -.05, .01, 0, 145, true, false);
        assertEquals(0, Math.abs(p.forward()) + Math.abs(p.strafe()) + Math.abs(p.turn()), EPS);
    }

    @Test public void noPoseRequiresExplicitRobotCentricOverride() {
        DrivePowers p = DriveInput.powers(1, 1, 1, 0, Double.NaN, false, false);
        assertEquals(0, Math.abs(p.forward()) + Math.abs(p.strafe()) + Math.abs(p.turn()), EPS);
        p = DriveInput.powers(1, 0, 0, 0, Double.NaN, false, true);
        assertEquals(1, p.forward(), EPS);
    }

    @Test public void geometryUsesActualPivotAndMirrorsAlliance() {
        Aim red = new Aim(0, 0, 90, 5, 0, 10, 5);
        Aim blue = new Aim(0, 0, -90, 5, 0, 10, -5);
        assertEquals(-90, red.angle, EPS);
        assertEquals(-red.angle, blue.angle, EPS);
        assertEquals(10, red.distance, EPS);
        assertEquals(red.distance, blue.distance, EPS);
        assertEquals(-170, Aim.wrap(190), EPS);
    }

    @Test public void shotLookupInterpolatesAndClamps() {
        double[][] table = {{10, 100}, {20, 150}};
        assertEquals(100, Aim.lookup(table, 5), EPS);
        assertEquals(125, Aim.lookup(table, 15), EPS);
        assertEquals(150, Aim.lookup(table, 30), EPS);
    }

    @Test public void speedDropOrLostPoseResetsReadyTime() {
        ShotGate gate = new ShotGate();
        assertFalse(gate.update(0, true, 0, 1400, 1400));
        assertTrue(gate.update(.2, true, 0, 1400, 1400));
        assertFalse(gate.update(.21, true, 0, 1400, 1300));
        assertFalse(gate.update(.22, true, 0, 1400, 1400));
        assertTrue(gate.update(.4, true, 0, 1400, 1400));
        assertFalse(gate.update(.41, false, 0, 1400, 1400));
        assertFalse(gate.update(.42, true, 0, 1400, 1400));
    }

    @Test public void turretChangeAndInvalidSpeedBlockRelease() {
        ShotGate gate = new ShotGate();
        gate.update(0, true, 0, 1400, 1400);
        assertFalse(gate.update(.2, true, 3, 1400, 1400));
        assertTrue(gate.update(.4, true, 3, 1400, 1400));
        assertFalse(gate.update(.5, true, 3, 1400, Double.NaN));
        assertFalse(gate.update(.8, true, 3, 0, 0));
    }

    @Test public void triggerCannotOpenStopperOrRunIntakeBeforeReady() {
        ShotGate gate = new ShotGate();
        assertFalse(gate.command(true, false, 1));
        assertEquals(Robot.STOPPER_CLOSED, gate.stopperPosition, EPS);
        assertEquals(0, gate.intakePower, EPS);
        assertTrue(gate.command(true, true, 0));
        assertEquals(Robot.STOPPER_OPEN, gate.stopperPosition, EPS);
        assertEquals(Robot.INTAKE_POWER, gate.intakePower, EPS);
        assertFalse(gate.command(true, false, 0));
        assertEquals(Robot.STOPPER_CLOSED, gate.stopperPosition, EPS);
        assertEquals(0, gate.intakePower, EPS);
    }

    @Test public void manualOuttakeNeverOpensStopper() {
        ShotGate gate = new ShotGate();
        assertFalse(gate.command(false, true, -1));
        assertEquals(Robot.STOPPER_CLOSED, gate.stopperPosition, EPS);
        assertEquals(-1, gate.intakePower, EPS);
    }

    @Test public void invalidVoltageFallsBackToNominalGain() {
        assertEquals(Robot.SHOOTER_F, Robot.scaledF(Double.NaN), EPS);
        assertEquals(Robot.SHOOTER_F, Robot.scaledF(0), EPS);
        assertEquals(Robot.SHOOTER_F * 12.5 / 12, Robot.scaledF(12), EPS);
    }
}
