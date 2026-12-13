package com.tacz.fabric.client.rendering;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.fabric.projectile.KineticBulletEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;

/**
 * Lightweight tracer entity renderer for high-velocity KineticBulletEntity projectiles.
 */
public class KineticBulletRenderer extends EntityRenderer<KineticBulletEntity, EntityRenderState> {
    public KineticBulletRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);
    }
}
