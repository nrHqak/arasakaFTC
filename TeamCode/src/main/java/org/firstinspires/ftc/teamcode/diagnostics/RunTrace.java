package org.firstinspires.ftc.teamcode.diagnostics;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

import com.qualcomm.robotcore.BuildConfig;

import org.firstinspires.ftc.teamcode.commands.ShotSequence;
import org.firstinspires.ftc.teamcode.core.Robot;
import org.firstinspires.ftc.teamcode.localization.Pose;
import org.firstinspires.ftc.teamcode.subsystems.Shooter;
import org.firstinspires.ftc.teamcode.subsystems.Transfer;

/** Bounded primitive storage. Overflow preserves the beginning of the run and counts dropped rows. */
public final class RunTrace {
    private static final String HEADER = "tick,start_ns,period_ns,velocity_host_ns,voltage_host_ns,"
            + "pose_host_ns,attempt,event_ns,score_count,score_ns,transfer_sample_ns,feed_applied_ns,entry_ns,feedback_dt_ns,exit_count,exit_sensor_ns,"
            + "target_rad_s,velocity_rad_s,bus_V,command,pose_x_m,pose_y_m,pose_yaw_rad,requested_V,"
            + "shooter_mode,saturation,ready,transfer_state,event,transfer_output,pose_valid,shooter_fault,"
            + "cache_ns,read_ns,localize_ns,commands_ns,compute_ns,write_ns,work_ns,logging_ns,telemetry_ns,overrun";
    private static final int INTEGER_FIELDS = 16;
    private static final int REAL_FIELDS = 8;
    private static final int FLAG_FIELDS = 8;
    private static final int EARLY_PHASES = 6;
    private static final int FINAL_TIMING = INTEGER_FIELDS + EARLY_PHASES;
    private static final int TIMING_FIELDS = EARLY_PHASES + 4;
    private final long[][] timing;
    private final double[][] data;
    private final byte[][] flags;
    private int size;
    private long dropped, start;
    private boolean started;

    public RunTrace(int capacity) {
        if (capacity < 0 || capacity > 65536) throw new IllegalArgumentException("Invalid trace capacity");
        timing = new long[INTEGER_FIELDS + TIMING_FIELDS][capacity];
        data = new double[REAL_FIELDS][capacity];
        flags = new byte[FLAG_FIELDS][capacity];
    }

    public void add(Robot.Cycle cycle, long[] phases, Shooter shooter, Shooter.Sample sample,
                    Pose pose, boolean ready, ShotSequence shot, Transfer.Input piece,
                    long feedAppliedNanos, Transfer.Output transferOutput) {
        if (!started) {
            start = cycle.startNanos;
            started = true;
        }
        if (size == timing[0].length) {
            dropped++;
            return;
        }
        int i = size++;
        timing[0][i] = cycle.sequence;
        timing[1][i] = relative(cycle.startNanos);
        timing[2][i] = cycle.periodNanos;
        timing[3][i] = stamp(sample.velocityNanos);
        timing[4][i] = stamp(sample.voltageNanos);
        timing[5][i] = pose.valid ? stamp(pose.sampleNanos) : -1;
        timing[6][i] = shot == null ? 0 : shot.attempt();
        timing[7][i] = shot == null || shot.event() == ShotSequence.Event.NONE ? -1 : stamp(shot.eventTime());
        timing[8][i] = piece.scoreNanos == 0 ? -1 : piece.scoreCount;
        timing[9][i] = stamp(piece.scoreNanos);
        timing[10][i] = piece.valid ? stamp(piece.sampleNanos) : -1;
        timing[11][i] = stamp(feedAppliedNanos);
        timing[12][i] = stamp(piece.entryNanos);
        timing[13][i] = shooter == null ? -1 : shooter.feedbackDtNanos();
        timing[14][i] = piece.valid ? piece.exitCount : -1;
        timing[15][i] = piece.valid ? stamp(piece.exitNanos) : -1;
        data[0][i] = shooter == null ? 0 : shooter.target();
        data[1][i] = sample.velocity;
        data[2][i] = sample.busVolts;
        data[3][i] = shooter == null ? 0 : shooter.command();
        data[4][i] = pose.valid ? pose.xMetres : Double.NaN;
        data[5][i] = pose.valid ? pose.yMetres : Double.NaN;
        data[6][i] = pose.valid ? pose.headingRad : Double.NaN;
        data[7][i] = shooter == null ? Double.NaN : shooter.requestedVolts();
        flags[0][i] = (byte) (shooter == null ? Shooter.Mode.STOPPED.ordinal() : shooter.mode().ordinal());
        flags[1][i] = (byte) (shooter == null || !shooter.saturationKnown() ? -1 : shooter.saturated() ? 1 : 0);
        flags[2][i] = (byte) (ready ? 1 : 0);
        flags[3][i] = (byte) (shot == null ? -1 : shot.state().ordinal());
        flags[4][i] = (byte) (shot == null ? 0 : shot.event().ordinal());
        flags[5][i] = (byte) transferOutput.ordinal();
        flags[6][i] = (byte) (pose.valid ? 1 : 0);
        flags[7][i] = (byte) (shooter != null && shooter.faulted() ? 1 : 0);
        int offset = LoopProfiler.Metric.CACHE.ordinal();
        for (int j = 0; j < EARLY_PHASES; j++) timing[INTEGER_FIELDS + j][i] = phases[offset + j];
        for (int j = FINAL_TIMING; j < timing.length; j++) timing[j][i] = -1;
    }

    /** Complete the existing row after telemetry. Dropped or interrupted rows are never recreated here. */
    public void completeTiming(long sequence, long durationNanos, long[] phases, boolean overrun) {
        int i = size - 1;
        if (i < 0 || timing[0][i] != sequence) return;
        timing[FINAL_TIMING][i] = durationNanos;
        timing[FINAL_TIMING + 1][i] = phases[LoopProfiler.Metric.LOG.ordinal()];
        timing[FINAL_TIMING + 2][i] = phases[LoopProfiler.Metric.TELEMETRY.ordinal()];
        timing[FINAL_TIMING + 3][i] = overrun ? 1 : 0;
    }

    private long relative(long stamp) { return stamp - start; }
    private long stamp(long stamp) { return stamp == 0 ? -1 : relative(stamp); }

    /** Called after actuator shutdown. The report carries the overflow and terminal fault status. */
    public File write(File directory, String manifest, String mode, Shooter.Candidate candidate,
                      String cacheMode, String status, LoopProfiler profiler, Throwable fault,
                      long stopToFirstSafeCallNanos) throws IOException {
        if (size == 0 && profiler.ticks() == 0) return null;
        if (!directory.isDirectory() && !directory.mkdirs() && !directory.isDirectory()) {
            throw new IOException("Cannot create trace directory " + directory);
        }
        File file = File.createTempFile("arasaka-", ".csv", directory);
        try (BufferedWriter out = new BufferedWriter(new FileWriter(file))) {
            out.write("# schema=1,sdk=" + BuildConfig.SDK_MAJOR_VERSION + "." + BuildConfig.SDK_MINOR_VERSION
                    + "." + BuildConfig.SDK_POINT_VERSION + ",manifest=" + line(manifest) + ",mode=" + line(mode)
                    + ",controller=" + candidate + ",cache=" + line(cacheMode) + ",status=" + line(status) + ",dropped=" + dropped
                    + ",retained=" + size + ",capacity=" + timing[0].length);
            out.newLine();
            out.write("# ticks=" + profiler.ticks() + ",work_deadline_misses=" + profiler.workMisses()
                    + ",period_deadline_misses=" + profiler.periodMisses()
                    + ",deadline_ns=" + profiler.deadlineNanos()
                    + ",longest_overrun_streak=" + profiler.longestOverrunStreak()
                    + ",stop_to_first_safe_call_ns=" + stopToFirstSafeCallNanos
                    + ",fault=" + (fault == null ? "none" : line(fault.toString())));
            out.newLine();
            LoopProfiler.Summary summary = new LoopProfiler.Summary();
            for (LoopProfiler.Metric metric : LoopProfiler.Metric.values()) {
                profiler.summarize(metric, summary);
                out.write("# " + metric + ",n=" + summary.count + ",p50_ns=" + summary.p50
                        + ",p95_ns=" + summary.p95 + ",p99_ns=" + summary.p99 + ",max_ns=" + summary.max
                        + ",mean_ns=" + summary.meanNanos + ",sd_ns=" + summary.standardDeviationNanos);
                out.newLine();
            }
            out.write(HEADER);
            out.newLine();
            for (int i = 0; i < size; i++) {
                out.write(Long.toString(timing[0][i]));
                for (int j = 1; j < INTEGER_FIELDS; j++) cell(out, Long.toString(timing[j][i]));
                for (int j = 0; j < REAL_FIELDS; j++) cell(out, Double.toString(data[j][i]));
                for (int j = 0; j < FLAG_FIELDS; j++) cell(out, Byte.toString(flags[j][i]));
                for (int j = 0; j < TIMING_FIELDS; j++) cell(out, Long.toString(timing[INTEGER_FIELDS + j][i]));
                out.newLine();
            }
        }
        return file;
    }

    private static void cell(BufferedWriter writer, String value) throws IOException {
        writer.write(',');
        writer.write(value);
    }

    private static String line(String value) {
        return value.replace('\n', ' ').replace('\r', ' ').replace(',', ' ');
    }

    public long dropped() { return dropped; }
}
