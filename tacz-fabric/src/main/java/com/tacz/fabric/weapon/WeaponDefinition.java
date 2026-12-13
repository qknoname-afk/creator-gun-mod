package com.tacz.fabric.weapon;

import java.util.List;

/**
 * Data-driven firearm specification modeled directly after TACZ's gun_data JSON schema.
 */
public record WeaponDefinition(
        String id,
        String displayName,
        String ammoId,
        int rpm,
        int magazineCapacity,
        int[] extendedMagCapacities,
        BoltType boltType,
        List<FireMode> fireModes,
        float bulletDamage,
        float bulletSpeed,
        float bulletGravity,
        float bulletFriction,
        float armorIgnore,
        float headshotMultiplier,
        int pierceCount,
        int pelletCount,
        float hipSpreadDeg,
        float adsSpreadDeg,
        float pitchRecoilDeg,
        float yawRecoilDeg,
        float adsTimeSec,
        float tacticalReloadSec,
        float emptyReloadSec,
        List<DistanceDamageTier> damageFalloff
) {
    public record DistanceDamageTier(float maxDistance, float damage) {}

    public int getFireCooldownTicks() {
        return Math.max(1, Math.round(1200.0f / Math.max(1, rpm)));
    }

    public int getCapacityForExtendedMagTier(int tier) {
        if (tier <= 0 || extendedMagCapacities == null || extendedMagCapacities.length == 0) {
            return magazineCapacity;
        }
        int idx = Math.min(tier - 1, extendedMagCapacities.length - 1);
        return extendedMagCapacities[idx];
    }
}
