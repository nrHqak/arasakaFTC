package org.firstinspires.ftc.teamcode.localization;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.pedropathing.algorithm.Foresight;
import com.pedropathing.algorithm.ForesightConfig;
import com.pedropathing.drivetrain.DrivePowers;
import com.pedropathing.drivetrain.Drivetrain;
import com.pedropathing.follower.Follower;
import com.pedropathing.localization.Localizer;
import com.pedropathing.localization.MotionState;
import com.pedropathing.math.Velocity;
import com.pedropathing.paths.CompoundPath;
import com.pedropathing.paths.Path;
import com.pedropathing.paths.PathSegment;
import com.pedropathing.paths.Piecewise;

import org.firstinspires.ftc.teamcode.commands.AutoPlan;
import org.firstinspires.ftc.teamcode.commands.AutoPlan.Result;
import org.firstinspires.ftc.teamcode.core.Clock;
import org.firstinspires.ftc.teamcode.core.Robot;
import org.firstinspires.ftc.teamcode.subsystems.MecanumDrive;

/** An SDK-free Pedro 3 adapter. Its input is one Pinpoint snapshot and its output is one drive intent. */
public final class PedroFollower {
    private static final double METRES_PER_INCH = 0.0254;

    public static final class Settings {
        public final String h0Evidence, d0Evidence, tuningEvidence;
        public final ForesightConfig foresight;
        public final double endpointMetres, endpointRadians, stopMetresPerSec, stopRadiansPerSec;

        public Settings(String h0Evidence, String d0Evidence, String tuningEvidence, ForesightConfig foresight,
                        double endpointMetres, double endpointRadians, double stopMetresPerSec, double stopRadiansPerSec) {
            requireEvidence(h0Evidence);
            requireEvidence(d0Evidence);
            requireEvidence(tuningEvidence);
            for (double value : new double[]{endpointMetres, endpointRadians, stopMetresPerSec, stopRadiansPerSec}) {
                if (!Double.isFinite(value) || value <= 0) throw new IllegalArgumentException("Invalid endpoint tolerance");
            }
            if (endpointRadians > Math.PI) throw new IllegalArgumentException("Endpoint heading tolerance exceeds pi");
            this.h0Evidence = h0Evidence;
            this.d0Evidence = d0Evidence;
            this.tuningEvidence = tuningEvidence;
            this.foresight = Objects.requireNonNull(foresight);
            this.endpointMetres = endpointMetres;
            this.endpointRadians = endpointRadians;
            this.stopMetresPerSec = stopMetresPerSec;
            this.stopRadiansPerSec = stopRadiansPerSec;
        }

        public static void requireEvidence(String evidence) {
            if (evidence == null || evidence.trim().isEmpty()) {
                throw new IllegalArgumentException("Commissioning evidence ID is required");
            }
        }
    }

    private final Settings settings;
    private final long maxAgeNanos;
    private final Clock clock;
    private final SnapshotLocalizer localizer = new SnapshotLocalizer();
    private final IntentDrive drive = new IntentDrive();
    private final Follower follower;
    private final Pose endpoint = new Pose();
    private List<PathSegment> segments;
    private double[] distances;
    private double progress;
    private boolean running, settled, consumedSample;
    private long lastSampleNanos, updateNanos = -1;

    public PedroFollower(Settings settings, long maxAgeNanos, Clock clock) {
        if (maxAgeNanos <= 0) throw new IllegalArgumentException("Pinpoint sample age must be bounded");
        this.settings = settings;
        this.maxAgeNanos = maxAgeNanos;
        this.clock = clock;
        follower = new Follower(localizer, drive, new Foresight(settings.foresight));
        follower.holdEnd.set(true);
    }

    public AutoPlan.PathMotion motion(Path path, Pose pose, Supplier<Robot.Cycle> frame,
                                      Consumer<DrivePowers> output, Runnable releaseDrive) {
        Objects.requireNonNull(path, "A reviewed Pedro path is required");
        rejectModifiers(path);
        return new AutoPlan.PathMotion() {
            @Override public void begin() { follow(path); }

            @Override public Result update() {
                Robot.Cycle cycle = frame.get();
                Result result;
                try {
                    result = PedroFollower.this.update(pose, cycle.nowNanos, cycle.dtSeconds());
                } finally {
                    cycle.followerNanos = updateNanos;
                }
                if (result == Result.RUNNING) output.accept(drive.powers);
                return result;
            }

            @Override public double progress() { return progress; }
            @Override public boolean atValidatedEndpoint() { return settled; }
            @Override public void cancel() {
                try {
                    PedroFollower.this.cancel();
                } finally {
                    releaseDrive.run();
                }
            }
        };
    }

    private static void rejectModifiers(Path path) {
        if (!path.modifiers.isEmpty()) throw new IllegalArgumentException("Route modifiers may override commissioned limits");
        if (path instanceof CompoundPath) {
            for (Piecewise.Segment<Path> segment : ((CompoundPath) path).segments()) rejectModifiers(segment.value());
        }
    }

    /** The route is expressed in Pedro inches and CCW radians in the commissioned Pinpoint frame. */
    void follow(Path path) {
        if (running) throw new IllegalStateException("A Pedro path already owns drive");
        segments = path.getSegments();
        if (segments.isEmpty()) throw new IllegalArgumentException("Pedro path has no segments");
        distances = new double[segments.size() + 1];
        for (int i = 0; i < segments.size(); i++) {
            PathSegment segment = segments.get(i);
            double length = segment.curve.length();
            if (!(Double.isFinite(length) && length > 0)
                    || !finitePose(segment.get(0)) || !finitePose(segment.endPose())) {
                throw new IllegalArgumentException("Pedro path needs finite poses and positive segment lengths");
            }
            distances[i + 1] = distances[i] + length;
        }
        if (!Double.isFinite(distances[segments.size()])) throw new IllegalArgumentException("Invalid path length");
        fromPedro(segments.get(segments.size() - 1).endPose(), 0, endpoint);
        drive.stop();
        settled = false;
        progress = 0;
        follower.follow(path);
        running = true;
    }

    Result update(Pose pose, long nowNanos, double dtSeconds) {
        updateNanos = -1;
        drive.stop();
        if (!running || !pose.fresh(nowNanos, maxAgeNanos) || !pose.velocityValid
                || (consumedSample && pose.sampleNanos <= lastSampleNanos)
                || !(Double.isFinite(dtSeconds) && dtSeconds > 0)) {
            cancel();
            return Result.FAILED;
        }
        consumedSample = true;
        lastSampleNanos = pose.sampleNanos;
        localizer.state = MotionState.ofVelocity(toPedro(pose), new Velocity(
                pose.vxMetresPerSec / METRES_PER_INCH, pose.vyMetresPerSec / METRES_PER_INCH, pose.omegaRadPerSec));
        long start = clock.nowNanos();
        try {
            follower.update(dtSeconds);
        } finally {
            updateNanos = clock.nowNanos() - start;
        }
        // Pedro 3.0.1's algorithm can report busy even after leaving FOLLOW.
        if (follower.holding()) {
            settled = Math.hypot(pose.xMetres - endpoint.xMetres, pose.yMetres - endpoint.yMetres) <= settings.endpointMetres
                    && Math.abs(Pose.wrap(pose.headingRad - endpoint.headingRad)) <= settings.endpointRadians
                    && Math.hypot(pose.vxMetresPerSec, pose.vyMetresPerSec) <= settings.stopMetresPerSec
                    && Math.abs(pose.omegaRadPerSec) <= settings.stopRadiansPerSec;
            if (settled) {
                progress = 1;
                drive.stop();
                return Result.SUCCESS;
            }
            progress = Math.nextDown(1.0);
        } else if (follower.following()) {
            int index = follower.pathIndex();
            if (index >= 0 && index < segments.size()) {
                double remaining = segments.get(index).curve.remainingDistance(follower.parametricCompletion());
                double fraction = (distances[index + 1] - remaining) / distances[segments.size()];
                if (Double.isFinite(fraction)) progress = Math.max(progress, Math.min(Math.nextDown(1.0), fraction));
            }
        } else {
            cancel();
            return Result.FAILED;
        }
        return Result.RUNNING;
    }

    void cancel() {
        drive.stop();
        running = false;
        follower.stop();
    }

    public double progress() { return progress; }

    public static com.pedropathing.math.Pose toPedro(Pose pose) {
        return new com.pedropathing.math.Pose(pose.xMetres / METRES_PER_INCH,
                pose.yMetres / METRES_PER_INCH, pose.headingRad);
    }

    static void fromPedro(com.pedropathing.math.Pose source, long sampleNanos, Pose destination) {
        destination.set(source.x() * METRES_PER_INCH, source.y() * METRES_PER_INCH, source.heading(), sampleNanos);
    }

    private static boolean finitePose(com.pedropathing.math.Pose pose) {
        return Double.isFinite(pose.x()) && Double.isFinite(pose.y()) && Double.isFinite(pose.heading());
    }

    private static final class SnapshotLocalizer implements Localizer {
        MotionState state = MotionState.zero();

        @Override public MotionState state() { return state; }
        @Override public void update() { /* The snapshot has already been acquired for this tick. */ }
        @Override public void setPose(com.pedropathing.math.Pose pose) { throw readOnly(); }
        @Override public void reset() { throw readOnly(); }

        private IllegalStateException readOnly() {
            return new IllegalStateException("Only the ARASAKA Pinpoint owner may change pose");
        }
    }

    static final class IntentDrive implements Drivetrain {
        private final MecanumDrive.Wheels base = new MecanumDrive.Wheels();
        private final MecanumDrive.Wheels change = new MecanumDrive.Wheels();
        DrivePowers powers = DrivePowers.zero();

        @Override public void drive(DrivePowers demand, boolean manual) {
            if (!Double.isFinite(demand.forward()) || !Double.isFinite(demand.strafe()) || !Double.isFinite(demand.turn())) {
                throw new IllegalStateException("Pedro calculated a non-finite drive intent");
            }
            powers = demand;
        }

        @Override public double maxScaling(DrivePowers current, DrivePowers delta) {
            MecanumDrive.mixUnscaled(current.forward(), current.strafe(), current.turn(), base);
            MecanumDrive.mixUnscaled(delta.forward(), delta.strafe(), delta.turn(), change);
            double factor = Math.min(
                    Math.min(limit(base.frontLeft, change.frontLeft), limit(base.frontRight, change.frontRight)),
                    Math.min(limit(base.rearLeft, change.rearLeft), limit(base.rearRight, change.rearRight)));
            return Math.max(0, Math.min(1, factor));
        }

        private static double limit(double base, double delta) {
            if (delta > 0) return (1 - base) / delta;
            if (delta < 0) return (-1 - base) / delta;
            return 1;
        }

        @Override public double interpolateVelocity(double xRadius, double yRadius, double theta) {
            return 1.0 / (Math.abs(Math.cos(theta)) / xRadius + Math.abs(Math.sin(theta)) / yRadius);
        }

        @Override public void stop() { powers = DrivePowers.zero(); }
        @Override public void stop(boolean brake) { stop(); }
        @Override public Map<String, Object> debug() { return Collections.singletonMap("intent", powers); }
    }
}
