# Commissioning procedure

Record the manifest ID, SDK configuration export, operator and spotter, test fixture, mechanical revision, software source snapshot and APK hash. Verify the DS STOP control and a reachable independent power disconnect with the actuator unpowered. Use passive testing first. The operator calls each step out and the spotter monitors the selected mechanism and adjacent ports. Any uncommanded movement, lost telemetry, misbinding or unknown safe state stops the session.

## H0-A. Power on, no motion

1. Mechanically secure the robot. Keep the drive unloaded and secure gravity or spring-loaded loads against release. Disconnect motors or preserve an approved no-motion fixture until the map is checked. Check the battery, supply wiring and hub serials/ports with the exact RC hardware map.
2. Start **ARASAKA H0 Commissioning** with one reviewed `RobotSetup.COMMISSIONING` spec. During INIT read detected hub count, connection identity, actual port index and SDK name. Compare the SDK name and connection string to the physical port label. Record voltage against an independent meter under an agreed load.
3. Record motor encoder count and velocity at rest and verify that disconnected/misbound sensors do not silently appear healthy. For a passive multiple-encoder check, use Loop Benchmark with confirmed `BENCH_ENCODERS` names. Localization shows available pose after the optional configured Pinpoint is calibrated at rest. The locator remains unset by default.
4. Observe INIT and START without issuing any arm button. No motion is allowed. The H0 servo mode sends no position command before arming, so a servo retained by a previous mode still requires a mechanically safe setup.

## H0-B. One bounded actuator

1. Load one motor or positional servo spec per run. Use a reviewed low positive raw-duty cap for a motor, its actual configured direction, a verified temporary envelope and a hard jog duration. For a servo enter a reviewed temporary interval and distinct jog and safe positions within the interval. A servo has no position feedback in this tool. Verify safe dwell mechanically before tests.
2. Press START. Release A after START. Hold both bumpers, then press and hold A. Commands last only while all three remain held and until the configured time limit. Release any of them for the safe command. Press B to end the session or press DS STOP. Use one deliberate pulse while the spotter confirms the intended port and isolated physical direction. An A held through INIT or through timeout does not retrigger.
3. Record the sign of the measured encoder change during known positive physical motion, with SDK direction and offset behavior separately noted. Confirm no other actuator moved. Exercise deadman release and DS STOP at the same low test condition. Preserve host log timestamps and independent physical observations as in [safe-stop validation](safe-stop-validation.md).
4. If the direction is wrong, leave the actuator off, correct one manifest field and repeat H0-A/B. If motion persists after the safe request, use the independent disconnect and mark the device NO-GO.

## H0-C. Effective ratios

Power the actuator off for marking and manual rotation when safe. Measure decoded encoder delta for repeated known shaft revolutions in both directions. Independently mark the mechanism and count actual motor/encoder turns per mechanism turn. Use

```text
ticks per encoder revolution = |tick_after - tick_before| / encoder_turns
encoder turns per mechanism turn = encoder_turns / mechanism_turns
wheel rad/s = signed_encoder_ticks_per_s × 2π / (ticks_per_encoder_rev × encoder_turns_per_wheel_turn)
```

Retain counts, signs, starting positions, repeat observations, backlash or slip and measuring resolution. Compare them with catalog data and record differences. A motor specification alone does not establish the handedness or scale of the completed mechanism.

## H0-D. Pose and sensor orientation

With Pinpoint physically mounted and reviewed, the localization OpMode is passive. Calibrate at rest. Hand-translate in +X and +Y separately and turn positive CCW. Compare signs and independent measured lengths/angles. Repeat reverse and in-place turns, and inspect translation drift during rotation. Record mounting orientation, offsets, pod direction and map firmware. See [localization validation](drivetrain-localization-validation.md) for the full repeatability gate. Keep path following out of H0.
