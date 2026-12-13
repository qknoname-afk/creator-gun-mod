package dev.aeronautics.fabric.client.rendering;

import dev.aeronautics.fabric.entities.ContraptionEntity;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Flight telemetry HUD overlay displayed when piloting a ContraptionEntity.
 */
public class AeroHudOverlay implements HudElement {
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!(mc.player.getVehicle() instanceof ContraptionEntity contraption)) return;

        int x = 12;
        int y = graphics.guiHeight() - 74;
        graphics.fill(x - 4, y - 4, x + 178, y + 62, 0x99101820);

        double speed = contraption.getDeltaMovement().length() * 20.0;
        double altitude = contraption.getY();
        float rpm = contraption.getSyncedRpm();
        float tempK = contraption.getSyncedBalloonTemp();

        graphics.text(mc.font, "CREATE AERONAUTICS TELEMETRY", x, y, 0xFFE6B84C);
        graphics.text(mc.font, String.format("ALT: %.1f m   SPD: %.1f m/s", altitude, speed), x, y + 14, 0xFFFFFFFF);
        graphics.text(mc.font, String.format("PROP: %.0f RPM", rpm), x, y + 26, 0xFF8BE9FD);
        graphics.text(mc.font, String.format("ENVELOPE: %.1f K (%.0f C)", tempK, tempK - 273.15f), x, y + 38, 0xFFFF9E64);
        graphics.text(mc.font, "W/S:Thr A/D:Yaw Space:Burn Shift:Vent", x, y + 50, 0xFFAAAAAA);
    }
}
