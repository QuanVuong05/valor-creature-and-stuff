package com.example.examplemod.client.renderer;

import com.example.examplemod.client.ModRenderTypes;
import com.example.examplemod.entity.BoltBaronAfterimageEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * Second pass of the afterimage: paints the model #61edff at 50% opacity, unlit. The first pass (the model's own
 * render type) only wrote the depth, and this pass only draws where the depth is equal, so every pixel is blended
 * exactly once: the transparency is a uniform 50% and the overlapping body parts do not add up.
 */
public class BoltBaronAfterimageLayer extends GeoRenderLayer<BoltBaronAfterimageEntity> {
    // #61edff
    private static final float R = 0x61 / 255.0F;
    private static final float G = 0xED / 255.0F;
    private static final float B = 0xFF / 255.0F;
    private static final float ALPHA = 0.5F;
    private static final int FULL_BRIGHT = 15728880;

    public BoltBaronAfterimageLayer(GeoRenderer<BoltBaronAfterimageEntity> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, BoltBaronAfterimageEntity animatable, BakedGeoModel bakedModel, RenderType renderType,
                       MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick,
                       int packedLight, int packedOverlay) {
        ResourceLocation texture = this.getTextureResource(animatable);
        RenderType color = ModRenderTypes.ghostColor(texture);
        this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, color,
                bufferSource.getBuffer(color), partialTick, FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                R, G, B, ALPHA);
    }
}
