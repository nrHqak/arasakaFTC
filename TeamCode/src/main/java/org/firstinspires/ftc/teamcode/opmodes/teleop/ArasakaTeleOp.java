package org.firstinspires.ftc.teamcode.opmodes.teleop;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.core.RobotSession.Mode;
import org.firstinspires.ftc.teamcode.opmodes.ArasakaOpMode;

@TeleOp(name = "ARASAKA TeleOp", group = "ARASAKA")
public final class ArasakaTeleOp extends ArasakaOpMode {
    @Override protected Mode mode() { return Mode.TELEOP; }
}
