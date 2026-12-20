package jmolloy.autoclicker.client;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;

/** Triggers the attack/use key mappings directly, without any real mouse input. */
final class InGameClicker implements Clicker {
    @Override
    public void click(MouseButton button) {
        KeyMapping.click(KeyMappingHelper.getBoundKeyOf(GameInput.mapping(button)));
    }

    @Override
    public void hold(MouseButton button) {
        setDown(GameInput.mapping(button), true);
    }

    @Override
    public void release(MouseButton button) {
        setDown(GameInput.mapping(button), false);
    }

    private static void setDown(KeyMapping mapping, boolean down) {
        if (mapping.isDown() != down) {
            mapping.setDown(down);
        }
        if (mapping.isDown() != down) {
            // In toggle mode only a press changes the state.
            mapping.setDown(true);
        }
    }
}
