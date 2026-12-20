package jmolloy.autoclicker.client;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.LongByReference;

import net.minecraft.network.chat.Component;

final class MacClicker extends OsClicker {
    private static final int HID_EVENT_TAP = 0;
    private static final int LEFT_MOUSE_DOWN = 1;
    private static final int LEFT_MOUSE_UP = 2;
    private static final int RIGHT_MOUSE_DOWN = 3;
    private static final int RIGHT_MOUSE_UP = 4;
    private static final int BUTTON_LEFT = 0;
    private static final int BUTTON_RIGHT = 1;

    private final ApplicationServices services =
            Native.load("ApplicationServices", ApplicationServices.class);
    private final int pid = (int) ProcessHandle.current().pid();
    private final LongByReference frontProcess = new LongByReference();
    private final IntByReference frontPid = new IntByReference();
    private final boolean canCheckFocus;

    MacClicker() throws UnavailableException {
        // Without this permission macOS silently drops the events. Requesting it shows the system prompt.
        if (services.CGPreflightPostEventAccess() == 0 && services.CGRequestPostEventAccess() == 0) {
            throw new UnavailableException(Component.translatable("jmolloy.autoclicker.os.error.macos_permission"));
        }
        canCheckFocus = isFrontProcessKnown();
    }

    @Override
    void click(MouseButton button) {
        press(button);
        release(button);
    }

    @Override
    void press(MouseButton button) {
        post(button, button == MouseButton.LEFT ? LEFT_MOUSE_DOWN : RIGHT_MOUSE_DOWN);
    }

    @Override
    void release(MouseButton button) {
        post(button, button == MouseButton.LEFT ? LEFT_MOUSE_UP : RIGHT_MOUSE_UP);
    }

    @Override
    synchronized boolean isGameFocused() {
        return !canCheckFocus || getFrontPid() == pid;
    }

    private boolean isFrontProcessKnown() {
        try {
            return getFrontPid() > 0;
        } catch (UnsatisfiedLinkError e) {
            // These functions are deprecated, so a future macOS may not have them.
            return false;
        }
    }

    /** Returns 0 if it isn't known. */
    private int getFrontPid() {
        if (services.GetFrontProcess(frontProcess) != 0 || services.GetProcessPID(frontProcess, frontPid) != 0) {
            return 0;
        }
        return frontPid.getValue();
    }

    private void post(MouseButton button, int type) {
        Pointer current = services.CGEventCreate(null);
        if (current == null) {
            return;
        }
        CGPoint.ByValue cursor = services.CGEventGetLocation(current);
        services.CFRelease(current);

        Pointer event = services.CGEventCreateMouseEvent(null, type, cursor,
                button == MouseButton.LEFT ? BUTTON_LEFT : BUTTON_RIGHT);
        if (event == null) {
            return;
        }
        services.CGEventPost(HID_EVENT_TAP, event);
        services.CFRelease(event);
    }

    // JNA needs access to these from its own package.
    public interface ApplicationServices extends Library {
        byte CGPreflightPostEventAccess();

        byte CGRequestPostEventAccess();

        Pointer CGEventCreate(Pointer source);

        CGPoint.ByValue CGEventGetLocation(Pointer event);

        Pointer CGEventCreateMouseEvent(Pointer source, int type, CGPoint.ByValue position, int button);

        void CGEventPost(int tap, Pointer event);

        void CFRelease(Pointer object);

        /** The result is a ProcessSerialNumber, a structure of two 32-bit integers. */
        short GetFrontProcess(LongByReference process);

        int GetProcessPID(LongByReference process, IntByReference pid);
    }

    @Structure.FieldOrder({"x", "y"})
    public static class CGPoint extends Structure {
        public double x;
        public double y;

        public static class ByValue extends CGPoint implements Structure.ByValue {
        }
    }
}
