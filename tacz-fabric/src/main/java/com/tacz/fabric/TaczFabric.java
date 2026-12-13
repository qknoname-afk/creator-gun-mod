package com.tacz.fabric;

import com.tacz.fabric.config.TaczConfig;
import com.tacz.fabric.firearm.ShooterStateManager;
import com.tacz.fabric.networking.TaczNetworking;
import com.tacz.fabric.registration.TaczRegistries;
import com.tacz.fabric.weapon.GunpackLoader;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/**
 * Main entrypoint for Timeless and Classics Zero (TACZ) Fabric 26.4.
 */
public class TaczFabric implements ModInitializer {
    public static final String MOD_ID = "tacz_fabric";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        Path configDir = FabricLoader.getInstance().getConfigDir();
        TaczConfig.load(configDir);
        GunpackLoader.initDefaults();
        if (TaczConfig.get().enableExternalGunpacks) {
            int ext = GunpackLoader.loadExternalGunpacks(configDir.resolve("tacz_fabric").resolve("custom"));
            LOGGER.info("TACZ Fabric loaded {} built-in + {} external gunpack weapon definitions.",
                    GunpackLoader.all().size() - ext, ext);
        }
        TaczRegistries.registerAll();
        TaczNetworking.registerCommon();

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                ShooterStateManager.tickPlayer(player);
            }
        });

        LOGGER.info("TACZ Fabric initialized for Minecraft 26.4.");
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
