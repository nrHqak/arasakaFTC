# Isolated shooter characterization

Status **REQUIRES HARDWARE**. Use the isolated bench OpMode, with transfer electrically/mechanically excluded, an independent tachometer or video, a secured fixture and verified supply protection. Require H0 safe states and timing suitable for the isolated mechanism. Select one strategy before INIT and one bounded step plan per build/test. Use the same conditions and versioned manifest across A/B/C/D. No final controller choice is made at this stage.

## Code audit

All targets and normalized measured velocities are wheel rad/s. `VelocityUnits` applies actual decoded encoder counts, encoder turns per wheel turn and verified sign. SDK velocities are normalized at the port boundary. Temperature, physical speed, direction, shaft coupling and sampling age require HIL confirmation.

| Candidate | Expected controller and mode | Constraints and verification |
| --- | --- | --- |
| A | FTC SDK PIDF, one motor in `RUN_USING_ENCODER`. Command is a bounded target in SDK ticks/s. | SDK 11.1 target bounds checked at config. SDK PIDF coefficients configured once. No host division by rail voltage, host requested voltage and saturation marked unknown. Firmware duty can reach full available duty and needs a separate fixture risk check. Nominal PIDF law does not establish actual firmware scaling, update frequency or current limiting. |
| B | Raw `RUN_WITHOUT_ENCODER` and `V_req = Kp(r-y) + kS sign(r) + kV r`. | I and D are zero. Clip requested voltage to the configured [0, maxDuty × bus] envelope, then divide by bus exactly once. The present step plan uses reference acceleration zero. |
| C | Same mode and feedforward, adding integral volts. | Conditional integration fits available headroom or unwinds saturation. Integral state is bounded and resets at target change, invalid input or stop. |
| D | Same raw mode. Choose bounded boost duty until error exits the boost band, then use P/PI hold. | Separate enter/exit thresholds and a minimum hold dwell reduce oscillating switches. That state and the controller reset on disarm. Boost requests configured max duty and has no extra voltage compensation; hold divides once. |

All modes validate supply, host sample age and overspeed bounds. A new host sample epoch is needed for feedback; irregular, nonpositive or out-of-bound sample dt latches a fault on an armed controller. Hardware mode is fixed by configuration and the write layer checks the candidate before energized commands. Mode telemetry and raw CSV distinguish SDK speed, host duty, requested volts and measured rail. [Shooter](../../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/subsystems/Shooter.java) · [VoltagePid](../../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/control/VoltagePid.java) · [FTC binding](../../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/hardware/FtcHardware.java#L132-L160) · [SDK motor API](https://javadoc.io/static/org.firstinspires.ftc/RobotCore/11.1.0/com/qualcomm/robotcore/hardware/DcMotorEx.html).

## Run card

1. Complete H0 motor, sensor and power tests. Confirm fixture-rated speed, supply and current/temperature limits physically. Measure rail voltage independent of the application. Record shaft direction, ratio, encoder and instrument calibration. Keep the voltage range within an approved pack condition.
2. Run the open-loop bench candidate with a reviewed sweep of **bounded** duty levels. Log backwards/forwards test order or alternate load conditions to check thermal changes. Collect steady plateaus, estimated applied voltage and tachometer speed for feedforward calibration. Keep fit uncertainty and residuals.
3. Run bounded target step-up and step-down trials, repeated from a verified rest state. Use several validated speed targets and multiple safe battery conditions. Hold mechanical configuration, controller comparison workload, measurement method and stop rules fixed. Use a fresh explicit arm per run. Releasing a deadman or STOP must terminate the run.
4. Preserve all attempted measurements, including aborts, voltage faults, malformed logs, missed targets and reset behavior. Compare by matched conditions. Progression to S1/S2 depends on repeatability and safety and does not promote a final controller.

Raw fields are `start_ns`, header `controller`, `target_rad_s`, `velocity_rad_s`, `bus_V`, `command`, `requested_V`, `shooter_mode`, `feedback_dt_ns`, `velocity_host_ns`, `saturation` and fault status. Requested volts in HOLD are pre-clamp, in open-loop/boost an estimate from duty and rail, and in SDK control unavailable. Firmware cadence is unknown. Distinguish host acquisition times from independent physical speed samples.

Define spin-up as command-reference timestamp to the first validated in-band speed. Compute overshoot with the recorded max after the step, settling with a stable in-band dwell of distinct observations, steady-state signed error and sample variance from the preregistered tail window. State variance as unavailable for fewer than two observations. Compute output saturation fraction as eligible saturated time / armed eligible time. Record censored tails without inventing recovery values. The [trace analyzer](../../tools/analyze_shooter_trace.py) supplies preliminary plateau/rise/settle estimates, and the raw fields permit independent recomputation. [S0 decision](go-no-go-gates.md).
