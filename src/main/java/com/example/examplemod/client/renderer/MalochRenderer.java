package com.example.examplemod.client.renderer;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.ModRenderTypes;
import com.example.examplemod.client.model.MalochModel;
import com.example.examplemod.entity.MalochEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MalochRenderer extends GeoEntityRenderer<MalochEntity> {
    private static final ResourceLocation DEMON_STATE_ICON =
            new ResourceLocation(ExampleMod.MODID, "textures/entity/demon_state.png");
    /** Height of the icon in blocks (the 16x16 texture is drawn as a square this big). */
    private static final float ICON_SIZE = 1.4F;
    /** Distance between the top of the hitbox (the head) and the centre of the icon. */
    private static final float ICON_HEIGHT_OVER_HEAD = 0.9F;
    private static final int FULL_BRIGHT = 15728880;

    public MalochRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new MalochModel());
        this.shadowRadius = 1.4F;
        // Unlit glow texture (maloch_glow.png)
        this.addRenderLayer(new MalochGlowLayer(this));
    }

    @Override
    public void render(MalochEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
        if (entity.isDemonState() && !entity.isInvisible() && entity.isAlive()) {
            this.renderDemonStateIcon(entity, partialTick, poseStack, bufferSource);
        }
    }

    /** Demon state: the icon floats above the boss's head, always facing the camera, unlit. */
    private void renderDemonStateIcon(MalochEntity entity, float partialTick, PoseStack poseStack,
                                      MultiBufferSource bufferSource) {
        float bob = Mth.sin((entity.tickCount + partialTick) * 0.15F) * 0.08F;

        poseStack.pushPose();
        poseStack.translate(0.0D, entity.getBbHeight() + ICON_HEIGHT_OVER_HEAD + bob, 0.0D);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.scale(ICON_SIZE, ICON_SIZE, ICON_SIZE);

        Matrix4f pose = poseStack.last().pose();
        Matrix3f normal = poseStack.last().normal();
        VertexConsumer consumer = bufferSource.getBuffer(ModRenderTypes.unlitDecal(DEMON_STATE_ICON));
        // Quad of 1x1 around the origin, seen from the camera: bottom-left, bottom-right, top-right, top-left
        iconVertex(consumer, pose, normal, -0.5F, -0.5F, 0.0F, 1.0F);
        iconVertex(consumer, pose, normal, 0.5F, -0.5F, 1.0F, 1.0F);
        iconVertex(consumer, pose, normal, 0.5F, 0.5F, 1.0F, 0.0F);
        iconVertex(consumer, pose, normal, -0.5F, 0.5F, 0.0F, 0.0F);
        poseStack.popPose();
    }

    private static void iconVertex(VertexConsumer consumer, Matrix4f pose, Matrix3f normal,
                                   float x, float y, float u, float v) {
        consumer.vertex(pose, x, y, 0.0F).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(FULL_BRIGHT)
                .normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
    }
}
