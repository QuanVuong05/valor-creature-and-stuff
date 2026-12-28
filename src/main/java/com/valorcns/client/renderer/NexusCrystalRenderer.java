package com.valorcns.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.valorcns.ValorCnsMod;
import com.valorcns.client.ModRenderTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the Nexus Crystal (model "builtin/entity", see models/item/nexus_crystal.json) in every context, like the held
 * Demon's Cleave: the body (nexus_crystal_body.json) lit like any item, then the glow (nexus_crystal_glow_model.json,
 * texture nexus_crystal_glow.png) unlit on top of it.
 */
public class NexusCrystalRenderer extends BlockEntityWithoutLevelRenderer {
    public static final ResourceLocation BODY_MODEL = new ResourceLocation(ValorCnsMod.MODID, "item/nexus_crystal_body");
    public static final ResourceLocation GLOW_MODEL = new ResourceLocation(ValorCnsMod.MODID, "item/nexus_crystal_glow_model");
    private static final int FULL_BRIGHT = 15728880;

    public static final NexusCrystalRenderer INSTANCE = new NexusCrystalRenderer();

    private NexusCrystalRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                             MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel body = mc.getModelManager().getModel(BODY_MODEL);
        BakedModel glow = mc.getModelManager().getModel(GLOW_MODEL);

        mc.getItemRenderer().renderModelLists(body, stack, packedLight, packedOverlay, poseStack,
                bufferSource.getBuffer(RenderType.itemEntityTranslucentCull(TextureAtlas.LOCATION_BLOCKS)));
        mc.getItemRenderer().renderModelLists(glow, stack, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack,
                bufferSource.getBuffer(ModRenderTypes.unlitDecalCull(TextureAtlas.LOCATION_BLOCKS)));
    }
}
