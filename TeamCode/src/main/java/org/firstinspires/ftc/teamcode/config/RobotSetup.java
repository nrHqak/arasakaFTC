package org.firstinspires.ftc.teamcode.config;

import com.qualcomm.hardware.lynx.LynxModule;

import org.firstinspires.ftc.teamcode.commands.AutoPlan;
import org.firstinspires.ftc.teamcode.commands.ShotSequence;
import org.firstinspires.ftc.teamcode.core.RobotSession;
import org.firstinspires.ftc.teamcode.diagnostics.BenchPlan;
import org.firstinspires.ftc.teamcode.hardware.FtcHardware;
import org.firstinspires.ftc.teamcode.localization.Pose;

/** Bind the physical manifest here after the corresponding mechanisms are verified. */
public final class RobotSetup {
    private RobotSetup() {}

    public static final String MANIFEST_ID = "unconfigured";
    public static final HardwareConfig.Commissioning COMMISSIONING = null;
    public static final HardwareConfig.Drive DRIVE = null;
    public static final HardwareConfig.Pinpoint PINPOINT = null;
    public static final HardwareConfig.Flywheel FLYWHEEL = null;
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

    /** Return a surveyed reference for the stationary localization test, or leave reset disabled. */
    public static Pose localizationReference() { return null; }

    /** Return a single-use, physically validated plan for the selected field and alignment. */
    public static AutoPlan autonomous(RobotSession.AutoIntents intents) { return null; }
}
