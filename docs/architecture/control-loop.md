# Control-loop contract

The `ArasakaOpMode` control thread owns robot I/O through `Robot`, `RobotSession` and `FtcHardware`. An FTC Android Control Hub is a soft real-time environment. Record timing faults and design exit paths around them.

| Order | Work | Required output |
| --- | --- | --- |
| 1 | Capture monotonic tick start, mode generation, gamepad snapshot, stop state and previous loop interval | One context per tick |
| 2 | Clear each MANUAL Lynx cache once. Read fast sensors in fixed hub order. Poll slower devices when due. Consume at most one vision result | Immutable logical input frame with acquisition bounds, sequence, age and health |
| 3 | Update localization from the new frame. Apply a bounded vision correction only if enabled and validated | Pose, timestamp, quality and applied correction event |
| 4 | Evaluate cancellations, driver edges, autonomous guards and resource arbitration | One current, expiring intent per resource |
| 5 | Step active subsystem controllers once. Compute readiness from current samples and matching target identity. Authorize feed only after reevaluation | One requested output per actuator and one status per subsystem |
| 6 | Recheck stop and safety gates. Commit outputs in fixed order. Use immediate safe writes for inhibited resources | Requested versus applied output, fault and hardware-call timestamps |
| 7 | Record phase durations in the bounded buffer. Publish decimated telemetry if due. Yield to the normal SDK lifecycle | Loop stats and drop counters |

A feeding cycle can request spin-up and aiming before control. Its final feed permit is gated by same-generation readiness from phase 5. Cancellation and fault win if they arrive in the same tick as a feed request. If a follower owns internal I/O, benchmark its full block and explicitly record the age of the pose supplied to dependent decisions. Defer feeding if the required pose or aim data cannot be confirmed fresh.

## Timing, freshness and write semantics

- Use `System.nanoTime()` for elapsed time. Store times relative to session start as longs. A configured deadline is relative to scheduled release for paced mode and to tick start for unpaced processing. Keep processing span and start-to-start interval distinct. Choose pacing after the benchmark.
- Give feedback state its own sample sequence and use its sample-to-sample `dt`. Reusing an older value leaves derivative and integral unchanged. Invalid or abnormally spaced samples reinitialize derivative and inhibit risky motion per subsystem contract. Avoid substituting a fictitious interval.
- Distinguish device capture time from host read time. If capture time is unavailable use host read bounds, explicitly tag age as a lower bound or unknown, and characterize internal sensor delay separately. Carry cache epoch and host acquisition intervals per device.
- Read telemetry exclusively from snapshots. Use a bounded nonblocking logging contract and make dropped records visible. A vision or file worker may publish results via a bounded handoff. It may never acquire hardware ownership or block the control loop.
- Prefer direct output commits before write suppression. Any later suppression uses the last successfully applied value, bounded refresh and force-write on stop, mode changes, device reinit and fault. Always send a safe zero or validated safe position even if the numeric change is below the tolerance.
- No sleeps, polling waits, network I/O, synchronous file flush or unbounded allocation in active callbacks. A state-machine WAIT polls its condition once per tick and owns a deadline.

In the current implementation, a first active sample establishes timing with outputs inhibited. A nonpositive or oversized subsequent period latches a runtime fault. A second bound checks elapsed work before writes. SDK I/O can block, so the same thread can only stop a stuck call after it returns or the SDK signals stop. Profiling uses a rolling window, and elapsed work is recorded after telemetry.

See [benchmark protocol](../experiments/benchmark-plan.md) and [metrics](../metrics/metric-definitions.md).
