package org.firstinspires.ftc.teamcode;

import static org.junit.Assert.*;

import org.firstinspires.ftc.teamcode.commands.ShotSequence;
import org.firstinspires.ftc.teamcode.control.VoltagePid;
import org.firstinspires.ftc.teamcode.diagnostics.BenchPlan;
import org.firstinspires.ftc.teamcode.subsystems.Readiness;
import org.firstinspires.ftc.teamcode.subsystems.Shooter;
import org.firstinspires.ftc.teamcode.subsystems.Transfer;
import org.junit.Test;

public class ShooterTransferTest {
    private static final long MS = 1_000_000L;

    private static Shooter.Limits limits() {
        return new Shooter.Limits(100, 120, 0.9, 8, 16, 100 * MS);
    }

    private static Shooter.Sample speed(long sequence, long timeMs, double velocity, double voltage) {
        Shooter.Sample result = new Shooter.Sample();
        result.sequence = sequence;
        result.velocityNanos = result.voltageNanos = timeMs * MS;
        result.velocity = velocity;
        result.busVolts = voltage;
        return result;
    }

    @Test public void hostUsesOneRailConversionAndStopsOnInvalidVoltage() {
        Shooter shooter = new Shooter(Shooter.Candidate.P_FEEDFORWARD, limits(),
                new VoltagePid.Gains(0.02, 0, 0, 1, 0.03, 0, 0, 0), null);
        shooter.requestVelocity(50);
        shooter.update(speed(1, 10, 40, 12), 10 * MS);
        assertEquals(Shooter.Mode.STOPPED, shooter.mode());
        shooter.update(speed(2, 20, 40, 10), 20 * MS);
        assertEquals(0.27, shooter.command(), 1e-9);
        shooter.update(speed(3, 30, 40, 0), 30 * MS);
        assertEquals(0, shooter.command(), 0);
        assertTrue(shooter.faulted());
        shooter.requestVelocity(50);
        shooter.update(speed(4, 40, 40, 10), 40 * MS);
        assertEquals(Shooter.Mode.STOPPED, shooter.mode());
    }

    @Test public void hostVelocityStepUsesCurrentSampleWithoutForcingAnIntermediateStop() {
        Shooter shooter = new Shooter(Shooter.Candidate.P_FEEDFORWARD, limits(),
                new VoltagePid.Gains(0.02, 0, 0, 1, 0.03, 0, 0, 0), null);
        shooter.requestVelocity(50);
        shooter.update(speed(1, 10, 40, 10), 10 * MS);
        shooter.update(speed(2, 20, 40, 10), 20 * MS);
        shooter.requestVelocity(60);
        shooter.update(speed(3, 30, 45, 10), 30 * MS);
        assertEquals(Shooter.Mode.HOLD, shooter.mode());
        assertEquals(0.31, shooter.command(), 1e-9);
        shooter.requestVelocity(35);
        shooter.update(speed(3, 30, 45, 10), 32 * MS);
        assertEquals(Shooter.Mode.STOPPED, shooter.mode());
        assertEquals(0, shooter.command(), 0);
    }

    @Test public void sdkCandidateOutputIsSpeedAndSaturationUnknown() {
        Shooter shooter = new Shooter(Shooter.Candidate.SDK_PIDF, limits(), null, null);
        shooter.requestVelocity(60);
        shooter.update(speed(1, 1, 0, 11), MS);
        assertEquals(Shooter.Mode.HUB_VELOCITY, shooter.mode());
        assertEquals(60, shooter.command(), 0);
        assertFalse(shooter.saturationKnown());
        shooter.stop();
        assertEquals(Shooter.Mode.STOPPED, shooter.mode());
        assertEquals(0, shooter.command(), 0);
    }

    @Test public void hybridBoostExitRequiresRecoveryGapBeforeReentry() {
        Shooter shooter = new Shooter(Shooter.Candidate.HYBRID, limits(),
                new VoltagePid.Gains(0.02, 1, 0, 1, 0.03, 0, 0, 2),
                new Shooter.Boost(15, 4, 40 * MS));
        shooter.requestVelocity(50);
        shooter.update(speed(1, 10, 20, 12), 10 * MS);
        shooter.update(speed(2, 20, 20, 12), 20 * MS);
        assertEquals(Shooter.Mode.BOOST, shooter.mode());
        assertEquals(0.9, shooter.command(), 0);
        shooter.update(speed(3, 30, 46, 12), 30 * MS);
        assertEquals(Shooter.Mode.HOLD, shooter.mode());
        shooter.update(speed(4, 40, 30, 12), 40 * MS);
        assertEquals(Shooter.Mode.HOLD, shooter.mode());
        shooter.update(speed(5, 70, 30, 12), 70 * MS);
        assertEquals(Shooter.Mode.BOOST, shooter.mode());
    }

    @Test public void repeatedOrStaleSamplesNeverAccumulateAReadyWindow() {
        Readiness readiness = new Readiness(new Readiness.Settings(2, 5, 0, 20 * MS, 60 * MS, 2));
        Shooter.Sample first = speed(1, 10, 50, 12);
        assertFalse(readiness.update(50, first, 10 * MS));
        assertFalse(readiness.update(50, first, 30 * MS));
        assertTrue(readiness.update(50, speed(2, 30, 49, 12), 30 * MS));
        assertTrue(readiness.update(50, speed(3, 40, 46, 12), 40 * MS));
        assertFalse(readiness.update(52, speed(4, 50, 52, 12), 50 * MS));
        assertFalse(readiness.update(52, speed(4, 50, 52, 12), 120 * MS));
    }

    @Test public void readinessSlopePreventsFeedWhileSpeedCrossesBand() {
        Readiness readiness = new Readiness(new Readiness.Settings(2, 4, 20, 10 * MS, 50 * MS, 2));
        assertFalse(readiness.update(50, speed(1, 0, 48, 11), 0));
        assertFalse(readiness.update(50, speed(2, 10, 50, 11), 10 * MS));
        assertFalse(readiness.update(50, speed(3, 20, 50, 11), 20 * MS));
        assertTrue(readiness.update(50, speed(4, 30, 50, 11), 30 * MS));
    }

    @Test public void launcherBenchNeedsExplicitArmAndStopsOnDeadmanRelease() {
        Shooter shooter = new Shooter(Shooter.Candidate.OPEN_LOOP_BENCH, limits(), null, null);
        BenchPlan plan = new BenchPlan(0.9, 100 * MS, new BenchPlan.Step(50 * MS, 0.4),
                new BenchPlan.Step(50 * MS, 0.6));
        plan.update(shooter, 0, false, true);
        shooter.update(speed(1, 0, 0, 11), 0);
        assertEquals(0, shooter.command(), 0);
        plan.update(shooter, MS, true, true);
        shooter.update(speed(2, 1, 0, 11), MS);
        assertEquals(0.4, shooter.command(), 0);
        plan.update(shooter, 2 * MS, false, false);
        assertEquals(0, shooter.command(), 0);
        plan.update(shooter, 3 * MS, true, true);
        assertFalse(plan.active());
        assertEquals(BenchPlan.Status.CANCELLED, plan.status());
    }

    @Test public void shotDoesNotInferExitFromMotorCommandAndTimeoutIsSafe() {
        ShotSequence machine = sequence(ShotSequence.Policy.READY_GATED, 0);
        machine.start(1, 0);
        tick(machine, 1, false, true, false, piece(1, 7, 0, false));
        assertEquals(Transfer.Output.FEED_ONE, machine.output());
        assertEquals(ShotSequence.Event.FEED_REQUEST, machine.event());
        tick(machine, 20, false, true, false, piece(20, 7, 0, false));
        assertEquals(ShotSequence.State.FEEDING, machine.state());
        tick(machine, 31, false, true, false, piece(31, 7, 0, false));
        assertEquals(ShotSequence.Event.MISFEED, machine.event());
        assertEquals(Transfer.Output.SAFE, machine.output());
    }

    @Test public void completionTimestampCannotExtendTheOriginalFeedDeadline() {
        ShotSequence machine = sequence(ShotSequence.Policy.READY_GATED, 0);
        machine.start(1, 0);
        machine.update(MS, false, false, true, false, piece(1, 2, 0, false));
        machine.markFeedApplied(8 * MS);
        tick(machine, 34, false, false, false, piece(34, 3, 33, false));
        assertEquals(ShotSequence.Event.MISFEED, machine.event());
        assertEquals(Transfer.Output.SAFE, machine.output());

        ShotSequence capturedInTime = sequence(ShotSequence.Policy.READY_GATED, 0);
        capturedInTime.start(1, 0);
        tick(capturedInTime, 1, false, true, false, piece(1, 2, 0, false));
        tick(capturedInTime, 34, false, false, false, piece(34, 3, 29, false));
        assertEquals(ShotSequence.Event.EXIT_DETECTED, capturedInTime.event());
    }

    @Test public void measuredExitArmsRecoveryAndCancelWinsSameTick() {
        ShotSequence machine = sequence(ShotSequence.Policy.FIXED_RECOVERY, 0);
        machine.start(2, 0);
        tick(machine, 3, false, true, false, piece(3, 2, 0, false));
        tick(machine, 8, false, false, false, piece(8, 3, 7, false));
        assertEquals(ShotSequence.Event.EXIT_DETECTED, machine.event());
        assertEquals(7 * MS, machine.eventTime());
        assertEquals(Transfer.Output.SAFE, machine.output());
        tick(machine, 16, false, false, true, piece(16, 3, 7, false));
        assertEquals(ShotSequence.State.RECOVERING, machine.state());
        tick(machine, 17, false, false, true, piece(17, 3, 7, false));
        assertEquals(2, machine.attempt());
        tick(machine, 18, true, true, true, piece(18, 4, 18, false));
        assertEquals(ShotSequence.Event.CANCELLED, machine.event());
        assertEquals(Transfer.Output.SAFE, machine.output());
    }

    @Test public void lastExitKeepsTheWheelEnabledUntilRecoveryWasObserved() {
        ShotSequence machine = sequence(ShotSequence.Policy.READY_GATED, 0);
        machine.start(1, 0);
        tick(machine, 1, false, true, false, piece(1, 0, 0, false));
        tick(machine, 10, false, true, false, piece(10, 1, 9, false));
        assertEquals(ShotSequence.State.RECOVERING, machine.state());
        assertEquals(Transfer.Output.SAFE, machine.output());
        tick(machine, 25, false, false, false, piece(25, 1, 9, false));
        assertEquals(ShotSequence.State.RECOVERING, machine.state());
        tick(machine, 30, false, true, false, piece(30, 1, 9, false));
        assertEquals(ShotSequence.State.IDLE, machine.state());
    }

    @Test public void jamAfterLastExitDoesNotInitiateAnUnrequestedNextShot() {
        ShotSequence machine = sequence(ShotSequence.Policy.READY_GATED, 1);
        machine.start(1, 0);
        tick(machine, 1, false, true, false, piece(1, 0, 0, false));
        tick(machine, 10, false, true, false, piece(10, 1, 9, false));
        tick(machine, 25, false, false, false, piece(25, 1, 9, true));
        assertEquals(ShotSequence.State.FAULT, machine.state());
        assertEquals(1, machine.attempt());
        assertEquals(Transfer.Output.SAFE, machine.output());
    }

    @Test public void exitBeforeTheAppliedFeedCommandCannotCountAsAShot() {
        ShotSequence machine = sequence(ShotSequence.Policy.READY_GATED, 0);
        machine.start(1, 0);
        machine.update(MS, false, false, true, false, piece(1, 0, 0, false));
        machine.markFeedApplied(5 * MS);
        machine.update(10 * MS, false, false, true, false, piece(10, 1, 4, false));
        assertEquals(ShotSequence.Event.INVALID_INPUT, machine.event());
        assertEquals(Transfer.Output.SAFE, machine.output());
    }

    @Test public void jamClearIsBoundedAndRequiresReviewedCapability() {
        ShotSequence.Settings settings = settings(ShotSequence.Policy.READY_GATED, 1);
        assertThrows(IllegalArgumentException.class, () -> new ShotSequence(settings, false));
        ShotSequence machine = new ShotSequence(settings, true);
        machine.start(1, 0);
        tick(machine, 1, false, true, false, piece(1, 0, 0, false));
        tick(machine, 2, false, false, false, piece(2, 0, 0, true));
        assertEquals(Transfer.Output.CLEAR, machine.output());
        tick(machine, 12, false, false, false, piece(12, 0, 0, true));
        assertEquals(ShotSequence.State.FAULT, machine.state());
        assertEquals(Transfer.Output.SAFE, machine.output());
    }

    @Test public void stalePieceInputAndUnassociatedExitLatchFault() {
        ShotSequence stale = sequence(ShotSequence.Policy.READY_GATED, 0);
        stale.start(1, 0);
        tick(stale, 30, false, true, false, piece(1, 0, 0, false));
        assertEquals(ShotSequence.Event.INVALID_INPUT, stale.event());
        ShotSequence other = sequence(ShotSequence.Policy.READY_GATED, 0);
        other.start(1, 0);
        tick(other, 4, false, true, false, piece(4, 1, 0, false));
        tick(other, 12, false, false, false, piece(12, 2, 3, false));
        assertEquals(ShotSequence.Event.INVALID_INPUT, other.event());
    }

    private static ShotSequence sequence(ShotSequence.Policy policy, int clears) {
        return new ShotSequence(settings(policy, clears), clears > 0);
    }

    private static ShotSequence.Settings settings(ShotSequence.Policy policy, int clears) {
        return new ShotSequence.Settings(50 * MS, 30 * MS, 10 * MS, 10 * MS, 20 * MS, 3, clears, policy);
    }

    private static Transfer.Input piece(long sample, long exits, long exit, boolean jam) {
        Transfer.Input reading = new Transfer.Input();
        reading.valid = reading.piecePresent = true;
        reading.sampleNanos = sample * MS;
        reading.exitCount = exits;
        reading.exitNanos = exit * MS;
        reading.jamDetected = jam;
        return reading;
    }

    private static void tick(ShotSequence shot, long time, boolean cancel, boolean ready, boolean early, Transfer.Input input) {
        shot.update(time * MS, cancel, false, ready, early, input);
        if (shot.event() == ShotSequence.Event.FEED_REQUEST) shot.markFeedApplied(time * MS);
    }
}
