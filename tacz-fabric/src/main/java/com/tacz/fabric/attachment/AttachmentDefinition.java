package com.tacz.fabric.attachment;

/**
 * Modular weapon attachment specification with additive/multiplicative stat modifiers.
 */
public record AttachmentDefinition(
        String id,
        String displayName,
        AttachmentSlot slot,
        float recoilPitchMult,
        float recoilYawMult,
        float spreadMult,
        float adsTimeMult,
        float damageBonus,
        float velocityMult,
        int extendedMagTier,
        float scopeZoomFactor,
        boolean suppressed
) {
    public static final AttachmentDefinition RED_DOT_SIGHT = new AttachmentDefinition(
            "tacz_fabric:red_dot", "Reflex Red Dot Sight", AttachmentSlot.SCOPE,
            0.96f, 0.96f, 0.90f, 0.92f, 0.0f, 1.0f, 0, 1.35f, false
    );
    public static final AttachmentDefinition ACOG_4X = new AttachmentDefinition(
            "tacz_fabric:acog_4x", "Tactical 4x Optic", AttachmentSlot.SCOPE,
            0.95f, 0.95f, 0.78f, 1.12f, 0.0f, 1.0f, 0, 4.0f, false
    );
    public static final AttachmentDefinition SNIPER_8X = new AttachmentDefinition(
            "tacz_fabric:sniper_8x", "Long-Range 8x Scope", AttachmentSlot.SCOPE,
            0.92f, 0.92f, 0.65f, 1.25f, 0.0f, 1.0f, 0, 8.0f, false
    );
    public static final AttachmentDefinition SUPPRESSOR = new AttachmentDefinition(
            "tacz_fabric:suppressor", "Tactical Suppressor", AttachmentSlot.MUZZLE,
            0.88f, 0.85f, 0.92f, 1.05f, 0.0f, 1.04f, 0, 1.0f, true
    );
    public static final AttachmentDefinition COMPENSATOR = new AttachmentDefinition(
            "tacz_fabric:compensator", "Muzzle Compensator", AttachmentSlot.MUZZLE,
            0.78f, 0.80f, 0.94f, 1.02f, 0.0f, 1.02f, 0, 1.0f, false
    );
    public static final AttachmentDefinition VERTICAL_GRIP = new AttachmentDefinition(
            "tacz_fabric:vertical_grip", "Vertical Foregrip", AttachmentSlot.GRIP,
            0.84f, 0.88f, 0.88f, 0.96f, 0.0f, 1.0f, 0, 1.0f, false
    );
    public static final AttachmentDefinition TACTICAL_STOCK = new AttachmentDefinition(
            "tacz_fabric:tactical_stock", "Tactical Stock", AttachmentSlot.STOCK,
            0.86f, 0.82f, 0.90f, 0.90f, 0.0f, 1.0f, 0, 1.0f, false
    );
    public static final AttachmentDefinition EXTENDED_MAG_2 = new AttachmentDefinition(
            "tacz_fabric:extended_mag_2", "Extended Magazine Mk.II", AttachmentSlot.EXTENDED_MAG,
            1.02f, 1.02f, 1.0f, 1.06f, 0.0f, 1.0f, 2, 1.0f, false
    );
}
