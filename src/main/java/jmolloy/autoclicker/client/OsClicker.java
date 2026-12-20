package jmolloy.autoclicker.client;

import com.sun.jna.Platform;

import net.minecraft.network.chat.Component;

/**
 * Sends real mouse button events through the operating system. Uses JNA, which Minecraft already ships with natives for
 * every platform it supports.
 *
 * <p>The OS delivers these events to whatever is under the cursor, so callers must make sure the game is ready for them.
 */
abstract class OsClicker {
    abstract void click(MouseButton button);

    abstract void press(MouseButton button);

    abstract void release(MouseButton button);

    /**
     * Asks the OS whether the game is focused. Unlike the game's own focus state, this is up to date even while the game
     * is stuttering. Returns true if the OS can't tell.
     */
    abstract boolean isGameFocused();

    /** Must be called on the render thread. */
    static OsClicker create() throws UnavailableException {
        try {
            if (Platform.isWindows()) {
                return new WindowsClicker();
            }
            if (Platform.isMac()) {
                return new MacClicker();
            }
            return new X11Clicker();
        } catch (LinkageError | RuntimeException e) {
            throw new UnavailableException(failure(e), e);
        }
    }

    static Component failure(Throwable cause) {
        return Component.translatable("jmolloy.autoclicker.os.error.failed", cause.toString());
    }

    static final class UnavailableException extends Exception {
        private final transient Component reason;

        UnavailableException(Component reason) {
            this(reason, null);
        }

        UnavailableException(Component reason, Throwable cause) {
            super(reason.getString(), cause);
            this.reason = reason;
        }

        Component reason() {
            return reason;
        }
    }
}
