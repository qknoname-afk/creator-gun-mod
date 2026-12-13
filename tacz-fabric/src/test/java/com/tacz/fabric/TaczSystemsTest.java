package com.tacz.fabric;

import com.tacz.fabric.animation.WeaponAnimationStateMachine;
import com.tacz.fabric.attachment.AttachmentDefinition;
import com.tacz.fabric.attachment.ComputedWeaponStats;
import com.tacz.fabric.firearm.FirearmState;
import com.tacz.fabric.firearm.RecoilEngine;
import com.tacz.fabric.projectile.BallisticsMath;
import com.tacz.fabric.weapon.FireMode;
import com.tacz.fabric.weapon.GunpackLoader;
import com.tacz.fabric.weapon.WeaponDefinition;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TaczSystemsTest {

    @BeforeAll
    static void setup() {
        GunpackLoader.initDefaults();
    }

    @Test
    void all70ExtractedTaczWeaponsLoadFromGunpackManifest() {
        assertTrue(GunpackLoader.all().size() >= 70, "Expected at least 70 TACZ weapons, found " + GunpackLoader.all().size());
        assertNotNull(GunpackLoader.get("tacz_fabric:ak47"));
        assertNotNull(GunpackLoader.get("tacz_fabric:m4a1"));
        assertNotNull(GunpackLoader.get("tacz_fabric:ai_awp"));
        assertNotNull(GunpackLoader.get("tacz_fabric:rpg7"));
        assertNotNull(GunpackLoader.get("tacz_fabric:minigun"));
    }

    @Test
    void closedBoltChamberAndReloadMechanics() {
        WeaponDefinition ak = GunpackLoader.get("tacz_fabric:ak47");
        assertNotNull(ak);
        FirearmState state = new FirearmState(ak);
        assertEquals(31, state.getTotalLoadedAmmo(), "Closed-bolt rifle starts 30+1");

        assertTrue(state.tryFire());
        assertEquals(30, state.getTotalLoadedAmmo());
        assertTrue(state.hasBulletInChamber());

        // Drain magazine & chamber
        state.setAmmoDirect(0, false);
        assertFalse(state.tryFire());
        assertTrue(state.startReload(60));
        assertTrue(state.isReloading());

        int consumed = 0;
        for (int i = 0; i < 60; i++) {
            consumed += state.tick(60 - consumed);
        }
        assertFalse(state.isReloading());
        assertEquals(31, consumed, "Empty reload fills 30 mag + 1 chamber");
        assertEquals(31, state.getTotalLoadedAmmo());
    }

    @Test
    void attachmentModifierStackingAndExtendedMag() {
        WeaponDefinition ak = GunpackLoader.get("tacz_fabric:ak47");
        ComputedWeaponStats base = ComputedWeaponStats.compute(ak, List.of());
        ComputedWeaponStats modded = ComputedWeaponStats.compute(ak, List.of(
                AttachmentDefinition.ACOG_4X,
                AttachmentDefinition.SUPPRESSOR,
                AttachmentDefinition.VERTICAL_GRIP,
                AttachmentDefinition.EXTENDED_MAG_2
        ));

        assertEquals(30, base.magazineCapacity());
        assertEquals(37, modded.magazineCapacity(), "Extended Mag Mk.II expands AK-47 to 37 rounds");
        assertTrue(modded.pitchRecoilDeg() < base.pitchRecoilDeg());
        assertTrue(modded.suppressed());
        assertEquals(4.0f, modded.scopeZoomFactor(), 1e-4f);
    }

    @Test
    void distanceDamageFalloffHeadshotAndArmorIgnore() {
        WeaponDefinition ak = GunpackLoader.get("tacz_fabric:ak47");
        float close = BallisticsMath.computeDistanceDamage(ak.bulletDamage(), 15f, ak.damageFalloff());
        float mid = BallisticsMath.computeDistanceDamage(ak.bulletDamage(), 45f, ak.damageFalloff());
        float far = BallisticsMath.computeDistanceDamage(ak.bulletDamage(), 120f, ak.damageFalloff());

        assertEquals(9.0f, close, 1e-4f);
        assertEquals(7.5f, mid, 1e-4f);
        assertEquals(6.0f, far, 1e-4f);

        float bodyDmg = BallisticsMath.computeFinalDamage(9.0f, false, 1.5f, 15.0f, 0.25f);
        float headDmg = BallisticsMath.computeFinalDamage(9.0f, true, 1.5f, 15.0f, 0.25f);
        assertTrue(headDmg > bodyDmg * 1.45f);
    }

    @Test
    void lenientTaczGunpackJsonParserHandlesComments() {
        String sampleTaczJson = """
                {
                  // TACZ style comment
                  "ammo": "tacz:556x45",
                  "ammo_amount": 30,
                  "extended_mag_ammo_amount": [35, 42, 50],
                  "bolt": "closed_bolt",
                  "rpm": 750,
                  "fire_mode": ["auto", "semi"],
                  "bullet": {
                    "damage": 8.5,
                    "speed": 260,
                    "gravity": 0.14,
                    "friction": 0.015,
                    "pierce": 2,
                    "extra_damage": {
                      "armor_ignore": 0.3,
                      "head_shot_multiplier": 1.6,
                      "damage_adjust": [
                        {"distance": 40, "damage": 8.5},
                        {"distance": "infinite", "damage": 5.5}
                      ]
                    }
                  }
                }
                """;
        WeaponDefinition parsed = GunpackLoader.parseTaczGunJson("custom:test_rifle", "Test Rifle", sampleTaczJson);
        assertEquals(750, parsed.rpm());
        assertEquals(2, parsed.pierceCount());
        assertEquals(FireMode.AUTO, parsed.fireModes().getFirst());
        assertEquals(42, parsed.getCapacityForExtendedMagTier(2));
    }

    @Test
    void recoilEngineAndAnimationStateMachineProgress() {
        RecoilEngine recoil = new RecoilEngine();
        recoil.addShotRecoil(2.0f, 0.5f, false, false);
        assertTrue(recoil.getPendingPitch() > 1.0f);
        RecoilEngine.RecoilStep step = recoil.consumeTick();
        assertTrue(step.deltaPitch() > 0.5f);

        WeaponAnimationStateMachine anim = new WeaponAnimationStateMachine();
        anim.trigger(WeaponAnimationStateMachine.AnimState.RELOAD_EMPTY, 2.0f);
        anim.tick(1.0f);
        assertEquals(WeaponAnimationStateMachine.AnimState.RELOAD_EMPTY, anim.getCurrentState());
        assertEquals(0.5f, anim.getNormalizedProgress(), 1e-4f);
        anim.tick(1.1f);
        assertEquals(WeaponAnimationStateMachine.AnimState.IDLE, anim.getCurrentState());
    }
}
