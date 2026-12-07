package org.firstinspires.ftc.teamcode.control;

/** Flywheel speed is in wheel rad/s, independently of the encoder shaft. */
public final class VelocityUnits {
    private static final double TURN = 2 * Math.PI;
    private final double ticksPerWheelRadian;
    private final int encoderSign;

    public VelocityUnits(double ticksPerEncoderTurn, double encoderTurnsPerWheelTurn, int encoderSign) {
        ticksPerWheelRadian = ticksPerEncoderTurn * encoderTurnsPerWheelTurn / TURN;
        if (!(ticksPerEncoderTurn > 0) || !(encoderTurnsPerWheelTurn > 0)
                || !(ticksPerWheelRadian > 0) || !Double.isFinite(ticksPerWheelRadian)
                || (encoderSign != -1 && encoderSign != 1)) {
            throw new IllegalArgumentException("Invalid encoder scale or direction");
        }
        this.encoderSign = encoderSign;
    }

    public double toWheelRadPerSec(double encoderTicksPerSec) {
        return encoderSign * encoderTicksPerSec / ticksPerWheelRadian;
    }

    public double toEncoderTicksPerSec(double wheelRadPerSec) {
        return encoderSign * wheelRadPerSec * ticksPerWheelRadian;
    }

    public static double rpm(double wheelRadPerSec) {
        return wheelRadPerSec * 60 / TURN;
    }
}
