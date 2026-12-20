package jmolloy.autoclicker.client;

import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Decides every tick what should be clicked or held, and by which {@link Clicker}. */
final class ClickScheduler {
    private static final Logger LOGGER = LoggerFactory.getLogger("auto-clicker");
    private static final float DEFAULT_MS_PER_TICK = 50f;
    private static final int MOB_CLICK_TIMEOUT_TICKS = 10;

    private final ClickerConfig config;
    private final InGameClicker inGameClicker = new InGameClicker();
    private final InGameClickTimer leftTimer = new InGameClickTimer();
    private final InGameClickTimer rightTimer = new InGameClickTimer();
    private final ButtonHold leftHold = new ButtonHold(MouseButton.LEFT);
    private final ButtonHold rightHold = new ButtonHold(MouseButton.RIGHT);

    // At most one of these is set. Both are null until OS-level clicks are first used.
    private volatile OsClickLoop osClicker;
    private Component osError;

    /** How many more ticks to wait for an OS-level mob mode click to arrive. */
    private int mobClickTimeout;

    ClickScheduler(ClickerConfig config) {
        this.config = config;
    }

    /** Called before the game handles the clicks it received since the last tick. */
    void startTick() {
        OsClickLoop os = osClicker;
        if (os == null) {
            return;
        }
        // In toggle mode, every click leaves the button flipped and letting go of a held button does nothing.
        if (!leftHold.isHeld() && os.sentRecently(MouseButton.LEFT) && GameInput.isToggle(MouseButton.LEFT)) {
            inGameClicker.release(MouseButton.LEFT);
        }
        if (!rightHold.isHeld() && os.sentRecently(MouseButton.RIGHT) && GameInput.isToggle(MouseButton.RIGHT)) {
            inGameClicker.release(MouseButton.RIGHT);
        }
    }

    /** Called when the game is about to handle attack clicks. */
    void onAttackClicks(int clicks) {
        if (clicks > 0) {
            mobClickTimeout = 0;
        }
    }

    /** Whether attacking would start breaking a block, which would make the game ignore right clicks in that tick. */
    boolean shouldUseBeforeAttack(Minecraft mc) {
        return config.active
                && !mc.player.getAbilities().instabuild
                && mc.hitResult != null
                && mc.hitResult.getType() == HitResult.Type.BLOCK;
    }

    void endTick(Minecraft mc) {
        if (mc.level == null) {
            config.active = false;
        }
        checkOsFailure(mc);

        // The game doesn't handle clicks while there's an overlay, so they would pile up.
        boolean canAct = config.active && mc.player != null && mc.gui.screen() == null && mc.gui.overlay() == null;
        boolean useOs = config.backend == ClickBackend.OS && (osClicker != null || canAct && startOsClicks(mc));
        OsClickLoop os = osClicker;

        boolean clickLeft = canAct && config.leftEnabled && !config.holdLeft;
        boolean clickRight = canAct && config.rightEnabled && !config.holdRight;
        boolean holdLeft = canAct && config.leftEnabled && config.holdLeft;
        boolean holdRight = canAct && config.rightEnabled && config.holdRight;

        long leftMs = clickLeft && !config.mobMode ? config.leftIntervalMs : 0;
        long rightMs = clickRight ? config.rightIntervalMs : 0;

        if (os != null) {
            os.update(useOs ? leftMs : 0, useOs ? rightMs : 0);
        }
        boolean ready = !useOs || os.isGameReady();
        Clicker clicker = useOs ? os : inGameClicker;
        leftHold.update(holdLeft && ready ? clicker : null);
        rightHold.update(holdRight && ready ? clicker : null);

        long tickNanos = tickNanos(mc);
        clickInGame(MouseButton.LEFT, leftTimer.tick(tickNanos, useOs ? 0 : TimeUnit.MILLISECONDS.toNanos(leftMs)));
        clickInGame(MouseButton.RIGHT, rightTimer.tick(tickNanos, useOs ? 0 : TimeUnit.MILLISECONDS.toNanos(rightMs)));

        // Mob mode ignores the interval and clicks at most once per tick, depending on what the player is looking at.
        if (mobClickTimeout > 0) {
            mobClickTimeout--;
        } else if (clickLeft && ready && config.mobMode && isMobAttackReady(mc)) {
            clicker.click(MouseButton.LEFT);
            if (useOs) {
                // Several ticks can pass before it arrives, and until then the attack still looks ready.
                mobClickTimeout = MOB_CLICK_TIMEOUT_TICKS;
            }
        }
    }

    /** Queues clicks for the game to handle in its next tick. */
    private void clickInGame(MouseButton button, int clicks) {
        for (int i = 0; i < clicks; i++) {
            inGameClicker.click(button);
        }
    }

    /** Makes sure that no mouse button stays down after the game is gone. Can be called from any thread. */
    void shutDown() {
        config.active = false;
        OsClickLoop os = osClicker;
        if (os != null) {
            os.releaseAll();
        }
    }

    /** Whether clicks that were sent before a screen opened could still arrive. */
    boolean mayHaveClicksInFlight() {
        OsClickLoop os = osClicker;
        return os != null && os.mayHaveClicksInFlight();
    }

    /** Tries to set up OS-level clicks, even if that failed before. Must be called on the render thread. */
    void retryOsClicks() {
        if (osClicker != null) {
            return;
        }
        try {
            osClicker = new OsClickLoop(OsClicker.create());
            osError = null;
        } catch (OsClicker.UnavailableException e) {
            LOGGER.warn("OS-level clicks are unavailable", e);
            osError = e.reason();
        }
    }

    /** Why OS-level clicks can't be used, or null if they can or haven't been tried. */
    Component osError() {
        return osError;
    }

    private boolean startOsClicks(Minecraft mc) {
        if (osError != null) {
            return false;
        }
        retryOsClicks();
        if (osError != null) {
            reportOsError(mc);
            return false;
        }
        return true;
    }

    private void checkOsFailure(Minecraft mc) {
        OsClickLoop os = osClicker;
        if (os == null || os.failure() == null) {
            return;
        }
        LOGGER.error("OS-level clicks stopped working", os.failure());
        osClicker = null;
        osError = OsClicker.failure(os.failure());
        reportOsError(mc);
    }

    private void reportOsError(Minecraft mc) {
        if (mc.player != null) {
            mc.player.sendSystemMessage(Component.translatable("jmolloy.autoclicker.os.fallback", osError));
        }
    }

    /** How long a client tick lasts. The client slows down with /tick rate, but never goes faster than normal. */
    private static long tickNanos(Minecraft mc) {
        float ms = DEFAULT_MS_PER_TICK;
        if (mc.level != null && mc.level.tickRateManager().runsNormally()) {
            ms = Math.max(ms, mc.level.tickRateManager().millisecondsPerTick());
        }
        return (long) (ms * 1_000_000d);
    }

    private boolean isMobAttackReady(Minecraft mc) {
        if (!(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof Mob mob) || !mob.isAlive()) {
            return false;
        }
        return !config.leftRespectAttackCooldown || mc.player.getAttackStrengthScale(0f) >= 1.0f;
    }
}
