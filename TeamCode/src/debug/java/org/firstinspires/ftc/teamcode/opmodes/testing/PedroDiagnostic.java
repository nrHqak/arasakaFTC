package org.firstinspires.ftc.teamcode.opmodes.testing;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.core.RobotSession.Mode;
import org.firstinspires.ftc.teamcode.opmodes.ArasakaOpMode;

@TeleOp(name = "ARASAKA Pedro Diagnostic", group = "ARASAKA Bench")
public final class PedroDiagnostic extends ArasakaOpMode {
    @Override protected Mode mode() { return Mode.PEDRO_DIAGNOSTIC; }
}
