package org.firstinspires.ftc.teamcode.config;

/**
 * Nominal design geometry, not a commissioned hardware configuration.
 * Source: Edgerunner.step, AP214, export 2026-12-05; see docs/cad/edgerunner-geometry.json.
 * Robot frame: +X forward, +Y left, +Z up, CCW yaw; CAD (X,Y,Z) -> (-Y,X,Z).
 * Do not use these values to arm hardware before the existing H0/D0 gates.
 */
public final class EdgerunnerCadGeometry {
    private EdgerunnerCadGeometry() {}

    public static final String STEP_SHA256 = "7eca2905cd468f3c4f3c91607a4ffee9f0b255373de086c91d8b4222c19bc17a";
    public static final double DRIVE_WHEELBASE_MM = 186.0;
    public static final double DRIVE_TRACK_MM = 286.66;
    public static final double DRIVE_WHEEL_DIAMETER_MM = 104.0;
    public static final int DRIVE_MOTOR_PULLEY_TEETH = 28;
    public static final int DRIVE_WHEEL_PULLEY_TEETH = 24;
    public static final double DRIVE_WHEEL_TURNS_PER_GEARBOX_OUTPUT_TURN =
            (double) DRIVE_MOTOR_PULLEY_TEETH / DRIVE_WHEEL_PULLEY_TEETH;

    // X/forward pod offset is its lateral Y coordinate; Y/strafe pod offset is its forward X.
    public static final double PINPOINT_X_POD_OFFSET_MM = 95.0;
    public static final double PINPOINT_Y_POD_OFFSET_MM = -61.0;
    public static final double ODOMETRY_NOMINAL_WHEEL_DIAMETER_MM = 32.0;

    public static final int CAD_FLYWHEEL_MOTOR_COUNT = 2;
    public static final double RHINO_NOMINAL_DIAMETER_MM = 72.0;
    public static final double FLYWHEEL_DISC_DIAMETER_MM = 55.0;
    public static final double FLYWHEEL_AXIS_X_MM = -57.156852;
    public static final double FLYWHEEL_AXIS_Z_MM = 230.587;
    public static final double TURRET_AXIS_X_MM = 0.0;
    public static final double TURRET_AXIS_Y_MM = 0.0;

    public static double mmToInches(double mm) { return mm / 25.4; }
    public static double mmToMetres(double mm) { return mm / 1000.0; }
    public static double metresToInches(double metres) { return metres / 0.0254; }
    public static double inchesToMetres(double inches) { return inches * 0.0254; }
    public static double robotXFromCadMm(double cadY) { return -cadY; }
    public static double robotYFromCadMm(double cadX) { return cadX; }
}
