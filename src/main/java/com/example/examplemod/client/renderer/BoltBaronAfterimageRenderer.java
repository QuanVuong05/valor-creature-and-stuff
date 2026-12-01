package com.example.examplemod.client.renderer;

import com.example.examplemod.client.model.BoltBaronAfterimageModel;
import com.example.examplemod.entity.BoltBaronAfterimageEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BoltBaronAfterimageRenderer extends GeoEntityRenderer<BoltBaronAfterimageEntity> {
    public BoltBaronAfterimageRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new BoltBaronAfterimageModel());
        this.shadowRadius = 0.0F;
        // The #61edff 50% pass (the model's own pass only writes depth)
        this.addRenderLayer(new BoltBaronAfterimageLayer(this));
    }

    @Override
    public void render(BoltBaronAfterimageEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        // GeckoLib only turns living entities (by their body yaw): turn the afterimage the way the boss was facing.
        // GeckoLib itself applies 180 - yaw for the boss, here 180 comes from GeckoLib and -yaw from this line.
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot())));
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        poseStack.popPose();
    }
}
