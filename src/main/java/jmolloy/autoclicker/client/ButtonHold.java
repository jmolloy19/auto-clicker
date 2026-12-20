package jmolloy.autoclicker.client;

/** Keeps one button held down, and remembers which clicker has to release it. */
final class ButtonHold {
    private final MouseButton button;
    private Clicker holder;

    ButtonHold(MouseButton button) {
        this.button = button;
    }

    /** Must be called every tick with the clicker that should hold the button, or null for none. */
    void update(Clicker wanted) {
        if (holder != null && holder != wanted) {
            holder.release(button);
        }
        holder = wanted;
        if (wanted != null) {
            wanted.hold(button);
        }
    }

    boolean isHeld() {
        return holder != null;
    }
}
