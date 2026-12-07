package org.firstinspires.ftc.teamcode.diagnostics;

import java.util.Arrays;

/** Rolling work periods with cumulative miss counters. Sorting runs only on explicit reporting. */
public final class LoopProfiler {
    public enum Metric {
        WORK, PERIOD, CACHE, READ, LOCALIZE, COMMANDS, COMPUTE, WRITE, LOG, TELEMETRY, PEDRO
    }

    public static final class Summary {
        public int count;
        public long p50, p95, p99, max;
        public double meanNanos, standardDeviationNanos;
    }

    private final long[][] samples;
    private final long[] scratch;
    private final long deadlineNanos;
    private int next, count;
    private long ticks, workMisses, periodMisses, overrunStreak, longestOverrunStreak;

    public LoopProfiler(int capacity, long deadlineNanos) {
        if (capacity <= 0 || capacity > 16384 || deadlineNanos <= 0) {
            throw new IllegalArgumentException("Invalid profiler window or deadline");
        }
        samples = new long[Metric.values().length][capacity];
        scratch = new long[capacity];
        this.deadlineNanos = deadlineNanos;
    }

    public void add(long[] phases, long duration, long period) {
        for (int i = Metric.CACHE.ordinal(); i < samples.length; i++) {
            samples[i][next] = phases == null ? -1 : phases[i];
        }
        samples[Metric.WORK.ordinal()][next] = duration;
        samples[Metric.PERIOD.ordinal()][next] = period;
        next = (next + 1) % scratch.length;
        count = Math.min(count + 1, scratch.length);
        ticks++;
        if (duration > deadlineNanos) workMisses++;
        if (period > deadlineNanos) periodMisses++;
        if (isOverrun(duration, period)) {
            longestOverrunStreak = Math.max(longestOverrunStreak, ++overrunStreak);
        } else {
            overrunStreak = 0;
        }
    }

    public void summarize(Metric metric, Summary result) {
        int n = 0;
        double mean = 0;
        double sum = 0;
        for (int i = 0; i < count; i++) {
            long value = samples[metric.ordinal()][i];
            if (value < 0 || ((metric == Metric.PERIOD || metric == Metric.TELEMETRY) && value == 0)) continue;
            scratch[n++] = value;
            double delta = value - mean;
            mean += delta / n;
            sum += delta * (value - mean);
        }
        Arrays.sort(scratch, 0, n);
        result.count = n;
        result.p50 = percentile(n, 50);
        result.p95 = percentile(n, 95);
        result.p99 = percentile(n, 99);
        result.max = n == 0 ? 0 : scratch[n - 1];
        result.meanNanos = mean;
        result.standardDeviationNanos = n < 2 ? 0 : Math.sqrt(Math.max(0, sum / (n - 1)));
    }

    private long percentile(int count, int percentage) {
        return count == 0 ? 0 : scratch[(count * percentage + 99) / 100 - 1];
    }

    public boolean isOverrun(long duration, long period) {
        return duration > deadlineNanos || period > deadlineNanos;
    }

    public long deadlineNanos() { return deadlineNanos; }
    public long longestOverrunStreak() { return longestOverrunStreak; }
    public long ticks() { return ticks; }
    public long workMisses() { return workMisses; }
    public long periodMisses() { return periodMisses; }
}
