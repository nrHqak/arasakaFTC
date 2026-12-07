package org.firstinspires.ftc.teamcode.hardware;

import java.util.IdentityHashMap;
import java.util.Collections;
import java.util.Set;
import java.util.HashMap;
import java.util.Map;

import com.qualcomm.hardware.gobilda.GoBildaPinpointDriver;
import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.VoltageSensor;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.robotcore.external.navigation.DistanceUnit;
import org.firstinspires.ftc.robotcore.external.navigation.Pose2D;
import org.firstinspires.ftc.robotcore.external.navigation.UnnormalizedAngleUnit;
import org.firstinspires.ftc.teamcode.config.HardwareConfig;
import org.firstinspires.ftc.teamcode.core.Clock;
import org.firstinspires.ftc.teamcode.localization.Pose;
import org.firstinspires.ftc.teamcode.subsystems.MecanumDrive;
import org.firstinspires.ftc.teamcode.subsystems.Shooter;
import org.firstinspires.ftc.teamcode.subsystems.Transfer;

public final class FtcHardware {
    /** Binding resolves and claims ports. It must not energize hardware until after validation. */
    @FunctionalInterface
    public interface TransferFactory {
        Transfer bind(HardwareMap map, Ports ports, Clock clock);
    }

    public static final class Ports {
        private final Map<Object, Map<Integer, String>> owners = new IdentityHashMap<>();

        public void claim(DcMotor motor, String name) {
            claim(motor.getController(), motor.getPortNumber(), name);
        }

        public void claim(Servo servo, String name) {
            claim(servo.getController(), servo.getPortNumber(), name);
        }

        private void claim(Object controller, int port, String owner) {
            Map<Integer, String> ports = owners.computeIfAbsent(controller, key -> new HashMap<>());
            String previous = ports.putIfAbsent(port, owner);
            if (previous != null) {
                throw new IllegalArgumentException("Actuator port alias: " + previous + " and " + owner);
            }
        }
    }

    private final HardwareMap map;
    private final Clock clock;
    private final LynxCache cache;
    private final HardwareConfig.Drive driveSpec;
    private final HardwareConfig.Pinpoint poseSpec;
    private final HardwareConfig.Flywheel flySpec;
    private final TransferFactory transferFactory;
    private final String[] benchEncoderNames;
    private final DcMotorEx[] benchEncoders;
    private final long[] benchPositions;
    private final double[] benchVelocities;
    private final DcMotorEx[] drive = new DcMotorEx[4];
    private final DcMotorEx[] flywheel = new DcMotorEx[2];
    private GoBildaPinpointDriver pinpoint;
    private VoltageSensor voltage;
    private Transfer transfer;
    private boolean motorOutputsGranted, shooterWasRunning;

    public FtcHardware(HardwareMap map, Clock clock, LynxModule.BulkCachingMode cacheMode,
                       HardwareConfig.Drive driveSpec, HardwareConfig.Pinpoint poseSpec,
                       HardwareConfig.Flywheel flySpec, TransferFactory transferFactory, String[] benchEncoderNames) {
        this.map = map;
        this.clock = clock;
        this.cache = new LynxCache(map, cacheMode);
        this.driveSpec = driveSpec;
        this.poseSpec = poseSpec;
        this.flySpec = flySpec;
        this.transferFactory = transferFactory;
        this.benchEncoderNames = benchEncoderNames.clone();
        benchEncoders = new DcMotorEx[benchEncoderNames.length];
        benchPositions = new long[benchEncoderNames.length];
        benchVelocities = new double[benchEncoderNames.length];
    }

    public void initialize() {
        Ports ports = new Ports();
        HardwareConfig.Motor[] driveSpecs = driveSpec == null ? new HardwareConfig.Motor[0]
                : new HardwareConfig.Motor[]{driveSpec.frontLeft, driveSpec.frontRight, driveSpec.rearLeft, driveSpec.rearRight};
        for (int i = 0; i < driveSpecs.length; i++) drive[i] = bind(driveSpecs[i], ports);
        if (flySpec != null) {
            flywheel[0] = bind(flySpec.lead, ports);
            if (flySpec.follower != null) flywheel[1] = bind(flySpec.follower, ports);
            voltage = map.get(VoltageSensor.class, flySpec.voltageSensor);
        }
        if (poseSpec != null) pinpoint = map.get(GoBildaPinpointDriver.class, poseSpec.name);
        if (transferFactory != null) {
            transfer = transferFactory.bind(map, ports, clock);
            if (transfer == null) throw new IllegalStateException("Transfer factory returned no adapter");
        }

        Set<DcMotorEx> encoderOwners = Collections.newSetFromMap(new IdentityHashMap<>());
        if (flywheel[0] != null) encoderOwners.add(flywheel[0]);
        for (int i = 0; i < benchEncoders.length; i++) {
            benchEncoders[i] = map.get(DcMotorEx.class, benchEncoderNames[i]);
            if (!encoderOwners.add(benchEncoders[i])) {
                throw new IllegalArgumentException("Duplicate benchmark encoder: " + benchEncoderNames[i]);
            }
        }

        motorOutputsGranted = true;
        forceSafeOutputs();
        cache.start();
        for (int i = 0; i < driveSpecs.length; i++) configureRaw(drive[i], driveSpecs[i]);
        if (flySpec != null) configureFlywheel();
        if (pinpoint != null) {
            if (pinpoint.getDeviceVersion() < 1) throw new IllegalStateException("Pinpoint firmware unavailable");
            pinpoint.setOffsets(poseSpec.xOffsetMm, poseSpec.yOffsetMm, DistanceUnit.MM);
            pinpoint.setEncoderResolution(poseSpec.ticksPerMm, DistanceUnit.MM);
            pinpoint.setEncoderDirections(poseSpec.xDirection, poseSpec.yDirection);
            pinpoint.setErrorDetectionType(GoBildaPinpointDriver.ErrorDetectionType.LOCAL_TEST);
            pinpoint.resetPosAndIMU();
        }
    }

    private DcMotorEx bind(HardwareConfig.Motor motor, Ports ports) {
        DcMotorEx device = map.get(DcMotorEx.class, motor.name);
        ports.claim(device, motor.name);
        return device;
    }

    private static void configureRaw(DcMotorEx motor, HardwareConfig.Motor spec) {
        motor.setPower(0);
        motor.setDirection(spec.direction);
        motor.setZeroPowerBehavior(spec.zeroPower);
        motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
    }

    private void configureFlywheel() {
        configureRaw(flywheel[0], flySpec.lead);
        if (flywheel[1] != null) configureRaw(flywheel[1], flySpec.follower);
        if (flySpec.candidate == Shooter.Candidate.SDK_PIDF) {
            HardwareConfig.HubPidf gains = flySpec.hubPidf;
            flywheel[0].setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            flywheel[0].setVelocityPIDFCoefficients(gains.p, gains.i, gains.d, gains.f);
        }
    }

    public void beginCycle() {
        cache.beginCycle();
    }

    public void read(Shooter.Sample sample, Transfer.Input pieces, long sequence) {
        if (flywheel[0] != null) {
            sample.velocity = flySpec.units.toWheelRadPerSec(flywheel[0].getVelocity());
            sample.velocityNanos = clock.nowNanos();
            sample.busVolts = voltage.getVoltage();
            sample.voltageNanos = clock.nowNanos();
            sample.sequence = sequence;
        }
        for (int i = 0; i < benchEncoders.length; i++) {
            benchPositions[i] = benchEncoders[i].getCurrentPosition();
            benchVelocities[i] = benchEncoders[i].getVelocity();
        }
        if (transfer != null) {
            pieces.valid = false;
            transfer.read(pieces);
        }
    }

    public void localize(Pose pose) {
        pose.valid = false;
        pose.velocityValid = false;
        if (pinpoint == null) return;
        pinpoint.update();
        long acquiredNanos = clock.nowNanos();
        if (pinpoint.getDeviceStatus() == GoBildaPinpointDriver.DeviceStatus.READY && pinpoint.getLoopTime() > 0) {
            pose.set(pinpoint.getPosX(DistanceUnit.METER), pinpoint.getPosY(DistanceUnit.METER),
                    pinpoint.getHeading(AngleUnit.RADIANS), acquiredNanos);
            // Pose and velocity registers are all in the SDK's default bulk read.
            pose.setVelocity(pinpoint.getVelX(DistanceUnit.METER), pinpoint.getVelY(DistanceUnit.METER),
                    pinpoint.getHeadingVelocity(UnnormalizedAngleUnit.RADIANS));
        }
    }

    /** The caller must keep drive outputs at zero during a pose reset. */
    public void resetPose(Pose request) {
        if (pinpoint == null || !request.valid || pinpoint.getDeviceStatus() != GoBildaPinpointDriver.DeviceStatus.READY) {
            throw new IllegalStateException("Pose reset requires a ready localizer and a finite reference pose");
        }
        pinpoint.setPosition(new Pose2D(DistanceUnit.METER, request.xMetres, request.yMetres,
                AngleUnit.RADIANS, request.headingRad));
    }

    public void write(MecanumDrive.Wheels wheels, Shooter shooter, Transfer.Output feed) {
        if (transfer != null && feed == Transfer.Output.SAFE) transfer.write(feed);
        if (drive[0] != null) {
            drive[0].setPower(wheels.frontLeft * driveSpec.maxDuty);
            drive[1].setPower(wheels.frontRight * driveSpec.maxDuty);
            drive[2].setPower(wheels.rearLeft * driveSpec.maxDuty);
            drive[3].setPower(wheels.rearRight * driveSpec.maxDuty);
        }
        if (shooter != null) writeShooter(shooter);
        if (transfer != null && feed != Transfer.Output.SAFE) transfer.write(feed);
    }

    private void writeShooter(Shooter shooter) {
        if (shooter.mode() == Shooter.Mode.STOPPED) {
            if (shooterWasRunning) {
                RuntimeException failure = stopMotors(flywheel, true, null);
                if (failure != null) throw failure;
                shooterWasRunning = false;
            }
            return;
        }
        if (shooter.candidate() != flySpec.candidate) {
            throw new IllegalStateException("Shooter candidate changed after hardware initialization");
        }
        if (!shooterWasRunning) {
            for (DcMotorEx motor : flywheel) if (motor != null) motor.setMotorEnable();
            shooterWasRunning = true;
        }
        if (shooter.mode() == Shooter.Mode.HUB_VELOCITY) {
            flywheel[0].setVelocity(flySpec.units.toEncoderTicksPerSec(shooter.command()));
        } else {
            for (DcMotorEx motor : flywheel) if (motor != null) motor.setPower(shooter.command());
        }
    }

    private static RuntimeException attempt(Runnable operation, RuntimeException accumulated) {
        try {
            operation.run();
        } catch (RuntimeException failure) {
            if (accumulated == null) return failure;
            if (failure != accumulated) accumulated.addSuppressed(failure);
        }
        return accumulated;
    }

    private static RuntimeException stopMotors(DcMotorEx[] motors, boolean disable, RuntimeException failure) {
        for (DcMotorEx motor : motors) {
            if (motor == null) continue;
            failure = attempt(() -> motor.setPower(0), failure);
            if (disable) failure = attempt(motor::setMotorDisable, failure);
        }
        return failure;
    }

    public boolean hasBoundActuatorOutputs() {
        return motorOutputsGranted && (transfer != null || flywheel[0] != null || drive[0] != null);
    }

    public void forceSafeOutputs() {
        if (!motorOutputsGranted) return;
        RuntimeException failure = null;
        if (transfer != null) failure = attempt(() -> transfer.write(Transfer.Output.SAFE), failure);
        failure = stopMotors(flywheel, true, failure);
        failure = stopMotors(drive, false, failure);
        shooterWasRunning = false;
        if (failure != null) throw failure;
    }

    public void close() {
        RuntimeException failure = attempt(this::forceSafeOutputs, null);
        failure = attempt(cache::restore, failure);
        if (failure != null) throw failure;
    }

    public int benchmarkEncoderCount() { return benchEncoders.length; }
    public long benchmarkPosition(int index) { return benchPositions[index]; }
    public double benchmarkVelocity(int index) { return benchVelocities[index]; }
    public String benchmarkName(int index) { return benchEncoderNames[index]; }

    public boolean supportsClear() { return transfer != null && transfer.supportsClear(); }
}
