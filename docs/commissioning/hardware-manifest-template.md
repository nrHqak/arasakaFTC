# Hardware manifest template

Copy the inventory block per device. The checked-in [RobotSetup](../../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/config/RobotSetup.java) has no mapped actuator, voltage sensor, drivetrain, flywheel, transfer, or Pinpoint. A value is UNKNOWN until entered from physical evidence. Mark an inapplicable field separately with its reason. Keep the device status one of UNKNOWN, CONFIGURED, BENCH_VERIFIED or ROBOT_VERIFIED.

| Run metadata | Value |
| --- | --- |
| Manifest ID, robot revision, date, operator and reviewer | UNKNOWN |
| Workspace/commit or exact diff and APK SHA-256 | UNKNOWN |
| RC and DS versions, Control Hub OS, each hub firmware | UNKNOWN |
| Battery ID, supply disconnect, fixture and exclusion area | UNKNOWN |

## Repeat per physical device

| Field | Value |
| --- | --- |
| Device logical name and exact SDK hardware-map name | UNKNOWN |
| Hub ID, serial, bus and physical port (record numbering convention) | UNKNOWN |
| Hardware type, model and actuator owner | UNKNOWN |
| Motor direction in SDK and physical positive motion | UNKNOWN |
| Encoder channel, direction and raw vs direction-adjusted sign | UNKNOWN |
| Decoded ticks per motor revolution and per encoder revolution | UNKNOWN |
| External gear ratio with numerator and denominator defined | UNKNOWN |
| Effective mechanism ratio with numerator and denominator defined | UNKNOWN |
| Zero power behavior and verified safe output | UNKNOWN |
| Run mode and effect of stop/disable | UNKNOWN |
| Current limit or validated operating envelope if applicable | UNKNOWN |
| Servo temporary min/max, safe and jog position (and loss-of-PWM behavior) | UNKNOWN |
| Sensor units, scale, orientation and mounting | UNKNOWN |
| Bench max command and time, permitted supply bounds | UNKNOWN |
| Mechanical notes, interlocks, independent measurement setup | UNKNOWN |
| Verification status | UNKNOWN |
| Evidence/run IDs, reviewer and date | UNKNOWN |

A passive verification may populate only the observation fields. A controlled H0 jog needs an independent physical safeguard and a reviewed provisional low envelope for the selected actuator. Enter only values verified for the applicable gate. Do not let an absent transfer, odometry unit or route block a separate drive bench check. An invalid device in one active OpMode aborts that OpMode's initialization. Isolate it by selecting the single-device H0 mode or omitting that assembly from the relevant bench configuration.

Record drive wheel order and handedness, flywheel shaft coupling and observed encoder scaling, and Pinpoint model/firmware and offset convention as separate assembly notes. Keep signed raw data and the formula used. Promotion rules are in [the gates](go-no-go-gates.md).

## Edgerunner design reference and acceptance

Use the [STEP revision and evidence IDs](../cad/README.md) as measurement references. Enter physical results independently for the assembled robot.

| Quantity | CAD nominal | Verified value / evidence |
| --- | --- | --- |
| Drive wheelbase / track / nominal diameter | 186 / 286.66 / 104 mm | UNKNOWN |
| Wheel turns per gearbox-output turn | 28/24 from pulley labels | UNKNOWN, confirm routing and gear stage |
| Pinpoint X (forward) pod lateral offset | +95 mm / +3.740157 in, left of nominal centre | UNKNOWN |
| Pinpoint Y (strafe) pod forward offset | −61 mm / −2.401575 in, behind nominal centre | UNKNOWN |
| Pinpoint directions, ticks/mm, firmware, host-use age | — | UNKNOWN |
| Pinpoint field zero/start alignment and observed age at commit | — | UNKNOWN |
| Flywheel motors | Two HD Hex on a common shaft in CAD | UNKNOWN, confirm signs, distinct ports and both zero behaviors |
| Rhino / flywheel disc diameter | 72 / 55 mm | UNKNOWN effective contact diameter |
| Lead velocity conversion, motor-to-wheel ratio and independent tachometer check | — | UNKNOWN |
| Coupled pair braking, differential loading, current/temperature and power loss | — | UNKNOWN |
| Foresight fit, validated route/endpoints, park reserve and diagnostic fixture envelope | — | UNKNOWN |
| Hood/turret servo limits and safe behavior | — | UNKNOWN |
