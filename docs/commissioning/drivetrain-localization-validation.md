# Drivetrain and localization validation

Status **REQUIRES HARDWARE**. Complete H0-A/B first. Use known straight references and independent distance/angle measurement. Record robot and pod mounting, wheel configuration, handedness, firmware, coordinate origin, heading reference, load, surface and battery. Geometry, scale, pose and gains remain unknown in the stock configuration.

## D0 sequence

1. With the wheels unloaded, verify each mapped channel at reviewed low duty with the commissioning OpMode. Check commanded positive power, physical positive motion and independently measured encoder sign for all four. Verify zero commands on STOP. Block field-centric tests if robot-centric signs are unresolved.
2. On the fixture and then on the measured floor, exercise positive forward, left and CCW input in robot-centric mode separately. Check direction, ordering and wheel mixing, saturation behavior and intended neutral response. Positive robot axes are forward +X and left +Y, positive yaw CCW. Nominal SDK signs are configuration inputs.
3. With the robot stationary, configure the measured Pinpoint model, pod selection/scale, offsets and orientation. Run passive calibration and wait for READY. If readiness fluctuates, record status and preserve no-motion calibration evidence. Absolute pose reset is only available with a reviewed surveyed reference.
4. Repeat hand translations in ±X and ±Y and positive/negative in-place turns. Compare against independent measurements for sign, scale, cross-axis drift and translation on rotation. Perform a closed shape and return to the surveyed start. Repeat across representative poses; preserve independent endpoint error and yaw difference. Check that pose becomes unavailable when data are stale or driver status is invalid.
5. Verify field-centric output through several known headings on low command only, after passive and robot-centric validation. Check stale heading inhibition and deliberate robot-centric selection. The current field-mode code resumes use once pose becomes valid again; keep the controls neutral while verifying loss/recovery. Final usable age, precision and repeatability tolerances come from measured distributions and route needs.

## P0 Pedro, only after D0

The previous isolated Java probe compiled against Pedro FTC/Core 2.1.2 with FTC SDK 11.1. The production Gradle files still exclude Pedro. If D0 passes, use a separate reviewable integration step with pinned versions and one drivetrain write owner. Determine geometry, scale, offsets, constraints and gains through measured validation.

Start with a straight translation, a lateral translation, rotation and a closed shape on a reviewed test field. Compare commanded and independent pose, path tracking and endpoints. Repeat each, then exercise cancellation, timeout and a safe controlled disturbance. Capture completion rate, pose/endpoint error distributions, automatic inhibition at invalid pose, stop latency and repeated-run scatter. Leave complex autonomous cycles until minimal paths and the physical parking reserve are independently validated. [Gates](go-no-go-gates.md) · [FTC localization driver boundary](../../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/hardware/FtcHardware.java#L118-L187).
