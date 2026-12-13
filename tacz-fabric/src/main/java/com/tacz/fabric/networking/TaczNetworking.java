package com.tacz.fabric.networking;

import com.tacz.fabric.TaczFabric;
import com.tacz.fabric.attachment.ComputedWeaponStats;
import com.tacz.fabric.firearm.FirearmState;
import com.tacz.fabric.firearm.ShooterStateManager;
import com.tacz.fabric.weapon.ModernKineticGunItem;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Fabric Networking API payloads for shooting, reloading, fire mode switching,
 * inspection, and S2C weapon state/HUD synchronization.
 */
public final class TaczNetworking {
    public enum ActionType {
        SHOOT,
        RELOAD,
        CYCLE_FIRE_MODE,
        INSPECT,
        SYNC_REQUEST
    }

    public record WeaponActionPayload(int actionOrdinal, boolean aiming) implements CustomPacketPayload {
        public static final Type<WeaponActionPayload> TYPE = new Type<>(TaczFabric.id("weapon_action"));

        public static final StreamCodec<RegistryFriendlyByteBuf, WeaponActionPayload> STREAM_CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeVarInt(p.actionOrdinal);
                            buf.writeBoolean(p.aiming);
                        },
                        buf -> new WeaponActionPayload(buf.readVarInt(), buf.readBoolean())
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record WeaponSyncPayload(
            String weaponName,
            int magAmmo,
            boolean chambered,
            int maxMag,
            int reserveAmmo,
            String fireMode,
            float reloadProgress,
            float scopeZoom,
            boolean shotConfirmed,
            float recoilPitch,
            float recoilYaw
    ) implements CustomPacketPayload {
        public static final Type<WeaponSyncPayload> TYPE = new Type<>(TaczFabric.id("weapon_sync"));

        public static final StreamCodec<RegistryFriendlyByteBuf, WeaponSyncPayload> STREAM_CODEC =
                StreamCodec.of(
                        (buf, p) -> {
                            buf.writeUtf(p.weaponName);
                            buf.writeVarInt(p.magAmmo);
                            buf.writeBoolean(p.chambered);
                            buf.writeVarInt(p.maxMag);
                            buf.writeVarInt(p.reserveAmmo);
                            buf.writeUtf(p.fireMode);
                            buf.writeFloat(p.reloadProgress);
                            buf.writeFloat(p.scopeZoom);
                            buf.writeBoolean(p.shotConfirmed);
                            buf.writeFloat(p.recoilPitch);
                            buf.writeFloat(p.recoilYaw);
                        },
                        buf -> new WeaponSyncPayload(
                                buf.readUtf(),
                                buf.readVarInt(),
                                buf.readBoolean(),
                                buf.readVarInt(),
                                buf.readVarInt(),
                                buf.readUtf(),
                                buf.readFloat(),
                                buf.readFloat(),
                                buf.readBoolean(),
                                buf.readFloat(),
                                buf.readFloat()
                        )
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private TaczNetworking() {}

    public static void registerCommon() {
        PayloadTypeRegistry.serverboundPlay().register(WeaponActionPayload.TYPE, WeaponActionPayload.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay().register(WeaponSyncPayload.TYPE, WeaponSyncPayload.STREAM_CODEC);

        ServerPlayNetworking.registerGlobalReceiver(WeaponActionPayload.TYPE, (payload, context) -> {
            context.server().execute(() -> {
                ServerPlayer player = context.player();
                ActionType[] vals = ActionType.values();
                ActionType action = vals[Math.max(0, Math.min(vals.length - 1, payload.actionOrdinal()))];
                boolean fired = false;
                switch (action) {
                    case SHOOT -> fired = ShooterStateManager.handleShoot(player, payload.aiming());
                    case RELOAD -> ShooterStateManager.handleReload(player);
                    case CYCLE_FIRE_MODE -> ShooterStateManager.handleCycleFireMode(player);
                    case INSPECT -> {
                        if (player.getMainHandItem().getItem() instanceof ModernKineticGunItem gun) {
                            ShooterStateManager.getOrCreate(player.getUUID(), gun.getWeaponId()).startInspect();
                        }
                    }
                    case SYNC_REQUEST -> {}
                }
                sendStateSync(player, fired);
            });
        });
    }

    public static void sendStateSync(ServerPlayer player, boolean shotConfirmed) {
        if (!(player.getMainHandItem().getItem() instanceof ModernKineticGunItem gun)) return;
        FirearmState st = ShooterStateManager.getOrCreate(player.getUUID(), gun.getWeaponId());
        ComputedWeaponStats stats = st.getComputedStats();
        int reserve = ShooterStateManager.countReserveAmmo(player, st.getDefinition().ammoId());
        ServerPlayNetworking.send(player, new WeaponSyncPayload(
                st.getDefinition().displayName(),
                st.getMagazineAmmo(),
                st.hasBulletInChamber(),
                stats.magazineCapacity(),
                reserve,
                st.getFireMode().name(),
                st.getReloadProgress(),
                stats.scopeZoomFactor(),
                shotConfirmed,
                stats.pitchRecoilDeg(),
                stats.yawRecoilDeg()
        ));
    }
}
