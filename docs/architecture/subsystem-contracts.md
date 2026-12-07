# Subsystem contracts

These contracts describe the target system. The current implementation uses one OpMode-scoped session, typed per-tick intents, explicit sample times and validated physical port ownership. Configuration is identified by the reviewed manifest ID in logs. Aim, intake, vision and a hardware-backed transfer require confirmed hardware and remain extension points.

| Subsystem | Exclusive ownership | Inputs and outputs | Safe response |
| --- | --- | --- | --- |
| Drive | Drive motors, path adapter if delegated | Chassis intent in explicit frame, pose and yaw quality → normalized wheel demand and tracking outcome | Zero drive on stop, conflicting intent or failed critical drive I/O. Robot-centric TeleOp allowed after driver acknowledgement of localization loss |
| Localizer | Odometry and pose publication, no motor writes | Wheel/pod counts, IMU, optional accepted vision → timestamped pose, velocity and quality | Invalidate, stop pose-dependent actions and preserve raw samples |
| Shooter | Flywheel motors and motor mode | Speed target identity, signed per-motor measurements and voltage → velocity status, saturation and actuator demand | Zero on stop and hard fault. Unverified/stale data invalidate readiness |
| Aim | Installed hood/turret actuators and limits | Target and quality, limit/angle feedback → feasible aim and settling status | Inhibit at unknown limits or invalid request. Use bounded hold or neutral as validated for the mechanism |
| Transfer | Gate, indexer, feeder and their detection inputs | Single-feed or bounded clear request → gate/feeder drive, piece/time event, outcome | Gate closed and feeder off. Jam recovery reopens nothing without a fresh request and valid permit |
| Intake | Pickup actuator and its sensors | Driver/auto request and transfer reserve status → bounded pickup/reject and inventory evidence | Stop or validated neutral. Coordinator arbitrates shared game-piece flow |
| Vision | Vision configuration and a bounded result mailbox | Capture metadata and camera result → timed detections, health | Drop malformed, old and out-of-order results. Late generation data are ignored |
| Coordinator | Intent arbitration for a shoot transaction, no direct I/O | Operator intent, match clock and current statuses → multi-resource request and outcome | Revoke permit and resources together, invalidate pending events, request safe outputs |

Only adapters hold SDK handles. Each port maps to one writer and one sensor access policy. Commands own logical resources, never device handles. A composite action reserves the union of requirements before starting. Parallel steps with overlapping exclusive requirements are rejected before any output. Finish and cancellation are idempotent. Stop bypasses regular intent scheduling and write caches, and handoff cannot resume old requests. Telemetry cannot perform new hardware reads.

Use device and frame units at boundaries. Recommended internal units are SI, radians CCW, and signed encoder ticks for raw data. Report flywheel RPM for operators, wheel radians per second for modeling and encoder ticks/s for SDK integration. Maintain an explicit conversion using encoder shaft CPR and shaft ratio.
