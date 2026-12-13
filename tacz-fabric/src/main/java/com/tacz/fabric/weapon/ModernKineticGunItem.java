package com.tacz.fabric.weapon;

import com.tacz.fabric.firearm.ShooterStateManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * Firearm item backed by a WeaponDefinition ID.
 */
public class ModernKineticGunItem extends Item {
    private final String weaponId;

    public ModernKineticGunItem(String weaponId, Properties properties) {
        super(properties.stacksTo(1));
        this.weaponId = weaponId;
    }

    public String getWeaponId() {
        return weaponId;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            ShooterStateManager.handleShoot(sp, player.isShiftKeyDown());
        }
        return InteractionResult.SUCCESS;
    }
}
