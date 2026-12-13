package dev.aeronautics.fabric;

import dev.aeronautics.fabric.config.AeroConfig;
import dev.aeronautics.fabric.networking.AeroNetworking;
import dev.aeronautics.fabric.registration.AeroRegistries;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Main entrypoint for Create Aeronautics Fabric (Minecraft 26.4).
 */
public class CreateAeronauticsFabric implements ModInitializer {
    public static final String MOD_ID = "create_aeronautics";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        AeroConfig.load(FabricLoader.getInstance().getConfigDir());
        AeroRegistries.registerAll();
        AeroNetworking.registerCommon();
        LOGGER.info("Create Aeronautics Fabric initialized for Minecraft 26.4.");
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
