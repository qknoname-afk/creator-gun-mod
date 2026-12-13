package dev.aeronautics.fabric.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Configuration for Create Aeronautics Fabric 26.4.
 */
public class AeroConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static AeroConfig instance = new AeroConfig();

    public int maxContraptionBlocks = 2048;
    public double gravity = 9.81;
    public double maxLinearSpeed = 55.0;
    public int physicsSubsteps = 4;
    public double levititeLiftPerBlock = 240.0;
    public boolean enableHotAirBuoyancy = true;
    public boolean enableAerodynamicLift = true;
    public boolean enableWheelSuspension = true;

    public static AeroConfig get() {
        return instance;
    }

    public static void load(Path configDir) {
        Path file = configDir.resolve("create_aeronautics_fabric.json");
        try {
            if (Files.exists(file)) {
                instance = GSON.fromJson(Files.readString(file), AeroConfig.class);
                if (instance == null) instance = new AeroConfig();
            } else {
                Files.createDirectories(configDir);
                Files.writeString(file, GSON.toJson(instance));
            }
        } catch (IOException ignored) {
            instance = new AeroConfig();
        }
    }
}
