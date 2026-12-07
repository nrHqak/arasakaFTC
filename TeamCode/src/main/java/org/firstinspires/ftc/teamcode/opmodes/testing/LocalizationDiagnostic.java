package org.firstinspires.ftc.teamcode.opmodes.testing;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.core.RobotSession.Mode;
import org.firstinspires.ftc.teamcode.opmodes.ArasakaOpMode;

@TeleOp(name = "ARASAKA Localization", group = "ARASAKA Diagnostics")
public final class LocalizationDiagnostic extends ArasakaOpMode {
    @Override protected Mode mode() { return Mode.LOCALIZATION; }
}
