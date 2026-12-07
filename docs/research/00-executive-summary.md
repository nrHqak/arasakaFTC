# Executive summary

**Research baseline · 2026-12-06**

ARASAKA should start with one OpMode-owned read–compute–write loop, one writer per actuator, timed cooperative state machines and bounded logging. Implement a minimal autonomous routine with explicit park reserve after approval. Keep the shooter-controller decision open until comparison with the physically integrated transfer.

## Verified findings

- FIRST confirms that BAYI RONG ZHEN #27570 ranked seventh in the DECODE Lovelace division, Tech Tigers #19411 received Jackson's second-place Control Award, and KIROSHI/KAP #27674 ranked 15th in Edison and earned the Reach Award. Their pinned code shows distinct control and sequencing approaches. Event binary identity and controller causality are unverified. [Code and official results](02-team-code-analysis.md)
- BAYI RONG ZHEN combines host PIDF and full-duty recovery with separate TeleOp/Auto code. Tech Tigers' operative automatic branch uses P plus velocity feedforward, with separate full recovery. KIROSHI Worlds uses P plus velocity feedforward in volts and linear clamped targeting LUTs. MLP DECODE Worlds uses host P+F; the adjacent BIOBUZZ reference adds hysteretic boost and hold. Other DECODE references expose SDK PIDF, scheduled feedforward and voltage normalization. [Equations and pitfalls](05-shooter-controllers.md)
- The FTC SDK uses ticks/s for one-argument motor velocity. Its Lynx implementation sends a target to the hub. MANUAL bulk caching needs an owner that clears once before reading. AUTO can refresh on repeated eligible queries. Device freshness, loop intervals and end-to-end delay each require measurement. [SDK evidence](01-sources-and-evidence.md#upstream-code-and-compatibility)

## Decisions and next tests

1. **P0** Bind physical hardware and versions, implement lifecycle/ownership after approval, and measure loop tails and sample ages on the match topology. Establish field-centric/robot-centric drive and verify the existing localization baseline.
2. **P1** Compare hub PIDF, host P+feedforward, PI+feedforward and hysteretic boost plus hold. Characterize unloaded behavior, test loaded shots with matched feeding and battery, then run paired match rehearsals. Gate feeding using fresh target-tagged feedback, a verified stable window and bounded exit confirmation. Compare score, droop/recovery tails, good shots per second and jam rate. Qualify minimal auto with a measurable park reserve and fault recovery.
3. **P2** Adopt a richer scheduler, moving shots, adaptive feed, additional fusion or write suppression only when the measured effect supports the extra complexity. Preserve the established localizer when it meets its gates. [Roadmap](12-implementation-roadmap.md), [ADRs](../adr/README.md)

No on-robot measurements are available. The working timing, shot and autonomous gates are planning values. The exact whynospy and xCellence Central Asia FTC sources were unavailable. Almaty Tech Cup XII results are official; the reviewed MLP BTC archive has no confirmed event-build link. The hardware/unit manifest, current rules, exit sensing and final transfer geometry remain open. [Open questions](13-open-questions.md), [qualification gates](../metrics/acceptance-criteria.md)
