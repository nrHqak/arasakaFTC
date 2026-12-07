# Autonomous repeatability protocol

## Baseline and variations

1. Register software SHA, robot, localizer/follower/config, route version, field condition, measured starting pose deviation, starting location/alliance, battery/load band and scoring rubric. Define each phase endpoint, shot outcome, timeline and final park criteria before testing.
2. Run stationary start and repeated straight, strafe, turn and mixed routes. Include normal field layout, swapped alliance, body slip or bounded disturbance, depleted safe pack, start offsets, missing piece, stuck feed sensor, dropped camera frames and localization loss. Benchmark identical route subsets for any follower comparison. Use an independent pose reference, such as registered overhead video or measured landmarks. Log instrument resolution.
3. Begin with ten baseline rehearsals for diagnosis. For qualification target at least 30 complete independent runs across blocks plus controlled faults and multiple matched battery sessions. Alternate baseline and promoted strategy within blocks. Plan more runs if intervals are too wide. A zero-failure 30-run series has a two-sided 95% Wilson lower bound of roughly 0.886, so it cannot certify 95% population reliability.
4. Report attempts, expected and observed score, phase and complete-run Wilson intervals, endpoint position/yaw p50/p95/max, finish and park margins, failure categories and recovery choices. Separate replay/fault scenarios from nominal statistical claims. Use matched-block intervals for strategy differences. Report every start including pauses and partial aborts.

A routine is ready for match review after its park reserve has survived demonstrated recovery and its expected score improves the baseline within the accepted risk budget. Requalify after critical localization, mechanism, route or policy changes. [Metrics](../metrics/metric-definitions.md), [criteria](../metrics/acceptance-criteria.md).
