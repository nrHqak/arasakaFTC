package org.firstinspires.ftc.teamcode.targeting;

import java.util.Arrays;

/** Calibrated stationary shot targets. Outside the measured range there is no shot solution. */
public final class ShotTable {
    public static final class Target {
        public double velocityRadPerSec, hoodAngleRad;
    }

    private final double[] metres, velocity, hood;

    public ShotTable(double[] metres, double[] velocity, double[] hood) {
        if (metres.length < 2 || metres.length != velocity.length || metres.length != hood.length) {
            throw new IllegalArgumentException("Shot calibration needs matching ordered arrays");
        }
        this.metres = metres.clone();
        this.velocity = velocity.clone();
        this.hood = hood.clone();
        for (int i = 0; i < metres.length; i++) {
            if (!Double.isFinite(this.metres[i]) || this.metres[i] < 0
                    || (i != 0 && this.metres[i] <= this.metres[i - 1])
                    || !Double.isFinite(this.velocity[i]) || this.velocity[i] <= 0
                    || !Double.isFinite(this.hood[i])) {
                throw new IllegalArgumentException("Invalid shot calibration knot");
            }
        }
    }

    public boolean at(double distanceMetres, Target out) {
        if (!Double.isFinite(distanceMetres) || distanceMetres < metres[0]
                || distanceMetres > metres[metres.length - 1]) {
            out.velocityRadPerSec = out.hoodAngleRad = Double.NaN;
            return false;
        }
        int exact = Arrays.binarySearch(metres, distanceMetres);
        if (exact >= 0) {
            out.velocityRadPerSec = velocity[exact];
            out.hoodAngleRad = hood[exact];
        } else {
            int right = -exact - 1;
            int left = right - 1;
            double fraction = (distanceMetres - metres[left]) / (metres[right] - metres[left]);
            out.velocityRadPerSec = (1 - fraction) * velocity[left] + fraction * velocity[right];
            out.hoodAngleRad = (1 - fraction) * hood[left] + fraction * hood[right];
        }
        return true;
    }
}
