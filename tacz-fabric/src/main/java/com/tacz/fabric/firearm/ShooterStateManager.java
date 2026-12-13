package com.tacz.fabric.firearm;

import com.tacz.fabric.attachment.AttachmentDefinition;
import com.tacz.fabric.attachment.ComputedWeaponStats;
import com.tacz.fabric.projectile.KineticBulletEntity;
import com.tacz.fabric.registration.TaczRegistries;
import com.tacz.fabric.weapon.FireMode;
import com.tacz.fabric.weapon.GunpackLoader;
import com.tacz.fabric.weapon.ModernKineticGunItem;
import com.tacz.fabric.weapon.WeaponDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative per-player firearm state manager handling shooting,
 * projectile spawning, recoil sync, reloading from inventory ammo, fire mode cycling,
 * and attachment mounting.
 */
public final class ShooterStateManager {
    private static final Map<String, FirearmState> STATES = new ConcurrentHashMap<>();
    private static final Random RANDOM = new Random();

    private ShooterStateManager() {}

    public static FirearmState getOrCreate(UUID playerId, String weaponId) {
        String key = playerId + "|" + weaponId;
        return STATES.computeIfAbsent(key, k -> {
            WeaponDefinition def = GunpackLoader.get(weaponId);
            if (def == null) {
                def = GunpackLoader.all().iterator().next();
            }
            return new FirearmState(def);
        });
    }

    public static void tickPlayer(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof ModernKineticGunItem gunItem)) return;

        FirearmState state = getOrCreate(player.getUUID(), gunItem.getWeaponId());
        int reserve = countReserveAmmo(player, state.getDefinition().ammoId());
        int consumed = state.tick(reserve);
        if (consumed > 0) {
            consumeReserveAmmo(player, state.getDefinition().ammoId(), consumed);
            player.level().playSound(null, player.blockPosition(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 0.7f, 1.35f);
        }
    }

    public static boolean handleShoot(ServerPlayer player, boolean aiming) {
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof ModernKineticGunItem gunItem)) return false;

        FirearmState state = getOrCreate(player.getUUID(), gunItem.getWeaponId());
        state.setAiming(aiming);
        if (!state.tryFire()) {
            if (state.getTotalLoadedAmmo() == 0 && !state.isReloading()) {
                player.level().playSound(null, player.blockPosition(), TaczRegistries.SOUND_DRY_FIRE, SoundSource.PLAYERS, 0.8f, 1.0f);
            }
            return false;
        }

        WeaponDefinition def = state.getDefinition();
        ComputedWeaponStats stats = state.getComputedStats();
        ServerLevel level = (ServerLevel) player.level();
        Vec3 eyePos = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        float spreadDeg = aiming ? stats.adsSpreadDeg() : stats.hipSpreadDeg();
        double blocksPerTick = Math.max(1.5, (stats.bulletSpeed() * 2.0) / 20.0);

        for (int i = 0; i < def.pelletCount(); i++) {
            Vec3 dir = applySpread(look, spreadDeg);
            KineticBulletEntity bullet = new KineticBulletEntity(TaczRegistries.KINETIC_BULLET, level);
            bullet.configure(
                    player,
                    eyePos.add(dir.scale(0.35)),
                    dir.scale(blocksPerTick),
                    stats.damage(),
                    def.bulletGravity(),
                    def.bulletFriction(),
                    def.armorIgnore(),
                    def.headshotMultiplier(),
                    def.pierceCount(),
                    def.damageFalloff()
            );
            level.addFreshEntity(bullet);
        }

        float vol = stats.suppressed() ? 0.55f : 1.5f;
        var shootSound = stats.suppressed()
                ? TaczRegistries.SOUND_SHOOT_SILENCE
                : (def.bulletDamage() >= 18.0f ? TaczRegistries.SOUND_SHOOT_SNIPER
                : ("tacz_fabric:9mm".equals(def.ammoId()) ? TaczRegistries.SOUND_SHOOT_PISTOL : TaczRegistries.SOUND_SHOOT_RIFLE));
        level.playSound(null, player.blockPosition(), shootSound, SoundSource.PLAYERS, vol, 0.95f + RANDOM.nextFloat() * 0.1f);
        return true;
    }

    public static void handleReload(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof ModernKineticGunItem gunItem)) return;

        FirearmState state = getOrCreate(player.getUUID(), gunItem.getWeaponId());
        int reserve = player.isCreative() ? 999 : countReserveAmmo(player, state.getDefinition().ammoId());
        if (state.startReload(reserve)) {
            player.level().playSound(null, player.blockPosition(), TaczRegistries.SOUND_RELOAD, SoundSource.PLAYERS, 0.9f, 1.0f);
            player.sendOverlayMessage(Component.literal("Reloading " + state.getDefinition().displayName() + "..."));
        }
    }

    public static void handleCycleFireMode(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof ModernKineticGunItem gunItem)) return;

        FirearmState state = getOrCreate(player.getUUID(), gunItem.getWeaponId());
        FireMode next = state.cycleFireMode();
        player.level().playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.6f, 1.4f);
        player.sendOverlayMessage(Component.literal("Fire Mode: " + next.name()));
    }

    public static void handleEquipAttachment(ServerPlayer player, AttachmentDefinition att) {
        ItemStack held = player.getMainHandItem();
        if (!(held.getItem() instanceof ModernKineticGunItem gunItem)) return;
        FirearmState state = getOrCreate(player.getUUID(), gunItem.getWeaponId());
        state.equipAttachment(att);
        player.sendOverlayMessage(Component.literal("Mounted " + att.displayName() + " [" + att.slot().name() + "]"));
    }

    private static Vec3 applySpread(Vec3 dir, float spreadDeg) {
        if (spreadDeg <= 0.001f) return dir.normalize();
        double rad = Math.toRadians(spreadDeg);
        double dx = (RANDOM.nextGaussian()) * rad * 0.5;
        double dy = (RANDOM.nextGaussian()) * rad * 0.5;
        double dz = (RANDOM.nextGaussian()) * rad * 0.5;
        return dir.add(dx, dy, dz).normalize();
    }

    public static int countReserveAmmo(ServerPlayer player, String ammoId) {
        if (player.isCreative()) return 999;
        Item target = TaczRegistries.getAmmoItem(ammoId);
        if (target == null) return 0;
        int total = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(target)) total += st.getCount();
        }
        return total;
    }

    private static void consumeReserveAmmo(ServerPlayer player, String ammoId, int amount) {
        if (player.isCreative()) return;
        Item target = TaczRegistries.getAmmoItem(ammoId);
        if (target == null) return;
        int left = amount;
        for (int i = 0; i < player.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st.is(target)) {
                int take = Math.min(left, st.getCount());
                st.shrink(take);
                left -= take;
            }
        }
    }
}
