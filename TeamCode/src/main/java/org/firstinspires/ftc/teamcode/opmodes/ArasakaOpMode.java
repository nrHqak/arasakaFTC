package org.firstinspires.ftc.teamcode.opmodes;

import java.io.File;
import java.io.IOException;
import java.util.function.BooleanSupplier;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.util.RobotLog;

import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.firstinspires.ftc.teamcode.config.HardwareConfig;
import org.firstinspires.ftc.teamcode.config.RobotSetup;
import org.firstinspires.ftc.teamcode.core.Clock;
import org.firstinspires.ftc.teamcode.core.Robot;
import org.firstinspires.ftc.teamcode.core.RobotSession;
import org.firstinspires.ftc.teamcode.diagnostics.LoopProfiler;
import org.firstinspires.ftc.teamcode.hardware.FtcHardware;

public abstract class ArasakaOpMode extends LinearOpMode {
    private static final String TAG = "ARASAKA";

    protected abstract RobotSession.Mode mode();

    @Override public final void runOpMode() {
        RobotSession.Mode mode = mode();
        Clock clock = Clock.SYSTEM;
        HardwareConfig.Drive drive = mode == RobotSession.Mode.TELEOP
                || mode == RobotSession.Mode.AUTONOMOUS
                || (mode == RobotSession.Mode.PEDRO_DIAGNOSTIC && RobotSetup.PEDRO_DIAGNOSTIC != null)
                ? RobotSetup.DRIVE : null;
        HardwareConfig.Flywheel flywheel = null;
        FtcHardware.TransferFactory transfer = mode == RobotSession.Mode.TELEOP
                || mode == RobotSession.Mode.AUTONOMOUS || mode == RobotSession.Mode.INTEGRATED_SHOOTER
                ? RobotSetup.TRANSFER : null;
        String[] benchEncoders = mode == RobotSession.Mode.LOOP_BENCH ? RobotSetup.BENCH_ENCODERS : new String[0];
        FtcHardware hardware = null;
        RobotSession.Controls controls = new RobotSession.Controls();
        Robot robot = null;
        RobotSession session = null;
        RuntimeException runtimeFault = null;

        try {
            flywheel = RobotSetup.flywheel(mode);
            if ((drive != null || RobotSetup.PINPOINT != null || flywheel != null || transfer != null || benchEncoders.length != 0)
                    && ("unconfigured".equals(RobotSetup.MANIFEST_ID) || RobotSetup.MANIFEST_ID.trim().isEmpty())) {
                throw new IllegalArgumentException("Mapped hardware requires a specific manifest ID");
            }
            hardware = new FtcHardware(hardwareMap, clock, RobotSetup.CACHE_MODE, drive,
                    RobotSetup.PINPOINT, flywheel, transfer, benchEncoders);
            session = new RobotSession(mode, clock, hardware, controls, telemetry, drive, flywheel);
            robot = new Robot(clock, session, new LoopProfiler(512, RobotSetup.WORK_DEADLINE_NANOS),
                    RobotSetup.MAX_LOOP_PERIOD_NANOS, RobotSetup.TELEMETRY_PERIOD_NANOS, RobotSetup.PHASE_PROFILING);
            robot.initialize();
            while (opModeInInit() && robot.state() == Robot.State.INITIALIZED) {
                robot.initLoop();
                idle();
            }
            if (!isStarted() || isStopRequested() || robot.state() != Robot.State.INITIALIZED) return;
            robot.start();
            BooleanSupplier stopRequested = this::isStopRequested;
            while (robot.state() == Robot.State.ACTIVE) {
                controls.forward = -gamepad1.left_stick_y;
                controls.left = -gamepad1.left_stick_x;
                controls.turn = -gamepad1.right_stick_x;
                controls.fieldButton = gamepad1.x;
                controls.poseResetButton = gamepad1.dpad_down;
                controls.deadman = gamepad1.left_bumper && gamepad1.right_bumper;
                controls.armButton = gamepad1.a;
                robot.tick(stopRequested);
                idle();
            }
        } catch (RuntimeException e) {
            runtimeFault = e;
        } finally {
            if (robot != null) robot.stop();
            try {
                if (hardware != null) hardware.close();
            } catch (RuntimeException e) {
                if (runtimeFault == null) runtimeFault = e;
                else if (e != runtimeFault) runtimeFault.addSuppressed(e);
            }
            if (robot != null && robot.fault() != null) {
                if (runtimeFault == null) runtimeFault = robot.fault();
                else if (runtimeFault != robot.fault()) runtimeFault.addSuppressed(robot.fault());
            }
            if (runtimeFault != null) {
                RobotLog.ee(TAG, runtimeFault, "OpMode ended with a fault");
                telemetry.addData("ARASAKA fault", runtimeFault.getMessage());
                telemetry.update();
            }
            if (robot != null && session != null) exportTrace(mode, flywheel, session, robot, runtimeFault);
        }
    }

    private void exportTrace(RobotSession.Mode mode, HardwareConfig.Flywheel flywheel,
                             RobotSession session, Robot robot, RuntimeException fault) {
        try {
            File file = session.trace().write(new File(AppUtil.FIRST_FOLDER, "arasaka-traces"),
                    RobotSetup.MANIFEST_ID, mode.name(), flywheel == null ? null : flywheel.candidate,
                    RobotSetup.CACHE_MODE.name(), session.experimentStatus(), robot.profiler(), fault,
                    session.stopToFirstSafeCallNanos(robot));
            if (file != null) RobotLog.ii(TAG, "Trace saved to %s", file.getAbsolutePath());
        } catch (IOException | RuntimeException e) {
            RobotLog.ee(TAG, e, "Unable to export trace");
        }
    }
}
