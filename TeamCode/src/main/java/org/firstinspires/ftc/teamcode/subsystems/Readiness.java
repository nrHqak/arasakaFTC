package org.firstinspires.ftc.teamcode.subsystems;

/** Distinct host acquisitions, a stable in-band interval, and a wider exit band. */
public final class Readiness {
    public static final class Settings {
        public final double enterError, exitError, maxSlope;
        public final long stableNanos, maxAgeNanos;
        public final int minSamples;

        /** Set maxSlope to zero to disable the slope gate. */
        public Settings(double enterError, double exitError, double maxSlope, long stableNanos,
                        long maxAgeNanos, int minSamples) {
            if (!Double.isFinite(enterError) || enterError <= 0 || !Double.isFinite(exitError)
                    || exitError < enterError || !Double.isFinite(maxSlope) || maxSlope < 0
                    || stableNanos < 0 || maxAgeNanos <= 0 || minSamples < 2) {
                throw new IllegalArgumentException("Invalid readiness settings");
            }
            this.enterError = enterError;
            this.exitError = exitError;
            this.maxSlope = maxSlope;
            this.stableNanos = stableNanos;
            this.maxAgeNanos = maxAgeNanos;
            this.minSamples = minSamples;
        }
    }

    private final Settings settings;
    private boolean ready, observed;
    private double lastTarget, lastVelocity;
    private long lastSample, previousSequence, stableStart;
    private int count;

    public Readiness(Settings settings) {
        this.settings = settings;
    }

    public boolean update(double target, Shooter.Sample sample, long nowNanos) {
        if (!Double.isFinite(target) || target <= 0 || !Double.isFinite(sample.velocity)
                || nowNanos - sample.velocityNanos < 0 || nowNanos - sample.velocityNanos > settings.maxAgeNanos) {
            reset();
            return false;
        }
        if (target != lastTarget) reset();
        lastTarget = target;
        if (observed && sample.sequence == previousSequence) return ready;
        long dt = sample.velocityNanos - lastSample;
        if (observed && (sample.sequence < previousSequence || dt <= 0 || dt > settings.maxAgeNanos)) reset();

        boolean stableSlope = settings.maxSlope == 0 || (observed
                && Math.abs(sample.velocity - lastVelocity) <= settings.maxSlope * dt * 1e-9);
        double error = Math.abs(target - sample.velocity);
        if (!stableSlope || error > (ready ? settings.exitError : settings.enterError)) {
            count = 0;
            ready = false;
        } else if (!ready) {
            if (count == 0) stableStart = sample.velocityNanos;
            count++;
            ready = count >= settings.minSamples && sample.velocityNanos - stableStart >= settings.stableNanos;
        }
        observed = true;
        previousSequence = sample.sequence;
        lastSample = sample.velocityNanos;
        lastVelocity = sample.velocity;
        return ready;
    }

    public void reset() {
        ready = observed = false;
        count = 0;
    }
}
