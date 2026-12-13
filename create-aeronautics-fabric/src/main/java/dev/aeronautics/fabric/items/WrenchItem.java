package dev.aeronautics.fabric.items;

import dev.aeronautics.fabric.contraptions.ContraptionAssembler;
import dev.aeronautics.fabric.entities.ContraptionEntity;
import dev.aeronautics.fabric.registration.AeroRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Aeronautics Wrench: shift-right-click disassembles the nearest ContraptionEntity back into world blocks;
 * normal right-click prints live physics telemetry.
 */
public class WrenchItem extends Item {
    public WrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (level instanceof ServerLevel serverLevel) {
            AABB box = player.getBoundingBox().inflate(8.0);
            List<ContraptionEntity> nearby = serverLevel.getEntitiesOfClass(ContraptionEntity.class, box);
            if (!nearby.isEmpty()) {
                ContraptionEntity target = nearby.getFirst();
                if (player.isShiftKeyDown()) {
                    int restored = ContraptionAssembler.disassembleToWorld(serverLevel, target);
                    serverLevel.playSound(null, player.blockPosition(), AeroRegistries.SOUND_DISASSEMBLE, SoundSource.BLOCKS, 1.0f, 1.0f);
                    player.sendOverlayMessage(Component.literal("Disassembled contraption (" + restored + " blocks restored)."));
                } else {
                    player.sendOverlayMessage(Component.literal(String.format(
                            "Contraption: %d blocks | Mass: %.0f kg | Temp: %.1f K | RPM: %.0f",
                            target.getBlueprint().getBlockCount(),
                            target.getRigidBody().mass,
                            target.getBalloonSolver().getInternalTempK(),
                            target.getKineticNetwork().getTargetRpm()
                    )));
                }
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.PASS;
    }
}
