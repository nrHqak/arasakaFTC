# ARASAKA FTC engineering instructions

## Scope and language

- The P0/P1 software foundation is authorized. Bind hardware and enable modes only after their physical configuration is verified. Put changes to controller selection or production strategy through the applicable experiment gates. Remote pushes and robot deployment require explicit authorization.
- Read [the project summary](docs/research/00-executive-summary.md), [system design](docs/architecture/system-design.md), [decisions](docs/adr/README.md) and [roadmap](docs/research/12-implementation-roadmap.md) before changing behavior or extending the design.
- Use English for documentation, code identifiers and technical specifications. Preserve existing work and keep changes scoped.

## Control invariants

- Assign each physical actuator one writer in the active OpMode. Control code consumes timestamped snapshots and emits bounded intents. Use monotonic time and explicit units, frame conventions, mode generation and data validity.
- Keep all SDK hardware I/O on the owning loop. Clear each MANUAL Lynx cache once before its reads. Telemetry and logging use snapshots with bounded queues and visible drops. Worker threads publish data only.
- Provide bounded init/homing, deadlines, cancellation, and a validated safe state for each actuator and transition. Stop bypasses output caches. Report partial hardware failures and prove behavior with an independent measurement.
- Keep formulas testable and use physical characterization for limits, encoder ratios, gains, feedforward, thresholds and lookup tables. Use the simplest measured solution. The final shooter law requires comparative tests with the mechanically integrated transfer under loaded and match conditions.

## Evidence and verification

- Identify reproducible source with repository, commit, file/lines and season. Keep source observations, documented facts, measured results, inferences, hypotheses, proposed targets and pending hardware decisions distinct. Competition placement does not establish controller causality.
- Use [experiments](README.md#experiments) and [metric definitions](docs/metrics/metric-definitions.md). Record software, configuration, robot revision, battery and fixtures, sample counts, failure denominators and uncertainty. Never invent results or transfer uncharacterized parameters between robots.
- Test normal entry points, failures, stale data, resource conflicts, stop and mode transitions. For implementation work verify software behavior with the appropriate unit/replay tests and verify device-dependent claims with HIL or field measurements. If hardware or source access is unavailable, record what was and was not verified.
