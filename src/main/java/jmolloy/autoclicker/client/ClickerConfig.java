package jmolloy.autoclicker.client;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import net.fabricmc.loader.api.FabricLoader;

public class ClickerConfig {
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("auto-clicker.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public transient volatile boolean active = false;

    public volatile boolean leftEnabled = true;
    public volatile boolean rightEnabled = true;

    public volatile long leftIntervalMs = 50;
    public volatile long rightIntervalMs = 50;

    public volatile boolean leftMobInSightOnly = false;
    public volatile boolean leftRespectAttackCooldown = false;

    public volatile boolean holdLeft = false;
    public volatile boolean holdRight = false;

    public static ClickerConfig load() {
        if (Files.exists(PATH)) {
            try (Reader r = Files.newBufferedReader(PATH)) {
                ClickerConfig loaded = GSON.fromJson(r, ClickerConfig.class);
                if (loaded != null) {
                    return loaded;
                }
            } catch (IOException | JsonParseException ignored) {
            }
        }
        return new ClickerConfig();
    }

    public void save() {
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer w = Files.newBufferedWriter(PATH)) {
                GSON.toJson(this, w);
            }
        } catch (IOException ignored) {
        }
    }
}
