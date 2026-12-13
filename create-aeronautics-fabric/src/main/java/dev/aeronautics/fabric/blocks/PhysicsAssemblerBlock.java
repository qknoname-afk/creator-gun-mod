package dev.aeronautics.fabric.blocks;

import dev.aeronautics.fabric.config.AeroConfig;
import dev.aeronautics.fabric.contraptions.ContraptionAssembler;
import dev.aeronautics.fabric.entities.ContraptionEntity;
import dev.aeronautics.fabric.registration.AeroRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Physics Assembler block: right-clicking assembles the connected structure into a
 * live rigid-body ContraptionEntity powered by 6-DOF physics, buoyancy, and propellers.
 */
public class PhysicsAssemblerBlock extends Block {
    public PhysicsAssemblerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (level instanceof ServerLevel serverLevel) {
            ContraptionEntity entity = ContraptionAssembler.assembleFrom(serverLevel, pos, AeroConfig.get().maxContraptionBlocks);
            if (entity != null) {
                serverLevel.playSound(null, pos, AeroRegistries.SOUND_ASSEMBLE, SoundSource.BLOCKS, 1.0f, 1.0f);
                player.sendOverlayMessage(Component.literal(
                        "Assembled contraption (" + entity.getBlueprint().getBlockCount()
                                + " blocks, mass " + Math.round(entity.getRigidBody().mass)
                                + " kg, balloon vol " + entity.getBlueprint().getBalloonCavity().volumeBlocks() + " m^3)"
                ));
                return InteractionResult.CONSUME;
            } else {
                serverLevel.playSound(null, pos, AeroRegistries.SOUND_ASSEMBLE_FAIL, SoundSource.BLOCKS, 1.0f, 1.0f);
                player.sendOverlayMessage(Component.literal("Cannot assemble: structure empty or exceeds limit."));
            }
        }
        return InteractionResult.PASS;
    }
}
