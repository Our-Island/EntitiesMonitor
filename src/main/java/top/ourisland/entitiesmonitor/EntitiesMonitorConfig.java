package top.ourisland.entitiesmonitor;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class EntitiesMonitorConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public int threshold = 800;
    public int checkIntervalTicks = 100;
    public int cooldownTicks = 200;
    public boolean overlay = false;

    public String messageTemplate = "[EntitiesMonitor] TOO MANY ENTITIES!!!!! {count} (Threshold {threshold})";

    public static EntitiesMonitorConfig loadOrCreate(Path path) {
        EntitiesMonitorConfig cfg = new EntitiesMonitorConfig();
        if (Files.exists(path)) {
            try {
                String json = Files.readString(path, StandardCharsets.UTF_8);
                EntitiesMonitorConfig loaded = GSON.fromJson(json, EntitiesMonitorConfig.class);
                if (loaded != null) cfg = loaded;
            } catch (Exception ignored) {
            }
        }

        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(cfg), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }

        return cfg;
    }
}
