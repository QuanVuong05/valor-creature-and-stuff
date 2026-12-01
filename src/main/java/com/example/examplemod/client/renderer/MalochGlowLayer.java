package com.example.examplemod.client.renderer;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.ModRenderTypes;
import com.example.examplemod.entity.MalochEntity;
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
 * Same glow as the Bolt Baron's normal form: only the opaque pixels of "maloch_glow" are repainted full bright
 * (unlit, see ModRenderTypes.unlitDecal), drawn after the normal pass. The red flash when the boss is hurt is a red
 * tint of this pass, so it never switches the shading back on.
 */
public class MalochGlowLayer extends GeoRenderLayer<MalochEntity> {
    private static final ResourceLocation GLOW_TEXTURE =
            new ResourceLocation(ExampleMod.MODID, "textures/entity/maloch_glow.png");
    private static final int FULL_BRIGHT = 15728880;

    public MalochGlowLayer(GeoRenderer<MalochEntity> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, MalochEntity animatable, BakedGeoModel bakedModel, RenderType renderType,
                       MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick,
                       int packedLight, int packedOverlay) {
        if (animatable.isInvisible()) {
            return;
        }
        boolean flash = animatable.hurtTime > 0 || animatable.deathTime > 0;
        float g = flash ? 0.55F : 1.0F;
        RenderType unlit = ModRenderTypes.unlitDecalCull(GLOW_TEXTURE);
        this.getRenderer().reRender(bakedModel, poseStack, bufferSource, animatable, unlit,
                bufferSource.getBuffer(unlit), partialTick, FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                1.0F, g, g, 1.0F);
    }
}
