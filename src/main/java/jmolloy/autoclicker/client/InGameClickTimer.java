package jmolloy.autoclicker.client;

/**
 * Works out how many clicks of one button fall within each game tick.
 *
 * <p>The game only acts on clicks once per tick, handling everything that was queued since the last one. When a click is
 * queued within a tick makes no difference, only which tick it counts towards. So this measures time in ticks rather than
 * with a real clock: the rate is exact, isn't affected by ticks running slightly early or late, and lag doesn't cause a
 * burst of clicks afterwards.
 */
final class InGameClickTimer {
    private long now;
    /** When the next click is due. In the past if the button hasn't been clicking. */
    private long nextClick;

    /**
     * Moves on by one tick and returns how many clicks to queue for it. Must be called every tick.
     *
     * @param tickNanos how much time this tick covers
     * @param intervalNanos the time between clicks, or 0 to not click
     */
    int tick(long tickNanos, long intervalNanos) {
        long start = now;
        long end = start + tickNanos;
        now = end;
        if (intervalNanos == 0) {
            return 0;
        }
        // Click right away when starting, and don't wait out the rest of a longer interval after it was shortened.
        nextClick = Math.clamp(nextClick, start, start + intervalNanos);
        if (nextClick >= end) {
            return 0;
        }
        int clicks = Math.toIntExact(Math.ceilDiv(end - nextClick, intervalNanos));
        nextClick += clicks * intervalNanos;
        return clicks;
    }
}
