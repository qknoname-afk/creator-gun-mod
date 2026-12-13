package com.tacz.fabric.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class TaczConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static TaczConfig instance = new TaczConfig();

    public float globalDamageMultiplier = 1.0f;
    public float globalHeadshotMultiplier = 1.0f;
    public boolean enableRecoil = true;
    public boolean enableScopeOverlay = true;
    public boolean enableExternalGunpacks = true;

    public static TaczConfig get() {
        return instance;
    }

    public static void load(Path configDir) {
        Path file = configDir.resolve("tacz_fabric.json");
        try {
            if (Files.exists(file)) {
                instance = GSON.fromJson(Files.readString(file), TaczConfig.class);
                if (instance == null) instance = new TaczConfig();
            } else {
                Files.createDirectories(configDir);
                Files.writeString(file, GSON.toJson(instance));
            }
        } catch (IOException ignored) {
            instance = new TaczConfig();
        }
    }
}
