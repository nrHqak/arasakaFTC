package org.firstinspires.ftc.teamcode;

import static org.junit.Assert.*;

import org.firstinspires.ftc.teamcode.commands.AutoPlan;
import org.junit.Test;

public class AutoPlanTest {
    @Test public void parallelConflictIsRejectedBeforeAnyActionStarts() {
        Probe first = new Probe(AutoPlan.DRIVE, 50);
        Probe second = new Probe(AutoPlan.DRIVE, 50);
        assertThrows(IllegalArgumentException.class, () -> AutoPlan.parallel(100, first, second));
        assertEquals(0, first.started + second.started);
    }

    @Test public void timeoutReleasesEveryRunningChildBeforeStartingFallback() {
        Probe drive = new Probe(AutoPlan.DRIVE, 500);
        Probe shooter = new Probe(AutoPlan.SHOOTER, 500);
        Probe fallback = new Probe(AutoPlan.DRIVE, 500);
        AutoPlan plan = new AutoPlan(AutoPlan.parallel(500, drive, shooter), fallback, 100, 25);
        assertEquals(AutoPlan.Result.RUNNING, plan.tick(0, false));
        assertEquals(AutoPlan.Result.RUNNING, plan.tick(75, false));
        assertEquals(1, drive.ended);
        assertEquals(1, shooter.ended);
        assertEquals(0, fallback.started);
        assertEquals(AutoPlan.Result.RUNNING, plan.tick(76, false));
        assertEquals(1, fallback.started);
        assertEquals(AutoPlan.Result.FAILED, plan.tick(100, false));
        assertEquals(1, fallback.ended);
        plan.tick(101, true);
        assertEquals(1, fallback.ended);
    }

    @Test public void earlyPrimaryCompletionRevokesIntentsUntilFallbackOwnsNextFrame() {
        AutoPlan.Action primary = new AutoPlan.Action(AutoPlan.DRIVE, 40) {
            @Override protected AutoPlan.Result step(long now) { return AutoPlan.Result.SUCCESS; }
        };
        Probe fallback = new Probe(AutoPlan.DRIVE, 100);
        AutoPlan plan = new AutoPlan(primary, fallback, 100, 30);
        assertEquals(AutoPlan.Result.RUNNING, plan.tick(0, false));
        assertFalse(plan.canApplyIntents());
        assertEquals(0, fallback.started);
        assertEquals(AutoPlan.Result.RUNNING, plan.tick(1, false));
        assertTrue(plan.canApplyIntents());
        assertEquals(AutoPlan.Result.FAILED, plan.tick(100, false));
        assertFalse(plan.canApplyIntents());
    }

    @Test public void pathMarkerFiresOnceAndSdkCompletionNeedsEndpointEvidence() {
        FakePath motion = new FakePath();
        int[] markers = new int[1];
        AutoPlan.Action action = AutoPlan.path(50, motion, 0.4, AutoPlan.SHOOTER, () -> markers[0]++);
        assertEquals(AutoPlan.Result.RUNNING, action.tick(0));
        motion.progress = 0.7;
        action.tick(10);
        action.tick(20);
        motion.finished = true;
        assertEquals(AutoPlan.Result.FAILED, action.tick(30));
        assertEquals(1, markers[0]);
        assertEquals(1, motion.cancelled);
    }

    @Test public void waitIsBoundedAndOnlySelectedBranchStarts() {
        Probe no = new Probe(AutoPlan.DRIVE, 50);
        AutoPlan.Action yes = AutoPlan.waitUntil(20, () -> false);
        AutoPlan.Action choice = AutoPlan.choose(35, () -> true, yes, no);
        assertEquals(AutoPlan.Result.RUNNING, choice.tick(0));
        assertEquals(AutoPlan.Result.FAILED, choice.tick(20));
        assertEquals(0, no.started);
    }

    private static final class Probe extends AutoPlan.Action {
        int started, ended;
        Probe(int resource, long timeout) { super(resource, timeout); }
        @Override protected void begin(long now) { started++; }
        @Override protected AutoPlan.Result step(long now) { return AutoPlan.Result.RUNNING; }
        @Override protected void end(AutoPlan.Result result) { ended++; }
    }

    private static final class FakePath implements AutoPlan.PathMotion {
        double progress;
        boolean finished;
        int cancelled;
        @Override public void begin() {}
        @Override public AutoPlan.Result update() {
            return finished ? AutoPlan.Result.SUCCESS : AutoPlan.Result.RUNNING;
        }
        @Override public double progress() { return progress; }
        @Override public boolean atValidatedEndpoint() { return false; }
        @Override public void cancel() { cancelled++; }
    }
}
