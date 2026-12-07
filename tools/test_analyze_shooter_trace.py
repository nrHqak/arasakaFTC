from types import SimpleNamespace
import unittest

from analyze_shooter_trace import integrated, isolated


ARGS = SimpleNamespace(pre=30_000_000, droop=20_000_000, band=3,
                       dwell=10_000_000, samples=2, gap=15_000_000)


def row(ms, velocity=50, **kwargs):
    time = ms * 1_000_000
    return {
        "tick": ms, "attempt": 1, "start_ns": time, "velocity_host_ns": time,
        "velocity_rad_s": velocity, "target_rad_s": 50, "bus_V": 12,
        "command": 0.5, "feed_applied_ns": -1, "event": 0, "event_ns": -1,
        "score_count": -1, "score_ns": -1, "entry_ns": -1, "saturation": 0,
        "shooter_mode": "2", **kwargs,
    }


class TraceAnalysisTest(unittest.TestCase):
    def test_measured_exit_droop_recovery_and_failure_are_retained(self):
        rows = [row(0), row(10), row(20, event=1, event_ns=20_000_000, feed_applied_ns=21_000_000),
                row(30, 38, event=2, event_ns=29_000_000), row(40, 48), row(50, 49),
                row(60, attempt=2, event=1, event_ns=60_000_000, feed_applied_ns=61_000_000),
                row(70, attempt=2, event=3, event_ns=70_000_000)]
        first, second = integrated(rows, ARGS)["attempts"]
        self.assertEqual(first["droop_rad_s"], 12)
        self.assertEqual(first["recovery_ms"], 11)
        self.assertEqual(second["outcome"], "misfeed")

    def test_recovery_is_censored_without_distinct_stable_samples(self):
        rows = [row(0), row(10, event=1, event_ns=10_000_000, feed_applied_ns=11_000_000),
                row(20, 39, event=2, event_ns=19_000_000), row(30, 50),
                row(40, 50, velocity_host_ns=30_000_000)]
        result = integrated(rows, ARGS)["attempts"][0]
        self.assertIsNone(result["recovery_ms"])
        self.assertIsNotNone(result["recovery_censored_at_ns"])

    def test_open_loop_plateau_keeps_voltage_and_velocity_units_separate(self):
        rows = [row(0, 40, target_rad_s=0, shooter_mode="4"),
                row(10, 42, target_rad_s=0, shooter_mode="4")]
        result = isolated(rows, ARGS)["steps"][0]
        self.assertEqual(result["tail_applied_V_estimate"], 6)
        self.assertEqual(result["tail_velocity_rad_s"], 41)


if __name__ == "__main__":
    unittest.main()
