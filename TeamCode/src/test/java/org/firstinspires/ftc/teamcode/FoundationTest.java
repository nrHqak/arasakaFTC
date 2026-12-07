package org.firstinspires.ftc.teamcode;

import static org.junit.Assert.*;

import org.firstinspires.ftc.teamcode.control.VelocityUnits;
import org.firstinspires.ftc.teamcode.control.VoltagePid;
import org.firstinspires.ftc.teamcode.core.Clock;
import org.firstinspires.ftc.teamcode.core.Robot;
import org.firstinspires.ftc.teamcode.diagnostics.LoopProfiler;
import org.firstinspires.ftc.teamcode.subsystems.MecanumDrive;
import org.firstinspires.ftc.teamcode.targeting.ShotTable;
import org.junit.Test;

public class FoundationTest {
    private static final double EPS = 1e-9;

    @Test public void encoderScaleIncludesRatioAndDirection() {
        VelocityUnits units = new VelocityUnits(100, 3, -1);
        assertEquals(2 * Math.PI, units.toWheelRadPerSec(-300), EPS);
        assertEquals(-300, units.toEncoderTicksPerSec(2 * Math.PI), EPS);
        assertEquals(60, VelocityUnits.rpm(units.toWheelRadPerSec(-300)), EPS);
    }

    @Test public void feedforwardUsesVoltsAndDerivativeUsesMeasurement() {
        VoltagePid controller = new VoltagePid(new VoltagePid.Gains(2, 0, 1, 0.5, 0.25, 0.5, 0, 0), 0.2);
        assertEquals(8, controller.update(6, 4, 4, 0.1, -20, 20), EPS);
        assertEquals(10.25, controller.update(7, 4, 4, 0.1, -20, 20), EPS);
        assertEquals(-2.75, controller.update(7, 2, 5, 0.1, -20, 20), EPS);
    }

    @Test public void integralUsesAvailableHeadroomAndResetClearsIt() {
        VoltagePid controller = new VoltagePid(new VoltagePid.Gains(0, 10, 0, 0, 0, 0, 0, 100), 0.2);
        for (int i = 0; i < 25; i++) {
            assertEquals(2, controller.update(20, 0, 0, 0.1, 0, 2), EPS);
        }
        assertTrue(controller.saturated());
        assertEquals(1, controller.update(19, 0, 20, 0.1, 0, 10), EPS);
        assertEquals(0, controller.update(19, 0, Double.NaN, 0.1, 0, 10), EPS);
        assertEquals(0, controller.update(19, 0, 19, 0.1, 0, 10), EPS);
        assertEquals(0, controller.update(20, 0, 0, 0.4, 0, 10), EPS);
    }

    @Test public void wheelMixHasExpectedFieldAndWrapSigns() {
        MecanumDrive.Wheels wheels = new MecanumDrive.Wheels();
        MecanumDrive.fieldCentric(1, 0, 0, Math.PI / 2, wheels);
        assertEquals(1, wheels.frontLeft, EPS);
        assertEquals(-1, wheels.frontRight, EPS);
        assertEquals(-1, wheels.rearLeft, EPS);
        assertEquals(1, wheels.rearRight, EPS);
        assertEquals(0.2, MecanumDrive.holdHeading(-Math.PI + 0.1, Math.PI - 0.1, 1, 0.4), EPS);
        MecanumDrive.mix(Double.NaN, 0, 0, wheels);
        assertEquals(0, wheels.frontLeft, EPS);
    }

    @Test public void shotTableRejectsExtrapolationAndUsesDefensiveCopy() {
        double[] velocity = {12, 24};
        ShotTable table = new ShotTable(new double[]{1, 3}, velocity, new double[]{0, 1});
        velocity[0] = 9;
        ShotTable.Target target = new ShotTable.Target();
        assertTrue(table.at(2, target));
        assertEquals(18, target.velocityRadPerSec, EPS);
        assertTrue(table.at(3, target));
        assertEquals(1, target.hoodAngleRad, EPS);
        assertFalse(table.at(4, target));
        assertTrue(Double.isNaN(target.velocityRadPerSec));
    }

    @Test public void loopOrdersReadBeforeComputeAndSuppressesFirstOutput() {
        FakeClock clock = new FakeClock();
        FakePlant plant = new FakePlant();
        Robot robot = new Robot(clock, plant, new LoopProfiler(4, 50), 100, 1000, true);
        robot.initialize();
        robot.start();
        robot.tick(() -> false);
        assertEquals("ISCRLT", plant.trace.toString());
        clock.now = 50;
        robot.tick(() -> false);
        assertEquals("ISCRLTCRLAUWT", plant.trace.toString());
        clock.now = 500;
        robot.tick(() -> false);
        assertEquals(Robot.State.FAULT, robot.state());
        assertTrue(plant.trace.toString().endsWith("S"));
        assertNotNull(robot.fault());
    }

    @Test public void stopDetectedAfterComputePreventsHardwareWrite() {
        FakeClock clock = new FakeClock();
        FakePlant plant = new FakePlant();
        Robot robot = new Robot(clock, plant, new LoopProfiler(4, 50), 100, 1000, false);
        robot.initialize();
        robot.start();
        robot.tick(() -> false);
        clock.now = 50;
        robot.tick(() -> plant.trace.toString().endsWith("U"));
        robot.stop();
        assertEquals("ISCRLTCRLAUS", plant.trace.toString());
        assertEquals(Robot.State.STOPPED, robot.state());
    }

    @Test public void slowComputationAndWriteFailureForceAnIndependentStop() {
        FakeClock clock = new FakeClock();
        FakePlant plant = new FakePlant();
        Robot robot = new Robot(clock, plant, new LoopProfiler(4, 25), 100, 1000, true);
        plant.computeAction = () -> clock.now += 101;
        robot.initialize();
        robot.start();
        robot.tick(() -> false);
        clock.now = 20;
        robot.tick(() -> false);
        assertEquals(Robot.State.FAULT, robot.state());
        assertEquals("ISCRLTCRLAUS", plant.trace.toString());

        FakeClock secondClock = new FakeClock();
        FakePlant secondPlant = new FakePlant();
        secondPlant.writeAction = () -> { throw new IllegalStateException("fixture write failed"); };
        Robot second = new Robot(secondClock, secondPlant, new LoopProfiler(4, 25), 100, 1000, true);
        second.initialize();
        second.start();
        second.tick(() -> false);
        secondClock.now = 20;
        second.tick(() -> false);
        assertEquals(Robot.State.FAULT, second.state());
        assertEquals("ISCRLTCRLAUWS", secondPlant.trace.toString());
        assertEquals("fixture write failed", second.fault().getMessage());
    }

    @Test public void stopObservedAfterWriteDeenergizesBeforeRecordingOrTelemetry() {
        FakeClock clock = new FakeClock();
        FakePlant plant = new FakePlant();
        Robot robot = new Robot(clock, plant, new LoopProfiler(4, 50), 100, 1000, true);
        robot.initialize();
        robot.start();
        robot.tick(() -> false);
        clock.now = 25;
        robot.tick(() -> plant.trace.toString().endsWith("W"));
        assertEquals("ISCRLTCRLAUWS", plant.trace.toString());
        assertTrue(robot.stopObserved());
        assertEquals(25, robot.stopObservedNanos());
        assertEquals(Robot.State.STOPPED, robot.state());
    }

    @Test public void profilerExcludesFirstPeriodAndReportsWindowAndMisses() {
        LoopProfiler profiler = new LoopProfiler(4, 25);
        profiler.add(null, 10, 0);
        profiler.add(null, 20, 22);
        profiler.add(null, 30, 44);
        LoopProfiler.Summary summary = new LoopProfiler.Summary();
        profiler.summarize(LoopProfiler.Metric.PERIOD, summary);
        assertEquals(2, summary.count);
        assertEquals(22, summary.p50);
        assertEquals(44, summary.p99);
        assertEquals(1, profiler.workMisses());
        assertEquals(1, profiler.periodMisses());
    }

    private static final class FakeClock implements Clock {
        long now;
        @Override public long nowNanos() { return now; }
    }

    private static final class FakePlant implements Robot.Plant {
        final StringBuilder trace = new StringBuilder();
        Runnable computeAction = () -> {};
        Runnable writeAction = () -> {};
        @Override public void initialize() { trace.append('I'); }
        @Override public void clearCache() { trace.append('C'); }
        @Override public void read(Robot.Cycle cycle) { trace.append('R'); }
        @Override public void localize(Robot.Cycle cycle) { trace.append('L'); }
        @Override public void commands(Robot.Cycle cycle) { trace.append('A'); }
        @Override public void compute(Robot.Cycle cycle) { trace.append('U'); computeAction.run(); }
        @Override public void write() { trace.append('W'); writeAction.run(); }
        @Override public void record(Robot.Cycle cycle, long[] phases) { trace.append('T'); }
        @Override public void publish(Robot robot) { }
        @Override public void safeStop() { trace.append('S'); }
    }
}
