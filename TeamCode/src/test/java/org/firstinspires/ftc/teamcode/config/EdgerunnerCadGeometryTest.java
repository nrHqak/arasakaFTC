package org.firstinspires.ftc.teamcode.config;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public final class EdgerunnerCadGeometryTest {
    @Test public void frameAndUnits() {
        assertEquals(93.0, EdgerunnerCadGeometry.robotXFromCadMm(-93), 1e-9);
        assertEquals(143.33, EdgerunnerCadGeometry.robotYFromCadMm(143.33), 1e-9);
        assertEquals(0.095, EdgerunnerCadGeometry.mmToMetres(95), 1e-9);
        assertEquals(-61.0, EdgerunnerCadGeometry.mmToInches(-61) * 25.4, 1e-9);
        assertEquals(2.0, EdgerunnerCadGeometry.inchesToMetres(EdgerunnerCadGeometry.metresToInches(2.0)), 1e-9);
    }
    @Test public void nominalDriveTransmission() {
        assertEquals(7.0/6.0, EdgerunnerCadGeometry.DRIVE_WHEEL_TURNS_PER_GEARBOX_OUTPUT_TURN, 1e-9);
    }
}
