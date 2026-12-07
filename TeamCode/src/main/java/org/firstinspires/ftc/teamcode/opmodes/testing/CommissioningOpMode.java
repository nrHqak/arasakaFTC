package org.firstinspires.ftc.teamcode.opmodes.testing;

import com.qualcomm.hardware.lynx.LynxModule;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.VoltageSensor;
import com.qualcomm.robotcore.util.RobotLog;

import org.firstinspires.ftc.teamcode.config.HardwareConfig;
import org.firstinspires.ftc.teamcode.config.RobotSetup;
import org.firstinspires.ftc.teamcode.core.Clock;

/** H0 direction and port verification. Exactly one reviewed actuator is bound per run. */
@TeleOp(name = "ARASAKA H0 Commissioning", group = "ARASAKA Diagnostics")
public final class CommissioningOpMode extends LinearOpMode {
    private static final String TAG = "ARASAKA-H0";
    private final Clock clock = Clock.SYSTEM;

    static final class JogGate {
        private boolean released, running;
        private long startedNanos;

        boolean update(long now, boolean arm, boolean deadman, long maxJogNanos) {
            if (!arm) released = true;
            if (running && (!arm || !deadman || now - startedNanos >= maxJogNanos)) running = false;
            if (arm && released) {
                released = false;
                if (deadman) {
                    startedNanos = now;
                    running = true;
                }
            }
            return running;
        }
    }

    @Override public void runOpMode() throws InterruptedException {
        HardwareConfig.Commissioning spec = RobotSetup.COMMISSIONING;
        if (spec == null || RobotSetup.MANIFEST_ID.trim().isEmpty()
                || "unconfigured".equals(RobotSetup.MANIFEST_ID)) {
            telemetry.addLine("H0 unconfigured. No actuator was bound.");
            telemetry.update();
            waitForStart();
            return;
        }

        DcMotorEx motor = null;
        Servo servo = null;
        boolean validated = false;
        boolean needsSafe = false;
        try {
            VoltageSensor voltage = hardwareMap.get(VoltageSensor.class, spec.voltageSensor);
            if (spec.motor != null) motor = hardwareMap.get(DcMotorEx.class, spec.deviceName);
            else servo = hardwareMap.get(Servo.class, spec.deviceName);
            int actualPort = motor != null ? motor.getPortNumber() : servo.getPortNumber();
            if (actualPort != spec.expectedPort) throw new IllegalStateException("Selected hardware port differs from the H0 manifest");

            validated = true;
            if (motor != null) {
                motor.setPower(0);
                motor.setDirection(spec.motor.direction);
                motor.setZeroPowerBehavior(spec.motor.zeroPower);
                motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            }

            telemetry.addData("Hubs", hardwareMap.getAll(LynxModule.class).size());
            telemetry.addData("Logical device / SDK name", "%s / %s", spec.logicalName, spec.deviceName);
            telemetry.addData("Connection / zero-based port", "%s / %d",
                    motor != null ? motor.getConnectionInfo() : servo.getConnectionInfo(), actualPort);
            telemetry.addLine("After START, release A. Hold both bumpers, then hold A. Release any or press B to stop.");
            show(motor, voltage.getVoltage(), motor != null ? "0 duty" : "no position command");
            waitForStart();

            JogGate gate = new JogGate();
            long lastTelemetry = clock.nowNanos();
            while (!isStopRequested() && !gamepad1.b) {
                double volts = voltage.getVoltage();
                if (!Double.isFinite(volts) || volts < spec.minVolts || volts > spec.maxVolts) {
                    throw new IllegalStateException("Supply voltage outside the H0 fixture envelope");
                }
                long now = clock.nowNanos();
                boolean jogging = !isStopRequested() && !gamepad1.b && gate.update(now, gamepad1.a,
                        gamepad1.left_bumper && gamepad1.right_bumper, spec.maxJogNanos);
                if (jogging && !needsSafe) {
                    needsSafe = true; // Also clean up a write that fails partway through.
                    if (motor != null) motor.setPower(spec.command);
                    else servo.setPosition(spec.command);
                } else if (!jogging && needsSafe) {
                    timedSafe(spec, motor, servo, now);
                    needsSafe = false;
                }
                if (now - lastTelemetry >= RobotSetup.TELEMETRY_PERIOD_NANOS) {
                    lastTelemetry = now;
                    show(motor, volts, needsSafe ? Double.toString(spec.command)
                            : motor != null ? "0 duty" : "safe or uncommanded");
                }
                idle();
            }
        } finally {
            if (validated && (motor != null || needsSafe)) timedSafe(spec, motor, servo, clock.nowNanos());
        }
    }

    private void timedSafe(HardwareConfig.Commissioning spec, DcMotorEx motor, Servo servo, long observedNanos) {
        long callStartNanos = clock.nowNanos();
        if (motor != null) motor.setPower(0);
        else servo.setPosition(spec.servoSafePosition);
        RobotLog.ii(TAG, "%s,stop_observed_ns=%d,safe_call_start_ns=%d,safe_call_return_ns=%d",
                spec.logicalName, observedNanos, callStartNanos, clock.nowNanos());
    }

    private void show(DcMotorEx motor, double volts, String command) {
        telemetry.addData("Command", command);
        telemetry.addData("Voltage", volts);
        if (motor != null) {
            telemetry.addData("Encoder ticks", motor.getCurrentPosition());
            telemetry.addData("Velocity ticks/s", motor.getVelocity());
        } else {
            telemetry.addLine("No servo position feedback");
        }
        telemetry.update();
    }
}
