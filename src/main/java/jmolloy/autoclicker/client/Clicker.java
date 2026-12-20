package jmolloy.autoclicker.client;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;

/** Clicks and holds one of the game's key mappings directly, without any real mouse input. */
final class Clicker {
    private boolean holding;

    /** Queues clicks for the game to handle in its next tick. */
    void click(KeyMapping mapping, int times) {
        for (int i = 0; i < times; i++) {
            KeyMapping.click(KeyMappingHelper.getBoundKeyOf(mapping));
        }
    }

    /**
     * Holds the key down, or lets go of it if this was holding it. Must be called every tick, because the player can end
     * the hold by pressing the key themselves.
     */
    void hold(KeyMapping mapping, boolean hold) {
        if (hold || holding) {
            setDown(mapping, hold);
        }
        holding = hold;
    }

    private static void setDown(KeyMapping mapping, boolean down) {
        if (mapping.isDown() != down) {
            mapping.setDown(down);
        }
        if (mapping.isDown() != down) {
            // If the player set attack or use to toggle, only a press changes the state.
            mapping.setDown(true);
        }
    }
}
