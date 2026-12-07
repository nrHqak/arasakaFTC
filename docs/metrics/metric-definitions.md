# Metric definitions

Use a monotonic run clock, explicit units, sample counts and an error/uncertainty statement. Report per-run distributions, with block-level uncertainty for comparisons. Do not discard fails to improve a summary.

| ID | Definition |
| --- | --- |
| T1 Loop interval / work | Start-to-start `t_start[k]−t_start[k−1]`; work span `t_end[k]−t_start[k]`. Report sample SD, median absolute deviation, nearest-rank p50/p95/p99, maximum and `n` separately. |
| T2 Jitter / deadline | Jitter is interval minus reference period. For unpaced operation reference is each run's median and explicitly labelled. A paced miss is finish after scheduled release plus deadline. In unpaced mode also report inter-tick gaps exceeding the control interval limit. Count miss rate and longest streak. |
| T3 Phase | Nanosecond difference of each bracket for hardware read, scheduler, localization, control math, write, telemetry, logging and unaccounted work. Label exclusive or nested intervals so they are not double-counted. |
| T4 Freshness / latency | Age at use = use time − capture time when synchronized. Report command write-end − input acquisition for host latency. Physical end-to-end = independent actuator response − applied physical stimulus with instrument resolution and time-base error. Unknown capture time supplies a host-based lower bound, not exact age. |
| S1 Spin-up and settling | From accepted enable or target change to first valid in-band sample (spin-up), then to first window respecting speed error and distinct sample requirements (settling). Use a fixed horizon and report timed-out attempts. |
| S2 Tracking | Signed mean error, RMS error, peak positive overshoot, peak-to-peak settled oscillation and temperature/voltage block. State windows and target. |
| S3 Droop | `RPM_pre−RPM_min` and `100*(RPM_pre−RPM_min)/RPM_pre`; preserve negative sampled values if observed and mark invalid if pre speed is nonpositive. Use prespecified windows around measured contact/exit. |
| S4 Recovery / exit | First fresh in-band window after verified exit minus exit time; right-censor at next contact or observation end. Report exit speed error only for verified event timestamps and with sample resolution. |
| S5 Throughput / outcome | Good shots divided by full burst elapsed time from first feed request through final outcome or fixed cutoff. Inter-success interval uses score/exit timestamps as specified. Rates for scored, misfed and jammed shots use all requested attempts plus a separate exit count. Report duplicate and unresolved events. |
| S6 Electrical | Rail minimum, time below preregistered threshold, stale-voltage count and cumulative/longest duration of applied command saturation. Use time-weighting across unequal sample intervals and mark unknown gaps. |
| D1 Localization / tracking | Independent truth minus estimated pose, wrapped heading error and translation drift per distance. Compare cross-track and endpoint error and completion against a path reference and match tolerance. Record truth instrumentation accuracy. |
| A1 Autonomous | On-time, scoring, parking and overall completion as binary run outcomes, score as game points, park margin = official deadline − measured park time. Count abort, reset and incomplete as failed overall runs, with cause. |
| F1 Safety | Cancel-to-safe-command, cancel-to-physical-safe state, false-ready events and count of forbidden drive/feed commands after cancellation. Distinguish successful zero command from verified physical stop. |

Nearest-rank percentile uses sorted sample at one-based rank `ceil(p*n)`. Report one binomial Wilson interval per nominal probability and cluster resampling by burst/session when outcomes are correlated. Signal clipping and device sample age can bias droop tails. Label runs with incomplete observations and show sensitivity of conclusions if dropped records are treated as failures. [Data schema](../research/10-testing-and-observability.md).
