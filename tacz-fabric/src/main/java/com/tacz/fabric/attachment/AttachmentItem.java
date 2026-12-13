package com.tacz.fabric.attachment;

import com.tacz.fabric.firearm.ShooterStateManager;
import com.tacz.fabric.weapon.ModernKineticGunItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * Modular weapon attachment item: hold a firearm in main hand and right-click with an attachment
 * in offhand (or vice versa) to mount it directly onto the firearm.
 */
public class AttachmentItem extends Item {
    private final AttachmentDefinition definition;

    public AttachmentItem(AttachmentDefinition definition, Properties properties) {
        super(properties.stacksTo(1));
        this.definition = definition;
    }

    public AttachmentDefinition getDefinition() {
        return definition;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            if (player.getMainHandItem().getItem() instanceof ModernKineticGunItem) {
                ShooterStateManager.handleEquipAttachment(sp, definition);
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.PASS;
    }
}
