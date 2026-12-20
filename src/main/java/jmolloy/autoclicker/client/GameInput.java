package jmolloy.autoclicker.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** The state of the game's own input handling. */
final class GameInput {
    private GameInput() {
    }

    static KeyMapping mapping(MouseButton button) {
        var options = Minecraft.getInstance().options;
        return button == MouseButton.LEFT ? options.keyAttack : options.keyUse;
    }

    static boolean isDown(MouseButton button) {
        return mapping(button).isDown();
    }

    /** Whether the player set attack or use to toggle, where each press flips it and releasing does nothing. */
    static boolean isToggle(MouseButton button) {
        var options = Minecraft.getInstance().options;
        return (button == MouseButton.LEFT ? options.toggleAttack() : options.toggleUse()).get();
    }

    static boolean isBoundToMouse(MouseButton button) {
        int mouseButton = button == MouseButton.LEFT
                ? InputConstants.MOUSE_BUTTON_LEFT
                : InputConstants.MOUSE_BUTTON_RIGHT;
        return KeyMappingHelper.getBoundKeyOf(mapping(button))
                .equals(InputConstants.Type.MOUSE.getOrCreate(mouseButton));
    }

    /** Whether the game has the mouse captured for gameplay, so that mouse input goes to the world. */
    static boolean isMouseCaptured() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null
                && mc.gui.screen() == null
                && mc.gui.overlay() == null
                && mc.isWindowActive()
                && mc.mouseHandler.isMouseGrabbed();
    }
}
