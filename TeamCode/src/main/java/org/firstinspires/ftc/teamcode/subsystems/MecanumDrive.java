package org.firstinspires.ftc.teamcode.subsystems;

import org.firstinspires.ftc.teamcode.control.VoltagePid;
import org.firstinspires.ftc.teamcode.localization.Pose;

public final class MecanumDrive {
    public static final class Wheels {
        public double frontLeft, frontRight, rearLeft, rearRight;

        public void zero() {
            frontLeft = frontRight = rearLeft = rearRight = 0;
        }
    }

    private MecanumDrive() {}

    /** Robot +x forward, +y left and +yaw CCW. Motor directions adapt at the I/O boundary. */
    public static void mix(double forward, double left, double ccw, Wheels out) {
        double norm = Math.max(1, Math.abs(forward) + Math.abs(left) + Math.abs(ccw));
        if (!Double.isFinite(norm)) {
            out.zero();
            return;
        }
        mixUnscaled(forward, left, ccw, out);
        out.frontLeft /= norm;
        out.frontRight /= norm;
        out.rearLeft /= norm;
        out.rearRight /= norm;
    }

    public static void mixUnscaled(double forward, double left, double ccw, Wheels out) {
        out.frontLeft = forward - left - ccw;
        out.frontRight = forward + left + ccw;
        out.rearLeft = forward + left - ccw;
        out.rearRight = forward - left + ccw;
    }

    public static void fieldCentric(double x, double y, double ccw, double headingRad, Wheels out) {
        double cos = Math.cos(headingRad);
        double sin = Math.sin(headingRad);
        mix(cos * x + sin * y, -sin * x + cos * y, ccw, out);
    }

    public static double holdHeading(double targetRad, double headingRad, double gain, double maxTurn) {
        if (!Double.isFinite(targetRad) || !Double.isFinite(headingRad) || !Double.isFinite(gain)
                || gain < 0 || !Double.isFinite(maxTurn) || maxTurn < 0 || maxTurn > 1) {
            return 0;
        }
        return VoltagePid.clamp(gain * Pose.wrap(targetRad - headingRad), -maxTurn, maxTurn);
    }
}
