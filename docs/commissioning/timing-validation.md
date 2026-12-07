# Timing validation

## Instrumentation audit

The clock is `System.nanoTime()` through [Clock](../../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/Clock.java). `Robot.tick` calculates start-to-start period independently of work duration. The period associated with row i is `start[i] - start[i-1]`, equivalent to the following-interval definition shifted one row. The first period is missing. Work is `workEnd[i] - start[i]`, including rate-limited telemetry and trace snapshot work when invoked. The final timing-field copy and profiler bookkeeping follow that boundary and are outside the measured work. Idle outside `tick` contributes to period. [Robot](../../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/Robot.java#L98-L167).

Capture cache, hardware read, localization, commands, compute, write, log and telemetry. Disabled or unexecuted phases use `-1`; measured zero can occur at clock resolution. Duration and overrun fields are finalized on an existing row after work. An exception or stop before recording can have profiler counters without a raw row. The protected window holds 512 ticks in match code. It sorts only during telemetry reporting/export using preallocated scratch and nearest-rank percentiles. Means and sample SD use Welford accumulation over the rolling window. The work and period miss counts and their combined longest streak persist over the run. CSV capacity is separately bounded and reports overflow. [LoopProfiler](../../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/diagnostics/LoopProfiler.java) · [RunTrace](../../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/diagnostics/RunTrace.java).

## Cache audit

| Path | Owner and behavior |
| --- | --- |
| INIT | `FtcHardware.initialize` calls `LynxCache.start` once after hardware-map checks and safe requests. `LynxCache` saves each hub's prior mode, explicitly clears once and sets the selected mode. Default is AUTO. |
| INIT loop and active read | `Robot` calls `FtcHardware.beginCycle` once before the snapshot. In MANUAL exactly one explicit clear per hub is issued per sampled tick. AUTO/OFF issue zero TeamCode clears per tick. A tick rejected before reading makes zero clears. AUTO renews the SDK cache when eligible getters are repeated according to the SDK. |
| Shutdown | `FtcHardware.close` makes a safe-output attempt and invokes `LynxCache.restore` to clear and restore saved modes on initialized hubs. |
| Outside the active snapshot | One standalone H0 OpMode reads its selected motor at reporting cadence and reads its voltage sensor directly. It has no custom bulk mode or explicit clears. Port lookups/connection reporting and configuration occur during INIT. Diagnostic telemetry in normal RobotSession uses stored samples. |
| Pinpoint and other non-motor data | One SDK Pinpoint `update()` in the localization phase, via I²C, distinct from the Lynx motor bulk snapshot. Pinpoint status and coordinates are then queried from that driver. Voltage, any adapter sensor reads, and SDK internal transactions do not establish a simultaneous capture epoch. |
| Other code | No linked production follower is present. `TransferFactory` is null; future adapters require a fresh I/O and cache audit. FIRST's `ConceptMotorBulkRead` sample has independent AUTO/MANUAL setup and a MANUAL clear in its own loop, and is annotated `@Disabled`. |

Source paths are [LynxCache](../../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/hardware/LynxCache.java#L20-L46), [FtcHardware](../../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/hardware/FtcHardware.java#L88-L187), [FIRST SDK bulk-read sample](../../FtcRobotController/src/main/java/org/firstinspires/ftc/robotcontroller/external/samples/ConceptMotorBulkRead.java#L148-L204) and [11.1 Lynx API](https://javadoc.io/static/org.firstinspires.ftc/Hardware/11.1.0/com/qualcomm/hardware/lynx/LynxModule.BulkCachingMode.html).

## Physical test matrix

PREPARED, not executed. Hold robot fixture, software revision, hub topology, battery block, workload and initial state constant. Run paired and alternated AUTO/MANUAL in each comparable profile, changing only `RobotSetup.CACHE_MODE`. Check sensor plausibility and epoch behavior on both. Preserve resets, missing data and faults. Use OFF as an optional diagnostic. Determine the trial duration by a pilot that includes thermal, scheduler and telemetry variation; use multiple whole runs long enough for repeated tail events. 120 s per profile is a **PROPOSED planning duration** from the prior benchmark plan. No universal loop rate is imposed.

| Profile | Compared workload |
| --- | --- |
| BASELINE | Passive loop, phase measurement, telemetry disabled and no raw logging. Retain exported timing counters and rolling summary. Take independent battery reading if no voltage sensor is bound. |
| + logging | Same acquisition load, add raw trace. Compare drop counts and logger work. |
| + telemetry | Same finite snapshot, add nominal Driver Station reporting at its documented period. |
| + Pinpoint | Same load plus stationary, then repeatable pose acquisition. Keep motion stopped in passive electrical comparisons. |
| + drivetrain sensors | Add the confirmed read-only positions and velocities used in the test. |
| + shooter sensing | Add confirmed flywheel encoder and rail reads, initially passive. |
| Full match instrumentation | Use a safe competition-equivalent script under separate physical authorization. Include voltage sag, battery and operator configuration records. |

For full-run per-row comparisons use matched traces with capacity selected from the pilot. Preserve a run with overflow as truncated and report retained sample coverage. Keep no-raw BASELINE for true logger-off comparison and a separate raw-enabled baseline for complete phase distributions. Analyze matched windows with equal instrumentation settings. Do not extrapolate short rolling-window tails to all discarded ticks.

Report raw `start_ns`, `tick`, `period_ns`, `work_ns`, `read_ns`, `localize_ns`, `commands_ns`, `compute_ns`, `write_ns`, `telemetry_ns`, `logging_ns`, `bus_V`, header `cache` and `overrun`. Divide nanoseconds by 1,000 to report µs. Count valid rows per metric, sort nonmissing samples, use index `ceil(p × n)-1` for percentile p, and report max, arithmetic mean, sample SD, overrun count and longest consecutive overrun streak. Keep first period and unavailable voltage explicit. Define the comparison deadline in the run manifest. Current software values are **PROPOSED diagnostic thresholds**, not physically qualified. Explain severe stalls by phase and relate any later quantitative gate to measured control or mechanism behavior.
