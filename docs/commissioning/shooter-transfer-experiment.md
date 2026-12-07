# Shooter and transfer experiment

Status **NO-GO — physical transfer adapter and repeatable feeding evidence are absent**. Do not arm the integrated OpMode until S0 and S1 are cleared, the actual adapter has a verified SAFE output and the exit sensor and timebase are known. Keep scoring confirmation external unless independently instrumented. An observed exit does not prove a score.

## Setup and run order

1. Record physical configuration, projectile lot/condition, drive pose, supply/battery ID, temperature, hopper fill pattern, sensor calibration, eligible target, selected controller, feed policy and the comparison windows. Verify legal game-piece handling with a secured fixture. Use Stage A fits and thresholds chosen before trial comparison.
2. Verify S1 with low controlled transfer tests in empty, single-piece, normal, interrupted and jam scenarios. Use a spotter and independent shutdown. Inspect source bindings for current sample acquisition, explicitly declared actuator ownership, bounded SAFE and CLEAR behavior and valid monotonic entry/exit times. If exit is unavailable or unreliable, the current integrated FSM cannot establish a confirmed exit and times out; do not report uninterrupted automated scoring.
3. Compare A/B/C/D under matched speed target, supply block, projectile set, feed cadence and run duration. Alternate/balance order within blocks as practical so a controller does not always get the freshest pack. Vary one factor at a time. Preserve failed or interrupted trials, red-flag overflows and inspect SDK/controller mode in each trace.
4. Use verified starts, an explicit arm and the same recording procedure. Include cold and repeated feeds, first-shot sag and recovery from a controlled disturbance. Keep successful scores, exits, jams, misfeeds and censored recovery separate. After integrated evidence meets S2, a recommendation may be evaluated under match-like testing. This protocol does not choose a controller.

## Per attempted feed

| Required field | Raw evidence and calculation |
| --- | --- |
| Controller and target | Trace header candidate and feed-row `target_rad_s`; require the same staged controller configuration within each run. |
| Feed request and host write completion | `event_ns` for FEED_REQUEST and `feed_applied_ns`. The safe timestamp bound is a host SDK-call completion. |
| Detected projectile time | Distinguish measured `entry_ns`, `exit_sensor_ns`, exit counter delta and the FSM's accepted EXIT_DETECTED event from inferred contact time. A sensor event must fall after applied feed and before the original feed deadline. |
| Pre and minimum post-shot velocity | Preregister windows around confirmed contact/exit. Use mean valid pre samples and minimum valid post samples. If only applied feed is available use it as a named proxy. Report measured sample timestamps and incomplete/censored windows. |
| Droop and recovery | Pre velocity minus minimum, plus fractional droop where pre is positive. Carry both recovery timestamp and recovery time from verified exit to the first stable in-band window with distinct samples and a bounded maximum gap. |
| Inter-shot interval | Time between adjacent confirmed exits in the same run, with missing events acknowledged. |
| Battery and saturation | Capture `bus_V` and minimum valid voltage in the preregistered attempt window. Integrate intervals marked saturated and report observation coverage. SDK saturation unavailable. |
| Reliability | Count all arm/feed trials and retain jam, misfeed, cancellation, invalid input, late/rejected exit and timeout. Store failed and successful outcomes even when no event is measurable. Report rates with clearly named denominators; do not drop failed feeds. |
| Score | Use timestamp-correlated external record or a validated scoring sensor. Keep score unavailable when evidence is missing. |

The [trace analyzer](../../tools/analyze_shooter_trace.py) provides initial droop/recovery, interval and outcome estimates. Use raw trace plus the run card for independently correlated confirmed scores, per-attempt rail minima and per-attempt saturation. [Transfer FSM](../../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/commands/ShotSequence.java) · [Gates](go-no-go-gates.md).
