package com.example.cpvpmacro;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;

public class Config {
    public boolean crystal = true, anchor = true, doubleAnchor = true, autoTotem = false;
    public int placeDelay = 2, hitDelay = 1, switchDelay = 1, glowstoneDelay = 2, explodeDelay = 2;
    public int explodeSlot = 1; // hotbar slot (1-9) used to explode the anchor

    public static Config INSTANCE = new Config();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("cpvpmacro.json"); }

    public static void load() {
        try { if (Files.exists(file())) INSTANCE = GSON.fromJson(Files.readString(file()), Config.class); }
        catch (Exception ignored) { INSTANCE = new Config(); }
        if (INSTANCE == null) INSTANCE = new Config();
    }
    public static void save() {
        try { Files.writeString(file(), GSON.toJson(INSTANCE)); } catch (Exception ignored) {}
    }
}
