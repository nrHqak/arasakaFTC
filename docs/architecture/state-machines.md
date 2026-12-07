# State machines

Every active state has an entry time, an explicit deadline and a cancellation postcondition. The implemented `ShotSequence` begins in WAITING, combines spin-up and readiness gating in that state, and uses FEEDING, RECOVERING, CLEARING and FAULT. It retains velocity control through the last recovery window to measure loaded response. Autonomous composition is in `AutoPlan`. The following diagram also covers proposed aim-specific states. Use monotonic time, a mode generation and a transition reason. Poll at most once per tick and permit at most one externally visible transition per machine per tick. Stop, critical fault and expired ownership have priority over normal events.

```mermaid
stateDiagram-v2
    [*] --> DISARMED
    DISARMED --> SPIN_AIM: new validated request
    SPIN_AIM --> READY: freshness and stable windows
    READY --> SPIN_AIM: readiness exit band
    READY --> FEED_ONE: permit and piece available
    FEED_ONE --> RECOVER: confirmed exit
    FEED_ONE --> CLEAR: timeout or jam
    CLEAR --> SPIN_AIM: bounded clear and new permit
    CLEAR --> FAULT: exhausted or unsafe
    RECOVER --> SPIN_AIM: more requested
    RECOVER --> DISARMED: complete
    SPIN_AIM --> FAULT: deadline or invalid device
    READY --> DISARMED: cancel
    FAULT --> DISARMED: validated reset
```

From every active state, cancel or stop closes the gate, stops feeder and invalidates the piece transaction. Match policy may request a separate shooter standby intent after a normal finish. A hard fault or stop commands shooter zero. READY uses fresh target-tagged feedback, pose if needed, asymmetric entry/exit thresholds after test, an elapsed stability window, and a minimum number of distinct samples. A hood without sensor feedback supplies a timed settling estimate marked as such. Target changes invalidate the ready window. FEED_ONE snapshots shot ID and inhibits overlapping bursts. A timeout distinguishes missing entry, blocked transport and missing exit when sensors support it. CLEAR allows a validated reverse/stop sequence and bounded retry count, then latches FAULT. RECOVER starts from the associated piece-exit event and keeps the gate closed before rearm.

| Autonomous state | Completion | Failure transition |
| --- | --- | --- |
| Validate | Homed mechanisms, legal start pose and adequate route budget | Select prevalidated minimal routine |
| Preload | Bounded shot transaction reports completion | Close gate, record outcome, proceed only if time and pose permit |
| Travel / Acquire | Segment succeeds and inventory evidence confirms capture | Skip retry or take one bounded retry if park reserve remains |
| Score | Validated scoring stance and bounded shot outcome | Abandon cycle, clear if safe within reserve, then park |
| Decide | Rule compliance, live pose and sufficient time for another cycle plus park | Park |
| Park | Region reached within budget and validated constraints | Neutral on uncertain pose if a prevalidated recovery route is unavailable |
| Complete / Fault | All driving and feeding requests revoked | Hold validated safe outputs until OpMode stop |

The global park cutoff cancels optional work even during a child action. The first implementation uses explicit transition tables and parallel-by-intent operation for spin-up during travel where safe. See [autonomous reliability](../research/09-autonomous-reliability.md).
