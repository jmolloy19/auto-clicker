package jmolloy.autoclicker.client;

public enum ClickBackend {
    IN_GAME("jmolloy.autoclicker.backend.in_game"),
    OS("jmolloy.autoclicker.backend.os");

    public final String translationKey;

    ClickBackend(String translationKey) {
        this.translationKey = translationKey;
    }
}
