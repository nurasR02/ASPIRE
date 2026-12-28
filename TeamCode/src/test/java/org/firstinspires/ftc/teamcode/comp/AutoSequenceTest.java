package org.firstinspires.ftc.teamcode.comp;

import org.junit.Test;
import static org.firstinspires.ftc.teamcode.comp.AutoSequence.Stage.*;
import static org.junit.Assert.*;

public class AutoSequenceTest {
    @Test public void preloadThenCollectReturnShootAndPark() {
        AutoSequence a = new AutoSequence(1);
        assertEquals(PRELOAD, a.stage);
        a.update(1, true, true, false);
        assertEquals(SHOOT, a.stage);
        a.update(1.1, true, true, true);
        a.update(2.4, true, true, true);
        assertEquals(COLLECT, a.stage);
        a.update(3, true, true, false);
        assertEquals(RETURN, a.stage);
        assertEquals(1, a.collected);
        a.update(4, true, true, false);
        assertEquals(SHOOT, a.stage);
        a.update(4.1, true, true, true);
        a.update(5.4, true, true, true);
        assertEquals(PARK, a.stage);
        a.update(6, true, true, false);
        assertEquals(DONE, a.stage);
        assertFalse(a.running());
    }

    @Test public void lostLocalizationIsTerminalEvenIfSensorRecovers() {
        AutoSequence a = new AutoSequence(3);
        a.update(1, true, true, false);
        a.update(2, false, true, true);
        a.update(3, true, true, true);
        assertEquals(ABORT, a.stage);
        assertTrue(a.fault.contains("Pinpoint"));
    }

    @Test public void missedEndpointAbortsInsteadOfShooting() {
        AutoSequence a = new AutoSequence(3);
        a.update(4, true, false, false);
        assertEquals(ABORT, a.stage);
        assertTrue(a.fault.contains("timeout"));
    }

    @Test public void countsOnlyActualFeedTime() {
        AutoSequence a = new AutoSequence(1);
        a.update(1, true, true, false);
        a.update(1.1, true, true, true);
        a.update(1.6, true, true, false);
        a.update(3, true, true, true);
        assertEquals(SHOOT, a.stage);
        a.update(3.8, true, true, true);
        assertEquals(COLLECT, a.stage);
    }

    @Test public void blockedFeedTimesOutToParking() {
        AutoSequence a = new AutoSequence(3);
        a.update(1, true, true, false);
        a.update(4.5, true, true, false);
        assertEquals(PARK, a.stage);
    }

    @Test public void reservesTimeForParkingEvenWhenMoreCyclesRequested() {
        AutoSequence a = new AutoSequence(3);
        a.update(3, true, true, false);
        a.update(4, true, true, true);
        a.update(6, true, true, true);
        for (int start : new int[]{6, 13}) {
            assertEquals(COLLECT, a.stage);
            a.update(start + 2, true, true, false);
            a.update(start + 4, true, true, false);
            a.update(start + 5, true, true, true);
            a.update(start + 7, true, true, true);
        }
        assertEquals(PARK, a.stage);
        assertEquals(2, a.collected);
    }

    @Test public void hardDeadlineWinsOverArrival() {
        AutoSequence a = new AutoSequence(1);
        a.update(AutoSequence.END, true, true, false);
        assertEquals(ABORT, a.stage);
        assertTrue(a.fault.contains("time limit"));
    }
}
