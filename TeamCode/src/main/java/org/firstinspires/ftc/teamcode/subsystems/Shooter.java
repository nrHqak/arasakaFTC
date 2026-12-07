package org.firstinspires.ftc.teamcode.subsystems;

import org.firstinspires.ftc.teamcode.control.VoltagePid;

/** Selects a strategy once per session. The hardware layer alone interprets the command. */
public final class Shooter {
    public enum Candidate { SDK_PIDF, P_FEEDFORWARD, PI_FEEDFORWARD, HYBRID, OPEN_LOOP_BENCH }
    public enum Mode { STOPPED, HUB_VELOCITY, HOLD, BOOST, OPEN_LOOP }

    public static final class Limits {
        public final double maxTarget, tripSpeed, maxDuty, minBusVolts, maxBusVolts;
        public final long maxSampleAgeNanos;

        public Limits(double maxTarget, double tripSpeed, double maxDuty, double minBusVolts,
                      double maxBusVolts, long maxSampleAgeNanos) {
            if (!positive(maxTarget) || !positive(tripSpeed) || tripSpeed < maxTarget
                    || !positive(maxDuty) || maxDuty > 1 || !positive(minBusVolts)
                    || !positive(maxBusVolts) || maxBusVolts <= minBusVolts || maxSampleAgeNanos <= 0) {
                throw new IllegalArgumentException("Invalid shooter limits");
            }
            this.maxTarget = maxTarget;
            this.tripSpeed = tripSpeed;
            this.maxDuty = maxDuty;
            this.minBusVolts = minBusVolts;
            this.maxBusVolts = maxBusVolts;
            this.maxSampleAgeNanos = maxSampleAgeNanos;
        }
    }

    public static final class Boost {
        final double enter, exit;
        final long minHoldNanos;

        public Boost(double enter, double exit, long minHoldNanos) {
            if (!positive(enter) || !Double.isFinite(exit) || exit < 0
                    || exit >= enter || minHoldNanos <= 0) {
                throw new IllegalArgumentException("Invalid boost hysteresis");
            }
            this.enter = enter;
            this.exit = exit;
            this.minHoldNanos = minHoldNanos;
        }
    }

    /** Host acquisitions. They do not identify hardware estimator capture time. */
    public static final class Sample {
        public long sequence, velocityNanos, voltageNanos;
        public double velocity = Double.NaN, busVolts = Double.NaN;
    }

    private final Candidate candidate;
    private final Limits limits;
    private final Boost boost;
    private final VoltagePid pid;
    private double target, openDuty, command;
    private double measured = Double.NaN;
    private double requestedVolts = Double.NaN;
    private long feedbackDtNanos = -1;
    private boolean armed, fault, saturated, previousSample, measurementValid, newTarget;
    private long lastSequence, lastSampleNanos, holdStart;
    private boolean holding;
    private Mode mode = Mode.STOPPED;

    public Shooter(Candidate candidate, Limits limits, VoltagePid.Gains gains, Boost boost) {
        this.candidate = candidate;
        this.limits = limits;
        this.boost = boost;
        boolean hostFeedback = candidate == Candidate.P_FEEDFORWARD
                || candidate == Candidate.PI_FEEDFORWARD || candidate == Candidate.HYBRID;
        if (hostFeedback && (gains == null || gains.kd != 0
                || (candidate == Candidate.P_FEEDFORWARD && gains.ki != 0)
                || (candidate == Candidate.PI_FEEDFORWARD && !(gains.ki > 0)))) {
            throw new IllegalArgumentException("Invalid gains for selected shooter candidate");
        }
        if (candidate == Candidate.HYBRID && boost == null) {
            throw new IllegalArgumentException("Hybrid requires explicit boost thresholds");
        }
        pid = hostFeedback ? new VoltagePid(gains, limits.maxSampleAgeNanos * 1e-9) : null;
    }

    public void requestVelocity(double wheelRadPerSec) {
        if (wheelRadPerSec == 0) {
            stop();
            return;
        }
        if (!positive(wheelRadPerSec) || wheelRadPerSec > limits.maxTarget || candidate == Candidate.OPEN_LOOP_BENCH) {
            trip();
            return;
        }
        if (target != wheelRadPerSec) {
            if (!armed) {
                resetControl();
            } else {
                if (pid != null) pid.reset();
                if (mode == Mode.BOOST) mode = Mode.HOLD;
                holding = false;
            }
            target = wheelRadPerSec;
            newTarget = true;
        }
        armed = !fault;
    }

    public void requestBenchDuty(double duty) {
        if (duty == 0) {
            stop();
        } else if (!positive(duty) || duty > limits.maxDuty || candidate != Candidate.OPEN_LOOP_BENCH) {
            trip();
        } else {
            openDuty = duty;
            armed = !fault;
        }
    }

    public void update(Sample sample, long nowNanos) {
        measured = sample.velocity;
        measurementValid = Double.isFinite(measured)
                && recent(nowNanos, sample.velocityNanos, limits.maxSampleAgeNanos);
        if (!armed) return;
        if (!measurementValid || Math.abs(measured) > limits.tripSpeed
                || !Double.isFinite(sample.busVolts) || sample.busVolts < limits.minBusVolts
                || sample.busVolts > limits.maxBusVolts
                || !recent(nowNanos, sample.voltageNanos, limits.maxSampleAgeNanos)) {
            trip();
            return;
        }
        if (previousSample && sample.sequence == lastSequence) {
            if (newTarget) {
                mode = Mode.STOPPED;
                command = 0;
                requestedVolts = Double.NaN;
                feedbackDtNanos = -1;
                saturated = false;
            }
            return;
        }
        long dtNanos = sample.velocityNanos - lastSampleNanos;
        if (previousSample && (sample.sequence < lastSequence || dtNanos <= 0
                || dtNanos > limits.maxSampleAgeNanos)) {
            trip();
            return;
        }
        boolean haveDt = previousSample;
        feedbackDtNanos = haveDt ? dtNanos : -1;
        previousSample = true;
        lastSequence = sample.sequence;
        lastSampleNanos = sample.velocityNanos;
        newTarget = false;

        if (candidate == Candidate.SDK_PIDF) {
            mode = Mode.HUB_VELOCITY;
            command = target;
            requestedVolts = Double.NaN;
        } else if (candidate == Candidate.OPEN_LOOP_BENCH) {
            mode = Mode.OPEN_LOOP;
            command = openDuty;
            requestedVolts = openDuty * sample.busVolts;
            saturated = command >= limits.maxDuty;
        } else if (haveDt) {
            updateHost(nowNanos, sample.busVolts, dtNanos * 1e-9);
        }
    }

    private void updateHost(long now, double busVolts, double sampleDt) {
        if (candidate == Candidate.HYBRID) {
            double error = target - measured;
            if (mode == Mode.BOOST && error <= boost.exit) {
                pid.reset();
                holding = true;
                holdStart = now;
                mode = Mode.HOLD;
            } else if (error >= boost.enter && (!holding || now - holdStart >= boost.minHoldNanos)) {
                mode = Mode.BOOST;
            }
            if (mode == Mode.BOOST) {
                command = limits.maxDuty;
                requestedVolts = command * busVolts;
                saturated = true;
                return;
            }
        }
        mode = Mode.HOLD;
        // Bench steps have zero reference acceleration. A later profile can supply measured reference dt.
        command = pid.update(target, 0, measured, sampleDt, 0, limits.maxDuty * busVolts) / busVolts;
        requestedVolts = pid.requestedVolts();
        saturated = pid.saturated();
    }

    public void stop() {
        armed = false;
        target = openDuty = 0;
        resetControl();
    }

    private void trip() {
        fault = true;
        stop();
    }

    private void resetControl() {
        mode = Mode.STOPPED;
        command = 0;
        requestedVolts = Double.NaN;
        feedbackDtNanos = -1;
        saturated = false;
        newTarget = false;
        previousSample = false;
        holding = false;
        if (pid != null) pid.reset();
    }

    public Candidate candidate() { return candidate; }
    public Mode mode() { return mode; }
    public double command() { return command; }
    public double requestedVolts() { return requestedVolts; }
    public long feedbackDtNanos() { return feedbackDtNanos; }
    public double target() { return target; }
    public double measured() { return measured; }
    public boolean measurementValid() { return measurementValid; }
    public boolean faulted() { return fault; }
    public boolean saturationKnown() { return candidate != Candidate.SDK_PIDF; }
    public boolean saturated() { return saturated; }

    private static boolean recent(long now, long stamp, long limit) {
        return now - stamp >= 0 && now - stamp <= limit;
    }

    private static boolean positive(double value) {
        return Double.isFinite(value) && value > 0;
    }
}
