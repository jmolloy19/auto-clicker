package jmolloy.autoclicker.client;

import org.lwjgl.sdl.SDLProperties;
import org.lwjgl.sdl.SDLVideo;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.NativeLong;
import com.sun.jna.platform.unix.X11;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.NativeLongByReference;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Linux and other X11 systems, using the XTest extension. */
final class X11Clicker extends OsClicker {
    private static final int BUTTON_LEFT = 1;
    private static final int BUTTON_RIGHT = 3;
    private static final NativeLong NO_DELAY = new NativeLong(0);

    private final X11.Display display;
    private final XFocus focus = Native.load("X11", XFocus.class);
    private final NativeLongByReference focusedWindow = new NativeLongByReference();
    private final IntByReference revertTo = new IntByReference();
    /** The game's X11 window, or 0 if it isn't known. */
    private final long gameWindow;

    X11Clicker() throws UnavailableException {
        // Wayland doesn't let applications inject input, and XTest can't reach native Wayland windows.
        if (!"x11".equals(SDLVideo.SDL_GetCurrentVideoDriver())) {
            throw new UnavailableException(Component.translatable("jmolloy.autoclicker.os.error.not_x11"));
        }
        display = X11.INSTANCE.XOpenDisplay(null);
        if (display == null || !X11.XTest.INSTANCE.XTestQueryExtension(display, new IntByReference(),
                new IntByReference(), new IntByReference(), new IntByReference())) {
            throw new UnavailableException(Component.translatable("jmolloy.autoclicker.os.error.no_xtest"));
        }
        gameWindow = SDLProperties.SDL_GetNumberProperty(
                SDLVideo.SDL_GetWindowProperties(Minecraft.getInstance().getWindow().handle()),
                SDLVideo.SDL_PROP_WINDOW_X11_WINDOW_NUMBER, 0);
    }

    // An Xlib display connection must not be used from several threads at once.
    @Override
    synchronized void click(MouseButton button) {
        send(button, true);
        send(button, false);
        X11.INSTANCE.XFlush(display);
    }

    @Override
    synchronized void press(MouseButton button) {
        send(button, true);
        X11.INSTANCE.XFlush(display);
    }

    @Override
    synchronized void release(MouseButton button) {
        send(button, false);
        X11.INSTANCE.XFlush(display);
    }

    @Override
    synchronized boolean isGameFocused() {
        if (gameWindow == 0) {
            return true;
        }
        focus.XGetInputFocus(display, focusedWindow, revertTo);
        return focusedWindow.getValue().longValue() == gameWindow;
    }

    private void send(MouseButton button, boolean down) {
        X11.XTest.INSTANCE.XTestFakeButtonEvent(display,
                button == MouseButton.LEFT ? BUTTON_LEFT : BUTTON_RIGHT, down, NO_DELAY);
    }

    /** Missing from JNA's own X11 bindings. */
    public interface XFocus extends Library {
        int XGetInputFocus(X11.Display display, NativeLongByReference focusedWindow, IntByReference revertTo);
    }
}
