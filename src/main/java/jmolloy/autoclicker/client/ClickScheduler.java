package jmolloy.autoclicker.client;

import java.util.concurrent.TimeUnit;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Decides every tick what should be clicked or held. */
final class ClickScheduler {
    private static final float DEFAULT_MS_PER_TICK = 50f;

    private final ClickerConfig config;
    private final Clicker left = new Clicker();
    private final Clicker right = new Clicker();
    private final ClickTimer leftTimer = new ClickTimer();
    private final ClickTimer rightTimer = new ClickTimer();

    ClickScheduler(ClickerConfig config) {
        this.config = config;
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

        // The game doesn't handle clicks while there's an overlay, so they would pile up.
        boolean canAct = config.active && mc.player != null && mc.gui.screen() == null && mc.gui.overlay() == null;
        boolean leftActive = canAct && config.leftEnabled;
        boolean rightActive = canAct && config.rightEnabled;

        left.hold(mc.options.keyAttack, leftActive && config.holdLeft);
        right.hold(mc.options.keyUse, rightActive && config.holdRight);

        long leftMs = leftActive && !config.holdLeft && !config.mobMode ? config.leftIntervalMs : 0;
        long rightMs = rightActive && !config.holdRight ? config.rightIntervalMs : 0;
        long tickNanos = tickNanos(mc);
        left.click(mc.options.keyAttack, leftTimer.tick(tickNanos, TimeUnit.MILLISECONDS.toNanos(leftMs)));
        right.click(mc.options.keyUse, rightTimer.tick(tickNanos, TimeUnit.MILLISECONDS.toNanos(rightMs)));

        // Mob mode ignores the interval and clicks at most once per tick, depending on what the player is looking at.
        if (leftActive && !config.holdLeft && config.mobMode && isMobAttackReady(mc)) {
            left.click(mc.options.keyAttack, 1);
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
