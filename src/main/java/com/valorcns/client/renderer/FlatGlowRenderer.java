package com.valorcns.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.valorcns.client.ModRenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * The flat (2D) icon of an item with a glow: the body (a flat model built pixel by pixel from the icon) lit like any
 * item, then the glow model unlit on top of it, the way the held Demon's Cleave is drawn.
 */
public final class FlatGlowRenderer {
    private static final int FULL_BRIGHT = 15728880;

    public static void render(ResourceLocation bodyModel, ResourceLocation glowModel, ItemStack stack, PoseStack poseStack,
                              MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel body = mc.getModelManager().getModel(bodyModel);
        BakedModel glow = mc.getModelManager().getModel(glowModel);
        mc.getItemRenderer().renderModelLists(body, stack, packedLight, packedOverlay, poseStack,
                bufferSource.getBuffer(RenderType.itemEntityTranslucentCull(TextureAtlas.LOCATION_BLOCKS)));
        mc.getItemRenderer().renderModelLists(glow, stack, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack,
                bufferSource.getBuffer(ModRenderTypes.unlitDecalCull(TextureAtlas.LOCATION_BLOCKS)));
    }

    private FlatGlowRenderer() {}
}
