package org.firstinspires.ftc.teamcode.config;

import com.qualcomm.hardware.lynx.LynxModule;
import com.pedropathing.paths.Path;

import org.firstinspires.ftc.teamcode.commands.AutoPlan;
import org.firstinspires.ftc.teamcode.commands.ShotSequence;
import org.firstinspires.ftc.teamcode.core.RobotSession;
import org.firstinspires.ftc.teamcode.diagnostics.BenchPlan;
import org.firstinspires.ftc.teamcode.hardware.FtcHardware;
import org.firstinspires.ftc.teamcode.localization.Pose;
import org.firstinspires.ftc.teamcode.localization.PedroFollower;

/** Bind the physical manifest here after the corresponding mechanisms are verified. */
public final class RobotSetup {
    private RobotSetup() {}

    public static final String MANIFEST_ID = "unconfigured";
    public static final HardwareConfig.Commissioning COMMISSIONING = null;
    public static final HardwareConfig.Drive DRIVE = null;
    public static final HardwareConfig.Pinpoint PINPOINT = null;
    public static final PedroFollower.Settings PEDRO = null;
    public static final PedroDiagnostic PEDRO_DIAGNOSTIC = null;
    public static final HardwareConfig.Flywheel FLYWHEEL = null;
    public static final HardwareConfig.Flywheel ISOLATED_SINGLE_MOTOR_FIXTURE = null;
    public static final FtcHardware.TransferFactory TRANSFER = null;
    public static final ShotSequence.Settings SHOT_SEQUENCE = null;
    public static final BenchPlan.Step[] ISOLATED_STEPS = {};
    public static final long ISOLATED_MAX_RUN_NANOS = 0;
    public static final double INTEGRATED_TARGET_RAD_PER_SEC = Double.NaN;
    public static final double EARLY_FEED_ERROR_RAD_PER_SEC = Double.NaN;
    public static final int INTEGRATED_BURST = 0;

    // These are software diagnostic settings and provisional deadlines.
    public static final LynxModule.BulkCachingMode CACHE_MODE = LynxModule.BulkCachingMode.AUTO;
    public static final long WORK_DEADLINE_NANOS = 20_000_000L;
    public static final long MAX_LOOP_PERIOD_NANOS = 250_000_000L;
    public static final long TELEMETRY_PERIOD_NANOS = 500_000_000L;
    public static final String[] BENCH_ENCODERS = {};
    public static final boolean PHASE_PROFILING = true;
    public static final boolean TELEMETRY_ENABLED = true;
    public static final int TRACE_CAPACITY = 8192;

    /** A physically surveyed test path with a fixture-specific duty ceiling and deadline. */
    public static final class PedroDiagnostic {
        public final Path path;
        public final long timeoutNanos;
        public final double dutyFraction;

        public PedroDiagnostic(Path path, long timeoutNanos, double dutyFraction, String fixtureEvidence) {
            PedroFollower.Settings.requireEvidence(fixtureEvidence);
            if (path == null || timeoutNanos <= 0 || !(dutyFraction > 0 && dutyFraction < 1)) {
                throw new IllegalArgumentException("A bounded diagnostic path and reduced duty are required");
            }
            this.path = path;
            this.timeoutNanos = timeoutNanos;
            this.dutyFraction = dutyFraction;
        }
    }

    /** Return a surveyed reference for the stationary localization test, or leave reset disabled. */
    public static Pose localizationReference() { return null; }

    /** Select an explicitly separate fixture only in the isolated test session. */
    public static HardwareConfig.Flywheel flywheel(RobotSession.Mode mode) {
        if (mode == RobotSession.Mode.LOCALIZATION || mode == RobotSession.Mode.PEDRO_DIAGNOSTIC) return null;
        if (mode == RobotSession.Mode.ISOLATED_SHOOTER && ISOLATED_SINGLE_MOTOR_FIXTURE != null) {
            if (ISOLATED_SINGLE_MOTOR_FIXTURE.follower != null) {
                throw new IllegalArgumentException("This isolated fixture must contain exactly one independent motor");
            }
            return ISOLATED_SINGLE_MOTOR_FIXTURE;
        }
        if (FLYWHEEL != null) FLYWHEEL.requireCoupledPair();
        return FLYWHEEL;
    }

    /** Compose approved routes with intents.followPedro(...), including a reserved park action. */
    public static AutoPlan autonomous(RobotSession.AutoIntents intents) { return null; }
}
