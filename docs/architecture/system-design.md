# System design

Use one OpMode-owned Java composition root, one cooperative control loop, explicit subsystem ownership and bounded state machines. The accepted scope is the interfaces and invariants below. Physical configuration, libraries and match strategies are gated in the [decision records](../adr/README.md).

```mermaid
flowchart TD
    SDK[FTC OpMode lifecycle] --> Root[OpMode composition root]
    Root --> Loop[Robot loop]
    Loop --> IO[Hardware adapters]
    IO --> Hubs[REV hubs and sensors]
    IO --> Snapshot[Timestamped input snapshot]
    Snapshot --> Pose[Localizer]
    Snapshot --> Policy[TeleOp or autonomous coordinator]
    Pose --> Policy
    Policy --> Intent[Resource arbitration and intents]
    Intent --> Control[Subsystem controllers and optional path adapter]
    Snapshot --> Control
    Pose --> Control
    Control --> Output[Owner output frames]
    Output --> Safety[Safety validation and output commit]
    Safety --> IO
    Loop --> Ring[Bounded log buffer]
    Vision[Optional camera producer] --> Mailbox[Latest result mailbox]
    Mailbox --> Snapshot
```

Dependencies point inward from SDK adapters to typed interfaces. The diagram shows data flow. The SDK, hardware map, telemetry clients and third-party follower types stay at the boundaries. A library that performs internal reads or writes can own the complete DRIVE pipeline as an isolated, instrumented phase if its API cannot consume snapshots or return desired motor outputs. In that mode the generic drive committer never writes those devices, and the adapter implements cancel, zero and fault handling.

## Java layout

| Under `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/` | Responsibility |
| --- | --- |
| `opmodes/` | FTC entry points, input snapshots and build/run lifecycle |
| `core/` | Monotonic clock, phased loop, composition and mode intents |
| `hardware/`, `config/` | SDK boundaries, Lynx cache ownership, physical ports and reviewed configuration |
| `localization/`, `subsystems/` | Pose and kinematics, flywheel candidates, readiness and transfer contract |
| `commands/`, `targeting/` | Shoot transaction, autonomous action composition and calibrated stationary table |
| `diagnostics/`, `TeamCode/src/test/java/` (module-level tests) | Bounded profiling and traces, bench sequences, deterministic unit verification |

The implemented drive owner uses FTC SDK raw power and SDK Pinpoint acquisition. Pedro 3 consumes a read-only view of the Pinpoint snapshot and publishes one bounded drive intent in the autonomous action frame. The existing stop check and drive committer apply the output. Mechanism binding and game route construction require a reviewed local build configuration. The [implementation guide](../implementation.md) lists the entry points and physical prerequisites.

## Lifecycle and recovery

1. **Init:** construct and validate exclusive port assignments and required hardware. Establish closed gate, neutral drive, feeder stopped and shooter zero. Optional devices publish unavailable status. Required failures inhibit start. Calibrate localization and home mechanisms nonblockingly with position limits, a timeout and stop polling.
2. **Init loop:** publish health and calibration progress. Competition feed and travel are disarmed. Motion specifically required for homing passes the same output gates with reduced bounds.
3. **Start:** latch alliance, strategy and configuration identity. Zero session clocks and invalidate old commands, readiness timers, cached outputs and late worker results. Recheck health before enabling outputs.
4. **Active:** the loop owns writes. The teleop policy or autonomous FSM sends expiring intents each generation. Driver override cancels automated motion before manual drive receives the resource.
5. **Fault:** inhibit invalid owners and dependent actions first. Any actuator-write failure can create partial application. Attempt zero or another validated safe output on all affected ports independently, latch the fault and record which writes failed. A monitor in the same loop can detect an overrun only when execution returns. Measure watchdog and physical stop behavior on the actual SDK/hub configuration.
6. **Stop:** reject new intents, invalidate the session, request path cancel, force safe writes with write caching bypassed, close peripherals and finish logging best effort. A log flush cannot delay safe outputs.
7. **OpMode transition:** construct a new session. Transfer only versioned pose, frame, alliance, acquisition time, quality and generation from auto to teleop. Invalid, mismatched or stale handoffs use the explicit driver recovery procedure. No actuator demand, scheduler state or pending feed travels with pose.

Use the [loop timeline](control-loop.md), [subsystem contracts](subsystem-contracts.md) and [state maps](state-machines.md) to review future implementation changes.
