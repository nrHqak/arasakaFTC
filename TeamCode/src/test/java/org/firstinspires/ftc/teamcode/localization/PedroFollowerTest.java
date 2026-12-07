package org.firstinspires.ftc.teamcode.localization;

import static org.junit.Assert.*;

import com.pedropathing.algorithm.ForesightConfig;
import com.pedropathing.controllers.Controller;
import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.math.Matrix;
import com.pedropathing.math.Vector2D;
import com.pedropathing.paths.AtomicPath;
import com.pedropathing.paths.CompoundPath;
import com.pedropathing.paths.Path;
import com.pedropathing.paths.curves.Line;

import org.firstinspires.ftc.teamcode.commands.AutoPlan;
import org.firstinspires.ftc.teamcode.core.Robot;
import org.firstinspires.ftc.teamcode.diagnostics.LoopProfiler;
import org.junit.Test;

public class PedroFollowerTest {
    private static final long MS = 1_000_000;
    private static final double EPS = 1e-9;

    @Test public void convertsSignedPoseAndPreservesTheZeroReference() {
        Pose source = new Pose();
        source.set(0.254, -0.508, -Math.PI / 2, 100);
        com.pedropathing.math.Pose pedro = PedroFollower.toPedro(source);
        assertEquals(10, pedro.x(), EPS);
        assertEquals(-20, pedro.y(), EPS);
        assertEquals(3 * Math.PI / 2, pedro.heading(), EPS);
        Pose restored = new Pose();
        PedroFollower.fromPedro(pedro, 100, restored);
        assertEquals(source.xMetres, restored.xMetres, EPS);
        assertEquals(source.yMetres, restored.yMetres, EPS);
        assertEquals(source.headingRad, restored.headingRad, EPS);
        assertEquals(100, restored.sampleNanos);
        assertFalse(restored.velocityValid);
        source.set(0, 0, 0, 200);
        com.pedropathing.math.Pose zero = PedroFollower.toPedro(source);
        assertEquals(0, zero.x(), EPS);
        assertEquals(0, zero.y(), EPS);
        assertEquals(0, zero.heading(), EPS);
    }

    @Test public void headroomUsesTheSameMixerSignsAndInwardHeadroom() {
        PedroFollower.IntentDrive drive = new PedroFollower.IntentDrive();
        assertEquals(0, drive.maxScaling(new DrivePowers(1, 0, 0), new DrivePowers(0, 1, 0)), EPS);
        assertEquals(1, drive.maxScaling(new DrivePowers(1, 0, 0), new DrivePowers(-1, 0, 0)), EPS);
        assertEquals(0.5, drive.maxScaling(DrivePowers.zero(), new DrivePowers(1, 1, 0)), EPS);
    }

    @Test public void realFollowerCompletesOnlyAfterPoseAndVelocitySettle() {
        Harness h = new Harness();
        assertEquals(AutoPlan.Result.RUNNING, h.tick(20, 0, 0, 0));
        assertTrue(h.intent.forward() > 0);
        assertEquals(AutoPlan.Result.RUNNING, h.tick(40, 24, 0, 1));
        assertEquals(AutoPlan.Result.RUNNING, h.tick(60, 24, 0, 1));
        assertTrue(h.follower.progress() < 1);
        assertEquals(AutoPlan.Result.RUNNING, h.tick(80, 24, 0.4, 0));
        assertEquals(AutoPlan.Result.SUCCESS, h.tick(100, 24, 0, 0));
        assertEquals(1, h.follower.progress(), EPS);
        assertEquals(1, h.releases);
        h.assertDriveZero();
    }

    @Test public void staleRepeatedAndInvalidVelocitySamplesCannotIssueDrive() {
        Harness h = new Harness();
        h.tick(20, 0, 0, 0);
        h.frame.nowNanos = 40 * MS;
        assertEquals(AutoPlan.Result.FAILED, h.action.tick(h.frame.nowNanos));
        assertEquals(1, h.releases);
        h.assertDriveZero();

        Harness stale = new Harness();
        stale.pose.set(0, 0, 0, 0);
        stale.pose.setVelocity(0, 0, 0);
        stale.frame.nowNanos = 100 * MS;
        assertEquals(AutoPlan.Result.FAILED, stale.action.tick(stale.frame.nowNanos));
        stale.assertDriveZero();

        Harness badVelocity = new Harness();
        badVelocity.pose.set(0, 0, 0, 10 * MS);
        badVelocity.pose.setVelocity(Double.NaN, 0, 0);
        badVelocity.frame.nowNanos = 10 * MS;
        assertEquals(AutoPlan.Result.FAILED, badVelocity.action.tick(badVelocity.frame.nowNanos));
        badVelocity.assertDriveZero();
    }

    @Test public void pathTimeoutAndCancelRevokeTheDriveIntent() {
        Harness timed = new Harness();
        timed.tick(20, 0, 0, 0);
        int updates = timed.outputs;
        assertEquals(AutoPlan.Result.FAILED, timed.tick(220, 24, 0, 0));
        assertEquals(updates, timed.outputs);
        timed.assertDriveZero();
        Harness cancelled = new Harness();
        cancelled.tick(20, 0, 0, 0);
        cancelled.action.cancel();
        cancelled.assertDriveZero();
    }

    @Test public void pathCannotShareDriveAndParkReserveForcesAZeroFrame() {
        Harness h = new Harness();
        AutoPlan.Action park = h.path(new CompoundPath(line(0, 12), line(12, 24)));
        assertThrows(IllegalArgumentException.class, () -> AutoPlan.parallel(300 * MS, h.action, park));
        h.plan = new AutoPlan(h.action, park, 100 * MS, 40 * MS);
        h.frameAt(20, 0, 0, 0);
        assertEquals(AutoPlan.Result.RUNNING, h.plan.tick(h.frame.nowNanos, false));
        assertTrue(h.plan.canApplyIntents());
        h.frameAt(80, 0, 0, 0);
        h.plan.tick(h.frame.nowNanos, false);
        assertFalse(h.plan.canApplyIntents());
        h.assertDriveZero();
        h.frameAt(100, 0, 0, 0);
        h.plan.tick(h.frame.nowNanos, false);
        assertTrue(h.plan.canApplyIntents());
        assertTrue(h.intent.forward() > 0);
    }

    @Test public void compoundPathProgressAndMarkerUseTheWholePath() {
        Harness h = new Harness();
        Path path = new CompoundPath(line(0, 8), line(8, 24));
        int[] markers = {0};
        h.action = AutoPlan.path(200 * MS, h.motion(path), 0.5, 0, () -> markers[0]++);
        h.tick(20, 4, 0, 0);
        assertEquals(1.0 / 6, h.follower.progress(), EPS);
        assertEquals(0, markers[0]);
        h.tick(40, 8, 0, 0);
        h.tick(60, 14, 0, 0);
        assertEquals(14.0 / 24, h.follower.progress(), EPS);
        assertEquals(1, markers[0]);
        h.tick(80, 16, 0, 0);
        assertEquals(1, markers[0]);
    }

    @Test public void robotFirstCycleAndStopAfterPedroDoNotCommitDrive() {
        Harness h = new Harness();
        h.plan = new AutoPlan(h.action, h.path(line(0, 12)), 500 * MS, 100 * MS);
        Robot robot = new Robot(() -> h.time, h, new LoopProfiler(8, 20 * MS), 200 * MS, 100 * MS, true);
        robot.initialize();
        robot.start();
        robot.tick(() -> false);
        assertEquals(1, h.acquisitions);
        assertEquals(0, h.outputs);
        assertEquals(0, h.writes);
        h.time += 20 * MS;
        robot.tick(() -> h.outputs > 0);
        assertEquals(2, h.acquisitions);
        assertEquals(1, h.outputs);
        assertEquals(0, h.writes);
        assertEquals(Robot.State.STOPPED, robot.state());
        h.assertDriveZero();
    }

    private static Path line(double start, double end) {
        return new AtomicPath(new Line(new com.pedropathing.math.Pose(start, 0),
                new com.pedropathing.math.Pose(end, 0))).constant(0);
    }

    private static PedroFollower.Settings testSettings() {
        ForesightConfig config = new ForesightConfig(c -> {
            // Synthetic test plant only. The repository contains no commissioned Foresight gains.
            c.headingFeedback.set(Controller.proportional(0.1));
            c.forwardTranslational.set(Controller.proportional(0.1));
            c.strafeTranslational.set(Controller.proportional(0.1));
            c.brake.set(Controller.zero);
            c.coast.set(Controller.proportionalFeedforward(0.01));
            c.linearBrakeCoefficients.set(new Matrix(new double[2][2]));
            c.quadraticBrakeCoefficients.set(new Matrix(new double[2][2]));
            c.headingBrakeCoefficients.set(Vector2D.zero());
            c.maxAchievableForwardVelocity.set(24.0);
            c.maxAchievableStrafeVelocity.set(24.0);
            c.naturalForwardDeceleration.set(40.0);
            c.naturalStrafeDeceleration.set(40.0);
            c.pathSkip.set(false);
        });
        return new PedroFollower.Settings("test H0", "test D0", "test tune", config, 0.01, 0.02, 0.03, 0.04);
    }

    private static final class Harness implements Robot.Plant {
        long time = 20 * MS;
        final PedroFollower follower = new PedroFollower(testSettings(), 50 * MS, () -> time);
        final Pose pose = new Pose();
        Robot.Cycle frame = new Robot.Cycle();
        AutoPlan.Action action = path(line(0, 24));
        AutoPlan plan;
        DrivePowers intent = DrivePowers.zero();
        int outputs, releases, acquisitions, writes;

        AutoPlan.PathMotion motion(Path path) {
            return follower.motion(path, pose, () -> frame, powers -> {
                intent = powers;
                outputs++;
            }, this::release);
        }

        AutoPlan.Action path(Path path) { return AutoPlan.path(200 * MS, motion(path), 0, 0, null); }

        void release() {
            intent = DrivePowers.zero();
            releases++;
        }

        void assertDriveZero() {
            assertEquals(0, intent.forward(), EPS);
            assertEquals(0, intent.strafe(), EPS);
            assertEquals(0, intent.turn(), EPS);
        }

        void frameAt(long ms, double xInches, double heading, double speed) {
            frame.nowNanos = ms * MS;
            frame.periodNanos = 20 * MS;
            pose.set(xInches * 0.0254, 0, heading, frame.nowNanos);
            pose.setVelocity(speed, 0, 0);
        }

        AutoPlan.Result tick(long ms, double xInches, double heading, double speed) {
            frameAt(ms, xInches, heading, speed);
            return action.tick(frame.nowNanos);
        }

        @Override public void initialize() {}
        @Override public void clearCache() {}
        @Override public void read(Robot.Cycle cycle) {}
        @Override public void localize(Robot.Cycle cycle) {
            acquisitions++;
            pose.set(0, 0, 0, time);
            pose.setVelocity(0, 0, 0);
        }
        @Override public void commands(Robot.Cycle cycle) {
            frame = cycle;
            plan.tick(cycle.nowNanos, false);
        }
        @Override public void compute(Robot.Cycle cycle) {}
        @Override public void write() { writes++; }
        @Override public void record(Robot.Cycle cycle, long[] phases) {}
        @Override public void publish(Robot robot) {}
        @Override public void safeStop() { if (acquisitions > 0) plan.tick(time, true); }
    }
}
