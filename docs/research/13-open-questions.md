# Open questions and blockers

| Priority | Question or missing input | Evidence needed and decision unblocked |
| --- | --- | --- |
| P0 | Is BIOBUZZ the intended deployment season and which event rules govern the robot? | Current season/manual revision and event strategy. DECODE evidence is reference material. |
| P0 | Which physical devices, hub ports, OS/firmware and RC/DS versions are in service? | Version and wiring manifest with unique owners. Unblocks the SDK compatibility smoke test and timing matrix. |
| P0 | What working localization system is available and what is its measured drift? | Port list, device revision, calibration, field tests and baseline routes. Blocks any replacement decision. |
| P0 | What are verified E-stop, safe actuator states, current/temperature and physical speed limits? | Mechanism drawings, component ratings and bench tests. Blocks energized testing. |
| P1 | Which encoders/gearing are installed, and do both motors share a rigid shaft? | Mechanical drawing, CPR check and independent tachometer. Blocks units, dual-motor controller structure and characterization. |
| P1 | What are final transfer geometry, wheel inertias, hood range and piece properties? | Versioned CAD/fixture and consistent pieces. Blocks loaded regulator selection, targeting envelope and timing. |
| P1 | Which exit/entry sensors and clock calibration are feasible? | Mechanical access and synchronized video or sensor evidence with timestamp error. Blocks loaded metric precision. |
| P1 | Feasible path start/finish tolerances and desired match score/schedule? | Driver and strategy signoff, field tests and parked pose envelope. Blocks final quantitative targets. |
| P1 | Can the unavailable whynospy snapshot and an xCellence FTC Central Asia snapshot be identified? | Repository/archive, event and commit. Confirm association and inspect code if access becomes available. |
| P2 | Does mobile aiming, additional fusion or a richer scheduler improve match score enough? | Paired data with the same validated physical baseline, including failure outcomes. |

No physical trials have been run. Provisional thresholds and planned repetitions are listed with the [qualification criteria](../metrics/acceptance-criteria.md). Release/tag evidence cannot establish combined build and device compatibility by itself.
