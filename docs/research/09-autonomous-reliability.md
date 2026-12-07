# Autonomous reliability

A clock- and outcome-driven FSM should make each optional action abandonable. Select the applicable season/event rule set before committing match time, scoring zones or park criteria. [FIRST DECODE manual archive](https://ftc-resources.firstinspires.org/ftc/archive/2026/game/manual-04).

## Evidence

Tech Tigers builds route-specific states with custom point-to-point guidance. BAYI RONG ZHEN combines numeric path steps, conditional gates and parallel mechanism updates. Roborpunk checks a global elapsed-time threshold, stops mechanisms and starts a fallback segment, plus local checks against timers. Ravonics' pinned sample has a path-index progression and a placeholder FSM. Road Runner actions compose in sequence or parallel and provide application-side cancellation patterns. [Pinned team code](02-team-code-analysis.md), [Road Runner cancellation](https://rr.brott.dev/docs/v1-0/guides/cancellation/).

A DECODE project reports a roughly 0.5 s average cycle reduction after changing the launch-zone trigger. With no published trial count or controlled comparator, use it as a candidate mechanism for A/B testing. [Published experimental context](01-sources-and-evidence.md#published-experimental-context).

## Strategy

1. Establish a minimal routine with a validated scoring opportunity, positioning segment and a safe termination. Record an explicit exit pose/heading requirement at any scoring stance even if the follower returns complete.
2. Reserve park time from each decision point using measured upper-tail park duration, abort-to-command latency and a margin. Global park commitment cancels intake and shooting. Park and the interrupted route share exclusive drive ownership.
3. Use bounded cycle transactions. Spin up or intake while driving only with disjoint hardware ownership and measured electrical headroom. Path markers may trigger optional work and should latch when crossed between ticks.
4. On missed shot, close the gate, record the attempt and retry only with confirmed inventory and adequate time. On failed intake, use one bounded reacquisition or skip. On path timeout, cancel and use a prevalidated route from the current pose envelope. On failed localization, disable pose-driven scoring and use a limited fallback only from known initial conditions. On mechanism fault, isolate it and park if feasible.
5. Compare `E[score]=Σ P(outcome)*points(outcome)` across strategies in matched runs. Include park probability, elapsed time and missed opportunities. Optional cycles earn adoption after repeatability and expected score improve.

Report overall success, per-phase bounded completion, pose error, score, time remaining and recovery, with Wilson intervals for run success. Keep setup and battery blocks explicit and count unclean resets in the denominator. [Autonomous repeatability protocol](../experiments/autonomous-repeatability.md), [state maps](../architecture/state-machines.md).
