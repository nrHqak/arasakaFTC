# Testing and observability

| Layer | Coverage and oracle |
| --- | --- |
| Pure Java unit tests | Cached epoch ownership, unit/ratio sign conversions, heading wrap, LUT boundaries, invalid numeric inputs, scheduler conflicts, timeout ordering, cancellation from each state and replay determinism. Use a fake monotonic clock. |
| Math/control simulation | First-order identified flywheel model, event disturbances, measurement delay/noise, irregular sample intervals, voltage sag and saturation. Reproduce failures such as windup, derivative kick and missed readiness. Simulation ranks hypotheses and hardware validates them. |
| Mock hardware | Use a narrow fake only for I/O ordering, write faults and correlated sensor streams. Use known scripted conditions and check applied versus requested writes. |
| Hardware-in-the-loop | SDK/REV mode and direction, startup zero, Lynx cache freshness, independent encoder reference, unplug/stale values, slow loop, voltage limits and forced stop. Observe output with separate instrumentation. |
| Diagnostic OpModes | Hub timing, slow-sensor timing, actuator endpoint/stop, mecanum signs, localizer, Stage A and feed diagnostics. Each uses the same contracts and safe initialization as competition OpModes. |
| Integration and field | Shooter/transfer event regression, full robot at low load voltage, multi-mechanism contention, autonomous route and fault regression, followed by complete match rehearsals. |

## Versioned log schema

Use a run manifest (UTF-8 JSON) plus fixed-size in-memory tick records and a bounded event stream. After a run, export CSV or NDJSON plus schema version and units. Records from all producers carry run ID and mode generation. Optional fields have explicit validity bits and missing values remain distinguishable from zero.

| Record | Required fields |
| --- | --- |
| Manifest | `schema_version, run_id, source_sha, config_sha, mechanism_revision, rc_ds_sdk, hub_firmware_os, topology, battery_id, field_setup, experiment_cell, instrument_resolution` |
| Tick | `t_ns, tick_id, mode_generation, phase_ns[], deadline_ns, miss, cache_epoch[], sensor_seq[], sample_acquired_ns[], sample_age_ns[], health, dropped_ticks, dropped_events` |
| Device/control | `tick_id, subsystem, state, target_epoch, target_value, measured_value, requested_output, applied_output, voltage_V, voltage_age_ns, saturated, output_reason` |
| Event | `t_ns, tick_id, event_seq, from_state, to_state, reason, attempt_id, event_type, pose, quality` |
| Run end | `finished, outcome, score, reason, hardware_faults, available_records, lost_records` |

Take timestamps at phase boundaries and distinguish acquisition from detection/report time. Log P/I/D/FF and raw encoder channels during characterization. A ring overwrites oldest diagnostic tick records or drops new data according to a documented policy. Reserve event capacity and publish loss counters. Drain after safe stop or via bounded off-thread batches. Never stringify the full loop, reread devices for logging or synchronously flush the motor phase. Verify p99 with logging on and off. Replay must reconstruct intent transitions with fake time and the same config. [Benchmark matrix](../experiments/benchmark-plan.md), [metric definitions](../metrics/metric-definitions.md).
