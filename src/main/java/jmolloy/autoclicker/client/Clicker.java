package jmolloy.autoclicker.client;

/** A way of producing clicks that the game will react to. */
interface Clicker {
    void click(MouseButton button);

    /** Holds the button down. Must be called every tick for as long as it should stay down. */
    void hold(MouseButton button);

    void release(MouseButton button);
}
