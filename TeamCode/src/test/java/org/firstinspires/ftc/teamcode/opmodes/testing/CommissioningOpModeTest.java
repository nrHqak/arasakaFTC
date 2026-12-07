package org.firstinspires.ftc.teamcode.opmodes.testing;

import static org.junit.Assert.*;

import org.firstinspires.ftc.teamcode.config.HardwareConfig;
import org.junit.Test;

public class CommissioningOpModeTest {
    @Test public void heldArmOnStartOrAfterTimeoutCannotReenergize() {
        CommissioningOpMode.JogGate gate = new CommissioningOpMode.JogGate();
        assertFalse(gate.update(0, true, true, 10));
        assertFalse(gate.update(2, false, true, 10));
        assertTrue(gate.update(3, true, true, 10));
        assertFalse(gate.update(13, true, true, 10));
        assertFalse(gate.update(14, true, true, 10));
        assertFalse(gate.update(15, false, true, 10));
        assertTrue(gate.update(16, true, true, 10));
        assertFalse(gate.update(17, true, false, 10));
        assertFalse(gate.update(18, true, true, 10));
    }

    @Test public void servoEnvelopesRejectOutOfRangeJogAndSafePositions() {
        assertThrows(IllegalArgumentException.class, () -> HardwareConfig.Commissioning.servo(
                "fixture", "servo", "supply", 0, 0.1, 0.5, 0.2, 0.7, 10, 8, 12));
        assertThrows(IllegalArgumentException.class, () -> HardwareConfig.Commissioning.servo(
                "fixture", "servo", "supply", 0, 0.1, 0.5, Double.NaN, 0.2, 10, 8, 12));
    }
}
