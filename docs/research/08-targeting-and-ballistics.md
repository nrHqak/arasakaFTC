# Targeting and ballistics

This study covers FTC field game pieces. Shot placement depends on exit height, hood angle, contact geometry and wheel-to-piece slip. Calibrate the relationship between wheel RPM and true release velocity with marked video or spaced beams.

MLP feeds a distance-based velocity LUT and hood into its coordinator, with an extrapolation option and future-distance input. Tech Tigers combines three-point trajectory calculation, a correction LUT, field-to-turntable geometry and a moving-shot command. #27570 has a separate aiming solver and flywheel targets. Robo Eclipse uses clamped bilinear tables over field x/y, illustrating a measured two-dimensional calibration scheme. The inspected sources do not provide comparable scoring datasets. [Pinned code and lines](02-team-code-analysis.md).

## Calibration baseline

Collect a distance × hood × speed grid at known poses with documented pieces. Record measured hood angle if available, release velocity, piece condition, hit/score and battery. Reserve distances and sessions for validation. Prefer a bounded piecewise-linear distance LUT for RPM and hood. Between ordered distinct knots use `t=(d−d0)/(d1−d0)` and `y=(1−t)y0+ty1`. A calibrated rectangular distance/hood grid can use bilinear interpolation by applying these weights over two axes. Reject missing cells. Low-order regression may smooth noise, subject to residual/holdout validation and physical bounds. For out-of-range targets, inhibit automatic feed or move to a verified stance.

## Geometry and model

Subtract the shooter exit position from the goal in field coordinates. Compute aim using `atan2(Δy,Δx)` and convert to the turret frame with wrapped angles and calibrated zero. The exit offset rotates with chassis and turret yaw. Check turret travel and uncertainty at short range. An ideal reference trajectory has `z(d)−z0=d*tan(θ)−g*d²/(2*v²*cos²(θ))`. The fixed-angle expression for `v²` requires a positive denominator. Reject nonfinite inputs, near-vertical angles, near-zero range and negative discriminants. Air drag, spin, contact deformation and goal aperture justify empirical correction. Use game-piece sizes, target geometry and legal positions from the current season.

## Moving shots

A baseline velocity model is `v_exit_field=v_exit_relative+v_chassis+ω_z×r_exit`. Predict release pose at measured gate delay and iterate a bounded flight-time approximation. Subtract projected robot displacement over flight time in the horizontal plane. Reject solutions outside turret/range limits or when pose covariance and release-time uncertainty exceed the calibrated capture region. Test translation lateral to goal, approach/recede and chassis rotation in separate blocks. Proceed only if paired match runs improve scoring with reliable fallback. Static aiming is the simpler baseline.
