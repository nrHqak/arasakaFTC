package org.firstinspires.ftc.teamcode.subsystems;

/** A logical game-piece transport contract. The mechanism adapter maps these states to safe outputs. */
public interface Transfer {
    enum Output { SAFE, FEED_ONE, CLEAR }

    final class Input {
        public boolean valid, piecePresent, jamDetected;
        public long sampleNanos;
        public long entryNanos;
        public long exitCount, exitNanos;
        public long scoreCount, scoreNanos;
    }

    void read(Input input);

    /** SAFE must be idempotent and immediately request the verified safe state. */
    void write(Output output);

    /** The implementation must have an independent, reviewed clear action. */
    boolean supportsClear();
}
