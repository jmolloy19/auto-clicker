package jmolloy.autoclicker.client;

import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef.DWORD;
import com.sun.jna.platform.win32.WinUser.INPUT;
import com.sun.jna.ptr.IntByReference;

final class WindowsClicker extends OsClicker {
    private static final int MOUSEEVENTF_LEFTDOWN = 0x0002;
    private static final int MOUSEEVENTF_LEFTUP = 0x0004;
    private static final int MOUSEEVENTF_RIGHTDOWN = 0x0008;
    private static final int MOUSEEVENTF_RIGHTUP = 0x0010;
    private static final int SM_SWAPBUTTON = 23;

    private final int pid = (int) ProcessHandle.current().pid();
    private final IntByReference foregroundPid = new IntByReference();

    WindowsClicker() {
        // Fail here rather than on the first click if user32 can't be loaded.
        User32.INSTANCE.GetSystemMetrics(SM_SWAPBUTTON);
    }

    @Override
    void click(MouseButton button) {
        send(downFlag(button), upFlag(button));
    }

    @Override
    void press(MouseButton button) {
        send(downFlag(button));
    }

    @Override
    void release(MouseButton button) {
        send(upFlag(button));
    }

    @Override
    synchronized boolean isGameFocused() {
        // Not set if there is no foreground window, such as while the screen is locked.
        foregroundPid.setValue(0);
        User32.INSTANCE.GetWindowThreadProcessId(User32.INSTANCE.GetForegroundWindow(), foregroundPid);
        return foregroundPid.getValue() == pid;
    }

    private static int downFlag(MouseButton button) {
        return isPhysicalLeft(button) ? MOUSEEVENTF_LEFTDOWN : MOUSEEVENTF_RIGHTDOWN;
    }

    private static int upFlag(MouseButton button) {
        return isPhysicalLeft(button) ? MOUSEEVENTF_LEFTUP : MOUSEEVENTF_RIGHTUP;
    }

    /** SendInput takes physical buttons, which Windows then swaps for left-handed setups. */
    private static boolean isPhysicalLeft(MouseButton button) {
        boolean swapped = User32.INSTANCE.GetSystemMetrics(SM_SWAPBUTTON) != 0;
        return (button == MouseButton.LEFT) != swapped;
    }

    private static void send(int... flags) {
        INPUT[] inputs = (INPUT[]) new INPUT().toArray(flags.length);
        for (int i = 0; i < flags.length; i++) {
            inputs[i].type = new DWORD(INPUT.INPUT_MOUSE);
            inputs[i].input.setType("mi");
            inputs[i].input.mi.dwFlags = new DWORD(flags[i]);
        }
        User32.INSTANCE.SendInput(new DWORD(inputs.length), inputs, inputs[0].size());
    }
}
