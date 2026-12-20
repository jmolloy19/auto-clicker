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

    public static final long MIN_INTERVAL_MS = 1;
    public static final long MAX_INTERVAL_MS = 99_999;

    public transient volatile boolean active = false;

    public volatile ClickBackend backend = ClickBackend.IN_GAME;

    public volatile boolean leftEnabled = true;
    public volatile boolean rightEnabled = true;

    public volatile long leftIntervalMs = 50;
    public volatile long rightIntervalMs = 50;

    public volatile boolean mobMode = false;
    public volatile boolean leftRespectAttackCooldown = false;

    public volatile boolean holdLeft = false;
    public volatile boolean holdRight = false;

    public static ClickerConfig load() {
        if (Files.exists(PATH)) {
            try (Reader r = Files.newBufferedReader(PATH)) {
                ClickerConfig loaded = GSON.fromJson(r, ClickerConfig.class);
                if (loaded != null) {
                    loaded.sanitize();
                    return loaded;
                }
            } catch (IOException | JsonParseException ignored) {
            }
        }
        return new ClickerConfig();
    }

    private void sanitize() {
        if (backend == null) {
            backend = ClickBackend.IN_GAME;
        }
        leftIntervalMs = Math.clamp(leftIntervalMs, MIN_INTERVAL_MS, MAX_INTERVAL_MS);
        rightIntervalMs = Math.clamp(rightIntervalMs, MIN_INTERVAL_MS, MAX_INTERVAL_MS);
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
