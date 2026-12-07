# ARASAKA FTC

FTC robot software foundation and engineering research. [Executive summary](docs/research/00-executive-summary.md) · [Roadmap](docs/research/12-implementation-roadmap.md) · [Decision records](docs/adr/README.md) · [Engineering instructions](AGENTS.md)

The Edgerunner integration builds against FTC SDK **12.0.0** and Pedro Pathing **3.0.1**. The checked-in hardware manifest is empty. Published CAD geometry is nominal. Drive and shooter activation require verified hardware configuration, and controller selection depends on matched physical tests with the integrated shooter and transfer.

[Build, wiring contracts, OpModes and verification](docs/implementation.md) · [Edgerunner CAD geometry](docs/cad/README.md) · [Migration and reproduction](docs/cad/integration-verification.md) · [Commissioning audit and procedures](docs/commissioning/code-audit.md)

## Research

| Document | Subject |
| --- | --- |
| [00 Executive summary](docs/research/00-executive-summary.md) | Findings and decisions |
| [01 Sources and evidence](docs/research/01-sources-and-evidence.md) | Evidence ledger, event provenance and compatibility |
| [02 Team code analysis](docs/research/02-team-code-analysis.md) | Pinned team files and code observations |
| [03 Software architecture](docs/research/03-software-architecture.md) | Design patterns and failure modes |
| [04 Loop performance](docs/research/04-loop-performance.md) | Lynx, caching, timing and freshness |
| [05 Shooter controllers](docs/research/05-shooter-controllers.md) | Equations, source comparisons and candidates |
| [06 Shooter and transfer](docs/research/06-shooter-transfer-integration.md) | Readiness, feeding and recovery |
| [07 Localization and pathing](docs/research/07-localization-and-pathing.md) | Mecanum, sensors and follower selection |
| [08 Targeting and ballistics](docs/research/08-targeting-and-ballistics.md) | Empirical calibration and moving shots |
| [09 Autonomous reliability](docs/research/09-autonomous-reliability.md) | Safe fallback and statistical validation |
| [10 Testing and observability](docs/research/10-testing-and-observability.md) | Tests, event schema and logs |
| [11 Trade-off matrix](docs/research/11-tradeoff-matrix.md) | Evidence and decision status by option |
| [12 Implementation roadmap](docs/research/12-implementation-roadmap.md) | P0/P1/P2, dependencies and acceptance |
| [13 Open questions](docs/research/13-open-questions.md) | Missing hardware, source and strategy inputs |

## Architecture

[System design](docs/architecture/system-design.md) · [Control loop](docs/architecture/control-loop.md) · [Subsystem contracts](docs/architecture/subsystem-contracts.md) · [State machines](docs/architecture/state-machines.md) · [ADRs](docs/adr/README.md)

## Experiments

- [Loop and I/O benchmark](docs/experiments/benchmark-plan.md)
- [Isolated shooter characterization](docs/experiments/shooter-characterization.md)
- [Shooter controller comparison](docs/experiments/shooter-controller-comparison.md)
- [Transfer integration](docs/experiments/transfer-integration.md)
- [Autonomous repeatability](docs/experiments/autonomous-repeatability.md)

## Metrics

[Metric definitions](docs/metrics/metric-definitions.md) · [Acceptance criteria](docs/metrics/acceptance-criteria.md)
