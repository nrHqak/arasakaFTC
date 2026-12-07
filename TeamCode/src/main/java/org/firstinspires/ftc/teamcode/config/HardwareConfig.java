package org.firstinspires.ftc.teamcode.config;

import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver.EncoderDirection;
import com.qualcomm.hardware.lynx.commands.core.LynxSetMotorTargetVelocityCommand;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

import org.firstinspires.ftc.teamcode.control.VelocityUnits;
import org.firstinspires.ftc.teamcode.control.VoltagePid;
import org.firstinspires.ftc.teamcode.subsystems.Readiness;
import org.firstinspires.ftc.teamcode.subsystems.Shooter;

/** Confirmed robot-specific values only. Missing assemblies are represented by absent configurations. */
public final class HardwareConfig {
    private HardwareConfig() {}

    public static final class Motor {
        public final String name;
        public final DcMotorSimple.Direction direction;
        public final DcMotor.ZeroPowerBehavior zeroPower;

        public Motor(String name, DcMotorSimple.Direction direction, DcMotor.ZeroPowerBehavior zeroPower) {
            this.name = deviceName(name);
            if (direction == null || zeroPower == null || zeroPower == DcMotor.ZeroPowerBehavior.UNKNOWN) {
                throw new IllegalArgumentException("Explicit motor direction and stop behavior required");
            }
            this.direction = direction;
            this.zeroPower = zeroPower;
        }
    }

    public static final class Drive {
        public final Motor frontLeft, frontRight, rearLeft, rearRight;
        public final double maxDuty, headingGain, maxTurn, deadband;

        public Drive(Motor frontLeft, Motor frontRight, Motor rearLeft, Motor rearRight,
                     double maxDuty, double headingGain, double maxTurn, double deadband) {
            if (frontLeft == null || frontRight == null || rearLeft == null || rearRight == null
                    || !(maxDuty > 0 && maxDuty <= 1) || !Double.isFinite(headingGain)
                    || headingGain < 0 || !(maxTurn >= 0 && maxTurn <= 1) || !(deadband >= 0 && deadband < 1)) {
                throw new IllegalArgumentException("Invalid mecanum configuration");
            }
            this.frontLeft = frontLeft;
            this.frontRight = frontRight;
            this.rearLeft = rearLeft;
            this.rearRight = rearRight;
            this.maxDuty = maxDuty;
            this.headingGain = headingGain;
            this.maxTurn = maxTurn;
            this.deadband = deadband;
        }
    }

    public static final class Pinpoint {
        public final String name;
        public final double xOffsetMm, yOffsetMm, ticksPerMm;
        public final EncoderDirection xDirection, yDirection;
        public final long maxAgeNanos;

        public Pinpoint(String name, double xOffsetMm, double yOffsetMm, double ticksPerMm,
                        EncoderDirection xDirection, EncoderDirection yDirection, long maxAgeNanos) {
            this.name = deviceName(name);
            if (!Double.isFinite(xOffsetMm) || !Double.isFinite(yOffsetMm)
                    || !Double.isFinite(ticksPerMm) || ticksPerMm <= 0
                    || xDirection == null || yDirection == null || maxAgeNanos <= 0) {
                throw new IllegalArgumentException("Invalid Pinpoint calibration");
            }
            this.xOffsetMm = xOffsetMm;
            this.yOffsetMm = yOffsetMm;
            this.ticksPerMm = ticksPerMm;
            this.xDirection = xDirection;
            this.yDirection = yDirection;
            this.maxAgeNanos = maxAgeNanos;
        }
    }

    public static final class HubPidf {
        public final double p, i, d, f;

        public HubPidf(double p, double i, double d, double f) {
            for (double coefficient : new double[]{p, i, d, f}) {
                if (!Double.isFinite(coefficient) || coefficient < 0) {
                    throw new IllegalArgumentException("Invalid SDK PIDF coefficient");
                }
            }
            this.p = p;
            this.i = i;
            this.d = d;
            this.f = f;
        }
    }

    public static final class Flywheel {
        public final Motor lead, follower;
        public final String voltageSensor;
        public final VelocityUnits units;
        public final Shooter.Candidate candidate;
        public final Shooter.Limits limits;
        public final VoltagePid.Gains hostGains;
        public final Shooter.Boost boost;
        public final HubPidf hubPidf;
        public final Readiness.Settings readiness;
        public final String coupledPairEvidence;

        public Flywheel(Motor lead, Motor follower, String voltageSensor, VelocityUnits units,
                        Shooter.Candidate candidate, Shooter.Limits limits, VoltagePid.Gains hostGains,
                        Shooter.Boost boost, HubPidf hubPidf, Readiness.Settings readiness) {
            this(lead, follower, voltageSensor, units, candidate, limits, hostGains, boost, hubPidf, readiness, null);
        }

        public Flywheel(Motor lead, Motor follower, String voltageSensor, VelocityUnits units,
                        Shooter.Candidate candidate, Shooter.Limits limits, VoltagePid.Gains hostGains,
                        Shooter.Boost boost, HubPidf hubPidf, Readiness.Settings readiness, String coupledPairEvidence) {
            if (lead == null || units == null || candidate == null || limits == null
                    || (candidate != Shooter.Candidate.OPEN_LOOP_BENCH && readiness == null)) {
                throw new IllegalArgumentException("Incomplete flywheel configuration");
            }
            if (candidate == Shooter.Candidate.SDK_PIDF && (hubPidf == null || follower != null
                    || limits.maxDuty != 1
                    || Math.abs(units.toEncoderTicksPerSec(limits.maxTarget))
                    > LynxSetMotorTargetVelocityCommand.apiVelocityLast)) {
                throw new IllegalArgumentException("Hub PIDF requires one motor, full available firmware duty, explicit gains and valid target range");
            }
            if (follower != null && (coupledPairEvidence == null || coupledPairEvidence.trim().isEmpty()
                    || lead.name.equals(follower.name) || lead.zeroPower != follower.zeroPower)) {
                throw new IllegalArgumentException("A coupled follower needs a distinct motor, a shared zero behavior and verified shaft/sign evidence");
            }
            this.lead = lead;
            this.follower = follower;
            this.voltageSensor = deviceName(voltageSensor);
            this.units = units;
            this.candidate = candidate;
            this.limits = limits;
            this.hostGains = hostGains;
            this.boost = boost;
            this.hubPidf = hubPidf;
            this.readiness = readiness;
            this.coupledPairEvidence = coupledPairEvidence;
        }

        /** The installed Edgerunner shaft is treated as a coupled assembly. */
        public void requireCoupledPair() {
            if (follower == null) {
                throw new IllegalArgumentException("Edgerunner requires a verified coupled pair. SDK PIDF is single-motor-fixture only");
            }
        }

        public Shooter createShooter() {
            return new Shooter(candidate, limits, hostGains, boost);
        }
    }

    /** A single, reviewed actuator and fixture envelope for an H0 jog. */
    public static final class Commissioning {
        public final String logicalName, voltageSensor, deviceName;
        public final int expectedPort;
        public final long maxJogNanos;
        public final double minVolts, maxVolts, command, servoSafePosition;
        public final Motor motor;

        private Commissioning(String logicalName, String voltageSensor, String deviceName, int expectedPort,
                              long maxJogNanos, double minVolts, double maxVolts, double command,
                              Motor motor, double servoSafePosition) {
            this.logicalName = deviceName(logicalName);
            this.voltageSensor = deviceName(voltageSensor);
            this.deviceName = deviceName(deviceName);
            if (expectedPort < 0 || maxJogNanos <= 0 || !Double.isFinite(minVolts) || minVolts <= 0
                    || !Double.isFinite(maxVolts) || maxVolts <= minVolts) {
                throw new IllegalArgumentException("A reviewed port, jog time and voltage envelope are required");
            }
            this.expectedPort = expectedPort;
            this.maxJogNanos = maxJogNanos;
            this.minVolts = minVolts;
            this.maxVolts = maxVolts;
            this.command = command;
            this.motor = motor;
            this.servoSafePosition = servoSafePosition;
        }

        public static Commissioning motor(String logical, Motor motor, String voltageSensor, int expectedPort,
                                          double lowDutyLimit, long maxJogNanos, double minVolts, double maxVolts) {
            if (motor == null || !(lowDutyLimit > 0 && lowDutyLimit < 1)) {
                throw new IllegalArgumentException("A motor and explicit low duty limit are required");
            }
            return new Commissioning(logical, voltageSensor, motor.name, expectedPort, maxJogNanos,
                    minVolts, maxVolts, lowDutyLimit, motor, Double.NaN);
        }

        public static Commissioning servo(String logical, String name, String voltageSensor, int expectedPort,
                                          double minPosition, double maxPosition, double safePosition,
                                          double jogPosition, long maxJogNanos, double minVolts, double maxVolts) {
            if (!(minPosition >= 0 && maxPosition <= 1 && minPosition < maxPosition)
                    || !(safePosition >= minPosition && safePosition <= maxPosition)
                    || !(jogPosition >= minPosition && jogPosition <= maxPosition)
                    || safePosition == jogPosition) {
                throw new IllegalArgumentException("A verified servo range, safe position and distinct jog position are required");
            }
            return new Commissioning(logical, voltageSensor, name, expectedPort, maxJogNanos,
                    minVolts, maxVolts, jogPosition, null, safePosition);
        }
    }

    private static String deviceName(String name) {
        if (name == null || name.trim().isEmpty() || !name.equals(name.trim())) {
            throw new IllegalArgumentException("A configured SDK device name is required");
        }
        return name;
    }
}
