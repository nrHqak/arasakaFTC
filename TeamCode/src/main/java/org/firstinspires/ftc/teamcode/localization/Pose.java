package org.firstinspires.ftc.teamcode.localization;

/** Reused pose observation. Field axes are right-handed, with metres and CCW radians. */
public final class Pose {
    public double xMetres;
    public double yMetres;
    public double headingRad;
    public double vxMetresPerSec, vyMetresPerSec, omegaRadPerSec;
    public long sampleNanos;
    public boolean valid, velocityValid;

    public void set(double xMetres, double yMetres, double headingRad, long sampleNanos) {
        this.xMetres = xMetres;
        this.yMetres = yMetres;
        this.headingRad = wrap(headingRad);
        this.sampleNanos = sampleNanos;
        valid = Double.isFinite(xMetres) && Double.isFinite(yMetres) && Double.isFinite(headingRad);
        velocityValid = false;
    }

    /** Field-relative velocity from the same acquisition as this pose. */
    public void setVelocity(double vx, double vy, double omega) {
        vxMetresPerSec = vx;
        vyMetresPerSec = vy;
        omegaRadPerSec = omega;
        velocityValid = valid && Double.isFinite(vx) && Double.isFinite(vy) && Double.isFinite(omega);
    }

    public boolean fresh(long nowNanos, long maxAgeNanos) {
        long age = nowNanos - sampleNanos;
        return valid && age >= 0 && age <= maxAgeNanos;
    }

    public static double wrap(double radians) {
        return Math.atan2(Math.sin(radians), Math.cos(radians));
    }
}
