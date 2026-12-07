package org.firstinspires.ftc.teamcode.config;

import static org.junit.Assert.*;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;

import org.firstinspires.ftc.teamcode.control.VelocityUnits;
import org.firstinspires.ftc.teamcode.control.VoltagePid;
import org.firstinspires.ftc.teamcode.subsystems.Readiness;
import org.firstinspires.ftc.teamcode.subsystems.Shooter;
import org.junit.Test;

public class EdgerunnerFlywheelTest {
    private final HardwareConfig.Motor lead = motor("fixture-lead", DcMotorSimple.Direction.FORWARD);
    private final HardwareConfig.Motor follower = motor("fixture-follower", DcMotorSimple.Direction.REVERSE);

    @Test public void candidateAIsSingleMotorOnlyAndCannotArmEdgerunner() {
        HardwareConfig.Flywheel isolated = fixture(null, Shooter.Candidate.SDK_PIDF, null);
        assertEquals(Shooter.Candidate.SDK_PIDF, isolated.createShooter().candidate());
        assertThrows(IllegalArgumentException.class, isolated::requireCoupledPair);
        assertThrows(IllegalArgumentException.class, () -> fixture(follower, Shooter.Candidate.SDK_PIDF, "test evidence"));
    }

    @Test public void hostCandidatesRequireAVerifiedDistinctCoupledFollower() {
        for (Shooter.Candidate candidate : new Shooter.Candidate[]{Shooter.Candidate.P_FEEDFORWARD,
                Shooter.Candidate.PI_FEEDFORWARD, Shooter.Candidate.HYBRID}) {
            assertThrows(IllegalArgumentException.class, () -> fixture(follower, candidate, null));
            assertThrows(IllegalArgumentException.class, () -> fixture(lead, candidate, "test evidence"));
            HardwareConfig.Flywheel pair = fixture(follower, candidate, "test evidence");
            pair.requireCoupledPair();
            assertEquals(candidate, pair.createShooter().candidate());
        }
    }

    private HardwareConfig.Flywheel fixture(HardwareConfig.Motor second, Shooter.Candidate candidate, String evidence) {
        double ki = candidate == Shooter.Candidate.PI_FEEDFORWARD ? 0.1 : 0;
        return new HardwareConfig.Flywheel(lead, second, "fixture-voltage", new VelocityUnits(100, 1, 1),
                candidate, new Shooter.Limits(100, 150, 1, 9, 14, 50_000_000),
                new VoltagePid.Gains(0.01, ki, 0, 0, 0.1, 0, 0, 1),
                new Shooter.Boost(20, 5, 10_000_000), new HardwareConfig.HubPidf(1, 0, 0, 0),
                new Readiness.Settings(1, 1, 1, 1, 50_000_000, 2), evidence);
    }

    private static HardwareConfig.Motor motor(String name, DcMotorSimple.Direction direction) {
        return new HardwareConfig.Motor(name, direction, DcMotor.ZeroPowerBehavior.FLOAT);
    }
}
