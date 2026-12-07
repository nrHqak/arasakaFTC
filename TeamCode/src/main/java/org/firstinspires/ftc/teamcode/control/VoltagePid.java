package org.firstinspires.ftc.teamcode.control;

/** Error is rad/s. Gains turn error, integral and measurement slope into volts. */
public final class VoltagePid {
    public static final class Gains {
        public final double kp, ki, kd, kS, kV, kA, derivativeTauSec, integralLimitVolts;

        public Gains(double kp, double ki, double kd, double kS, double kV, double kA,
                     double derivativeTauSec, double integralLimitVolts) {
            for (double value : new double[]{kp, ki, kd, kS, kV, kA, derivativeTauSec, integralLimitVolts}) {
                if (!Double.isFinite(value) || value < 0) {
                    throw new IllegalArgumentException("Controller coefficients must be finite and nonnegative");
                }
            }
            this.kp = kp;
            this.ki = ki;
            this.kd = kd;
            this.kS = kS;
            this.kV = kV;
            this.kA = kA;
            this.derivativeTauSec = derivativeTauSec;
            this.integralLimitVolts = integralLimitVolts;
        }
    }

    private final Gains gains;
    private final double maximumDtSec;
    private double integralVolts;
    private double previousMeasurement = Double.NaN;
    private double slope;
    private double requestedVolts;
    private boolean saturated;

    public VoltagePid(Gains gains, double maximumDtSec) {
        if (!Double.isFinite(maximumDtSec) || maximumDtSec <= 0) {
            throw new IllegalArgumentException("Invalid sample interval limit");
        }
        this.gains = gains;
        this.maximumDtSec = maximumDtSec;
    }

    /** Returns a signed voltage within caller-supplied bounds. Invalid input resets and returns zero. */
    public double update(double target, double targetAcceleration, double measured, double dtSec,
                         double minVolts, double maxVolts) {
        if (!Double.isFinite(target) || !Double.isFinite(targetAcceleration) || !Double.isFinite(measured)
                || !Double.isFinite(minVolts) || !Double.isFinite(maxVolts) || minVolts > 0 || maxVolts < 0
                || !Double.isFinite(dtSec) || dtSec <= 0 || dtSec > maximumDtSec) {
            reset();
            return 0;
        }
        double error = target - measured;
        if (Double.isFinite(previousMeasurement) && gains.kd != 0) {
            double measuredSlope = (measured - previousMeasurement) / dtSec;
            double weight = dtSec / (gains.derivativeTauSec + dtSec);
            slope += weight * (measuredSlope - slope);
        }
        previousMeasurement = measured;

        double base = gains.kp * error - gains.kd * slope
                + gains.kS * Math.signum(target) + gains.kV * target + gains.kA * targetAcceleration;
        double integralStep = gains.ki * error * dtSec;
        if (!Double.isFinite(base) || !Double.isFinite(integralStep)) {
            reset();
            return 0;
        }

        double currentRequest = base + integralVolts;
        // Admit the part of the step that fits in the available headroom, or unwinds saturation.
        double boundedStep = integralStep >= 0
                ? Math.min(integralStep, Math.max(0, maxVolts - currentRequest))
                : Math.max(integralStep, Math.min(0, minVolts - currentRequest));
        double nextIntegral = clamp(integralVolts + boundedStep, -gains.integralLimitVolts, gains.integralLimitVolts);
        double requested = base + nextIntegral;
        if (!Double.isFinite(requested)) {
            reset();
            return 0;
        }
        integralVolts = nextIntegral;
        requestedVolts = requested;
        saturated = requested >= maxVolts || requested <= minVolts;
        return clamp(requested, minVolts, maxVolts);
    }

    public double requestedVolts() { return requestedVolts; }

    public boolean saturated() {
        return saturated;
    }

    public void reset() {
        integralVolts = 0;
        previousMeasurement = Double.NaN;
        slope = 0;
        requestedVolts = 0;
        saturated = false;
    }

    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
