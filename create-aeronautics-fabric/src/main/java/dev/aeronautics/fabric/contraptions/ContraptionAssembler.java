package dev.aeronautics.fabric.contraptions;

import dev.aeronautics.fabric.entities.ContraptionEntity;
import dev.aeronautics.fabric.registration.AeroRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.*;

/**
 * BFS flood-fill assembler that converts a connected world structure into a
 * ContraptionEntity and cleanly restores it back into blocks on disassembly.
 */
public final class ContraptionAssembler {
    private static final Set<Block> UNMOVABLE = Set.of(
            Blocks.AIR, Blocks.CAVE_AIR, Blocks.VOID_AIR,
            Blocks.BEDROCK, Blocks.BARRIER, Blocks.WATER, Blocks.LAVA,
            Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.STONE, Blocks.DEEPSLATE,
            Blocks.SAND, Blocks.GRAVEL, Blocks.NETHERRACK, Blocks.END_STONE
    );

    private ContraptionAssembler() {}

    public static ContraptionEntity assembleFrom(ServerLevel level, BlockPos origin, int maxBlocks) {
        List<BlockPos> visited = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();

        queue.add(origin);
        seen.add(origin);

        while (!queue.isEmpty() && visited.size() < maxBlocks) {
            BlockPos cur = queue.poll();
            BlockState state = level.getBlockState(cur);
            if (state.isAir() || UNMOVABLE.contains(state.getBlock())) continue;

            visited.add(cur);
            for (BlockPos n : List.of(cur.above(), cur.below(), cur.north(), cur.south(), cur.east(), cur.west())) {
                if (seen.add(n)) {
                    BlockState ns = level.getBlockState(n);
                    if (!ns.isAir() && !UNMOVABLE.contains(ns.getBlock())) {
                        queue.add(n);
                    }
                }
            }
        }

        if (visited.isEmpty()) return null;

        ContraptionBlueprint blueprint = new ContraptionBlueprint();
        for (BlockPos p : visited) {
            BlockState s = level.getBlockState(p);
            Identifier blockId = BuiltInRegistries.BLOCK.getKey(s.getBlock());
            ContraptionBlueprint.BlockRole role = classifyRole(s.getBlock());
            double mass = estimateBlockMass(s.getBlock(), role);
            blueprint.addBlock(new ContraptionBlueprint.BlockEntry(
                    p.getX() - origin.getX(),
                    p.getY() - origin.getY(),
                    p.getZ() - origin.getZ(),
                    blockId.toString(),
                    role,
                    mass,
                    0
            ));
        }

        // Remove original blocks cleanly
        for (BlockPos p : visited) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }

        ContraptionEntity entity = new ContraptionEntity(AeroRegistries.CONTRAPTION_ENTITY, level);
        entity.initializeFromBlueprint(blueprint, origin.getX() + 0.5, origin.getY() + 0.5, origin.getZ() + 0.5);
        level.addFreshEntity(entity);
        return entity;
    }

    public static int disassembleToWorld(ServerLevel level, ContraptionEntity entity) {
        BlockPos anchor = BlockPos.containing(entity.getX(), entity.getY(), entity.getZ());
        int placed = 0;
        for (ContraptionBlueprint.BlockEntry entry : entity.getBlueprint().getBlocks()) {
            BlockPos target = anchor.offset(entry.x(), entry.y(), entry.z());
            if (level.getBlockState(target).isAir()) {
                Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(entry.blockId()));
                if (block != null && block != Blocks.AIR) {
                    level.setBlock(target, block.defaultBlockState(), Block.UPDATE_ALL);
                    placed++;
                }
            }
        }
        entity.discard();
        return placed;
    }

    public static ContraptionBlueprint.BlockRole classifyRole(Block block) {
        if (AeroRegistries.ENVELOPES.containsValue(block)) return ContraptionBlueprint.BlockRole.ENVELOPE;
        if (block == AeroRegistries.HOT_AIR_BURNER) return ContraptionBlueprint.BlockRole.HOT_AIR_BURNER;
        if (block == AeroRegistries.STEAM_VENT) return ContraptionBlueprint.BlockRole.STEAM_VENT;
        if (block == AeroRegistries.WOODEN_PROPELLER) return ContraptionBlueprint.BlockRole.PROPELLER_WOODEN;
        if (block == AeroRegistries.ANDESITE_PROPELLER) return ContraptionBlueprint.BlockRole.PROPELLER_ANDESITE;
        if (block == AeroRegistries.SMART_PROPELLER) return ContraptionBlueprint.BlockRole.PROPELLER_SMART;
        if (block == AeroRegistries.GYRO_PROPELLER) return ContraptionBlueprint.BlockRole.PROPELLER_GYRO;
        if (block == AeroRegistries.LEVITITE_BLOCK || block == AeroRegistries.PEARLESCENT_LEVITITE) return ContraptionBlueprint.BlockRole.LEVITITE;
        if (block == AeroRegistries.WHEEL_MOUNT) return ContraptionBlueprint.BlockRole.WHEEL_MOUNT;
        if (block == AeroRegistries.HELM) return ContraptionBlueprint.BlockRole.HELM;
        if (block == AeroRegistries.THROTTLE_LEVER) return ContraptionBlueprint.BlockRole.THROTTLE_LEVER;
        if (block == AeroRegistries.KINETIC_SHAFT) return ContraptionBlueprint.BlockRole.KINETIC_SHAFT;
        return ContraptionBlueprint.BlockRole.STRUCTURAL;
    }

    public static double estimateBlockMass(Block block, ContraptionBlueprint.BlockRole role) {
        return switch (role) {
            case ENVELOPE -> 8.0;
            case LEVITITE -> 15.0;
            case PROPELLER_WOODEN, HELM, THROTTLE_LEVER -> 25.0;
            case HOT_AIR_BURNER, PROPELLER_ANDESITE, PROPELLER_SMART, PROPELLER_GYRO, WHEEL_MOUNT -> 65.0;
            default -> 40.0;
        };
    }
}
