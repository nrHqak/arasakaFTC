# Architecture decision records

Status applies to the current design and implementation decisions. Use Accepted, Proposed, Requires experiment, Deferred or Rejected. When changing a record, preserve the dated rationale and link test evidence, alternatives, trade-offs and superseding record. These records grant no implementation approval.

## ADR-001. Single writer and phased I/O

**Accepted · 2026-12-06.** One OpMode thread owns each actuator via a tested adapter and runs read–compute–write. Safe outputs override intents and write caches. Use explicit resource claims, timestamped snapshots and generation-based cancellation. FTC's bulk read sample and reviewed team data-ordering risks motivate this. The cost is snapshot/adapter plumbing and one synchronous I/O path. Concurrent writers create contested state and share hub locks. Independent vision/logging workers may publish data through bounded handoffs. Revisit after phase trace, fault drills and G0/G1.

## ADR-002. Cooperative FSM and resource arbitration

**Accepted · 2026-12-06.** Start with small subsystem and auto FSMs plus an explicit coordinator. Lifecycle, preemption and timeout postconditions are tested. Consider a scheduler when frequent reusable parallel compositions warrant it. FTCLib, Ivy, Ravonics and Hamosad supply candidate patterns. Blocking callbacks, arbitrary post-cancel outputs and shared actuator requirements are rejected at the contract level. Revisit using route review, replay and resource conflict tests.

## ADR-003. Cache, timing and telemetry policies

**Requires experiment · 2026-12-06.** MANUAL with a single owner and clear-before-read is the leading candidate for controlled phases. AUTO is the comparison baseline and OFF a diagnostic. Use bounded tracing and snapshot-only telemetry immediately in the design, then tune cadences and any cached writes after measuring. A stale input or a missed zero cancels benefit. Apply G0/G1 and the benchmark matrix. Reopen after new device topology, software or major load.

## ADR-004. Velocity controller and loaded shot policy

**Requires experiment · 2026-12-06.** Candidate SDK PIDF, P+FF, PI+FF, or hysteretic boost plus hold. No gains, motor specs, thresholds or final law selected. Measure the real two-motor/encoder geometry and qualify with the finished transfer. Compare measured scoring, throughput, tail recovery, stability and failure rates under the same feed conditions. An advanced controller earns adoption only if matched testing demonstrates practical gain. Timed/continuous feed is a comparison baseline. Proposed production gate uses fresh target-tagged readiness and a bounded piece transaction.

## ADR-005. Preserve pose authority and gate the path library

**Proposed · 2026-12-06.** Preserve an existing qualified localizer. Benchmark Pedro Pathing or Road Runner following the current platform combination with identical pose and paths. Take endpoint success from measured pose/tolerance and drive only through the tested owner. Any replacement requires G4/G5 evidence and an SDK build/device smoke test. Validate holonomic field orientation, update ordering, cancellation and hold behavior before option comparison.

## ADR-006. Minimal autonomous before adaptive or vision-heavy extensions

**Accepted · 2026-12-06.** Require a bounded minimal routine and protected park reserve before optional scoring cycles. Log failure outcomes and measure expected score across repeat runs. Static targeting over a calibrated range is the first design. Continuous pose fusion, moving shots and advanced observer control are **Deferred** until subsystem acceptance and experimental benefit. Unbounded homing, borrowed gains and uncertain actuator writers are **Rejected** as design practices.

## ADR-007. Development-time framework tooling

**Deferred · 2026-12-06.** No Dairy, Sloth, Ivy, FTCLib or dashboard integration has been selected or configured. Reconsider each once a specific benefit is measurable and build/runtime compatibility is verified. If tooling changes deployment or hot-loading, reproduce the exact match build and startup from a known artifact independently. See the [compatibility ledger](../research/01-sources-and-evidence.md#upstream-code-and-compatibility).

## ADR-008. DECODE build and path integration

**Accepted · 2026-12-06.** The implementation brief calls for a DECODE SDK. Initialize from FIRST release v11.1 at `203c2d373765f0c66d121e3ec1cc3a18835f6534`, with wrapper 8.9, AGP 8.7.0 and Java 8 application source under a JDK 17 build. This preserves the vendor build shape and Pinpoint API. No calibrated geometry, existing localizer or path traces came with this workspace. Use the SDK Pinpoint as an optional acquisition boundary and keep the follower behind a timeout and endpoint contract. Pedro Pathing 2.1.2 compiled and packaged with FTC SDK 11.1 in an isolated follower API probe. Promote a pinned path library when geometry, device behavior and HIL evidence support it. This implements ADR-005 as a release gate.

## ADR-009. Shooter actuator contracts and telemetry

**Accepted · 2026-12-06.** Configure a single test candidate before binding the motor mode. SDK PIDF accepts a true speed setpoint and runs on the hub. The host candidates use raw PWM duty and enforce the configured limit after one voltage conversion. SDK velocity mode exposes neither equivalent duty ceilings below full available duty nor internal saturation, so the SDK candidate requires fixture approval for full duty and a single controlled motor. An optional raw follower shares lead duty and needs verified mechanically coupled hardware. Use a bounded primitive trace and shutdown-first CSV export. Fault status and physical events remain distinguishable from host commands. No controller was promoted by ADR-004.

## ADR-010. Runtime timing and cache measurement

**Proposed · 2026-12-06.** AUTO is the checked-in comparison baseline. OFF and MANUAL use the same authoritative cache boundary and are configurable. Bench timing records host acquisitions and provisional deadlines, and leaves phase profiling, telemetry and raw logging independently switchable. The finite-period safety ceiling is separate from the diagnostic miss threshold. Physical traces are required for a production cache strategy or timing claim.

## ADR-011. Edgerunner CAD and Pedro 3 ownership

**Accepted for software integration · 2026-12-07.** FTC SDK 12.0.0 and Pedro Core/REV Hub 3.0.1 supersede ADR-008's dependency choice on the integration branch. Pedro's hardware localizer and drivetrain acquire/write during follower execution. Use the SDK-owned Pinpoint snapshot and a pure intent adapter instead. Preserve STOP, the reviewed zero-power behavior, the path handoff and one wheel-power commit. Confirm endpoint and velocity independently of Pedro's busy flag. The trade-off is maintaining the unit/mixer contract against a pinned library. H0/D0, measured Foresight tuning, physical origin, stop, route and G4/G5 evidence are prerequisites for promotion. Use AutoTune in a separate attended bench session. [Migration evidence](../cad/integration-verification.md)

## ADR-012. Edgerunner shared flywheel command

**Accepted for software integration · 2026-12-07.** The CAD identifies two HD Hex motor assemblies and common shaft evidence. For the installed pair, preserve one lead feedback loop, one voltage-to-duty conversion and two independently safe outputs under the same logical owner. Require distinct ports and reviewed evidence for coupling, signs and zero behavior. Candidate A stays on a separate verified single-motor fixture. Candidates B/C/D retain their experimental status and can run on the commissioned pair. Reopen only with paired current, temperature, stop and transfer measurements from S0/S1/S2. [CAD evidence](../cad/README.md)
