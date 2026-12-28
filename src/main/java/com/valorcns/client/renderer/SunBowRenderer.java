package com.valorcns.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.valorcns.ValorCnsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the flat icon of the Sun's Bow (inventory, on the ground, in an item frame; models/item/sun_bow_flat.json) with
 * its glow. The held bow is the 3D model of sun_bow_model.json and does not come here.
 */
public class SunBowRenderer extends BlockEntityWithoutLevelRenderer {
    public static final ResourceLocation BODY_MODEL = new ResourceLocation(ValorCnsMod.MODID, "item/sun_bow_flat_body");
    public static final ResourceLocation GLOW_MODEL = new ResourceLocation(ValorCnsMod.MODID, "item/sun_bow_flat_glow");

    public static final SunBowRenderer INSTANCE = new SunBowRenderer();

    private SunBowRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                             MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        FlatGlowRenderer.render(BODY_MODEL, GLOW_MODEL, stack, poseStack, bufferSource, packedLight, packedOverlay);
    }
}
