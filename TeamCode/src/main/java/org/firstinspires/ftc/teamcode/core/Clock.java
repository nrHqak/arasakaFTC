package org.firstinspires.ftc.teamcode.core;

/** A monotonic clock. Values are meaningful only relative to the same clock. */
@FunctionalInterface
public interface Clock {
    long nowNanos();

    Clock SYSTEM = System::nanoTime;
}
