package dev.aeronautics.fabric.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.aeronautics.fabric.CreateAeronauticsFabric;
import dev.aeronautics.fabric.client.rendering.AeroHudOverlay;
import dev.aeronautics.fabric.client.rendering.ContraptionEntityRenderer;
import dev.aeronautics.fabric.entities.ContraptionEntity;
import dev.aeronautics.fabric.networking.AeroNetworking;
import dev.aeronautics.fabric.registration.AeroRegistries;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Client entrypoint for Create Aeronautics Fabric 26.4.
 */
public class CreateAeronauticsClient implements ClientModInitializer {
    private static KeyMapping KEY_BURNER;
    private static KeyMapping KEY_PITCH_UP;
    private static KeyMapping KEY_PITCH_DOWN;
    private static KeyMapping KEY_ROLL_LEFT;
    private static KeyMapping KEY_ROLL_RIGHT;

    @Override
    public void onInitializeClient() {
        EntityRendererProvider<ContraptionEntity> provider = ContraptionEntityRenderer::new;
        Registry.register(
                BuiltInClientRegistries.ENTITY_RENDERER,
                BuiltInRegistries.ENTITY_TYPE.getKey(AeroRegistries.CONTRAPTION_ENTITY),
                provider
        );

        HudElementRegistry.addLast(CreateAeronauticsFabric.id("flight_hud"), new AeroHudOverlay());

        KeyMapping.Category category = KeyMapping.Category.register(CreateAeronauticsFabric.id("controls"));
        KEY_BURNER = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.create_aeronautics.burner", InputConstants.KEY_SPACE, category));
        KEY_PITCH_UP = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.create_aeronautics.pitch_up", InputConstants.KEY_UP, category));
        KEY_PITCH_DOWN = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.create_aeronautics.pitch_down", InputConstants.KEY_DOWN, category));
        KEY_ROLL_LEFT = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.create_aeronautics.roll_left", InputConstants.KEY_LEFT, category));
        KEY_ROLL_RIGHT = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.create_aeronautics.roll_right", InputConstants.KEY_RIGHT, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || !(client.player.getVehicle() instanceof ContraptionEntity contraption)) {
                return;
            }
            float throttle = 0f;
            if (client.options.keyUp.isDown()) throttle += 1f;
            if (client.options.keyDown.isDown()) throttle -= 1f;

            float yaw = 0f;
            if (client.options.keyLeft.isDown()) yaw += 1f;
            if (client.options.keyRight.isDown()) yaw -= 1f;

            float pitch = 0f;
            if (KEY_PITCH_UP.isDown()) pitch += 1f;
            if (KEY_PITCH_DOWN.isDown()) pitch -= 1f;

            float roll = 0f;
            if (KEY_ROLL_LEFT.isDown()) roll -= 1f;
            if (KEY_ROLL_RIGHT.isDown()) roll += 1f;

            float burner = KEY_BURNER.isDown() ? 1.0f : 0.0f;
            boolean brakeOrVent = client.options.keyShift.isDown();

            ClientPlayNetworking.send(new AeroNetworking.VehicleControlPayload(
                    contraption.getId(), throttle, pitch, yaw, roll, burner, brakeOrVent
            ));
        });
    }
}
