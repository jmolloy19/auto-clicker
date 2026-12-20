package jmolloy.autoclicker.client;

import java.time.Duration;
import java.util.EnumSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.concurrent.locks.LockSupport;

/**
 * Sends OS-level clicks from a background thread, so their timing doesn't depend on the game's ticks.
 *
 * <p>Whether the game can take a click is checked right before each one is sent, because a click sent at the wrong moment
 * could land in a menu or in another application. The thread also lets go of held buttons if the game can't.
 */
final class OsClickLoop implements Clicker {
    /** If the game stops ticking, clicks would pile up and all arrive at once when it resumes. */
    private static final long STALL_NANOS = TimeUnit.MILLISECONDS.toNanos(250);
    private static final long MAX_SLEEP_NANOS = TimeUnit.MILLISECONDS.toNanos(50);
    /** How long clicks that were already on their way can take to reach a newly opened screen. */
    private static final long IN_FLIGHT_NANOS = TimeUnit.MILLISECONDS.toNanos(100);
    /** How many ticks it can take for the game to notice a button event. */
    private static final int ARRIVAL_TICKS = 2;

    private final OsClicker clicker;
    private final Thread thread = new Thread(this::run, "autoclicker-os-clicks");

    // An interval of 0 means that button isn't being clicked.
    private volatile long leftNanos;
    private volatile long rightNanos;

    private volatile long tick;
    private volatile long lastTickTime = System.nanoTime();
    private volatile long lastClickTime = System.nanoTime() - IN_FLIGHT_NANOS;
    /** The tick in which each button last had an event sent. */
    private final AtomicLongArray lastSentTick = new AtomicLongArray(new long[] {Long.MIN_VALUE / 2, Long.MIN_VALUE / 2});
    private volatile Throwable failure;

    // Guarded by this.
    private final Set<MouseButton> down = EnumSet.noneOf(MouseButton.class);

    OsClickLoop(OsClicker clicker) {
        this.clicker = clicker;
        thread.setDaemon(true);
        thread.start();
    }

    /** Called every client tick with the intervals to click at, or 0 to not click. */
    void update(long leftMs, long rightMs) {
        tick++;
        lastTickTime = System.nanoTime();
        leftNanos = TimeUnit.MILLISECONDS.toNanos(leftMs);
        rightNanos = TimeUnit.MILLISECONDS.toNanos(rightMs);
        LockSupport.unpark(thread);
    }

    /** Clicks if the game is ready for it. */
    @Override
    public void click(MouseButton button) {
        if (isGameReady()) {
            lastClickTime = System.nanoTime();
            lastSentTick.set(button.ordinal(), tick);
            clicker.click(button);
        }
    }

    @Override
    public synchronized void hold(MouseButton button) {
        if (down.contains(button)) {
            boolean stillArriving = tick - lastSentTick.get(button.ordinal()) <= ARRIVAL_TICKS;
            if (stillArriving || GameInput.isDown(button) || !GameInput.isBoundToMouse(button)) {
                return;
            }
            // Something else ended the hold, such as the player clicking. A second press only counts after a release.
            clicker.release(button);
        }
        down.add(button);
        lastSentTick.set(button.ordinal(), tick);
        clicker.press(button);
        LockSupport.unpark(thread);
    }

    @Override
    public synchronized void release(MouseButton button) {
        if (down.remove(button)) {
            lastSentTick.set(button.ordinal(), tick);
            clicker.release(button);
        }
    }

    synchronized void releaseAll() {
        for (MouseButton button : MouseButton.values()) {
            release(button);
        }
    }

    boolean isGameReady() {
        return AutoClickerClient.CONFIG.active
                && System.nanoTime() - lastTickTime < STALL_NANOS
                && GameInput.isMouseCaptured()
                && clicker.isGameFocused();
    }

    boolean mayHaveClicksInFlight() {
        return System.nanoTime() - lastClickTime < IN_FLIGHT_NANOS;
    }

    /** Whether the game may have received an event for this button since the last few ticks. */
    boolean sentRecently(MouseButton button) {
        return tick - lastSentTick.get(button.ordinal()) <= ARRIVAL_TICKS;
    }

    /** Why the thread stopped, or null if it's still running. */
    Throwable failure() {
        return failure;
    }

    private void run() {
        try {
            loop();
        } catch (RuntimeException | LinkageError e) {
            releaseAfterFailure();
            failure = e;
        }
    }

    private synchronized void releaseAfterFailure() {
        try {
            releaseAll();
        } catch (RuntimeException | LinkageError e) {
            // The original failure is the one worth reporting.
            down.clear();
        }
    }

    private void loop() {
        long nextLeft = System.nanoTime();
        long nextRight = nextLeft;
        while (true) {
            boolean holding = checkHolds();
            long left = leftNanos;
            long right = rightNanos;
            if (left == 0 && right == 0 && !holding) {
                LockSupport.park(this);
                continue;
            }
            nextLeft = clickIfDue(MouseButton.LEFT, left, nextLeft);
            nextRight = clickIfDue(MouseButton.RIGHT, right, nextRight);

            long now = System.nanoTime();
            long sleep = MAX_SLEEP_NANOS;
            if (left != 0) {
                sleep = Math.min(sleep, nextLeft - now);
            }
            if (right != 0) {
                sleep = Math.min(sleep, nextRight - now);
            }
            if (sleep > 0) {
                try {
                    Thread.sleep(Duration.ofNanos(sleep));
                } catch (InterruptedException e) {
                    return;
                }
            }
        }
    }

    /** Releases held buttons if the game froze or lost focus. Returns whether any are still held. */
    private synchronized boolean checkHolds() {
        if (!down.isEmpty() && !isGameReady()) {
            releaseAll();
        }
        return !down.isEmpty();
    }

    /** Returns when the button should next be clicked. */
    private long clickIfDue(MouseButton button, long interval, long next) {
        long now = System.nanoTime();
        if (interval == 0) {
            return now;
        }
        if (next - now > interval) {
            // The interval was shortened.
            next = now + interval;
        }
        if (next - now > 0) {
            return next;
        }
        click(button);
        // Stay on schedule after a small delay, but never try to catch up on more than one click.
        return now - next > interval ? now : next + interval;
    }
}
