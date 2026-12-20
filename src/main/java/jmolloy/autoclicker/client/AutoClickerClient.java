package jmolloy.autoclicker.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

@net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
public class AutoClickerClient implements ClientModInitializer {
    public static final String MOD_ID = "jmolloy.autoclicker";
    public static final ClickerConfig CONFIG = ClickerConfig.load();

    static final ClickScheduler SCHEDULER = new ClickScheduler(CONFIG);

    private static final KeyMapping.Category KEYBIND_CATEGORY = KeyMapping.Category
            .register(Identifier.fromNamespaceAndPath(MOD_ID, "keybinding-title"));
    public static final KeyMapping OPEN_CONFIG = new KeyMapping("keybinding.jmolloy.autoclicker.open-config",
            InputConstants.KEY_O, KEYBIND_CATEGORY);
    public static final KeyMapping TOGGLE = new KeyMapping("keybinding.jmolloy.autoclicker.toggle",
            InputConstants.KEY_P, KEYBIND_CATEGORY);

    @Override
    public void onInitializeClient() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                SCHEDULER.shutDown();
            } finally {
                CONFIG.save();
            }
        }, "clicker-shutdown"));

        KeyMapping hotOpen = KeyMappingHelper.registerKeyMapping(OPEN_CONFIG);
        KeyMapping hotToggle = KeyMappingHelper.registerKeyMapping(TOGGLE);

        ClientTickEvents.START_CLIENT_TICK.register(client -> SCHEDULER.startTick());
        ClientPreAttackCallback.EVENT.register((client, player, clicks) -> {
            SCHEDULER.onAttackClicks(clicks);
            return false;
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (hotOpen.consumeClick()) {
                client.setScreenAndShow(new AutoClickerConfigScreen(client.gui.screen(), CONFIG));
            }
            while (hotToggle.consumeClick()) {
                CONFIG.active = !CONFIG.active;
            }
            SCHEDULER.endTick(client);
        });

        // Clicks sent just before a screen opened can arrive after it did. Don't let them press anything.
        ScreenEvents.BEFORE_INIT.register((client, screen, width, height) -> ScreenMouseEvents.allowMouseClick(screen)
                .register((s, event) -> !SCHEDULER.mayHaveClicksInFlight()));

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "active_overlay"),
                graphics -> {
                    if (!CONFIG.active) return;
                    Minecraft mc = Minecraft.getInstance();
                    Component text = Component.translatable("jmolloy.autoclicker.hud.active")
                            .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
                    int x = graphics.guiWidth() / 2;
                    int y = (int) (graphics.guiHeight() * 0.78);
                    graphics.centeredText(mc.font, text, x, y, 0xFFFFFFFF);
                });
    }

    /** Whether right clicks should be handled before left clicks. Called by the mixin. */
    public static boolean shouldUseBeforeAttack() {
        return SCHEDULER.shouldUseBeforeAttack(Minecraft.getInstance());
    }
}
