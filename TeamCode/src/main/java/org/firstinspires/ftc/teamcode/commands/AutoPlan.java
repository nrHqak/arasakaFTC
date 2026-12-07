package org.firstinspires.ftc.teamcode.commands;

import java.util.Objects;
import java.util.function.BooleanSupplier;

/** Single-use cooperative actions. Resources are reserved by the enclosing composition. */
public final class AutoPlan {
    public static final int DRIVE = 1;
    public static final int SHOOTER = 2;
    public static final int TRANSFER = 4;
    public enum Result { RUNNING, SUCCESS, FAILED }

    public abstract static class Action {
        public final int resources;
        private final long timeoutNanos;
        private boolean started;
        private long start;
        private Result result = Result.RUNNING;

        protected Action(int resources, long timeoutNanos) {
            if ((resources & ~(DRIVE | SHOOTER | TRANSFER)) != 0 || timeoutNanos <= 0) {
                throw new IllegalArgumentException("Actions need known resources and a positive deadline");
            }
            this.resources = resources;
            this.timeoutNanos = timeoutNanos;
        }

        public final Result tick(long now) {
            if (result != Result.RUNNING) return result;
            if (!started) {
                start = now;
                started = true;
                begin(now);
            }
            if (now - start >= timeoutNanos) return finish(Result.FAILED);
            Result next = Objects.requireNonNull(step(now), "Action returned no result");
            return next == Result.RUNNING ? next : finish(next);
        }

        public final void cancel() {
            if (result == Result.RUNNING) finish(Result.FAILED);
        }

        private Result finish(Result next) {
            result = next;
            if (started) end(next);
            return next;
        }

        protected void begin(long now) {}
        protected abstract Result step(long now);
        protected void end(Result result) {}
    }

    /** A validated adapter must express outputs as DRIVE intents and revoke them on cancel. */
    public interface PathMotion {
        void begin();
        Result update();
        double progress();
        boolean atValidatedEndpoint();
        void cancel();
    }

    public static Action path(long timeout, PathMotion motion, double markerProgress, int markerResources, Runnable marker) {
        if ((marker == null && markerResources != 0)
                || (marker != null && !(markerProgress >= 0 && markerProgress <= 1))) {
            throw new IllegalArgumentException("Invalid path marker");
        }
        return new Action(DRIVE | markerResources, timeout) {
            private boolean crossed;
            @Override protected void begin(long now) { motion.begin(); }
            @Override protected Result step(long now) {
                Result next = motion.update();
                if (!crossed && marker != null && next != Result.FAILED
                        && motion.progress() >= markerProgress) {
                    crossed = true;
                    marker.run();
                }
                if (next == Result.SUCCESS && !motion.atValidatedEndpoint()) return Result.FAILED;
                return next;
            }
            @Override protected void end(Result result) { motion.cancel(); }
        };
    }

    public static Action waitUntil(long timeout, BooleanSupplier condition) {
        return new Action(0, timeout) {
            @Override protected Result step(long now) {
                return condition.getAsBoolean() ? Result.SUCCESS : Result.RUNNING;
            }
        };
    }

    public static Action choose(long timeout, BooleanSupplier condition, Action yes, Action no) {
        if (yes == no) throw new IllegalArgumentException("An action instance can only be used once");
        return new Action(yes.resources | no.resources, timeout) {
            private Action active;
            @Override protected void begin(long now) { active = condition.getAsBoolean() ? yes : no; }
            @Override protected Result step(long now) { return active.tick(now); }
            @Override protected void end(Result result) { if (active != null) active.cancel(); }
        };
    }

    public static Action sequence(long timeout, Action... steps) {
        Action[] children = steps.clone();
        return new Action(requirements(false, children), timeout) {
            private int index;
            @Override protected Result step(long now) {
                if (index == children.length) return Result.SUCCESS;
                Result result = children[index].tick(now);
                if (result == Result.SUCCESS) {
                    index++;
                    return index == children.length ? Result.SUCCESS : Result.RUNNING;
                }
                return result;
            }
            @Override protected void end(Result result) { cancelAll(children); }
        };
    }

    public static Action parallel(long timeout, Action... steps) {
        Action[] children = steps.clone();
        return new Action(requirements(true, children), timeout) {
            @Override protected Result step(long now) {
                boolean finished = true;
                for (Action child : children) {
                    Result result = child.tick(now);
                    if (result == Result.FAILED) return result;
                    if (result == Result.RUNNING) finished = false;
                }
                return finished ? Result.SUCCESS : Result.RUNNING;
            }
            @Override protected void end(Result result) { cancelAll(children); }
        };
    }

    private static int requirements(boolean parallel, Action[] children) {
        int resources = 0;
        for (int i = 0; i < children.length; i++) {
            for (int j = 0; j < i; j++) {
                if (children[i] == children[j]) throw new IllegalArgumentException("Duplicate action instance");
            }
            int next = children[i].resources;
            if (parallel && (next & resources) != 0) {
                throw new IllegalArgumentException("Parallel actions claim the same actuator resources");
            }
            resources |= next;
        }
        return resources;
    }

    private static void cancelAll(Action[] children) {
        RuntimeException fault = null;
        for (Action child : children) {
            try {
                child.cancel();
            } catch (RuntimeException e) {
                if (fault == null) fault = e;
                else if (e != fault) fault.addSuppressed(e);
            }
        }
        if (fault != null) throw fault;
    }

    private final Action primary, fallback;
    private final long budget, reserve;
    private boolean started, parking, canApplyIntents;
    private long start;
    private Result result = Result.RUNNING;

    public AutoPlan(Action primary, Action fallback, long budgetNanos, long reserveNanos) {
        if (primary == fallback || budgetNanos <= 0 || reserveNanos <= 0 || reserveNanos >= budgetNanos) {
            throw new IllegalArgumentException("Invalid autonomous time budget or repeated action");
        }
        this.primary = Objects.requireNonNull(primary, "Missing primary action");
        this.fallback = Objects.requireNonNull(fallback, "Missing fallback action");
        this.budget = budgetNanos;
        this.reserve = reserveNanos;
    }

    public Result tick(long now, boolean stop) {
        canApplyIntents = false;
        if (result != Result.RUNNING) return result;
        if (!started) {
            started = true;
            start = now;
        }
        long elapsed = now - start;
        if (stop || elapsed >= budget) {
            result = Result.FAILED;
            if (parking) fallback.cancel();
            else primary.cancel();
        } else if (parking) {
            result = fallback.tick(now);
            canApplyIntents = result == Result.RUNNING;
        } else if (elapsed >= budget - reserve || primary.tick(now) != Result.RUNNING) {
            primary.cancel();
            parking = true;
            // Give revocation and the succeeding owner separate ticks.
        } else {
            canApplyIntents = true;
        }
        return result;
    }

    /** A handoff or terminal frame must write safe outputs, regardless of action callbacks. */
    public boolean canApplyIntents() { return canApplyIntents; }
}
