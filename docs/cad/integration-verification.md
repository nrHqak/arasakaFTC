# Edgerunner integration verification

## Provenance and dependency resolution

The local branch `integration/edgerunner-pedro3` starts at audited tag `v0.1.0-pre-hardware`, commit `3e3e1c21587ba6944192c78187613d3b64ac4e5f`. The implementation follows the [archived integration brief](../../CODEX-INTEGRATION.md). The standalone copy and archive brief matched.

| Input | Verified version or identifier |
| --- | --- |
| FIRST Robot Controller source | [FTC SDK v12.0](https://github.com/FIRST-Tech-Challenge/FtcRobotController/tree/e14c2aeb33e84d4ea21697beeea9ac49557be870), commit `e14c2aeb33e84d4ea21697beeea9ac49557be870`, APK version 12.0 / 63 |
| FTC Android runtime dependencies | Inspection, Blocks, RobotCore, RobotServer, OnBotJava, Hardware, FtcCommon and Vision all resolved to **12.0.0** in both variants |
| Quickstart compatibility reference | [v3.0.2](https://github.com/Pedro-Pathing/Quickstart/tree/b75637bf25e5443d2fafd89bc496a6ca0825f6c5), commit `b75637bf25e5443d2fafd89bc496a6ca0825f6c5` |
| Pedro Android build dependencies | `com.pedropathing:revhub:3.0.1` and strictly pinned `com.pedropathing:core:3.0.1` from Maven Central. [Source commit](https://github.com/Pedro-Pathing/PedroPathing/tree/c94c144d217c99b9e3e4b1026756896f75d14c9a) |
| AutoTune | Quickstart pins `com.pedropathing:tuning:1.0.1`. Use the separate bench project. ARASAKA packages an offline debug diagnostic and omits AutoTune dependencies and server |
| Toolchain | JDK 17, Gradle 9.1.0, AGP 8.13.2, Android Platform 34, Build Tools 35.0.0 |

FIRST's 2026–27 BIOBUZZ TU12 manual identifies the single Robot Controller and restricts third-party streaming and auxiliary network devices during matches in R701 and R704. FIRST's control system guidance recommends RC and DS 12.0 and compatible major/minor versions. Record the actual RC, DS, OS, firmware and event inspection state before device qualification. [BIOBUZZ manual](https://ftc-resources.firstinspires.org/ftc/game/cm-html/BIOBUZZ%20Competition%20Manual%20-%20TU12.htm) · [FIRST software version guidance](https://ftc-docs.firstinspires.org/en/latest/robot_building/best_practices/robot-best-practices.html)

## CAD evidence

The SHA-256 of the supplied AP214 STEP is `7eca2905cd468f3c4f3c91607a4ffee9f0b255373de086c91d8b4222c19bc17a`. The manifest identifies the assembly root `#4320906`. The front/rear and left/right assembly labels agree with the transformation `(X,Y,Z) → (−Y,X,Z)` into forward, left and up. The observed **nominal** geometry agrees with the archive within 0.00001 mm when comparing the exported numeric placement coordinates.

The check traversed the STEP assembly relationships, recomposed the placement axes with Open CASCADE 7.9.3, and imported the three selected analytic surfaces and their references into the same kernel. The focused import covers the listed evidence entities. Whole-assembly mechanical interference and as-built measurements remain separate.

| Evidence | Robot-frame CAD observation |
| --- | --- |
| Drive wheels `#33791`, `#34356`, `#33547`, `#34113` | Front/rear X = ±93 mm, left/right Y = ±143.33 mm, Z = 52 mm |
| Pod occurrences `#34775`, `#34745` | Forward centre (−65, +95, 16) mm, strafe centre (−61, −90.5, 16) mm |
| Analytic cylinders `#1189916`, `#1190382`, `#1198266` | 72 mm Rhino, 55 mm disc, 75 mm turret plate bore. Rhino/disc share the Y-parallel axis at X = −57.156852 mm, Z = 230.587 mm. Turret bore axis goes through (0, 0, 165) mm along Z |
| Shaft adapters `#33878` and `#33907` | Both are on the same nominal flywheel axis. Installed coupling, spin signs and encoder ratio require H0/S0 evidence |

STEP acquisition and pose settings remain distinct from [commissioned fields](../commissioning/hardware-manifest-template.md#edgerunner-design-reference-and-acceptance). The CAD pulley ratio is provisional until the belt path is verified. The 104 mm wheel designation and the 72/55 mm diameters carry no claims about effective rolling/contact dimensions. The full STEP is private and ignored by Git.

## Adapter behavior and open trade-offs

- [PedroFollower](../../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/localization/PedroFollower.java) runs the pinned Follower with Foresight and two software adapters. The localizer receives one pose and velocity snapshot from the SDK owner. The drivetrain adapter calculates headroom using the existing mecanum geometry algebra and captures forward, strafe and turn intents. Follower updates never access FTC hardware. The SDK boundary alone commits the scaled wheel powers.
- [RobotSession](../../TeamCode/src/main/java/org/firstinspires/ftc/teamcode/core/RobotSession.java) exposes the real follower action to `AutoPlan`. Markers use arc-length-weighted progress across segments. Success requires the library's FOLLOW-to-HOLD transition plus independent position, wrapped heading and measured velocity checks. This avoids the 3.0.1 busy-state defect. An early exit, stale/duplicate sample or action deadline fails safely; cancellation and park handoff revoke the current drive intent. The existing Robot STOP check runs before ordinary commits. [Pedro issue #191](https://github.com/Pedro-Pathing/PedroPathing/issues/191)
- The SDK Pinpoint uses a single `update()` and the default pose/velocity register set, with SDK local error detection. The age bound is based on host acquisition time. Device-internal age, repeatability, transport fault behavior and signs require on-robot tests. CAD offsets have the SDK sign convention, with X-pod lateral positive left and Y-pod longitudinal positive forward. Confirm pod direction and effective offset before binding.
- The stock REV Hub drivetrain changes BRAKE/FLOAT during update. ARASAKA keeps the reviewed hardware zero behavior fixed and applies the reviewed duty ceiling in its sole writer. Match these conditions when fitting Foresight, then retest the imported profile. The isolated debug diagnostic adds a lower reviewed fixture duty cap and a held deadman.
- Installed Edgerunner uses one commanded raw duty and one lead encoder for experimental B, C and D. It requires separate port ownership and coupling/sign evidence. Candidate A stays available on a verified single-motor test fixture. In series with the existing safety layer, both coupled motors receive safe-stop attempts. Independent shaft control and a final controller choice require new evidence.

## Build and regression evidence

```sh
./gradlew --console=plain clean :TeamCode:assembleDebug :TeamCode:assembleRelease :TeamCode:test
./gradlew --console=plain :TeamCode:dependencies --configuration debugRuntimeClasspath
./gradlew --console=plain :TeamCode:dependencies --configuration releaseRuntimeClasspath
PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -v -s tools
```

| Run | Debug APK | Release APK | Java tests per variant | Python tests |
| --- | --- | --- | --- | --- |
| Audited SDK 11.1 baseline | Pass | Pass | 35 passed | 3 passed |
| SDK 12.0 / Pedro 3.0.1 clean build | Pass | Pass, including vital lint | 47 passed | 3 passed |

The final clean Gradle run reported `BUILD SUCCESSFUL` with 143 tasks, of which 136 executed. Release unit tests ran separately. Both variants reported zero failures, errors and skipped tests. Both APKs passed APK Signature Scheme v2 verification. APK inspection confirmed the real Pedro follower in both variants and the diagnostic OpMode only in debug. Integration tests cover signed pose conversions and zero, invalid/stale/repeated samples, Foresight completion vs timeout, parallel drive collision, progress/markers across segments, cancellation and the park reserve, first-cycle policy and STOP before write, and coupled flywheel eligibility. Android packaging preserves vendor native libraries it cannot strip, and Gradle reports deprecation warnings for Gradle 10.

| Tested APK | SHA-256 |
| --- | --- |
| Debug | `5975e291e330efe1c023e6bdd1340d9a0a4ab458aa08a08207fff0b1e3e2d095` |
| Release | `6967049aa9e44a439d2d4061a3e12e251fefe7f5979d3f69a60f0a1aa04fab91` |

## Physical qualification

1. Complete H0 for ports, motor and encoder signs, power, fixture limits and independent stop confirmation. Record the actual Control Hub/Expansion Hub and Pinpoint firmware and test I²C loss, bad reads, and stationary calibration.
2. Clear D0 with independent signed forward, lateral and heading measurements, the surveyed zero, scale and effective offsets. Carry out attended AutoTune and retest its fitted profile under the ARASAKA duty and zero behaviors. Record follower duration separately alongside phase timings, freshness and stop latency.
3. Validate the debug route at reduced duty. Qualify the real field route and reserved park with repeat runs and controlled stop, timeout and localization-loss drills. Keep route activation gated by H0/D0, tuning and physical review.
4. Confirm both HD Hex motors assist the same shaft. Measure encoder/shaft ratio, current, temperature, overspeed and coast/stop behavior. Run S0, S1 and matched S2 tests with the actual transfer before selecting a candidate. Establish physical servo limits before enabling hood or turret.
