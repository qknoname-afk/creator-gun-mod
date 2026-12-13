package com.tacz.fabric.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.tacz.fabric.TaczFabric;
import com.tacz.fabric.animation.WeaponAnimationStateMachine;
import com.tacz.fabric.client.hud.TaczHudOverlay;
import com.tacz.fabric.client.rendering.KineticBulletRenderer;
import com.tacz.fabric.config.TaczConfig;
import com.tacz.fabric.firearm.RecoilEngine;
import com.tacz.fabric.networking.TaczNetworking;
import com.tacz.fabric.projectile.KineticBulletEntity;
import com.tacz.fabric.registration.TaczRegistries;
import com.tacz.fabric.weapon.ModernKineticGunItem;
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
 * Client entrypoint for TACZ Fabric 26.4.
 */
public class TaczFabricClient implements ClientModInitializer {
    private static KeyMapping KEY_RELOAD;
    private static KeyMapping KEY_FIRE_MODE;
    private static KeyMapping KEY_INSPECT;
    private static KeyMapping KEY_ADS;

    private static final RecoilEngine RECOIL_ENGINE = new RecoilEngine();
    private static final WeaponAnimationStateMachine ANIM_MACHINE = new WeaponAnimationStateMachine();
    private static TaczNetworking.WeaponSyncPayload lastSync;
    private static boolean aiming = false;
    private static int syncTicker = 0;

    @Override
    public void onInitializeClient() {
        EntityRendererProvider<KineticBulletEntity> bulletProvider = KineticBulletRenderer::new;
        Registry.register(
                BuiltInClientRegistries.ENTITY_RENDERER,
                BuiltInRegistries.ENTITY_TYPE.getKey(TaczRegistries.KINETIC_BULLET),
                bulletProvider
        );

        HudElementRegistry.addLast(TaczFabric.id("weapon_hud"), new TaczHudOverlay());

        KeyMapping.Category cat = KeyMapping.Category.register(TaczFabric.id("controls"));
        KEY_RELOAD = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.tacz_fabric.reload", InputConstants.KEY_R, cat));
        KEY_FIRE_MODE = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.tacz_fabric.fire_mode", InputConstants.KEY_B, cat));
        KEY_INSPECT = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.tacz_fabric.inspect", InputConstants.KEY_H, cat));
        KEY_ADS = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.tacz_fabric.ads", InputConstants.KEY_V, cat));

        ClientPlayNetworking.registerGlobalReceiver(TaczNetworking.WeaponSyncPayload.TYPE, (payload, context) -> {
            context.client().execute(() -> {
                lastSync = payload;
                if (payload.shotConfirmed()) {
                    ANIM_MACHINE.trigger(WeaponAnimationStateMachine.AnimState.SHOOT, 0.12f);
                    if (TaczConfig.get().enableRecoil && context.player() != null) {
                        RECOIL_ENGINE.addShotRecoil(
                                payload.recoilPitch(),
                                payload.recoilYaw(),
                                aiming,
                                context.player().isCrouching()
                        );
                    }
                }
            });
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ANIM_MACHINE.tick(0.05f);
            if (client.player == null) return;

            if (!(client.player.getMainHandItem().getItem() instanceof ModernKineticGunItem)) {
                aiming = false;
                return;
            }

            // Apply smooth recoil camera kick
            RecoilEngine.RecoilStep recoil = RECOIL_ENGINE.consumeTick();
            if (recoil.deltaPitch() != 0f || recoil.deltaYaw() != 0f) {
                client.player.setXRot(client.player.getXRot() - recoil.deltaPitch());
                client.player.setYRot(client.player.getYRot() + recoil.deltaYaw());
            }

            while (KEY_ADS.consumeClick()) {
                aiming = !aiming;
            }
            while (KEY_RELOAD.consumeClick()) {
                ANIM_MACHINE.trigger(WeaponAnimationStateMachine.AnimState.RELOAD_TACTICAL, 2.0f);
                ClientPlayNetworking.send(new TaczNetworking.WeaponActionPayload(TaczNetworking.ActionType.RELOAD.ordinal(), aiming));
            }
            while (KEY_FIRE_MODE.consumeClick()) {
                ClientPlayNetworking.send(new TaczNetworking.WeaponActionPayload(TaczNetworking.ActionType.CYCLE_FIRE_MODE.ordinal(), aiming));
            }
            while (KEY_INSPECT.consumeClick()) {
                ANIM_MACHINE.trigger(WeaponAnimationStateMachine.AnimState.INSPECT, 3.0f);
                ClientPlayNetworking.send(new TaczNetworking.WeaponActionPayload(TaczNetworking.ActionType.INSPECT.ordinal(), aiming));
            }

            // Full-auto firing while holding attack key
            if (client.options.keyAttack.isDown()) {
                ClientPlayNetworking.send(new TaczNetworking.WeaponActionPayload(TaczNetworking.ActionType.SHOOT.ordinal(), aiming));
            }

            // Periodic HUD sync every 10 ticks
            if (++syncTicker >= 10) {
                syncTicker = 0;
                ClientPlayNetworking.send(new TaczNetworking.WeaponActionPayload(TaczNetworking.ActionType.SYNC_REQUEST.ordinal(), aiming));
            }
        });
    }

    public static TaczNetworking.WeaponSyncPayload getLastSync() {
        return lastSync;
    }

    public static boolean isAiming() {
        return aiming;
    }

    public static WeaponAnimationStateMachine getAnimMachine() {
        return ANIM_MACHINE;
    }
}
