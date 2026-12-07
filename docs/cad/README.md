# Edgerunner CAD integration — nominal data only

Baseline: `nrHqak/arasakaFTC` commit `3e3e1c21587ba6944192c78187613d3b64ac4e5f`.
Source: Edgerunner.step (STEP AP214), exported 2026-12-05. SHA-256 is in the JSON.

## Extraction and reference frame

STEP assembly `NEXT_ASSEMBLY_USAGE_OCCURRENCE`, `ITEM_DEFINED_TRANSFORMATION` and `CONTEXT_DEPENDENT_SHAPE_REPRESENTATION` relationships were traversed from the Edgerunner root. Rigid placement transforms were composed. For selected parts, advanced BREP vertices, analytic cylindrical faces and circle axes were examined; this is not a full mechanical simulation. The four drive wheel origins are corroborated by symmetric wheel core geometry. The pod wheel origins are corroborated by symmetric core geometry (product definition #4321478). All dimensions are nominal millimetres. CAD front is negative Y, left is positive X from the FRONT MECANUM and LEFT HALF assembly labels. The nominal reference is the midpoint of the drive wheel centres projected to the CAD floor. Reconfirm the convention and reference point during commissioning.

| Parameter | Nominal | Evidence |
|---|---:|---|
| Wheelbase | 186 mm | drive wheels at CAD Y ±93 mm |
| Track (wheel centre-to-centre) | 286.66 mm | drive wheels at CAD X ±143.33 mm |
| Drive wheel diameter | 104 mm | 3625-0100-0104 part label and 52 mm axle height |
| External transmission | 28T motor : 24T wheel | pulley names and positions; confirm routing |
| Drive motors | 4, 435 RPM CAD designation | Go_BILDA_435RPM v2 |
| Forward pod lateral offset | +95 mm (+3.7402 in) | 3624-4008-0032 v6 occurrence #34775 |
| Strafe pod forward offset | -61 mm (-2.4016 in) | 3624-4008-0032 v6 occurrence #34745 |
| Pod type | 4-bar 32 mm | 3110-0001-0002 and wheel model |
| Shooter motors | 2 REV HD Hex | mirrored motor assemblies, coaxial adapters and hex shaft |
| Rhino wheel diameter | 72 mm | cylinder #1189916 radius 36 |
| Flywheel disc diameter | 55 mm | cylinder #1190382 radius 27.5 |
| Flywheel axis | robot X=-57.156852 mm, Z=230.587 mm | Rhino cylinder and common shaft |
| Turret axis | robot X=0, Y=0 | plate bore cylinder #1198266, diameter 75 mm |

The drive transmission is a CAD inference, not measured. The exact flywheel effective contact radius, gear ratio, encoder count, safe servo limits, motor directions, hub ports, Pinpoint scale and effective offsets are not commissioned. The CAD may not match the as-built revision. Keep `RobotSetup` activation fields null until the relevant evidence is available. Do not treat nominal no-load speed as a Pedro speed limit. Keep the full STEP file private unless the team explicitly approves its publication.

## Critical integration conflicts

- `HardwareConfig.Pinpoint` stores mm and `Pose` uses metres/radians. Pedro configuration and poses need an explicitly verified unit boundary; do not copy numeric offsets across unit systems.
- `HardwareConfig.Flywheel` currently rejects SDK PIDF with a follower motor. CAD indicates two motors on the same mechanical shaft. Do not enable dual independent PID loops or bypass the single-motor restriction. Verify shaft coupling and directions; document a safe shared-command baseline and compare strategies only on equivalent hardware. Candidate A is blocked for two-motor operation pending a defensible design and validation.
- Preserve a single pose authority and drive ownership. Inspect Pedro 3 source and determine whether follower/localizer/drivetrain directly access hardware. Use an appropriate custom adapter or explicitly documented ownership boundary; avoid double Pinpoint updates, second bulk cache clearing or competing motor writes.

## Upstream references

- https://github.com/Pedro-Pathing/Quickstart/tree/v3.0.2
- https://github.com/Pedro-Pathing/Quickstart/blob/v3.0.2/build.dependencies.gradle
- https://pedropathing.com/docs/pathing/installation
- https://pedropathing.com/docs/pathing/tuning/localization/pinpoint
- https://pedropathing.com/docs/pathing/pedro3
- https://www.gobilda.com/4-bar-odometry-pod-32mm-wheel/

Pedro Quickstart v3.0.2 pins FTC SDK 12.0.0, `revhub:3.0.1` and `tuning:1.0.1`. Validate the release against actual dependencies and current event rules. This bundle includes only nominal CAD data, a Java constants class, and test source. It does not upgrade the SDK, integrate the follower, enable hardware or assert a successful Android build.

The [integration verification record](integration-verification.md) captures the branch implementation, the independent STEP checks, and the build results obtained after importing the bundle.
