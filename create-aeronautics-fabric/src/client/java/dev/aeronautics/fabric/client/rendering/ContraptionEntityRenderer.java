package dev.aeronautics.fabric.client.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.aeronautics.fabric.contraptions.ContraptionBlueprint;
import dev.aeronautics.fabric.entities.ContraptionEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders assembled ContraptionEntity instances in 3D using their synced orientation quaternion
 * and block blueprint via Minecraft 26.4's MovingBlockRenderState + SubmitNodeCollector pipeline.
 */
public class ContraptionEntityRenderer extends EntityRenderer<ContraptionEntity, ContraptionEntityRenderer.ContraptionRenderState> {

    public static class ContraptionRenderState extends EntityRenderState {
        public final Quaternionf orientation = new Quaternionf();
        public final List<BlockRenderEntry> blocks = new ArrayList<>();
    }

    public record BlockRenderEntry(int x, int y, int z, MovingBlockRenderState movingState) {}

    public ContraptionEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ContraptionRenderState createRenderState() {
        return new ContraptionRenderState();
    }

    @Override
    public void extractRenderState(ContraptionEntity entity, ContraptionRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        var q = entity.getRigidBody().orientation;
        state.orientation.set((float) q.x, (float) q.y, (float) q.z, (float) q.w);
        state.blocks.clear();

        BlockPos entityPos = entity.blockPosition();
        for (ContraptionBlueprint.BlockEntry entry : entity.getBlueprint().getBlocks()) {
            Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(entry.blockId()));
            BlockState bs = (block != null && block != Blocks.AIR) ? block.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState();
            MovingBlockRenderState mbrs = new MovingBlockRenderState();
            mbrs.blockPos = entityPos.offset(entry.x(), entry.y(), entry.z());
            mbrs.randomSeedPos = mbrs.blockPos;
            mbrs.blockState = bs;
            mbrs.biome = entity.level().getBiome(entityPos);
            mbrs.lightEngine = entity.level().getLightEngine();
            state.blocks.add(new BlockRenderEntry(entry.x(), entry.y(), entry.z(), mbrs));
        }
    }

    @Override
    public void submit(ContraptionRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.mulPose(new Matrix4f().rotate(state.orientation));
        for (BlockRenderEntry entry : state.blocks) {
            poseStack.pushPose();
            poseStack.translate(entry.x() - 0.5f, entry.y() - 0.5f, entry.z() - 0.5f);
            collector.submitMovingBlock(poseStack, entry.movingState(), state.lightCoords);
            poseStack.popPose();
        }
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
}
