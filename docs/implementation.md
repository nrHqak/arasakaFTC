# Implementation and bench operation

## Build and provenance

The Edgerunner integration starts from `v0.1.0-pre-hardware`. It updates the vendor Robot Controller sources and uses FTC SDK artifacts **12.0.0**, AGP **8.13.2**, Gradle **9.1.0** with its official distribution SHA-256, JDK **17**, Java **8** source and target, Android compile API **34**, minimum API **24** and target API **28**. Install Android SDK Platform 34 and Build Tools 35.0.0 and set `ANDROID_HOME` or configure the SDK in Android Studio. JUnit **4.13.2** is the test dependency. The upstream controller embeds a build timestamp, so rebuilds may produce different APK bytes. [FTC release](https://github.com/FIRST-Tech-Challenge/FtcRobotController/releases/tag/v12.0) · [Pinned Quickstart](https://github.com/Pedro-Pathing/Quickstart/tree/v3.0.2) · [Migration evidence](cad/integration-verification.md)

Android Gradle Plugin creates a local debug keystore on the first debug build. Release builds use the same local key by default. To override release signing, set `APK_SIGNING_STORE_FILE`, `APK_SIGNING_KEY_ALIAS`, `APK_SIGNING_KEY_PASSWORD` and `APK_SIGNING_STORE_PASSWORD` outside the repository. Updating an installed APK requires the same signing key as the installed version.

From the project root run:

```sh
./gradlew clean :TeamCode:assembleDebug :TeamCode:testDebugUnitTest :TeamCode:assembleRelease
python3 -m unittest discover -s tools
```

The trace analyzer uses Python 3.9 or later. The APK is under `TeamCode/build/outputs/apk/debug/`. The Gradle unit-test report is under `TeamCode/build/reports/tests/testDebugUnitTest/`. Software checks exercise deterministic fake hardware and clocks. Use the matching RC/DS versions and a real hub/robot for capability, wiring and electronic stop checks.

## Hardware manifest and OpModes

Edit [RobotSetup.java](../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/config/RobotSetup.java) only with the signed-off physical configuration. Give the run a manifest ID that identifies settings, mechanical revision, battery block and payload. Keep the Git revision or the exact workspace diff, APK hash, DS/RC and hub firmware/OS versions alongside exported runs. There are no robot-specific values in the checked-in manifest.

| Capability | Inputs needed |
| --- | --- |
| Mecanum | Four exact SDK configuration names and distinct motor ports, motor directions in canonical frames, safe zero-power behavior, validated duty cap, joystick deadband and optional heading gains. Positive forward, left and CCW define the robot frame. |
| Pinpoint | Actual hardware name, signed pod directions, offsets in mm in the vendor convention, measured encoder ticks/mm, sample-use age limit and a stationary calibration. An optional localization reset requires a surveyed reference pose. |
| Shooter | Distinct ports, measured coupling and sign evidence, matched verified zero behavior, signed decoded ticks per encoder turn, encoder turns per wheel turn, safe power/velocity/voltage limits, voltage source and fitted gains. The coupled pair uses the same raw duty on both motors with one lead encoder. SDK PIDF is restricted to the separate validated single-motor fixture. |
| Transfer and scoring | Confirmed safe output and actual actuator/sensor design. Implement `Transfer` and claim each actuator via `FtcHardware.Ports` before enabling. Validate occupancy/exit semantics, time bounds and explicit clear support. Provide a verified scoring sensor/event if available. |
| Auto and pathing | H0/D0 IDs, AutoTune evidence and a reviewed Foresight profile, surveyed origin and start alignment, path constraints, endpoint tolerances and park reserve. Compose a reviewed route and park via `AutoIntents.followPedro` in `RobotSetup.autonomous`. |

Each OpMode keeps actuator I/O on its owner thread. The H0 single-device tool has a separate lifecycle from the main robot loop.

| OpMode | Operation |
| --- | --- |
| ARASAKA TeleOp | Left stick translates and right stick X turns. X toggles field-centric drive. Field mode produces zero drive when pose is unavailable; X acknowledges return to robot-centric operation. Heading hold uses the configured gain. Holding both bumpers and making a fresh A press requests one configured shooting burst when the transfer and shooter are validated. |
| ARASAKA Autonomous | With the stock manifest it idles safely. The configured `AutoPlan` owns deadlines, cancellation, disjoint parallel resources and the global fallback reserve. Case-specific actions must provide validated physical constraints and issue same-tick intents through `AutoIntents`. |
| ARASAKA Loop Benchmark | Passive benchmark with normal cache handling. Add exact `BENCH_ENCODERS` for paired position/velocity getters. Control AUTO, MANUAL or OFF, profiling, telemetry and tracing independently through the configuration. Repeat runs with the same sensors, workload and battery conditions. |
| ARASAKA H0 Commissioning | One manifest-bound motor or positional servo. Explicit A rearming after START plus both bumpers, a reviewed temporary command envelope and bounded jog. See the [commissioning procedure](commissioning/commissioning-procedure.md). |
| ARASAKA Localization | Push/turn and inspect Pinpoint data, with drive disabled. D-pad down applies a configured surveyed reference through the write boundary. |
| ARASAKA Pedro Diagnostic | Debug APK only. Displays nominal CAD and measured Pinpoint data when available. A configured H0/D0/tuning profile and separate fixture approval, bounded path, timeout and reduced duty fraction are required for motion. Hold both bumpers and press A after START. Releasing either bumper cancels the single-use run. The flywheel and transfer are absent from this session. |
| ARASAKA Isolated Shooter | Run a reviewed open-loop duty sweep or velocity step plan. Select the candidate before app build/init. A release and fresh press after start plus both bumpers explicitly arms one run. Releasing either bumper cancels that run. Validate the fixture and limits before use. |
| ARASAKA Integrated Shooter | An explicit fresh A press while holding both bumpers arms a configured burst. Transfer remains inhibited until readiness and inventory pass. Releasing either bumper cancels. Timeout, ambiguous exit, unrouted output or mechanism fault yields safe outputs. |

### Pedro 3 runtime

`FtcHardware` acquires Pinpoint once per loop and reads position and field-relative velocity from the same SDK register set. `PedroFollower` converts metres and m/s to inches and in/s. Heading and angular velocity remain CCW radians and rad/s. Routes use the frame established by stationary Pinpoint initialization. Physically align the robot to the surveyed start mark before initialization, validate zero and signs, and compose paths in that frame. Pedro consumes a read-only snapshot and returns a robot-relative intent. The existing mecanum mixer and `FtcHardware.write` apply the duty ceiling and motor directions after the stop check.

`AutoPlan` owns timeouts, DRIVE exclusivity, marker resources and the zero-output handoff into the reserved park. The adapter uses FOLLOW to HOLD transition and independently tests endpoint position, wrapped heading and both rates before returning success. It rejects repeated, stale or invalid samples. An acquisition that expires before commit faults to safe outputs. Logged `PEDRO` duration measures the follower update as a subset of COMMANDS.

Use the stock **AutoTune 1.0.1** procedures in a separate, attended Quickstart bench project to commission Pinpoint, the drivetrain and Foresight, then transfer the reviewed settings to this repository. The ARASAKA debug diagnostic exercises the resulting settings through the audited loop. The match build omits AutoTune and its network services. [Official AutoTune procedures](https://pedropathing.com/docs/pathing/tuning)

## Control and safety decisions

- Host velocity units are wheel rad/s. Encoder conversion is `ticks/s = sign × ω × CPR × encoder_turns_per_wheel_turn / (2π)`. Driver telemetry converts to RPM. Motor directions, sensor signs and measured conversions need independent HIL validation.
- A controller remains fixed for an OpMode. **A** sends a bounded ticks/s target to SDK RUN_USING_ENCODER with explicit PIDF on a single-motor fixture. The Lynx velocity command carries a speed target and exposes neither the internal feedback rate nor equivalent saturation telemetry. **B** computes `V=kP(r−y)+kS sign(r)+kV r`. **C** adds integral voltage with headroom limiting, unwinding, limit and reset. **D** alternates bounded maximum duty and a P/PI hold law, with separate enter/exit error thresholds and a minimum dwell before re-entering boost. Host duty is `clip(V, 0, Vbus×maxDuty)/Vbus` and is sent to both verified coupled motors. The reusable PID supports derivative on a filtered measurement and a reference acceleration FF term. The shooter's step workflow uses zero reference acceleration.
- Safe output allows only one holder per physical actuator. One MANUAL owner clears per hub per read phase; AUTO is the default comparison. Pinpoint performs I²C acquisition in the localization phase, independent of the bulk cache. Host acquisitions and sensor-internal capture have distinct ages. An invalid period or excessive work before write latches a fault. Partial writes get an independent safe attempt for every mapped owner. SDK transaction errors may require a Hub log and independent instrument to detect a failed physical application.
- Readiness is two-sided, target-dependent, hysteretic and based on distinct host acquisitions in a stable window. The optional slope condition has explicit units. The transfer has timed READY-gated and fixed-recovery policies. Switching between policies requires a separate reviewed run. An exit requires a new observed event after the feed command completed on the host. Exit confirmation and scoring have independent evidence. The final shot remains under velocity control through its recovery window.

## Traces and experiment use

An OpMode with tracing enabled saves bounded schema-1 CSV to `FIRST/arasaka-traces` after stop handling, plus timing summaries, configuration ID, mode, candidate, cache, drops and fault metadata. Rows contain requested actuator values and host timestamps. A feed write timestamp records return of the adapter call, while a physical exit is an observation on the mechanism's clock mapping. The launcher SDK candidate marks saturation unknown, and absent scoring events are represented separately from confirmed scores. Phase samples disabled by configuration use a missing sentinel; telemetry duration statistics use invocation samples. Trace capacity and rolling percentile window are bounded. Increase the trace capacity or shorten the run if it overflows, keep those runs with drop counts, and compare profiling off/on separately. Export may be interrupted by controller/process shutdown. Reconcile record count before analysis.

Use `tools/analyze_shooter_trace.py --help` for offline characterization and integration analysis. The tool analyzes pre-registered windows in rad/s and ns/ms, detects stable distinct samples, labels incomplete recoveries and retains failed attempts. Open-loop plateaus report estimated duty × rail voltage and measured speed for offline feedforward fitting. Treat the first target-row acquisition and the feed-write pre-reference as proxies where independent step/entry markers are unavailable. Retain synchronized independent video or beam data and the scored result sheet. [Loop matrix](experiments/benchmark-plan.md) · [Stage A](experiments/shooter-characterization.md) · [Stages B/C](experiments/shooter-controller-comparison.md) · [Transfer integration](experiments/transfer-integration.md) · [Autonomous repeatability](experiments/autonomous-repeatability.md).

## Verification status and remaining gates

The [migration verification](cad/integration-verification.md) records integration evidence. The [commissioning audit](commissioning/code-audit.md#regression-evidence) records pre-hardware baseline evidence. Physical timings, stop response, pin/encoder labeling, actual field pose, shooting success and autonomous completion are unmeasured. Required next gates are G0/G1 on the actual REV topology, G2 isolated characterization, G3 Stage B/C comparison with the integrated transfer, and G4/G5 localization/route validation and fault drills. Movement targeting, vision fusion, adaptive cycles and automatic gain fitting remain conditional P2 work. [Acceptance criteria](metrics/acceptance-criteria.md) · [Open inputs](research/13-open-questions.md).

## File inventory

- SDK baseline and build entry points are in `FtcRobotController/`, `libs/`, `gradle/`, the root Gradle files and wrappers, and `TeamCode/build.gradle`. `LICENSE` is the upstream license.
- New Java sources are in `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/`. The [architecture layout](architecture/system-design.md#java-layout) lists the package groups, and the tables above map the entry points to their uses.
- Tests are in `TeamCode/src/test/java/org/firstinspires/ftc/teamcode/`: `FoundationTest`, `HardwareContractTest`, `ShooterTransferTest` and `AutoPlanTest`. The trace analyzer and its tests are in `tools/`.
- Updated project documentation includes [README](../README.md), [AGENTS](../AGENTS.md), the four [architecture documents](../README.md#architecture) and [decision records](adr/README.md). The DECODE team research and physical experiment plans remain the supporting evidence for the implementation.
