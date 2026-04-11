package jmolloy.autoclicker.client;

import com.sun.jna.Library;
import com.sun.jna.Native;

public final class NativeClicker {
    private static final int MOUSEEVENTF_LEFTDOWN = 0x0002;
    private static final int MOUSEEVENTF_LEFTUP = 0x0004;
    private static final int MOUSEEVENTF_RIGHTDOWN = 0x0008;
    private static final int MOUSEEVENTF_RIGHTUP = 0x0010;

    public interface User32 extends Library {
        User32 INSTANCE = Native.load("user32", User32.class);

        void mouse_event(int dwFlags, int dx, int dy, int dwData, long dwExtraInfo);
    }

    private NativeClicker() {
    }

    public static void leftClick() {
        User32.INSTANCE.mouse_event(MOUSEEVENTF_LEFTDOWN, 0, 0, 0, 0);
        User32.INSTANCE.mouse_event(MOUSEEVENTF_LEFTUP, 0, 0, 0, 0);
    }

    public static void rightClick() {
        User32.INSTANCE.mouse_event(MOUSEEVENTF_RIGHTDOWN, 0, 0, 0, 0);
        User32.INSTANCE.mouse_event(MOUSEEVENTF_RIGHTUP, 0, 0, 0, 0);
    }

    public static void leftDown() {
        User32.INSTANCE.mouse_event(MOUSEEVENTF_LEFTDOWN, 0, 0, 0, 0);
    }

    public static void leftUp() {
        User32.INSTANCE.mouse_event(MOUSEEVENTF_LEFTUP, 0, 0, 0, 0);
    }

    public static void rightDown() {
        User32.INSTANCE.mouse_event(MOUSEEVENTF_RIGHTDOWN, 0, 0, 0, 0);
    }

    public static void rightUp() {
        User32.INSTANCE.mouse_event(MOUSEEVENTF_RIGHTUP, 0, 0, 0, 0);
    }
}
