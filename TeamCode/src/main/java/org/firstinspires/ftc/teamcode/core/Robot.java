package org.firstinspires.ftc.teamcode.core;

import java.util.Arrays;
import java.util.function.BooleanSupplier;

import org.firstinspires.ftc.teamcode.diagnostics.LoopProfiler;
import org.firstinspires.ftc.teamcode.diagnostics.LoopProfiler.Metric;

/** Owns one control session. The OpMode calls all methods on its SDK callback thread. */
public final class Robot {
    public enum State { NEW, INITIALIZED, ACTIVE, FAULT, STOPPED }

    public static final class Cycle {
        public long sequence;
        public long startNanos;
        public long nowNanos;
        public long periodNanos;
        public boolean timingValid;
        public long followerNanos = -1;

        public double dtSeconds() {
            return periodNanos * 1e-9;
        }
    }

    public interface Plant {
        void initialize();
        void clearCache();
        void read(Cycle cycle);
        void localize(Cycle cycle);
        void commands(Cycle cycle);
        void compute(Cycle cycle);
        void write();
        void record(Cycle cycle, long[] phases);
        default void recordTiming(Cycle cycle, long[] phases, long durationNanos, boolean overrun) {}
        void publish(Robot robot);
        void safeStop();
    }

    private final Clock clock;
    private final Plant plant;
    private final LoopProfiler profiler;
    private final long maxPeriodNanos, telemetryPeriodNanos;
    private final boolean profilePhases;
    private final long[] phases = new long[Metric.values().length];
    private final Cycle cycle = new Cycle();
    private State state = State.NEW;
    private RuntimeException fault;
    private long previousStart, lastPublish;
    private boolean previousCycle, published;
    private long stopObservedNanos;
    private boolean stopObserved;

    public Robot(Clock clock, Plant plant, LoopProfiler profiler, long maxPeriodNanos,
                 long telemetryPeriodNanos, boolean profilePhases) {
        if (maxPeriodNanos <= 0 || telemetryPeriodNanos <= 0) {
            throw new IllegalArgumentException("Runtime periods must be positive");
        }
        this.clock = clock;
        this.plant = plant;
        this.profiler = profiler;
        this.maxPeriodNanos = maxPeriodNanos;
        this.telemetryPeriodNanos = telemetryPeriodNanos;
        this.profilePhases = profilePhases;
    }

    public void initialize() {
        if (state != State.NEW) return;
        try {
            plant.initialize();
            plant.safeStop();
            state = State.INITIALIZED;
        } catch (RuntimeException e) {
            fail(e);
        }
    }

    public void initLoop() {
        if (state != State.INITIALIZED) return;
        try {
            cycle.startNanos = clock.nowNanos();
            cycle.nowNanos = cycle.startNanos;
            plant.clearCache();
            plant.read(cycle);
            cycle.nowNanos = clock.nowNanos();
            plant.localize(cycle);
            cycle.nowNanos = clock.nowNanos();
            if (publishDue(cycle.nowNanos)) plant.publish(this);
        } catch (RuntimeException e) {
            fail(e);
        }
    }

    public void start() {
        if (state == State.INITIALIZED) {
            state = State.ACTIVE;
            previousCycle = false;
        }
    }

    public void tick(BooleanSupplier stopRequested) {
        if (stopRequested.getAsBoolean()) {
            stop();
            return;
        }
        if (state != State.ACTIVE) return;

        long start = clock.nowNanos();
        cycle.sequence++;
        cycle.startNanos = cycle.nowNanos = start;
        cycle.periodNanos = previousCycle ? start - previousStart : 0;
        cycle.followerNanos = -1;
        cycle.timingValid = previousCycle && cycle.periodNanos > 0 && cycle.periodNanos <= maxPeriodNanos;
        boolean badPeriod = previousCycle && !cycle.timingValid;
        previousStart = start;
        previousCycle = true;
        Arrays.fill(phases, -1);
        long boundary = start;
        try {
            if (badPeriod) throw new IllegalStateException("Control period exceeded configured bounds");
            plant.clearCache();
            boundary = mark(Metric.CACHE, boundary);
            plant.read(cycle);
            boundary = mark(Metric.READ, boundary);
            cycle.nowNanos = clock.nowNanos();
            plant.localize(cycle);
            boundary = mark(Metric.LOCALIZE, boundary);
            cycle.nowNanos = clock.nowNanos();
            // The first tick establishes a timing epoch with all outputs still safe.
            if (cycle.timingValid) {
                plant.commands(cycle);
                boundary = mark(Metric.COMMANDS, boundary);
                plant.compute(cycle);
                boundary = mark(Metric.COMPUTE, boundary);
                if (stopRequested.getAsBoolean()) {
                    stop();
                    return;
                }
                if (clock.nowNanos() - start > maxPeriodNanos) {
                    throw new IllegalStateException("Control work exceeded safety limit before output");
                }
                plant.write();
                boundary = mark(Metric.WRITE, boundary);
            }
            if (stopRequested.getAsBoolean()) {
                stop();
                return;
            }
            plant.record(cycle, phases);
            boundary = mark(Metric.LOG, boundary);
            if (publishDue(clock.nowNanos())) {
                plant.publish(this);
                mark(Metric.TELEMETRY, boundary);
            }
        } catch (RuntimeException e) {
            fail(e);
        } finally {
            long duration = clock.nowNanos() - start;
            phases[Metric.PEDRO.ordinal()] = cycle.followerNanos;
            profiler.add(profilePhases ? phases : null, duration, cycle.periodNanos);
            try {
                plant.recordTiming(cycle, phases, duration, profiler.isOverrun(duration, cycle.periodNanos));
            } catch (RuntimeException e) {
                fail(e);
            }
        }
    }

    private long mark(Metric metric, long previous) {
        if (!profilePhases) return previous;
        long now = clock.nowNanos();
        phases[metric.ordinal()] = now - previous;
        return now;
    }

    private boolean publishDue(long now) {
        if (published && now - lastPublish < telemetryPeriodNanos) return false;
        lastPublish = now;
        published = true;
        return true;
    }

    private void fail(RuntimeException cause) {
        if (fault == null) {
            fault = cause;
        } else if (cause != fault) {
            fault.addSuppressed(cause);
        }
        state = State.FAULT;
        forceStop();
    }

    private void forceStop() {
        try {
            plant.safeStop();
        } catch (RuntimeException e) {
            if (fault == null) fault = e;
            else if (fault != e) fault.addSuppressed(e);
        }
    }

    public void stop() {
        if (state == State.STOPPED) return;
        stopObservedNanos = clock.nowNanos();
        stopObserved = true;
        state = State.STOPPED;
        forceStop();
    }

    public boolean stopObserved() { return stopObserved; }
    public long stopObservedNanos() { return stopObservedNanos; }

    public State state() { return state; }
    public RuntimeException fault() { return fault; }
    public LoopProfiler profiler() { return profiler; }
}
