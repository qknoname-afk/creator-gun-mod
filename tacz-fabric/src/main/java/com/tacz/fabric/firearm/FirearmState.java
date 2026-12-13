package com.tacz.fabric.firearm;

import com.tacz.fabric.attachment.AttachmentDefinition;
import com.tacz.fabric.attachment.AttachmentSlot;
import com.tacz.fabric.attachment.ComputedWeaponStats;
import com.tacz.fabric.weapon.BoltType;
import com.tacz.fabric.weapon.FireMode;
import com.tacz.fabric.weapon.WeaponDefinition;

import java.util.EnumMap;
import java.util.Map;

/**
 * Authoritative firearm runtime state machine supporting magazine capacity,
 * closed-bolt chambered rounds (+1), fire mode cycling, tactical vs. empty reloads,
 * manual bolt cycling, ADS progress, inspection, and modular attachments.
 */
public class FirearmState {
    private final WeaponDefinition definition;
    private final Map<AttachmentSlot, AttachmentDefinition> attachments = new EnumMap<>(AttachmentSlot.class);

    private int magazineAmmo;
    private boolean bulletInChamber;
    private int fireModeIndex;
    private int fireCooldownTicks;
    private int reloadTicksRemaining;
    private int reloadTotalTicks;
    private boolean reloadingFromEmpty;
    private int boltCycleTicksRemaining;
    private int inspectTicksRemaining;
    private float adsProgress;
    private boolean aiming;

    public FirearmState(WeaponDefinition definition) {
        this.definition = definition;
        this.magazineAmmo = definition.magazineCapacity();
        this.bulletInChamber = definition.boltType() != BoltType.OPEN_BOLT;
    }

    public WeaponDefinition getDefinition() {
        return definition;
    }

    public ComputedWeaponStats getComputedStats() {
        return ComputedWeaponStats.compute(definition, attachments.values());
    }

    public void equipAttachment(AttachmentDefinition att) {
        if (att == null) return;
        attachments.put(att.slot(), att);
        int maxCap = getComputedStats().magazineCapacity();
        if (magazineAmmo > maxCap) {
            magazineAmmo = maxCap;
        }
    }

    public AttachmentDefinition removeAttachment(AttachmentSlot slot) {
        AttachmentDefinition removed = attachments.remove(slot);
        int maxCap = getComputedStats().magazineCapacity();
        if (magazineAmmo > maxCap) {
            magazineAmmo = maxCap;
        }
        return removed;
    }

    public Map<AttachmentSlot, AttachmentDefinition> getAttachments() {
        return attachments;
    }

    public FireMode getFireMode() {
        if (definition.fireModes().isEmpty()) return FireMode.SEMI;
        return definition.fireModes().get(fireModeIndex % definition.fireModes().size());
    }

    public FireMode cycleFireMode() {
        if (!definition.fireModes().isEmpty()) {
            fireModeIndex = (fireModeIndex + 1) % definition.fireModes().size();
        }
        return getFireMode();
    }

    public int getTotalLoadedAmmo() {
        return magazineAmmo + (bulletInChamber ? 1 : 0);
    }

    public int getMagazineAmmo() {
        return magazineAmmo;
    }

    public boolean hasBulletInChamber() {
        return bulletInChamber;
    }

    public boolean isReloading() {
        return reloadTicksRemaining > 0;
    }

    public float getReloadProgress() {
        if (reloadTotalTicks <= 0 || reloadTicksRemaining <= 0) return 0f;
        return 1.0f - ((float) reloadTicksRemaining / reloadTotalTicks);
    }

    public boolean isInspecting() {
        return inspectTicksRemaining > 0;
    }

    public boolean canShoot() {
        if (fireCooldownTicks > 0 || reloadTicksRemaining > 0 || boltCycleTicksRemaining > 0) return false;
        if (definition.boltType() == BoltType.OPEN_BOLT) {
            return magazineAmmo > 0;
        }
        return bulletInChamber || magazineAmmo > 0;
    }

    /**
     * Attempts to consume one round and initiate recoil/cooldown/bolt-cycle.
     * Returns true if a shot was fired.
     */
    public boolean tryFire() {
        if (!canShoot()) return false;
        inspectTicksRemaining = 0;

        if (definition.boltType() == BoltType.OPEN_BOLT) {
            magazineAmmo--;
        } else {
            if (bulletInChamber) {
                bulletInChamber = false;
                if (magazineAmmo > 0) {
                    magazineAmmo--;
                    bulletInChamber = true;
                }
            } else if (magazineAmmo > 0) {
                magazineAmmo--;
            }
            if (definition.boltType() == BoltType.MANUAL_ACTION) {
                boltCycleTicksRemaining = Math.max(8, definition.getFireCooldownTicks());
            }
        }

        fireCooldownTicks = definition.getFireCooldownTicks();
        return true;
    }

    public boolean startReload(int availableReserveAmmo) {
        if (reloadTicksRemaining > 0 || availableReserveAmmo <= 0) return false;
        int maxMag = getComputedStats().magazineCapacity();
        boolean needsChamber = definition.boltType() != BoltType.OPEN_BOLT && !bulletInChamber;
        if (magazineAmmo >= maxMag && !needsChamber) return false;

        reloadingFromEmpty = (magazineAmmo == 0 && !bulletInChamber);
        float sec = reloadingFromEmpty ? definition.emptyReloadSec() : definition.tacticalReloadSec();
        reloadTotalTicks = Math.max(10, Math.round(sec * 20.0f));
        reloadTicksRemaining = reloadTotalTicks;
        inspectTicksRemaining = 0;
        return true;
    }

    /**
     * Advances timers by 1 game tick. Returns the number of reserve rounds consumed if a reload completes this tick.
     */
    public int tick(int availableReserveAmmo) {
        if (fireCooldownTicks > 0) fireCooldownTicks--;
        if (boltCycleTicksRemaining > 0) boltCycleTicksRemaining--;
        if (inspectTicksRemaining > 0) inspectTicksRemaining--;

        float adsStep = 1.0f / Math.max(1.0f, getComputedStats().adsTimeSec() * 20.0f);
        if (aiming && !isReloading()) {
            adsProgress = Math.min(1.0f, adsProgress + adsStep);
        } else {
            adsProgress = Math.max(0.0f, adsProgress - adsStep * 1.25f);
        }

        if (reloadTicksRemaining > 0) {
            reloadTicksRemaining--;
            if (reloadTicksRemaining == 0) {
                int maxMag = getComputedStats().magazineCapacity();
                int needed = Math.max(0, maxMag - magazineAmmo);
                boolean chamberAfter = definition.boltType() != BoltType.OPEN_BOLT && !bulletInChamber;
                int totalNeeded = needed + (chamberAfter ? 1 : 0);
                int taken = Math.min(totalNeeded, Math.max(0, availableReserveAmmo));
                int remaining = taken;

                if (chamberAfter && remaining > 0) {
                    bulletInChamber = true;
                    remaining--;
                }
                magazineAmmo = Math.min(maxMag, magazineAmmo + remaining);
                return taken;
            }
        }
        return 0;
    }

    public void startInspect() {
        if (!isReloading()) {
            inspectTicksRemaining = 60;
        }
    }

    public void setAiming(boolean aiming) {
        this.aiming = aiming;
    }

    public boolean isAiming() {
        return aiming;
    }

    public float getAdsProgress() {
        return adsProgress;
    }

    public void setAmmoDirect(int mag, boolean chamber) {
        this.magazineAmmo = Math.max(0, mag);
        this.bulletInChamber = chamber;
    }
}
