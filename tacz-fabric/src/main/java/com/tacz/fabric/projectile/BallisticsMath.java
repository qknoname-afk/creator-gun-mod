package com.tacz.fabric.projectile;

import com.tacz.fabric.weapon.WeaponDefinition;

import java.util.List;

/**
 * Authentic TACZ ballistic math: piecewise distance-damage falloff, armor penetration,
 * headshot multiplier, and drag/gravity velocity stepping.
 */
public final class BallisticsMath {
    private BallisticsMath() {}

    public static float computeDistanceDamage(
            float baseDamage,
            float distanceTraveled,
            List<WeaponDefinition.DistanceDamageTier> tiers
    ) {
        if (tiers == null || tiers.isEmpty()) {
            return baseDamage;
        }
        for (WeaponDefinition.DistanceDamageTier tier : tiers) {
            if (distanceTraveled <= tier.maxDistance()) {
                return tier.damage();
            }
        }
        return tiers.getLast().damage();
    }

    /**
     * Computes final hit damage factoring headshot multiplier and armor penetration ratio.
     */
    public static float computeFinalDamage(
            float rawDamage,
            boolean isHeadshot,
            float headshotMultiplier,
            float targetArmorPoints,
            float armorIgnoreRatio
    ) {
        float dmg = isHeadshot ? rawDamage * Math.max(1.0f, headshotMultiplier) : rawDamage;
        float effectiveArmor = Math.max(0.0f, targetArmorPoints * (1.0f - Math.max(0.0f, Math.min(1.0f, armorIgnoreRatio))));
        // Standard Minecraft-inspired armor mitigation curve
        float reduction = Math.min(0.80f, effectiveArmor * 0.032f);
        return Math.max(0.5f, dmg * (1.0f - reduction));
    }
}
