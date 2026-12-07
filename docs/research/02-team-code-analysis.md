# Team code analysis

Source observations use the pinned commits below. Official FIRST event results establish team performance independently of repository contents. A code snapshot does not prove build identity at an event. Hardware constants and controller gains are not portable. The [shooter equations](05-shooter-controllers.md) refer to these paths.

## BAYI RONG ZHEN #27570

DECODE, Houston-named archive, head dated May 5, 2026. FIRST lists 7th of 57 in Lovelace and a 3–2 divisional playoff record. Exact event binary is unavailable. [FIRST results](https://ftc-events.firstinspires.org/2025/team/27570).

FTC SDK 11.1.0, Pedro FTC 2.1.1. [Repository](https://github.com/BlueDarkUP/FTC-27570-DECODE-HOUSTON) · [Commit `0ba8e2314685dc34458e2fd198d5fa2d9e70a1a8`](https://github.com/BlueDarkUP/FTC-27570-DECODE-HOUSTON/commit/0ba8e2314685dc34458e2fd198d5fa2d9e70a1a8) · [SDK dependency file](https://github.com/BlueDarkUP/FTC-27570-DECODE-HOUSTON/blob/0ba8e2314685dc34458e2fd198d5fa2d9e70a1a8/build.dependencies.gradle).

- One physical feedback channel, shared duty, PIDF and scheduled boost threshold, one-sided readiness hysteresis. Readiness is based on a single fresh-or-reused input with no stability dwell. [TeleOp flywheel](https://github.com/BlueDarkUP/FTC-27570-DECODE-HOUSTON/blob/0ba8e2314685dc34458e2fd198d5fa2d9e70a1a8/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/Subsystems/FlywheelSubsystem.java#L43-L124).
- Separate implementation. The boost threshold has a floor and duty is clamped to [0,1]. Stop writes zero. [Auto flywheel](https://github.com/BlueDarkUP/FTC-27570-DECODE-HOUSTON/blob/0ba8e2314685dc34458e2fd198d5fa2d9e70a1a8/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/Subsystems/ForAuto/FlywheelSubsystem.java#L50-L129).
- Drive mix and field-centric options are scoped to the hardware adapter. [Mecanum driver](https://github.com/BlueDarkUP/FTC-27570-DECODE-HOUSTON/blob/0ba8e2314685dc34458e2fd198d5fa2d9e70a1a8/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/Subsystems/MecanumDriveSubsystem.java#L24-L56).
- State-based paths, pre-spin and transfer coordination. A follower busy flag is a path condition and cannot certify scored pieces. [Competition-style auto](https://github.com/BlueDarkUP/FTC-27570-DECODE-HOUSTON/blob/0ba8e2314685dc34458e2fd198d5fa2d9e70a1a8/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/Auto/Blue/BLUEclose21.java#L200-L276).
- Aiming, flywheel update and feeding run from the same loop. The inspected path includes a broad override of the readiness threshold. [Active TeleOp feed coordination](https://github.com/BlueDarkUP/FTC-27570-DECODE-HOUSTON/blob/0ba8e2314685dc34458e2fd198d5fa2d9e70a1a8/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/TeleOp/BaseTeleOp.java#L310-L354).

## Tech Tigers #19411

DECODE robot code; June 30 post-Worlds head. FIRST verifies Control Award second place (Jackson) and Massachusetts Inspire. [FIRST results](https://ftc-events.firstinspires.org/2025/team/19411).

FTC SDK 11.1.0; FTCLib core 2.1.1; custom swerve and point-to-point library. [Repository](https://github.com/techtigers-ftc/decode) · [Commit `3d76c76a8019f75fa31a69a3b506d4d3d1834682`](https://github.com/techtigers-ftc/decode/commit/3d76c76a8019f75fa31a69a3b506d4d3d1834682) · [SDK dependency file](https://github.com/techtigers-ftc/decode/blob/3d76c76a8019f75fa31a69a3b506d4d3d1834682/build.dependencies.gradle).

- RPM conversion from one encoder. Voltage compensation helper is present. [Shooter feedback and compensation helper](https://github.com/techtigers-ftc/decode/blob/3d76c76a8019f75fa31a69a3b506d4d3d1834682/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/subsystems/ShooterSubsystem.java#L213-L250).
- Reads then writes in periodic. Set I/D are zero. Full duty in MAX_RECOVERY. The automatic branch calls the raw clipped setter instead of invoking the compensation helper. [Automatic and recovery outputs](https://github.com/techtigers-ftc/decode/blob/3d76c76a8019f75fa31a69a3b506d4d3d1834682/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/subsystems/ShooterSubsystem.java#L546-L581).
- Velocity error, turret error and mode enter readiness. Independent initialization blocks in the same file require bounded alternatives. [Ready checks and initialization hazards](https://github.com/techtigers-ftc/decode/blob/3d76c76a8019f75fa31a69a3b506d4d3d1834682/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/subsystems/ShooterSubsystem.java#L489-L504).
- Constructor busy waits for a switch and an auto turntable target, with no visible timeout in those loops. [Blocking homing](https://github.com/techtigers-ftc/decode/blob/3d76c76a8019f75fa31a69a3b506d4d3d1834682/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/subsystems/ShooterSubsystem.java#L144-L169).
- A duty change below the caching threshold is suppressed, including zero if the delta is small. [Write caching](https://github.com/techtigers-ftc/decode/blob/3d76c76a8019f75fa31a69a3b506d4d3d1834682/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/utils/Motor.java#L103-L114).
- Builds selected route and clears caches per active update after switching cache modes. [Auto and loop](https://github.com/techtigers-ftc/decode/blob/3d76c76a8019f75fa31a69a3b506d4d3d1834682/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/opmodes/auto/AutoOpMode.java#L789-L855).
- Physics helpers, goal-relative turret angle and near/far three-point fitting. [Turret targeting math](https://github.com/techtigers-ftc/decode/blob/3d76c76a8019f75fa31a69a3b506d4d3d1834682/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/utils/ShooterParametersCalculator.java#L62-L164).
- Parallel target commands derive flywheel, hood and turret requests from pose and robot velocity. Aggregate shooter requirement. [Moving shot](https://github.com/techtigers-ftc/decode/blob/3d76c76a8019f75fa31a69a3b506d4d3d1834682/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/commands/individualcommands/shooter/RunShootWhileMovingCommand.java#L28-L68).

## KIROSHI #27674 at Worlds

DECODE, June post-Worlds head linked from the Kiroshi index. FIRST records the team as KAP during DECODE, 15th of 57 in Edison, Reach Award, and Kerei division winning alliance at Central Asia. [FIRST results](https://ftc-events.firstinspires.org/2025/team/27674).

FTC SDK 11.1.0, Pedro FTC 2.1.0, Dairy CachingHardware 1.0.0. [Repository](https://github.com/Nekicj/kiroshi-worlds) · [Commit `1173db9549ca4e87c48d93f961102442e0bb3bf0`](https://github.com/Nekicj/kiroshi-worlds/commit/1173db9549ca4e87c48d93f961102442e0bb3bf0) · [SDK dependency file](https://github.com/Nekicj/kiroshi-worlds/blob/1173db9549ca4e87c48d93f961102442e0bb3bf0/build.dependencies.gradle).

- Raw mode on both motors, one left velocity channel, physical distance mapped to wheel speed and servo position via clamped interpolation. [Shooter and clamped calibration LUT](https://github.com/Nekicj/kiroshi-worlds/blob/1173db9549ca4e87c48d93f961102442e0bb3bf0/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/Controllers/ShooterController.java#L64-L117).
- Configured P+velocity FF in volts, divided by bus voltage once. The variable name suggests RPM but comparison and telemetry use unconverted SDK ticks/s. Readiness/telemetry can call hardware again. [Shooter law and units](https://github.com/Nekicj/kiroshi-worlds/blob/1173db9549ca4e87c48d93f961102442e0bb3bf0/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/Controllers/ShooterController.java#L123-L193).
- FIFO of Runnables with nonblocking timer delay and clear. Clearing alone supplies no per-command cancellation hooks or resource arbitration. [Queue scheduler](https://github.com/Nekicj/kiroshi-worlds/blob/1173db9549ca4e87c48d93f961102442e0bb3bf0/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/Controllers/CommandScheduler.java#L44-L109).
- One-shot threshold callbacks catch crossings. The action itself lacks a hard deadline and its end is empty. [Path progress triggers](https://github.com/Nekicj/kiroshi-worlds/blob/1173db9549ca4e87c48d93f961102442e0bb3bf0/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/Utils/AutoComponents/MoveWithTriggersAndFinish.java#L26-L70).
- Starts a timed scoring operation and stops it on end. Timed completion supplies no physical exit confirmation. [Timed feed action](https://github.com/Nekicj/kiroshi-worlds/blob/1173db9549ca4e87c48d93f961102442e0bb3bf0/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/Utils/AutoComponents/ShootAction.java#L13-L36).
- Updates follower, mechanism owner and action queue. Uses a match-timer cutoff with direct mechanism intents. Use the idea of a global cutoff, with legally verified timing and stronger action cancellation. [Auto tick and attempted cutoff](https://github.com/Nekicj/kiroshi-worlds/blob/1173db9549ca4e87c48d93f961102442e0bb3bf0/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/OpModes/Autonomous/MuzhickayaAuto18.java#L347-L416).

## KIROSHI #27674 at Central Asia

DECODE, branch identified as Central Asia by the team index. FIRST verifies the Kerei division winning alliance and overall finalist alliance. [FIRST results](https://ftc-events.firstinspires.org/2025/KZCMP/awards).

FTC SDK 11.0.0 and Pedro FTC 2.0.2. [Repository](https://github.com/Nekicj/knk-mani) · [Commit `94dec340f9a3b4109f340187cd1aeda771bf90b7`](https://github.com/Nekicj/knk-mani/commit/94dec340f9a3b4109f340187cd1aeda771bf90b7) · [SDK dependency file](https://github.com/Nekicj/knk-mani/blob/94dec340f9a3b4109f340187cd1aeda771bf90b7/build.dependencies.gradle).

- Uses right channel control and an alternate readiness helper reads left. Differentiated measured velocity contributes kA, not acceleration of the target. Timing is host elapsed time with no seen dt/filter guard. Uses common clipped duty. [Voltage-domain shooter](https://github.com/Nekicj/knk-mani/blob/94dec340f9a3b4109f340187cd1aeda771bf90b7/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/Controllers/ShooterControllerPIDVSA.java#L72-L173).
- Applies heading logic, field/robot options and normalized wheel vectors. [Mecanum and heading](https://github.com/Nekicj/knk-mani/blob/94dec340f9a3b4109f340187cd1aeda771bf90b7/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/Controllers/RobotController.java#L68-L151).

## MLP #19163 DECODE Worlds

Worlds-named DECODE reference; FIRST lists MLP in Jackson. The evidence does not identify the exact code installed in Houston. [FIRST results](https://ftc-events.firstinspires.org/2025/team/19163).

FTC SDK 11.1.0, Pedro FTC 2.1.1, FTCLib core 2.1.1. [Repository](https://github.com/squisdq/MLP-Worlds-Decode) · [Commit `5d861e2ba42a2f0ad822256f7f2f5f6edab496bf`](https://github.com/squisdq/MLP-Worlds-Decode/commit/5d861e2ba42a2f0ad822256f7f2f5f6edab496bf) · [SDK dependency file](https://github.com/squisdq/MLP-Worlds-Decode/blob/5d861e2ba42a2f0ad822256f7f2f5f6edab496bf/build.dependencies.gradle).

- FTCLib P+F (I and D zero in checked code) acts on corrected encoder ticks/s, shared duty, zero when requested target is zero. No additional rail normalization in this path. [Main shooter controller](https://github.com/squisdq/MLP-Worlds-Decode/blob/5d861e2ba42a2f0ad822256f7f2f5f6edab496bf/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/bobot/Controllers/ShooterController.java#L85-L131).
- Uses shooter state, blocker state and follower pose, then applies targets and subsystem updates in a central method. [Main coordination entry point](https://github.com/squisdq/MLP-Worlds-Decode/blob/5d861e2ba42a2f0ad822256f7f2f5f6edab496bf/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/bobot/Controllers/MasterController.java#L146-L225).
- A second implementation uses P+static/velocity FF and a positive floor. This is a separate component from the controller constructed by the inspected master. [Alternate flywheel component](https://github.com/squisdq/MLP-Worlds-Decode/blob/5d861e2ba42a2f0ad822256f7f2f5f6edab496bf/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/bobot/Controllers/sub3controllers/ShooterNewController.java#L111-L152).

## MLP #19163 DECODE BTC snapshot

DECODE follow-up authored in the MLP account. Almaty Tech Cup XII separately verifies MLP as finalist captain and Think winner. BTC is not authenticated as the event build. [FIRST results](https://ftc-events.firstinspires.org/2025/KZALOS1/awards).

FTC SDK 11.1.0, Pedro FTC 2.1.2, SolversLib core 0.3.4. [Repository](https://github.com/squisdq/MLP-BTC-Decode) · [Commit `e6859e4455d5004a11a9012e8b4a431ef2bb58a8`](https://github.com/squisdq/MLP-BTC-Decode/commit/e6859e4455d5004a11a9012e8b4a431ef2bb58a8) · [SDK dependency file](https://github.com/squisdq/MLP-BTC-Decode/blob/e6859e4455d5004a11a9012e8b4a431ef2bb58a8/build.dependencies.gradle).

- Target-dependent linear kV interpolation (also extrapolates), P feedback, static term and equal motor demand. The optional converter delegates to voltage code whose power method is a no-op in this pin. [Scheduled flywheel coefficient](https://github.com/squisdq/MLP-BTC-Decode/blob/e6859e4455d5004a11a9012e8b4a431ef2bb58a8/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/robot/subsystems/Shooter.java#L57-L128).
- A 250 ms cache exists, but the called power conversion returns the argument unchanged. [Voltage wrapper](https://github.com/squisdq/MLP-BTC-Decode/blob/e6859e4455d5004a11a9012e8b4a431ef2bb58a8/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/robot/utils/VoltageController.java#L12-L30).
- Two color sensors and distance fallback detect occupation; multiple getter calls within a predicate may incur repeated I²C work. [Transfer inventory checks](https://github.com/squisdq/MLP-BTC-Decode/blob/e6859e4455d5004a11a9012e8b4a431ef2bb58a8/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/robot/subsystems/TransferChecker.java#L20-L66).
- Pre-shoot, fixed wait, and feed commands form a sequence. Its overridden finish flag is never set in the class, so do not assume clean group completion at entry points. [Command composition example](https://github.com/squisdq/MLP-BTC-Decode/blob/e6859e4455d5004a11a9012e8b4a431ef2bb58a8/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/auto/commands/FullShooting.java#L9-L24).

## MLP #19163 BIOBUZZ

Provided BIOBUZZ 2026–27 repository. Read the precise source as an adjacent-season reference. [FIRST results](https://ftc-events.firstinspires.org/2026/team/19163).

FTC SDK 12.0.0, Pedro revhub 3.0.1, Ivy Pedro 1.1.1, Sloth 0.3.2. [Repository](https://github.com/squisdq/MLP-AlmightyRegional-Biobuzz) · [Commit `dd95d5086553b2f9abfad1e8c660ca62990816aa`](https://github.com/squisdq/MLP-AlmightyRegional-Biobuzz/commit/dd95d5086553b2f9abfad1e8c660ca62990816aa) · [SDK dependency file](https://github.com/squisdq/MLP-AlmightyRegional-Biobuzz/blob/dd95d5086553b2f9abfad1e8c660ca62990816aa/build.dependencies.gradle).

- Second encoder feedback, both motor outputs, fixed idle and hybrid shot controller. Distance lookup enables extrapolation. [Shooter owner](https://github.com/squisdq/MLP-AlmightyRegional-Biobuzz/blob/dd95d5086553b2f9abfad1e8c660ca62990816aa/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/bobot/Controllers/ShooterController.java#L30-L91).
- Threshold depends on prior state. Full duty or bounded compensated hold. [Hysteretic boost and hold](https://github.com/squisdq/MLP-AlmightyRegional-Biobuzz/blob/dd95d5086553b2f9abfad1e8c660ca62990816aa/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/bobot/Utilities/PowerControllers/EnhancedPowerController.java#L17-L36).
- Proportional feedback plus static and velocity feedforward, compensated by nominal/rail voltage. [Hold formula](https://github.com/squisdq/MLP-AlmightyRegional-Biobuzz/blob/dd95d5086553b2f9abfad1e8c660ca62990816aa/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/bobot/Utilities/PowerControllers/PSVController.java#L18-L22).
- Raw motor mode and explicit zero write despite caching. [Safe-zero write cache](https://github.com/squisdq/MLP-AlmightyRegional-Biobuzz/blob/dd95d5086553b2f9abfad1e8c660ca62990816aa/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/bobot/Utilities/Hardware/CachingMotor.java#L13-L22).
- Unblocks gate, waits, then turns on intake. [Timed feed](https://github.com/squisdq/MLP-AlmightyRegional-Biobuzz/blob/dd95d5086553b2f9abfad1e8c660ca62990816aa/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/bobot/Controllers/MasterController.java#L115-L136).
- Clears each hub's cache, calculates pose-derived targets then updates mechanisms. [Cache phase and targeting](https://github.com/squisdq/MLP-AlmightyRegional-Biobuzz/blob/dd95d5086553b2f9abfad1e8c660ca62990816aa/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/bobot/Controllers/MasterController.java#L249-L310).
- Follower update comes after master update and telemetry. Pose consumers can operate with the prior follower sample. [TeleOp order](https://github.com/squisdq/MLP-AlmightyRegional-Biobuzz/blob/dd95d5086553b2f9abfad1e8c660ca62990816aa/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/bobot/OpModes/TeleOp/DuoOp.java#L43-L88).

## Roborpunk #20827

DECODE. FIRST confirms China Championship Luban participation. Treat this as a controller example. [FIRST results](https://ftc-events.firstinspires.org/2025/team/20827).

FTC SDK 11.1.0, Pedro FTC 2.0.5, FTCLib core 2.1.1. [Repository](https://github.com/xiaokai-lyk/FTC20827-2026Decode) · [Commit `118c28e137334bbbea510d77f1fa384e8b1b5779`](https://github.com/xiaokai-lyk/FTC20827-2026Decode/commit/118c28e137334bbbea510d77f1fa384e8b1b5779) · [SDK dependency file](https://github.com/xiaokai-lyk/FTC20827-2026Decode/blob/118c28e137334bbbea510d77f1fa384e8b1b5779/build.dependencies.gradle).

- High-vs-average encoder selection can conceal a slow side. Same duty has no independent balancing. Idle and stop are separate commands. [Dual-encoder shooter](https://github.com/xiaokai-lyk/FTC20827-2026Decode/blob/118c28e137334bbbea510d77f1fa384e8b1b5779/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/subsystems/Shooter.java#L79-L145).
- Integral clamp, raw derivative, boost and rail normalization. A long elapsed interval is replaced. Assist skips some controller state updates. [PIDF and boost](https://github.com/xiaokai-lyk/FTC20827-2026Decode/blob/118c28e137334bbbea510d77f1fa384e8b1b5779/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/utils/XKPIDFController.java#L136-L198).
- Timer and follower progress trigger fallback/finish. Narrow timer windows are susceptible to a delayed tick. [Autonomous budgets and escape](https://github.com/xiaokai-lyk/FTC20827-2026Decode/blob/118c28e137334bbbea510d77f1fa384e8b1b5779/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/autos/BottomAutoBase.java#L84-L174).

## Ravonics Gemini #10173

DECODE. Official KC West League winning captain; source for architectural comparisons. [FIRST results](https://ftc-events.firstinspires.org/2025/team/10173).

FTC SDK 11.1.0, Pedro FTC 2.1.1, SolversLib 0.3.4. README mentions Road Runner and FTCLib, while this auto uses Pedro and shooter imports SolversLib. [Repository](https://github.com/FTC-Team-10173/2025-2026-Robot) · [Commit `ab6d3b6ccd16cf5cc605ed809d1e89fa9779aea8`](https://github.com/FTC-Team-10173/2025-2026-Robot/commit/ab6d3b6ccd16cf5cc605ed809d1e89fa9779aea8) · [SDK dependency file](https://github.com/FTC-Team-10173/2025-2026-Robot/blob/ab6d3b6ccd16cf5cc605ed809d1e89fa9779aea8/build.dependencies.gradle).

- MotorGroup VelocityControl with PID and feedforward coefficients. [Shooter strategy](https://github.com/FTC-Team-10173/2025-2026-Robot/blob/ab6d3b6ccd16cf5cc605ed809d1e89fa9779aea8/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/robot/subsystems/Shooter.java#L27-L46).
- Stop clears a flag used by periodic; readiness is a one-sided velocity check. Exact wrapper source confirms corrected lead ticks/s. The app-side MAX_RPM label is a unit ambiguity to avoid. [Shooter periodic and ready proxy](https://github.com/FTC-Team-10173/2025-2026-Robot/blob/ab6d3b6ccd16cf5cc605ed809d1e89fa9779aea8/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/robot/subsystems/Shooter.java#L70-L114).
- Input → shared state → scheduler → telemetry, with explicit scheduler/subsystem shutdown calls. [Command loop and stop](https://github.com/FTC-Team-10173/2025-2026-Robot/blob/ab6d3b6ccd16cf5cc605ed809d1e89fa9779aea8/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/robot/RobotContainer.java#L138-L196).
- A path list advances when idle, with no bound check at the shown increment. The state machine is a placeholder. [Auto skeleton](https://github.com/FTC-Team-10173/2025-2026-Robot/blob/ab6d3b6ccd16cf5cc605ed809d1e89fa9779aea8/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/robot/autonomous/AutoBase.java#L37-L76).

## Hamosad named DECODE repository

DECODE source comparison. Team affiliation for this exact repository was not independently verified.

FTC SDK 11.0.0, Pedro FTC 2.0.4 and Kotlin. [Repository](https://github.com/Hamosad1657/Decode2026) · [Commit `dc40d2f16ca7a7bb753b76b2386d4e0689c2b7aa`](https://github.com/Hamosad1657/Decode2026/commit/dc40d2f16ca7a7bb753b76b2386d4e0689c2b7aa) · [SDK dependency file](https://github.com/Hamosad1657/Decode2026/blob/dc40d2f16ca7a7bb753b76b2386d4e0689c2b7aa/build.dependencies.gradle).

- Replaces conflicting commands and runs defaults. Reset triggers and interrupted end are explicit. Compare reentrancy/cleanup with documented frameworks. [Requirement arbitration and reset](https://github.com/Hamosad1657/Decode2026/blob/dc40d2f16ca7a7bb753b76b2386d4e0689c2b7aa/TeamCode/src/main/kotlin/com/hamosad/lib/commands/CommandScheduler.kt#L34-L115).
- Uses a field-relative transform and chassis-to-wheel kinematics. [Mecanum controller](https://github.com/Hamosad1657/Decode2026/blob/dc40d2f16ca7a7bb753b76b2386d4e0689c2b7aa/TeamCode/src/main/kotlin/org/firstinspires/ftc/teamcode/subsystems/mecanum/MecanumSubsystem.kt#L85-L126).

## Unattributed DECODE archive

DECODE archived code; no competition-result attribution. Useful negative examples.

FTC SDK 11.0.0 and Pedro FTC 2.1.0. [Repository](https://github.com/kleongf/FTC_Decode) · [Commit `6aa84a87eaa09c862eb707c4f604191bbcedb1d1`](https://github.com/kleongf/FTC_Decode/commit/6aa84a87eaa09c862eb707c4f604191bbcedb1d1) · [SDK dependency file](https://github.com/kleongf/FTC_Decode/blob/6aa84a87eaa09c862eb707c4f604191bbcedb1d1/build.dependencies.gradle).

- Clears caches, copies previous shooter speed to turret, runs subsystem updates before command FSMs. [Robot loop ordering](https://github.com/kleongf/FTC_Decode/blob/6aa84a87eaa09c862eb707c4f604191bbcedb1d1/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/decode2026/CurrentRobot.java#L115-L127).
- Proportional torque proxy plus back-EMF and feedforward. The boost condition comparing signum to 300 cannot trigger. OFF branch does not write zero here. [Torque-based flywheel](https://github.com/kleongf/FTC_Decode/blob/6aa84a87eaa09c862eb707c4f604191bbcedb1d1/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/decode2026/subsystems/TorqueShooter.java#L35-L114).
- Bounded timed state with latch events. Exit retains the selected intake mode. [Timed latch and feed](https://github.com/kleongf/FTC_Decode/blob/6aa84a87eaa09c862eb707c4f604191bbcedb1d1/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/decode2026/commands/ShootCommand.java#L15-L30).
- Full configurable power below target, zero otherwise. This file does not prove its use in the primary shooter. [Pure bang-bang utility](https://github.com/kleongf/FTC_Decode/blob/6aa84a87eaa09c862eb707c4f604191bbcedb1d1/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/util/controllers/BangBangController.java#L3-L17).

## SDK velocity-control DECODE example

DECODE archive. No performance or event attribution claimed.

FTC SDK 11.0.0 and Pedro FTC 2.0.4. [Repository](https://github.com/Emerald12tm/FTC-Decode-2025-2026) · [Commit `3f072c7573c65f1cc6af3ad4238b0434211e2d03`](https://github.com/Emerald12tm/FTC-Decode-2025-2026/commit/3f072c7573c65f1cc6af3ad4238b0434211e2d03) · [SDK dependency file](https://github.com/Emerald12tm/FTC-Decode-2025-2026/blob/3f072c7573c65f1cc6af3ad4238b0434211e2d03/build.dependencies.gradle).

- RUN_USING_ENCODER, configured P/F with zero I/D and ticks/s setVelocity. Host polls speed, opens for a bounded timer, and sends zero on stop. Safety and shot event coverage depend on the sequence. [Flywheel and bounded feed sequence](https://github.com/Emerald12tm/FTC-Decode-2025-2026/blob/3f072c7573c65f1cc6af3ad4238b0434211e2d03/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/mechanisms/Flywheel.java#L61-L135).
- A dedicated live tuning entry point uses SDK motor PIDF. No measured tuning traces are published in the referenced source. [Flywheel tuning OpMode](https://github.com/Emerald12tm/FTC-Decode-2025-2026/blob/3f072c7573c65f1cc6af3ad4238b0434211e2d03/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/tests/FlywheelPidfTuner.java#L53-L83).

## Public ARASAKA-named BIOBUZZ reference

Adjacent-season source, separately found. FIRST identifies ARASAKA #36740, but ownership, deployment and relationship to the exact whynospy snapshot are unconfirmed. [FIRST results](https://ftc-events.firstinspires.org/2026/team/36740).

FTC SDK 12.0.0. [Repository](https://github.com/NOOUBY-DEV/ARASAKA_FTC) · [Commit `900b05ca17c79d04e89e4f7b7f0f94793f292ad6`](https://github.com/NOOUBY-DEV/ARASAKA_FTC/commit/900b05ca17c79d04e89e4f7b7f0f94793f292ad6) · [SDK dependency file](https://github.com/NOOUBY-DEV/ARASAKA_FTC/blob/900b05ca17c79d04e89e4f7b7f0f94793f292ad6/build.dependencies.gradle).

- Configures SDK RUN_USING_ENCODER for the shooter. [Shooter mode and initialization](https://github.com/NOOUBY-DEV/ARASAKA_FTC/blob/900b05ca17c79d04e89e4f7b7f0f94793f292ad6/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/teleops/jacky_v1.java#L66-L104).
- Times bounded shoot mode and feeds on a single measured ticks/s tolerance. Outside the mode it sends loader and shooter zero. No custom velocity coefficients are written in this path. [Timed shoot mode and loader](https://github.com/NOOUBY-DEV/ARASAKA_FTC/blob/900b05ca17c79d04e89e4f7b7f0f94793f292ad6/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/teleops/jacky_v1.java#L195-L238).

## Robo Eclipse #11138

DECODE Premier snapshot. FIRST verifies 7th of 48, alliance captain and third-place Control Award at the Canadian Rockies Premier Event, and a Control Award at Washington Championship. [FIRST results](https://ftc-events.firstinspires.org/2025/team/11138).

FTC SDK 11.1.0, Pedro FTC 2.1.2 and Ivy 1.0.0 as declared. [Repository](https://github.com/FTC11138/Decode-Premier-Ivy) · [Commit `8a7f7f0a208896985beb470ad9ec840162b3f999`](https://github.com/FTC11138/Decode-Premier-Ivy/commit/8a7f7f0a208896985beb470ad9ec840162b3f999) · [Dependencies](https://github.com/FTC11138/Decode-Premier-Ivy/blob/8a7f7f0a208896985beb470ad9ec840162b3f999/build.dependencies.gradle#L9-L23).

- The flywheel owner implements host PIDF with static and velocity feedforward, one bottom encoder, shared raw duty and an Ivy periodic command. Readiness checks the servo position returned by the SDK, which does not independently measure hood angle. [Law and readiness](https://github.com/FTC11138/Decode-Premier-Ivy/blob/8a7f7f0a208896985beb470ad9ec840162b3f999/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/subsystems/Shooter.java#L108-L149), [active call](https://github.com/FTC11138/Decode-Premier-Ivy/blob/8a7f7f0a208896985beb470ad9ec840162b3f999/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/subsystems/Shooter.java#L170-L207).
- Field x/y tables supply speed and hood by bilinear interpolation. Input coordinates are clamped. This is a verified team application of a different empirical model from a one-dimensional distance LUT. [WaveLength](https://github.com/FTC11138/Decode-Premier-Ivy/blob/8a7f7f0a208896985beb470ad9ec840162b3f999/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/math/WaveLength.java#L58-L158).
- The spindexer uses motor-current thresholds and dwell timers for different jam conditions. The code explicitly invokes direct intake recovery so a reserved motor does not block the response. This makes cooperative safety arbitration and one actuator writer especially important. [Spindexer](https://github.com/FTC11138/Decode-Premier-Ivy/blob/8a7f7f0a208896985beb470ad9ec840162b3f999/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/subsystems/Spindexer.java#L514-L623).
- Vision fusion gates and bounds pose corrections; auto races follower actions against a wait timeout. A cooperative timeout needs a safe path-end contract. [Pose correction](https://github.com/FTC11138/Decode-Premier-Ivy/blob/8a7f7f0a208896985beb470ad9ec840162b3f999/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/math/LLPoseResetter.java#L65-L146), [Auto timeout](https://github.com/FTC11138/Decode-Premier-Ivy/blob/8a7f7f0a208896985beb470ad9ec840162b3f999/TeamCode/src/main/java/org/firstinspires/ftc/teamcode/opmode/AutoCloseNoGateFallBack.java#L150-L164).

## Scope of the strongest examples

KIROSHI's progress-triggering action, BAYI RONG ZHEN's separate flywheel modes, Tech Tigers' control and targeting, and MLP's longitudinal evolution show different strategies on strong robots. The team results support the selection of examples, while the code supports the individual mechanism claims. The official DECODE champion alliance was Exodus #30030, Velocity #21087 and OverClucked Bots #11228. No reviewed public repository was confirmed as the Worlds match build for that alliance. [FIRST Championship report](https://www.firstinspires.org/community-blog/congratulations-to-our-decode-first-championship-teams).
