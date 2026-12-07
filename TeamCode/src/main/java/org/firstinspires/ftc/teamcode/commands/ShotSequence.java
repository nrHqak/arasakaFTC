package org.firstinspires.ftc.teamcode.commands;

import org.firstinspires.ftc.teamcode.subsystems.Transfer;

/** Coordinates bounded attempts using independent shooter readiness and transfer observations. */
public final class ShotSequence {
    public enum State { IDLE, WAITING, FEEDING, RECOVERING, CLEARING, FAULT }
    public enum Policy { READY_GATED, FIXED_RECOVERY }
    public enum Event { NONE, FEED_REQUEST, EXIT_DETECTED, MISFEED, JAM, CANCELLED, WAIT_TIMEOUT, INVALID_INPUT }

    public static final class Settings {
        final long waitNanos, feedNanos, recoveryNanos, clearNanos, maxInputAgeNanos;
        final int maxShots, clearRetries;
        final Policy policy;

        public Settings(long waitNanos, long feedNanos, long recoveryNanos, long clearNanos,
                        long maxInputAgeNanos, int maxShots, int clearRetries, Policy policy) {
            if (waitNanos <= 0 || feedNanos <= 0 || recoveryNanos < 0 || recoveryNanos >= waitNanos
                    || clearNanos < 0 || maxInputAgeNanos <= 0 || maxShots <= 0
                    || clearRetries < 0 || (clearRetries > 0 && clearNanos == 0) || policy == null) {
                throw new IllegalArgumentException("Invalid transfer deadlines");
            }
            this.waitNanos = waitNanos;
            this.feedNanos = feedNanos;
            this.recoveryNanos = recoveryNanos;
            this.clearNanos = clearNanos;
            this.maxInputAgeNanos = maxInputAgeNanos;
            this.maxShots = maxShots;
            this.clearRetries = clearRetries;
            this.policy = policy;
        }

        public boolean allowsBurst(int count) { return count > 0 && count <= maxShots; }
        public boolean usesEarlyFeed() { return policy == Policy.FIXED_RECOVERY; }
    }

    private final Settings settings;
    private final boolean canClear;
    private State state = State.IDLE;
    private Event event = Event.NONE;
    private long entered, feedTime, exitCount, exitTime, eventTime, attempt;
    private boolean feedApplied;
    private int pending, retries;

    public ShotSequence(Settings settings, boolean canClear) {
        if (settings.clearRetries > 0 && !canClear) {
            throw new IllegalArgumentException("Configured jam recovery requires a supported clear operation");
        }
        this.settings = settings;
        this.canClear = canClear;
    }

    public boolean start(int count, long now) {
        if (state != State.IDLE || count <= 0 || count > settings.maxShots) return false;
        pending = count;
        retries = 0;
        transition(State.WAITING, now);
        return true;
    }

    public void update(long now, boolean cancel, boolean shooterFault, boolean stableReady,
                       boolean insideValidatedEarlyFeedBand, Transfer.Input input) {
        event = Event.NONE;
        if (state == State.IDLE || state == State.FAULT) return;
        if (cancel) {
            note(Event.CANCELLED, now);
            transition(State.IDLE, now);
            return;
        }
        long age = now - input.sampleNanos;
        if (shooterFault || !input.valid || age < 0 || age > settings.maxInputAgeNanos) {
            stopWithFault(Event.INVALID_INPUT, now);
            return;
        }
        long elapsed = now - entered;
        switch (state) {
            case WAITING:
                if (elapsed >= settings.waitNanos) {
                    stopWithFault(Event.WAIT_TIMEOUT, now);
                } else if (input.jamDetected) {
                    onJam(now);
                } else if (stableReady && input.piecePresent) {
                    beginFeed(now, input.exitCount);
                }
                break;
            case FEEDING:
                if (feedApplied && input.exitCount == exitCount + 1 && input.exitNanos >= feedTime
                        && input.exitNanos <= now && input.exitNanos - entered < settings.feedNanos) {
                    exitTime = input.exitNanos;
                    note(Event.EXIT_DETECTED, exitTime);
                    pending--;
                    retries = 0;
                    transition(State.RECOVERING, now);
                } else if (input.exitCount != exitCount) {
                    boolean capturedLate = feedApplied && input.exitCount == exitCount + 1
                            && input.exitNanos >= feedTime && input.exitNanos <= now
                            && input.exitNanos - entered >= settings.feedNanos;
                    stopWithFault(capturedLate ? Event.MISFEED : Event.INVALID_INPUT, now);
                } else if (input.jamDetected) {
                    onJam(now);
                } else if (elapsed >= settings.feedNanos) {
                    stopWithFault(Event.MISFEED, now);
                }
                break;
            case RECOVERING:
                if (now - exitTime >= settings.waitNanos) {
                    stopWithFault(Event.WAIT_TIMEOUT, now);
                } else if (input.jamDetected) {
                    if (pending == 0) stopWithFault(Event.JAM, now);
                    else onJam(now);
                } else if (now - exitTime >= settings.recoveryNanos) {
                    if (pending == 0 && stableReady) transition(State.IDLE, now);
                    else if (pending > 0 && input.piecePresent
                            && (settings.policy == Policy.READY_GATED ? stableReady : insideValidatedEarlyFeedBand)) {
                        beginFeed(now, input.exitCount);
                    }
                }
                break;
            case CLEARING:
                if (elapsed >= settings.clearNanos) {
                    if (input.jamDetected) stopWithFault(Event.JAM, now);
                    else transition(State.WAITING, now);
                }
                break;
            default:
                throw new IllegalStateException("Invalid active transfer state");
        }
    }

    private void beginFeed(long now, long currentExitCount) {
        attempt++;
        feedTime = now;
        feedApplied = false;
        exitCount = currentExitCount;
        note(Event.FEED_REQUEST, now);
        transition(State.FEEDING, now);
    }

    /** Host completion of the first FEED_ONE write for this attempt. */
    public void markFeedApplied(long now) {
        if (state == State.FEEDING && !feedApplied && now >= entered) {
            feedTime = now;
            feedApplied = true;
        }
    }

    private void onJam(long now) {
        note(Event.JAM, now);
        if (canClear && retries < settings.clearRetries) {
            retries++;
            transition(State.CLEARING, now);
        } else {
            transition(State.FAULT, now);
        }
    }

    private void stopWithFault(Event reason, long now) {
        note(reason, now);
        transition(State.FAULT, now);
    }

    private void transition(State next, long now) {
        state = next;
        entered = now;
    }

    private void note(Event next, long now) {
        event = next;
        eventTime = now;
    }

    public Transfer.Output output() {
        if (state == State.FEEDING) return Transfer.Output.FEED_ONE;
        if (state == State.CLEARING) return Transfer.Output.CLEAR;
        return Transfer.Output.SAFE;
    }

    public State state() { return state; }
    public Event event() { return event; }
    public long attempt() { return attempt; }
    public long eventTime() { return eventTime; }
}
