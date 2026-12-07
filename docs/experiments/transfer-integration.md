# Transfer integration and event protocol

**Fixture.** Install a beam at transfer entry and another at the reference muzzle plane where practical. Debounce each on distinct timestamped samples. Record leading and trailing edges. Use a shared-clock trigger or synchronized high-speed video to calibrate detection relative to piece exit. If the exit beam is downstream, measure and document transit delay. Declare whether exit RPM is interpolated, nearest fresh sample, or missing.

## Run sequence

1. Enter lot, dimensions/condition, fixture alignment, compression setting, transfer command and physical speed, inventory, mechanical revision, environmental and battery state. Immobilize the robot for Stage B. Initialize the piece count and confirm clear sensors.
2. Assign monotonic shot IDs. Log requested feed, applied gate and feeder timings, first entry, first matching exit and score. Match by order within a preregistered transit window. Separate detection uncertainty, no-entry, double-feed, missed exit and confirmed jam. Validate detector error with manually labelled video before using it as the scoring oracle.
3. First run isolated feeds and long inter-shot periods to measure feed latency and natural recovery. Characterize a fixed-rate burst with constant feed schedule. Compare recovery-gated and predictive/continuous policies in separate tests after controller screening. Ramp rate gradually and include empty request, blocked path, worn piece and cancelled feed scenarios.
4. Calculate `RPM_pre` from a prespecified valid sample window preceding entry onto the flywheel. Find `RPM_min` in the post-contact observation window ending before the next contact. Recovery starts at the reference piece exit time and ends at the first stable in-band window. If the next shot arrives first, right-censor recovery at that time. For a missing exit report failure and mark event-dependent measurements missing. Record the number and reasons for censoring.
5. Retain a matched video sample with feed/exit events, report score by batch and measurable safe release-speed envelope. A stalled piece must produce a safe stop, limited clear where approved, and a latched fault if the next confirmation fails. Plan real failure injection only under bench fixture limits.

Use [metric definitions](../metrics/metric-definitions.md) and [acceptance criteria](../metrics/acceptance-criteria.md). Planned tolerance, retry duration and voltage limits depend on physical characterization.
