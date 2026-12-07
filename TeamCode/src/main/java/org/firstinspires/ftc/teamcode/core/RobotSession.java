package org.firstinspires.ftc.teamcode.core;

import com.pedropathing.paths.Path;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.teamcode.commands.AutoPlan;
import org.firstinspires.ftc.teamcode.commands.ShotSequence;
import org.firstinspires.ftc.teamcode.config.HardwareConfig;
import org.firstinspires.ftc.teamcode.config.EdgerunnerCadGeometry;
import org.firstinspires.ftc.teamcode.config.RobotSetup;
import org.firstinspires.ftc.teamcode.control.VelocityUnits;
import org.firstinspires.ftc.teamcode.diagnostics.BenchPlan;
import org.firstinspires.ftc.teamcode.diagnostics.LoopProfiler;
import org.firstinspires.ftc.teamcode.diagnostics.RunTrace;
import org.firstinspires.ftc.teamcode.hardware.FtcHardware;
import org.firstinspires.ftc.teamcode.localization.Pose;
import org.firstinspires.ftc.teamcode.localization.PedroFollower;
import org.firstinspires.ftc.teamcode.subsystems.MecanumDrive;
import org.firstinspires.ftc.teamcode.subsystems.Readiness;
import org.firstinspires.ftc.teamcode.subsystems.Shooter;
import org.firstinspires.ftc.teamcode.subsystems.Transfer;

/** Composes policies with hardware-independent mechanisms and applies one frame of output intent. */
public final class RobotSession implements Robot.Plant {
    public enum Mode { TELEOP, AUTONOMOUS, LOOP_BENCH, LOCALIZATION, ISOLATED_SHOOTER, INTEGRATED_SHOOTER, PEDRO_DIAGNOSTIC }

    public static final class Controls {
        public double forward, left, turn;
        public boolean armButton, deadman, fieldButton, poseResetButton;
        private boolean armReleased, wasArm, wasField, wasReset;

        boolean armEdge() {
            if (!armButton) armReleased = true;
            boolean edge = armReleased && armButton && !wasArm;
            wasArm = armButton;
            return edge;
        }

        boolean fieldEdge() {
            boolean edge = fieldButton && !wasField;
            wasField = fieldButton;
            return edge;
        }

        boolean resetEdge() {
            boolean edge = poseResetButton && !wasReset;
            wasReset = poseResetButton;
            return edge;
        }
    }

    public final class AutoIntents {
        private double forward, left, turn, velocity;
        private int burst;
        private boolean driveClaimed, shooterClaimed, pedroDriveClaimed;

        public void driveRobot(double forward, double left, double turn) {
            if (driveClaimed) throw new IllegalStateException("Duplicate autonomous drive intent");
            driveClaimed = true;
            this.forward = forward;
            this.left = left;
            this.turn = turn;
        }

        /** Repeat the velocity intent every active tick. Request the burst count once at action entry. */
        public void shoot(double velocityRadPerSec, int newBurst) {
            if (shooterClaimed) throw new IllegalStateException("Duplicate autonomous shooting intent");
            shooterClaimed = true;
            velocity = velocityRadPerSec;
            burst = newBurst;
        }

        public boolean copyPose(Pose destination) {
            destination.set(pose.xMetres, pose.yMetres, pose.headingRad, pose.sampleNanos);
            destination.valid = pose.valid && RobotSetup.PINPOINT != null
                    && pose.fresh(now, RobotSetup.PINPOINT.maxAgeNanos);
            if (pose.velocityValid) {
                destination.setVelocity(pose.vxMetresPerSec, pose.vyMetresPerSec, pose.omegaRadPerSec);
            }
            return destination.valid;
        }

        /** Creates a bounded action with exclusive DRIVE, plus any reserved marker resources. */
        public AutoPlan.Action followPedro(Path path, long timeoutNanos, double markerProgress,
                                          int markerResources, Runnable marker) {
            if (pedro == null) throw new IllegalStateException("Pedro requires approved H0, D0 and tuning with drive and Pinpoint bound");
            if ((markerResources & AutoPlan.DRIVE) != 0) {
                throw new IllegalArgumentException("A path marker cannot claim the same drivetrain as Pedro");
            }
            AutoPlan.PathMotion motion = pedro.motion(path, pose, () -> cycle, powers -> {
                driveRobot(powers.forward(), powers.strafe(), powers.turn());
                pedroDriveClaimed = true;
            }, this::releaseDrive);
            return AutoPlan.path(timeoutNanos, motion, markerProgress, markerResources, marker);
        }

        public ShotSequence.State shootingState() {
            return shot == null ? ShotSequence.State.FAULT : shot.state();
        }

        public void releaseDrive() {
            forward = left = turn = 0;
            pedroDriveClaimed = false;
        }
        public void releaseShot() { velocity = 0; burst = 0; }

        private void clear() {
            releaseDrive();
            releaseShot();
            driveClaimed = shooterClaimed = false;
        }
    }

    private final Mode mode;
    private final Clock clock;
    private final FtcHardware hardware;
    private final Controls controls;
    private final Telemetry telemetry;
    private final HardwareConfig.Drive driveSpec;
    private final HardwareConfig.Flywheel flySpec;
    private final Shooter shooter;
    private final Readiness readiness;
    private final BenchPlan bench;
    private final RunTrace trace;
    private final Pose pose = new Pose();
    private final Shooter.Sample speed = new Shooter.Sample();
    private final Transfer.Input piece = new Transfer.Input();
    private final MecanumDrive.Wheels wheels = new MecanumDrive.Wheels();
    private final LoopProfiler.Summary summary = new LoopProfiler.Summary();
    private final AutoIntents autoIntents = new AutoIntents();
    private final AutoPlan auto;
    private final PedroFollower pedro;
    private final AutoPlan.Action pedroDiagnostic;
    private Robot.Cycle cycle;
    private boolean diagnosticRunning;
    private AutoPlan.Result diagnosticResult;
    private ShotSequence shot;
    private boolean ready, fieldCentric, headingLatched, activeSession, poseResetRequested;
    private long feedAppliedNanos, now;
    private long safeCallStartedNanos;
    private boolean safeCallObserved;
    private int requestedBurst;
    private boolean shootingArmed;
    private double headingTarget, previousShooterTarget;
    private Transfer.Output feedOutput = Transfer.Output.SAFE;

    public RobotSession(Mode mode, Clock clock, FtcHardware hardware, Controls controls,
                        Telemetry telemetry, HardwareConfig.Drive driveSpec,
                        HardwareConfig.Flywheel flySpec) {
        this.mode = mode;
        this.clock = clock;
        this.hardware = hardware;
        this.controls = controls;
        this.telemetry = telemetry;
        this.driveSpec = driveSpec;
        this.flySpec = flySpec;
        shooter = flySpec == null ? null : flySpec.createShooter();
        readiness = flySpec == null || flySpec.readiness == null ? null : new Readiness(flySpec.readiness);
        bench = mode == Mode.ISOLATED_SHOOTER && flySpec != null && RobotSetup.ISOLATED_STEPS.length > 0
                ? new BenchPlan(flySpec.candidate == Shooter.Candidate.OPEN_LOOP_BENCH
                        ? flySpec.limits.maxDuty : flySpec.limits.maxTarget,
                        RobotSetup.ISOLATED_MAX_RUN_NANOS, RobotSetup.ISOLATED_STEPS)
                : null;
        trace = new RunTrace(RobotSetup.TRACE_CAPACITY);
        boolean pathMode = mode == Mode.AUTONOMOUS || mode == Mode.PEDRO_DIAGNOSTIC;
        pedro = pathMode && RobotSetup.PEDRO != null && driveSpec != null && RobotSetup.PINPOINT != null
                ? new PedroFollower(RobotSetup.PEDRO, RobotSetup.PINPOINT.maxAgeNanos, clock) : null;
        auto = mode == Mode.AUTONOMOUS ? RobotSetup.autonomous(autoIntents) : null;
        pedroDiagnostic = mode == Mode.PEDRO_DIAGNOSTIC && RobotSetup.PEDRO_DIAGNOSTIC != null
                ? autoIntents.followPedro(RobotSetup.PEDRO_DIAGNOSTIC.path, RobotSetup.PEDRO_DIAGNOSTIC.timeoutNanos,
                        0, 0, null) : null;
    }

    @Override public void initialize() {
        hardware.initialize();
        if (flySpec != null && flySpec.candidate != Shooter.Candidate.OPEN_LOOP_BENCH
                && RobotSetup.TRANSFER != null && RobotSetup.SHOT_SEQUENCE != null
                && (mode == Mode.INTEGRATED_SHOOTER || mode == Mode.TELEOP || mode == Mode.AUTONOMOUS)) {
            if (RobotSetup.SHOT_SEQUENCE.usesEarlyFeed()
                    && !(Double.isFinite(RobotSetup.EARLY_FEED_ERROR_RAD_PER_SEC)
                    && RobotSetup.EARLY_FEED_ERROR_RAD_PER_SEC > 0)) {
                throw new IllegalArgumentException("Fixed recovery requires a validated early feed band");
            }
            if (mode == Mode.INTEGRATED_SHOOTER || mode == Mode.TELEOP) {
                double target = RobotSetup.INTEGRATED_TARGET_RAD_PER_SEC;
                if (!RobotSetup.SHOT_SEQUENCE.allowsBurst(RobotSetup.INTEGRATED_BURST)
                        || !(target > 0 && target <= flySpec.limits.maxTarget)) {
                    throw new IllegalArgumentException("Integrated shooting requires a valid fixed target and burst");
                }
            }
            shot = new ShotSequence(RobotSetup.SHOT_SEQUENCE, hardware.supportsClear());
        }
    }

    @Override public void clearCache() { hardware.beginCycle(); }
    @Override public void read(Robot.Cycle cycle) { hardware.read(speed, piece, cycle.sequence); }
    @Override public void localize(Robot.Cycle cycle) { hardware.localize(pose); }

    @Override public void commands(Robot.Cycle cycle) {
        this.cycle = cycle;
        now = cycle.nowNanos;
        activeSession = true;
        wheels.zero();
        poseResetRequested = false;
        requestedBurst = 0;
        boolean arm = controls.armEdge();
        boolean request = controls.deadman;
        double target = 0;
        int burst = 0;
        switch (mode) {
            case TELEOP:
                driveTeleop();
                target = manualShotTarget(arm, request);
                burst = shootingArmed && arm && request ? RobotSetup.INTEGRATED_BURST : 0;
                break;
            case ISOLATED_SHOOTER:
                if (bench != null) bench.update(shooter, now, arm, request);
                return;
            case INTEGRATED_SHOOTER:
                target = manualShotTarget(arm, request);
                burst = shootingArmed && arm && request ? RobotSetup.INTEGRATED_BURST : 0;
                break;
            case AUTONOMOUS:
                if (auto != null) {
                    autoIntents.clear();
                    auto.tick(now, false);
                    if (auto.canApplyIntents()) {
                        if (driveSpec != null) MecanumDrive.mix(autoIntents.forward, autoIntents.left, autoIntents.turn, wheels);
                        target = autoIntents.velocity;
                        burst = autoIntents.burst;
                    }
                }
                break;
            case PEDRO_DIAGNOSTIC:
                runPedroDiagnostic(arm, request);
                break;
            case LOCALIZATION:
                poseResetRequested = controls.resetEdge() && RobotSetup.localizationReference() != null && pose.valid;
                break;
            case LOOP_BENCH:
                break;
            default:
                throw new IllegalStateException("Unknown session mode");
        }
        if (shooter != null) {
            if (mode == Mode.AUTONOMOUS && auto != null && (!Double.isFinite(target) || target < 0)) {
                throw new IllegalStateException("Autonomous requested an invalid shooter target");
            }
            if (shot == null || shot.state() == ShotSequence.State.FAULT) target = 0;
            // A calibrated target is mandatory for an armed fixed station or an autonomous request.
            if (Double.isFinite(target) && target > 0) shooter.requestVelocity(target);
            else shooter.stop();
        }
        requestedBurst = burst;
    }

    private void runPedroDiagnostic(boolean arm, boolean deadman) {
        if (pedroDiagnostic == null || diagnosticResult != null) return;
        autoIntents.clear();
        if (!deadman && diagnosticRunning) {
            pedroDiagnostic.cancel();
            diagnosticResult = AutoPlan.Result.FAILED;
            diagnosticRunning = false;
        } else if (deadman && (diagnosticRunning || arm)) {
            AutoPlan.Result result = pedroDiagnostic.tick(now);
            diagnosticRunning = result == AutoPlan.Result.RUNNING;
            if (diagnosticRunning) {
                MecanumDrive.mix(autoIntents.forward, autoIntents.left, autoIntents.turn, wheels);
                double fraction = RobotSetup.PEDRO_DIAGNOSTIC.dutyFraction;
                wheels.frontLeft *= fraction;
                wheels.frontRight *= fraction;
                wheels.rearLeft *= fraction;
                wheels.rearRight *= fraction;
            } else diagnosticResult = result;
        }
    }

    private double manualShotTarget(boolean armEdge, boolean deadman) {
        if (!deadman || shot == null || shot.state() == ShotSequence.State.FAULT) shootingArmed = false;
        else if (armEdge && Double.isFinite(RobotSetup.INTEGRATED_TARGET_RAD_PER_SEC)
                && RobotSetup.INTEGRATED_TARGET_RAD_PER_SEC > 0 && RobotSetup.INTEGRATED_BURST > 0) {
            shootingArmed = true;
        }
        return shootingArmed ? RobotSetup.INTEGRATED_TARGET_RAD_PER_SEC : 0;
    }

    private void driveTeleop() {
        if (driveSpec == null) return;
        if (controls.fieldEdge()) {
            fieldCentric = !fieldCentric;
            headingLatched = false;
        }
        double forward = deadband(controls.forward);
        double left = deadband(controls.left);
        double turn = deadband(controls.turn);
        if (!fieldCentric) {
            MecanumDrive.mix(forward, left, turn, wheels);
            return;
        }
        if (RobotSetup.PINPOINT == null || !pose.fresh(now, RobotSetup.PINPOINT.maxAgeNanos)) {
            headingLatched = false;
            return;
        }
        if (turn != 0 || !headingLatched) {
            headingTarget = pose.headingRad;
            headingLatched = turn == 0;
        }
        if (headingLatched) turn = MecanumDrive.holdHeading(headingTarget, pose.headingRad, driveSpec.headingGain, driveSpec.maxTurn);
        MecanumDrive.fieldCentric(forward, left, turn, pose.headingRad, wheels);
    }

    private double deadband(double value) {
        if (!Double.isFinite(value)) return 0;
        return Math.abs(value) <= driveSpec.deadband ? 0 : value;
    }

    @Override public void compute(Robot.Cycle cycle) {
        if (shooter == null) return;
        shooter.update(speed, cycle.nowNanos);
        double target = shooter.target();
        boolean stableReady = updateReady(target);
        if (shot != null) {
            boolean targetChanged = target > 0 && previousShooterTarget > 0 && target != previousShooterTarget;
            if (requestedBurst > 0 && !targetChanged && target > 0 && !shooter.faulted()) {
                shot.start(requestedBurst, now);
            }
            shot.update(now, targetChanged || (target == 0 && !shooter.faulted()),
                    shooter.faulted(), stableReady, target > 0 && speed.velocity > 0 && shooter.measurementValid()
                            && Double.isFinite(RobotSetup.EARLY_FEED_ERROR_RAD_PER_SEC)
                            && RobotSetup.EARLY_FEED_ERROR_RAD_PER_SEC < target
                            && Math.abs(target - speed.velocity) <= RobotSetup.EARLY_FEED_ERROR_RAD_PER_SEC, piece);
            if (shot.event() == ShotSequence.Event.EXIT_DETECTED) {
                readiness.reset();
                ready = false;
            }
            if (shot.state() == ShotSequence.State.FAULT
                    || (shootingArmed && shot.state() == ShotSequence.State.IDLE)) {
                shootingArmed = false;
                shooter.stop();
                ready = false;
            }
        }
        previousShooterTarget = shooter.target();
    }

    private boolean updateReady(double target) {
        ready = readiness != null && shooter.mode() != Shooter.Mode.STOPPED && readiness.update(target, speed, now);
        if (readiness != null && shooter.mode() == Shooter.Mode.STOPPED) readiness.reset();
        return ready;
    }

    @Override public void write() {
        if (autoIntents.pedroDriveClaimed && !pose.fresh(clock.nowNanos(), RobotSetup.PINPOINT.maxAgeNanos)) {
            throw new IllegalStateException("Pinpoint sample expired before Pedro drive commit");
        }
        if (poseResetRequested) {
            hardware.resetPose(RobotSetup.localizationReference());
            pose.valid = false;
            pose.velocityValid = false;
        }
        Transfer.Output next = shot == null ? Transfer.Output.SAFE : shot.output();
        hardware.write(wheels, shooter, next);
        if (next == Transfer.Output.FEED_ONE && feedOutput != next) {
            feedAppliedNanos = clock.nowNanos();
            shot.markFeedApplied(feedAppliedNanos);
        }
        else if (next != Transfer.Output.FEED_ONE) feedAppliedNanos = 0;
        feedOutput = next;
    }

    @Override public void record(Robot.Cycle cycle, long[] phases) {
        if (RobotSetup.TRACE_CAPACITY == 0) return;
        trace.add(cycle, phases, shooter, speed, pose, ready, shot, piece, feedAppliedNanos, feedOutput);
    }

    @Override public void recordTiming(Robot.Cycle cycle, long[] phases, long durationNanos, boolean overrun) {
        trace.completeTiming(cycle.sequence, durationNanos, phases, overrun);
    }

    @Override public void publish(Robot robot) {
        if (!RobotSetup.TELEMETRY_ENABLED) return;
        telemetry.addData("Mode", mode);
        telemetry.addData("Status", robot.state());
        telemetry.addData("Config", RobotSetup.MANIFEST_ID);
        telemetry.addData("Drive", driveSpec == null ? "unconfigured" : fieldCentric ? "field" : "robot");
        telemetry.addData("Pose", pose.valid ? String.format(java.util.Locale.US, "%.3f %.3f %.3f", pose.xMetres, pose.yMetres, pose.headingRad) : "unavailable");
        if (mode == Mode.LOCALIZATION || mode == Mode.PEDRO_DIAGNOSTIC) {
            telemetry.addData("CAD only: wheelbase / track / wheel mm", "%.2f / %.2f / %.2f",
                    EdgerunnerCadGeometry.DRIVE_WHEELBASE_MM, EdgerunnerCadGeometry.DRIVE_TRACK_MM,
                    EdgerunnerCadGeometry.DRIVE_WHEEL_DIAMETER_MM);
            telemetry.addData("CAD only: X pod left / Y pod forward mm", "%+.1f / %+.1f",
                    EdgerunnerCadGeometry.PINPOINT_X_POD_OFFSET_MM, EdgerunnerCadGeometry.PINPOINT_Y_POD_OFFSET_MM);
        }
        telemetry.addData("Shooter", shooter == null ? "unconfigured" : shooter.mode());
        if (shooter != null) {
            telemetry.addData("Wheel RPM actual / target", "%.0f / %.0f", VelocityUnits.rpm(speed.velocity),
                    VelocityUnits.rpm(shooter.target()));
            telemetry.addData("Battery V", speed.busVolts);
            telemetry.addData("Shooter ready / fault", "%b / %b", ready, shooter.faulted());
        }
        telemetry.addData("Transfer", shot == null ? "unconfigured" : shot.state());
        for (int i = 0; i < hardware.benchmarkEncoderCount(); i++) {
            telemetry.addData(hardware.benchmarkName(i), "%d ticks, %.1f ticks/s",
                    hardware.benchmarkPosition(i), hardware.benchmarkVelocity(i));
        }
        if (mode == Mode.ISOLATED_SHOOTER) telemetry.addData("Bench plan", bench == null ? "unconfigured" : bench.active() ? "running" : "hold bumpers and press A");
        if (mode == Mode.AUTONOMOUS) telemetry.addData("Route", auto == null ? "safe idle" : "configured");
        if (mode == Mode.PEDRO_DIAGNOSTIC) telemetry.addData("Pedro diagnostic", experimentStatus());
        if (pedro != null) {
            telemetry.addData("Pedro path progress", pedro.progress());
            robot.profiler().summarize(LoopProfiler.Metric.PEDRO, summary);
            if (summary.count > 0) telemetry.addData("Pedro update p99 / max ms", "%.2f / %.2f",
                    summary.p99 * 1e-6, summary.max * 1e-6);
        }
        robot.profiler().summarize(LoopProfiler.Metric.WORK, summary);
        telemetry.addData("Work p50 / p95 / p99 / max ms", "%.2f / %.2f / %.2f / %.2f",
                summary.p50 * 1e-6, summary.p95 * 1e-6, summary.p99 * 1e-6, summary.max * 1e-6);
        robot.profiler().summarize(LoopProfiler.Metric.PERIOD, summary);
        telemetry.addData("Period p99 / SD ms", "%.2f / %.2f", summary.p99 * 1e-6,
                summary.standardDeviationNanos * 1e-6);
        telemetry.addData("Work misses / trace drops", "%d / %d", robot.profiler().workMisses(), trace.dropped());
        telemetry.update();
    }

    @Override public void safeStop() {
        RuntimeException failure = null;
        try {
            safeCallObserved = hardware.hasBoundActuatorOutputs();
            if (safeCallObserved) safeCallStartedNanos = clock.nowNanos();
            hardware.forceSafeOutputs();
        } catch (RuntimeException e) {
            failure = e;
        }
        if (shooter != null) shooter.stop();
        if (bench != null) bench.cancel();
        shootingArmed = false;
        if (shot != null) shot.update(clock.nowNanos(), true, false, false, false, piece);
        ready = false;
        wheels.zero();
        try {
            if (activeSession && auto != null) auto.tick(clock.nowNanos(), true);
            if (activeSession && pedroDiagnostic != null) pedroDiagnostic.cancel();
        } catch (RuntimeException e) {
            if (failure == null) failure = e;
            else if (failure != e) failure.addSuppressed(e);
        }
        if (failure != null) throw failure;
    }

    public long stopToFirstSafeCallNanos(Robot robot) {
        return !safeCallObserved || !robot.stopObserved() ? -1
                : Math.max(-1, safeCallStartedNanos - robot.stopObservedNanos());
    }

    public String experimentStatus() {
        if (mode == Mode.PEDRO_DIAGNOSTIC) {
            if (pedroDiagnostic == null) return "unconfigured";
            if (diagnosticResult != null) return diagnosticResult.name();
            return diagnosticRunning ? "running" : "hold bumpers and press A";
        }
        if (bench != null) return bench.status().name();
        if (shot != null) return shot.state().name();
        return "passive";
    }

    public RunTrace trace() { return trace; }
}
