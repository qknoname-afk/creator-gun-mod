package com.tacz.fabric.client.hud;

import com.tacz.fabric.client.TaczFabricClient;
import com.tacz.fabric.networking.TaczNetworking;
import com.tacz.fabric.weapon.ModernKineticGunItem;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Tactical TACZ HUD overlay: displays weapon name, magazine + chamber (+1), reserve ammo,
 * fire mode, reload progress bar, and ADS reticle / sniper scope overlay.
 */
public class TaczHudOverlay implements HudElement {
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!(mc.player.getMainHandItem().getItem() instanceof ModernKineticGunItem)) return;

        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        TaczNetworking.WeaponSyncPayload sync = TaczFabricClient.getLastSync();

        // ADS Scope / Optic Overlay
        if (TaczFabricClient.isAiming()) {
            int cx = w / 2;
            int cy = h / 2;
            if (sync != null && sync.scopeZoom() >= 3.5f) {
                // Magnified sniper/ACOG crosshair reticle
                graphics.fill(cx - 80, cy, cx + 80, cy + 1, 0xCC000000);
                graphics.fill(cx, cy - 80, cx + 1, cy + 80, 0xCC000000);
                graphics.fill(cx - 2, cy - 2, cx + 2, cy + 2, 0xFFFF3333);
            } else {
                // Reflex red dot
                graphics.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFF2222);
            }
        }

        // Bottom-right Tactical Ammo Panel
        int panelW = 164;
        int panelH = 54;
        int x = w - panelW - 14;
        int y = h - panelH - 14;
        graphics.fill(x, y, x + panelW, y + panelH, 0xAA0C1016);
        graphics.fill(x, y, x + 3, y + panelH, 0xFFE6A832);

        String name = sync != null ? sync.weaponName() : "TACZ Firearm";
        String ammoText = sync != null
                ? String.format("%d%s / %d   [RES %d]", sync.magAmmo(), sync.chambered() ? "+1" : "", sync.maxMag(), sync.reserveAmmo())
                : "-- / --";
        String modeText = sync != null
                ? String.format("MODE: %s  |  ANIM: %s", sync.fireMode(), TaczFabricClient.getAnimMachine().getCurrentState().name())
                : "MODE: SEMI";

        graphics.text(mc.font, name, x + 8, y + 6, 0xFFFFFFFF);
        graphics.text(mc.font, ammoText, x + 8, y + 20, 0xFFFFD166);
        graphics.text(mc.font, modeText, x + 8, y + 34, 0xFF94A3B8);

        if (sync != null && sync.reloadProgress() > 0.0f) {
            int barW = (int) ((panelW - 16) * sync.reloadProgress());
            graphics.fill(x + 8, y + 46, x + panelW - 8, y + 50, 0xFF2D3748);
            graphics.fill(x + 8, y + 46, x + 8 + barW, y + 50, 0xFF38BDF8);
        }
    }
}
