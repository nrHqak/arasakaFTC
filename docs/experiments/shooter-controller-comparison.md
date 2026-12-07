# Shooter controller comparison

**Question.** Which tested controller gives the best verified scoring result, loaded recovery and robustness at a complexity the team can maintain? Follow [controller equations](../research/05-shooter-controllers.md) and lock evaluation criteria before the comparison.

## Stage A. Downselect

Run [isolated characterization](shooter-characterization.md). Check encoder and finite output, then eliminate candidates that cannot pass stable speed tracking, safe reset and repeatable spin-up. DEV candidates use separate training logs. Freeze config snapshots, reference ramps, units, feedback source, stopping behavior and electrical limits per candidate.

## Stage B. Compare on integrated hardware

- Use the same wheel, flywheel-to-transfer geometry, pressure and transfer speed, fixed feeding script, pieces of matched condition, target, hood and pose. Keep a designated named shooter+transfer revision. Apply the same feed timing policy and thresholds with randomized paired A/B order within voltage and piece batches. With more than two candidates use rotated balanced order or randomized complete blocks.
- Test single loads, matched bursts and a controlled rate ramp. Start each burst within the same pre-feed RPM window. Do not condition the primary rate test on one candidate's internal readiness. A separate equal-safe readiness-policy test measures behavior when shooting is gated.
- Plan at least ten bursts per candidate per condition to screen, then size normal and stress blocks using pilot variability and a practical scoring effect. Add runs for uncertain and rare-failure results. Replication unit is the burst or match, with paired or clustered intervals. Record pre-feed RPM, droop, recovery, successive score intervals, rate, exit speed estimate, shot-to-shot spread, voltage under load, saturation time, scored/attempted, jam and misfeed fractions. Count all attempts, including unseen exit events.
- Conditions include low/mid/high verified target, two pack-load bands and representative feed schedules. For each pair report median and tail recovery, paired difference in good shots/s and hit/misfeed rates, plus intervals. No export may contain tuned values attributed to unmeasured hardware.

## Stage C. Rehearse match conditions

Use candidates remaining after Stage B. Combine chassis movement, repeated bursts, low safe voltage, warm hardware, changing targets, complete auto and TeleOp routines. Validate stop and fault handling under load. Freeze mechanical and transfer changes inside each paired block and repeat the baseline after a revision. Check both drive and shooter performance and game-specific score. Select the simplest candidate satisfying all gates, and require a practical, measured benefit before promoting extra state or gain scheduling. Record the decision with raw run IDs and uncertainty in the [ADR log](../adr/README.md).
