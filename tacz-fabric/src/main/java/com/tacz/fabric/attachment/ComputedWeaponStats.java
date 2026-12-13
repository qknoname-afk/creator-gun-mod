package com.tacz.fabric.attachment;

import com.tacz.fabric.weapon.WeaponDefinition;

import java.util.Collection;

/**
 * Aggregates base WeaponDefinition statistics with all currently installed attachments.
 */
public record ComputedWeaponStats(
        float damage,
        float bulletSpeed,
        int magazineCapacity,
        float pitchRecoilDeg,
        float yawRecoilDeg,
        float hipSpreadDeg,
        float adsSpreadDeg,
        float adsTimeSec,
        float scopeZoomFactor,
        boolean suppressed
) {
    public static ComputedWeaponStats compute(WeaponDefinition base, Collection<AttachmentDefinition> attachments) {
        float dmg = base.bulletDamage();
        float speedMult = 1.0f;
        float pitchMult = 1.0f;
        float yawMult = 1.0f;
        float spreadMult = 1.0f;
        float adsMult = 1.0f;
        int magTier = 0;
        float zoom = 1.0f;
        boolean suppressed = false;

        for (AttachmentDefinition att : attachments) {
            if (att == null) continue;
            dmg += att.damageBonus();
            speedMult *= att.velocityMult();
            pitchMult *= att.recoilPitchMult();
            yawMult *= att.recoilYawMult();
            spreadMult *= att.spreadMult();
            adsMult *= att.adsTimeMult();
            magTier = Math.max(magTier, att.extendedMagTier());
            if (att.slot() == AttachmentSlot.SCOPE && att.scopeZoomFactor() > 1.0f) {
                zoom = att.scopeZoomFactor();
            }
            if (att.suppressed()) {
                suppressed = true;
            }
        }

        return new ComputedWeaponStats(
                Math.max(0.5f, dmg),
                base.bulletSpeed() * speedMult,
                base.getCapacityForExtendedMagTier(magTier),
                base.pitchRecoilDeg() * pitchMult,
                base.yawRecoilDeg() * yawMult,
                base.hipSpreadDeg() * spreadMult,
                base.adsSpreadDeg() * spreadMult,
                base.adsTimeSec() * adsMult,
                zoom,
                suppressed
        );
    }
}
