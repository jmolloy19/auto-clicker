package jmolloy.autoclicker.client;

import org.lwjgl.glfw.GLFW;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.EntityHitResult;

@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
public class AutoClickerClient implements ClientModInitializer {
    public static final String MOD_ID = "jmolloy.autoclicker";
    public static final ClickerConfig CONFIG = ClickerConfig.load();

    private static long currentMcTick = 0L;
    private static long lastLeftFireTick = Long.MIN_VALUE / 2;
    private static long lastRightFireTick = Long.MIN_VALUE / 2;
    private static boolean leftHeld = false;
    private static boolean rightHeld = false;

    private static final KeyMapping.Category KEYBIND_CATEGORY = KeyMapping.Category
            .register(Identifier.fromNamespaceAndPath(MOD_ID, "keybinding-title"));
    public static final KeyMapping OPEN_CONFIG = new KeyMapping("keybinding.jmolloy.autoclicker.open-config",
            GLFW.GLFW_KEY_O, KEYBIND_CATEGORY);
    public static final KeyMapping TOGGLE = new KeyMapping("keybinding.jmolloy.autoclicker.toggle",
            GLFW.GLFW_KEY_P, KEYBIND_CATEGORY);

    @Override
    public void onInitializeClient() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (leftHeld) NativeClicker.leftUp();
            if (rightHeld) NativeClicker.rightUp();
            CONFIG.save();
        }, "clicker-shutdown"));

        KeyMapping hotOpen = KeyMappingHelper.registerKeyMapping(OPEN_CONFIG);
        KeyMapping hotToggle = KeyMappingHelper.registerKeyMapping(TOGGLE);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            currentMcTick++;
            while (hotOpen.consumeClick()) {
                client.setScreen(new AutoClickerConfigScreen(client.screen, CONFIG));
            }
            while (hotToggle.consumeClick()) {
                CONFIG.active = !CONFIG.active;
            }
            scheduleClicks(client);
        });

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "active_overlay"),
                (graphics, deltaTracker) -> {
                    if (!CONFIG.active) return;
                    Minecraft mc = Minecraft.getInstance();
                    Component text = Component.translatable("jmolloy.autoclicker.hud.active")
                            .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
                    int x = graphics.guiWidth() / 2;
                    int y = (int) (graphics.guiHeight() * 0.78);
                    graphics.centeredText(mc.font, text, x, y, 0xFFFFFFFF);
                });
    }

    private static void scheduleClicks(Minecraft mc) {
        boolean canAct = CONFIG.active && mc.player != null && mc.screen == null;

        boolean wantLeftHeld = canAct && CONFIG.leftEnabled && CONFIG.holdLeft;
        boolean wantRightHeld = canAct && CONFIG.rightEnabled && CONFIG.holdRight;

        if (wantLeftHeld != leftHeld) {
            if (wantLeftHeld) NativeClicker.leftDown();
            else NativeClicker.leftUp();
            leftHeld = wantLeftHeld;
        }
        if (wantRightHeld != rightHeld) {
            if (wantRightHeld) NativeClicker.rightDown();
            else NativeClicker.rightUp();
            rightHeld = wantRightHeld;
        }

        if (!canAct) {
            return;
        }

        long leftIntervalTicks = Math.max(1L, CONFIG.leftIntervalMs / 50L);
        long rightIntervalTicks = Math.max(1L, CONFIG.rightIntervalMs / 50L);

        boolean leftDue = CONFIG.leftEnabled && !CONFIG.holdLeft
                && (currentMcTick - lastLeftFireTick) >= leftIntervalTicks
                && canLeftClick(mc);
        boolean rightDue = CONFIG.rightEnabled && !CONFIG.holdRight
                && (currentMcTick - lastRightFireTick) >= rightIntervalTicks;

        if (leftDue && rightDue) {
            long leftStarved = currentMcTick - lastLeftFireTick;
            long rightStarved = currentMcTick - lastRightFireTick;
            if (leftStarved >= rightStarved) {
                NativeClicker.leftClick();
                lastLeftFireTick = currentMcTick;
            } else {
                NativeClicker.rightClick();
                lastRightFireTick = currentMcTick;
            }
        } else if (leftDue) {
            NativeClicker.leftClick();
            lastLeftFireTick = currentMcTick;
        } else if (rightDue) {
            NativeClicker.rightClick();
            lastRightFireTick = currentMcTick;
        }
    }

    private static boolean canLeftClick(Minecraft mc) {
        if (!CONFIG.leftMobInSightOnly) {
            return true;
        }
        if (!(mc.hitResult instanceof EntityHitResult ehr) || !(ehr.getEntity() instanceof Mob)) {
            return false;
        }
        if (CONFIG.leftRespectAttackCooldown && mc.player.getAttackStrengthScale(0f) < 1.0f) {
            return false;
        }
        return true;
    }
}
