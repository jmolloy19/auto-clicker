package jmolloy.autoclicker.client;

import java.lang.reflect.Field;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class Clicker {
    private static final Field KEY_FIELD;
    static {
        try {
            KEY_FIELD = KeyMapping.class.getDeclaredField("key");
            KEY_FIELD.setAccessible(true);
        } catch (NoSuchFieldException e) {
            throw new RuntimeException("KeyMapping.key field not found", e);
        }
    }

    private static InputConstants.Key boundKey(KeyMapping mapping) {
        try {
            return (InputConstants.Key) KEY_FIELD.get(mapping);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    private static InputConstants.Key attackKey() {
        return boundKey(Minecraft.getInstance().options.keyAttack);
    }

    private static InputConstants.Key useKey() {
        return boundKey(Minecraft.getInstance().options.keyUse);
    }

    public void leftClick() {
        KeyMapping.click(attackKey());
    }

    public void rightClick() {
        KeyMapping.click(useKey());
    }

    public void leftDown() {
        KeyMapping.set(attackKey(), true);
    }

    public void leftUp() {
        KeyMapping.set(attackKey(), false);
    }

    public void rightDown() {
        KeyMapping.set(useKey(), true);
    }

    public void rightUp() {
        KeyMapping.set(useKey(), false);
    }
}
