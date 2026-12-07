package org.firstinspires.ftc.teamcode.diagnostics;

import org.firstinspires.ftc.teamcode.subsystems.Shooter;

/** A single test run. Targets and durations come from a reviewed fixture configuration. */
public final class BenchPlan {
    public enum Status { READY, RUNNING, COMPLETE, CANCELLED, TIMING_FAULT, SHOOTER_FAULT }
    public static final class Step {
        public final long durationNanos;
        public final double setpoint;

        public Step(long durationNanos, double setpoint) {
            if (durationNanos <= 0 || !Double.isFinite(setpoint) || setpoint < 0) {
                throw new IllegalArgumentException("Invalid bench step");
            }
            this.durationNanos = durationNanos;
            this.setpoint = setpoint;
        }
    }

    private final Step[] steps;
    private int index;
    private long stepStarted;
    private Status status = Status.READY;

    public BenchPlan(double maxSetpoint, long maxRunNanos, Step... steps) {
        if (!Double.isFinite(maxSetpoint) || maxSetpoint <= 0 || maxRunNanos <= 0
                || steps.length == 0 || steps.length > 64) {
            throw new IllegalArgumentException("Bench plan needs a validated envelope");
        }
        long sum = 0;
        for (Step step : steps) {
            if (step.setpoint > maxSetpoint || step.durationNanos > maxRunNanos - sum) {
                throw new IllegalArgumentException("Bench plan exceeds its fixture envelope");
            }
            sum += step.durationNanos;
        }
        this.steps = steps.clone();

    }

    /** startEdge represents a new explicit arm press; deadman must remain held through the run. */
    public void update(Shooter shooter, long now, boolean startEdge, boolean deadman) {
        if (status == Status.READY && startEdge && deadman && !shooter.faulted()) {
            status = Status.RUNNING;
            stepStarted = now;
        }
        if (status == Status.RUNNING) {
            if (shooter.faulted()) {
                status = Status.SHOOTER_FAULT;
            } else if (!deadman) {
                status = Status.CANCELLED;
            } else if (now - stepStarted >= steps[index].durationNanos) {
                stepStarted += steps[index].durationNanos;
                index++;
                if (index == steps.length) status = Status.COMPLETE;
                else if (now - stepStarted >= steps[index].durationNanos) status = Status.TIMING_FAULT;
            }
        }
        if (status != Status.RUNNING) shooter.stop();
        else if (shooter.candidate() == Shooter.Candidate.OPEN_LOOP_BENCH) shooter.requestBenchDuty(steps[index].setpoint);
        else shooter.requestVelocity(steps[index].setpoint);
    }

    public void cancel() {
        if (status == Status.RUNNING) status = Status.CANCELLED;
    }

    public boolean active() { return status == Status.RUNNING; }
    public Status status() { return status; }
}
