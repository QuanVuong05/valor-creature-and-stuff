package com.valorcns.client.renderer;

import com.valorcns.ValorCnsMod;
import com.valorcns.client.ModRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Renders the Demon's Cleave: held (3D body + glow), and as a flat icon with a glow in the inventory / on the ground / in
 * an item frame (the model is "builtin/entity", see models/item/demons_cleave.json). Two passes, like the entities:
 * - the body (models/item/demons_cleave_body.json), lit and shaded like any item. It must NOT use one of the fixed
 *   "Sheets" buffers: those are only drawn at the very end of the frame, after the glow, which would then be painted
 *   over by the body and only show at the edges. A normal render type is drawn as soon as the next one is asked for;
 * - the glow (models/item/demons_cleave_glow.json, texture maloch_glow.png), unlit and without any shading, drawn on
 *   top of the body with the same render type as the glow of the entities.
 */
public class DemonsCleaveRenderer extends BlockEntityWithoutLevelRenderer {
    public static final ResourceLocation BODY_MODEL = new ResourceLocation(ValorCnsMod.MODID, "item/demons_cleave_body");
    /** The flat icon (inventory, ground, item frame) with its glow: models/item/demons_cleave_flat*.json. */
    public static final ResourceLocation FLAT_BODY_MODEL = new ResourceLocation(ValorCnsMod.MODID, "item/demons_cleave_flat_body");
    public static final ResourceLocation FLAT_GLOW_MODEL = new ResourceLocation(ValorCnsMod.MODID, "item/demons_cleave_flat_glow");
    public static final ResourceLocation GLOW_MODEL = new ResourceLocation(ValorCnsMod.MODID, "item/demons_cleave_glow");
    private static final int FULL_BRIGHT = 15728880;

    public static final DemonsCleaveRenderer INSTANCE = new DemonsCleaveRenderer();

    private DemonsCleaveRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                             MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (context == ItemDisplayContext.GUI || context == ItemDisplayContext.GROUND
                || context == ItemDisplayContext.FIXED) {
            FlatGlowRenderer.render(FLAT_BODY_MODEL, FLAT_GLOW_MODEL, stack, poseStack, bufferSource, packedLight,
                    packedOverlay);
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        BakedModel body = mc.getModelManager().getModel(BODY_MODEL);
        BakedModel glow = mc.getModelManager().getModel(GLOW_MODEL);

        mc.getItemRenderer().renderModelLists(body, stack, packedLight, packedOverlay, poseStack,
                bufferSource.getBuffer(RenderType.itemEntityTranslucentCull(TextureAtlas.LOCATION_BLOCKS)));
        mc.getItemRenderer().renderModelLists(glow, stack, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack,
                bufferSource.getBuffer(ModRenderTypes.unlitDecalCull(TextureAtlas.LOCATION_BLOCKS)));
    }
}
