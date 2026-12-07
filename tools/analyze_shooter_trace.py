#!/usr/bin/env python3
"""Analyze ARASAKA schema-1 telemetry on a workstation. The output uses wheel rad/s and ms."""

import argparse
import csv
import json
import math
from pathlib import Path
from statistics import mean

FEED_REQUEST, EXIT_DETECTED = 1, 2
FAILURES = {3: "misfeed", 4: "jam", 5: "cancelled", 6: "wait_timeout", 7: "invalid_input"}


def read_trace(path):
    with path.open(encoding="utf-8", newline="") as file:
        metadata = {}
        first = file.readline()
        for item in first.removeprefix("# ").strip().split(","):
            key, separator, value = item.partition("=")
            if separator:
                metadata[key] = value
        if metadata.get("schema") != "1":
            raise ValueError("Unsupported trace schema")
        rows = list(csv.DictReader(line for line in file if not line.startswith("#")))
    for row in rows:
        for key in ("tick", "start_ns", "velocity_host_ns", "attempt", "event", "event_ns",
                    "feed_applied_ns", "entry_ns", "score_count", "score_ns", "saturation"):
            row[key] = int(row[key])
        for key in ("velocity_rad_s", "target_rad_s", "bus_V", "command"):
            row[key] = float(row[key])
    return metadata, rows


def distinct_samples(rows):
    latest = -1
    for row in rows:
        stamp = row["velocity_host_ns"]
        if stamp > latest and math.isfinite(row["velocity_rad_s"]):
            latest = stamp
            yield row


def stable_start(samples, target, band, dwell, minimum, maximum_gap):
    start = previous = None
    count = 0
    for row in samples:
        stamp = row["velocity_host_ns"]
        if previous is not None and stamp - previous > maximum_gap:
            start, count = None, 0
        if abs(row["velocity_rad_s"] - target) <= band:
            if start is None:
                start = stamp
            count += 1
            if count >= minimum and stamp - start >= dwell:
                return start
        else:
            start, count = None, 0
        previous = stamp
    return None


def milliseconds(duration):
    return duration / 1_000_000


def integrated(rows, args):
    samples = list(distinct_samples(rows))
    feeds = [index for index, row in enumerate(rows) if row["event"] == FEED_REQUEST]
    attempt_results = []
    previous_exit = None
    cumulative_saturation = 0
    unknown_saturation = False
    for current, following in zip(rows, rows[1:]):
        if current["saturation"] < 0:
            unknown_saturation = True
        elif current["saturation"] == 1 and 0 < following["start_ns"] - current["start_ns"] <= args.gap:
            cumulative_saturation += following["start_ns"] - current["start_ns"]
    for number, index in enumerate(feeds):
        stop = feeds[number + 1] if number + 1 < len(feeds) else len(rows)
        segment = rows[index:stop]
        feed = segment[0]
        exit_row = next((row for row in segment if row["event"] == EXIT_DETECTED), None)
        applied = feed["feed_applied_ns"]
        evidence = [row for row in segment if row["event"] in FAILURES]
        terminal = [FAILURES[row["event"]] for row in evidence]
        result = {
            "attempt": feed["attempt"], "request_ns": feed["event_ns"], "applied_host_ns": applied,
            "target_rad_s": feed["target_rad_s"], "outcome": "exit_detected" if exit_row else
            terminal[0] if terminal else "unresolved", "events": terminal,
        }
        if exit_row is not None:
            exit_ns = exit_row["event_ns"]
            limit = rows[stop]["start_ns"] if stop < len(rows) else rows[-1]["start_ns"] + 1
            contact = next((row["entry_ns"] for row in segment
                            if applied >= 0 and applied <= row["entry_ns"] <= exit_ns), applied)
            pre = [row["velocity_rad_s"] for row in samples
                   if contact >= 0 and contact - args.pre <= row["velocity_host_ns"] < contact]
            nadir = [row["velocity_rad_s"] for row in samples
                     if contact >= 0 and contact <= row["velocity_host_ns"] < min(exit_ns + args.droop, limit)]
            after = [row for row in samples if exit_ns <= row["velocity_host_ns"] < limit]
            recovery = stable_start(after, feed["target_rad_s"], args.band, args.dwell, args.samples, args.gap)
            pre_speed, minimum = mean(pre) if pre else None, min(nadir) if nadir else None
            result.update(
                exit_ns=exit_ns, pre_reference="entry" if contact != applied else "feed_write_proxy",
                pre_rad_s=pre_speed, minimum_rad_s=minimum,
                droop_rad_s=pre_speed - minimum if pre_speed is not None and minimum is not None else None,
                droop_percent=100 * (pre_speed - minimum) / pre_speed if pre_speed and pre_speed > 0
                and minimum is not None else None,
                recovery_ms=milliseconds(recovery - exit_ns) if recovery is not None else None,
                recovery_censored_at_ns=limit if recovery is None else None,
                interval_since_last_exit_ms=milliseconds(exit_ns - previous_exit) if previous_exit is not None else None,
            )
            previous_exit = exit_ns
        attempt_results.append(result)

    scores = sorted({(row["score_count"], row["score_ns"]) for row in rows if row["score_count"] > 0})
    return {
        "attempts": attempt_results,
        "non_feed_failures": [
            {"time_ns": row["event_ns"], "event": FAILURES[row["event"]]}
            for row in rows if row["event"] in FAILURES and row["attempt"] == 0
        ],
        "observed_score_counters": scores,
        "saturation_ms": None if unknown_saturation else milliseconds(cumulative_saturation),
    }


def isolated(rows, args):
    groups = []
    for row in distinct_samples(rows):
        target = row["target_rad_s"]
        duty = row["command"] if row["shooter_mode"] == "4" else None
        key = (target, duty)
        if not groups or groups[-1][0] != key:
            groups.append((key, []))
        groups[-1][1].append(row)

    result = []
    for (target, duty), samples in groups:
        if target == 0 and not duty:
            continue
        first = samples[0]["velocity_host_ns"]
        end = samples[-1]["velocity_host_ns"]
        settled = stable_start(samples, target, args.band, args.dwell, args.samples, args.gap) if target else None
        in_band = next((row["velocity_host_ns"] for row in samples
                        if target and abs(row["velocity_rad_s"] - target) <= args.band), None)
        tail = [row for row in samples if row["velocity_host_ns"] >= end - args.pre]
        omega = [row["velocity_rad_s"] for row in tail]
        error = [value - target for value in omega] if target else []
        volts = [row["bus_V"] for row in tail if math.isfinite(row["bus_V"])]
        result.append({
            "target_rad_s": target, "open_duty": duty, "first_acquisition_ns": first,
            "samples": len(samples), "tail_samples": len(tail),
            "first_in_band_ms": None if in_band is None else milliseconds(in_band - first),
            "settling_ms": None if settled is None else milliseconds(settled - first),
            "overshoot_rad_s": max(0, max(row["velocity_rad_s"] for row in samples) - target) if target else None,
            "tail_bias_rad_s": mean(error) if error else None,
            "tail_rms_rad_s": math.sqrt(mean(value * value for value in error)) if error else None,
            "tail_velocity_rad_s": mean(omega),
            "tail_peak_to_peak_rad_s": max(omega) - min(omega),
            "tail_bus_V": mean(volts) if volts else None,
            "tail_applied_V_estimate": duty * mean(volts) if duty is not None and volts else None,
        })
    return {"steps": result}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("trace", type=Path)
    parser.add_argument("--kind", choices=("isolated", "integrated"), required=True)
    parser.add_argument("--band-rad-s", type=float, required=True)
    for option in ("dwell", "gap", "pre", "droop"):
        parser.add_argument(f"--{option}-ms", type=float, required=True)
    parser.add_argument("--samples", type=int, required=True)
    args = parser.parse_args()
    if not math.isfinite(args.band_rad_s) or args.band_rad_s <= 0 or args.samples < 2:
        parser.error("The band must be positive and at least two distinct samples are required")
    args.band = args.band_rad_s
    for name in ("dwell", "gap", "pre", "droop"):
        value = getattr(args, name + "_ms")
        if not math.isfinite(value) or value <= 0:
            parser.error(f"--{name}-ms must be finite and positive")
        setattr(args, name, int(value * 1_000_000))
    try:
        metadata, rows = read_trace(args.trace)
        analyze = isolated if args.kind == "isolated" else integrated
        print(json.dumps({"manifest": metadata, "kind": args.kind,
                          "analysis": analyze(rows, args)}, indent=2, allow_nan=False))
    except (ValueError, KeyError, OSError) as error:
        parser.exit(1, f"Cannot analyze trace: {error}\n")


if __name__ == "__main__":
    main()
