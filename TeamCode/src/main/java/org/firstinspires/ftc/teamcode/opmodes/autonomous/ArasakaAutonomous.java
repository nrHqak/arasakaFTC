package org.firstinspires.ftc.teamcode.opmodes.autonomous;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import org.firstinspires.ftc.teamcode.core.RobotSession.Mode;
import org.firstinspires.ftc.teamcode.opmodes.ArasakaOpMode;

@Autonomous(name = "ARASAKA Autonomous", group = "ARASAKA")
public final class ArasakaAutonomous extends ArasakaOpMode {
    @Override protected Mode mode() { return Mode.AUTONOMOUS; }
}
