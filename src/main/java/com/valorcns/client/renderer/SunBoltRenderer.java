package com.valorcns.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.valorcns.ValorCnsMod;
import com.valorcns.client.ModRenderTypes;
import com.valorcns.entity.SunBoltProjectile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Draws the sun bolt with models/item/sun_bolt.json (long axis = Z, thin side fins at the low-Z end).
 * Drawn without any shading, like the lightning projectile of this mod (ModRenderTypes.unlitDecal, full bright).
 * If it flies backwards in game, set FACING_OFFSET_DEGREES to 0 / 180.
 */
public class SunBoltRenderer extends EntityRenderer<SunBoltProjectile> {
    /** Model file: assets/valor_cns/models/item/sun_bolt.json (registered with ModelEvent.RegisterAdditional). */
    public static final ResourceLocation MODEL = new ResourceLocation(ValorCnsMod.MODID, "item/sun_bolt");

    private static final int FULL_BRIGHT = 15728880;
    private static final Direction[] FACES = {null, Direction.DOWN, Direction.UP, Direction.NORTH,
            Direction.SOUTH, Direction.WEST, Direction.EAST};

    private static final float FACING_OFFSET_DEGREES = 180.0F;
    /** Rotation pivot inside the model, in model pixels (0-16 per block). */
    private static final float PIVOT_X = 7.0F;
    private static final float PIVOT_Y = 1.5F;
    private static final float PIVOT_Z = 12.0F;

    public SunBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(SunBoltProjectile entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffer, int packedLight) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(MODEL);

        pose.pushPose();
        pose.translate(0.0D, entity.getBbHeight() / 2.0F, 0.0D);
        // Orientation straight from the velocity (the entity rotation is still 0 on the first rendered frame).
        Vec3 motion = entity.getDeltaMovement();
        float yaw = entity.getYRot();
        float pitch = entity.getXRot();
        if (motion.lengthSqr() > 1.0E-7D) {
            yaw = (float) (Mth.atan2(motion.x, motion.z) * (180.0D / Math.PI));
            pitch = (float) (-Mth.atan2(motion.y, motion.horizontalDistance()) * (180.0D / Math.PI));
        }
        pose.mulPose(Axis.YP.rotationDegrees(yaw + FACING_OFFSET_DEGREES));
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        pose.translate(-PIVOT_X / 16.0F, -PIVOT_Y / 16.0F, -PIVOT_Z / 16.0F);

        VertexConsumer consumer = buffer.getBuffer(ModRenderTypes.unlitDecal(TextureAtlas.LOCATION_BLOCKS));
        PoseStack.Pose last = pose.last();
        RandomSource random = RandomSource.create(42L);
        for (Direction face : FACES) {
            for (BakedQuad quad : model.getQuads(null, face, random)) {
                consumer.putBulkData(last, quad, 1.0F, 1.0F, 1.0F, FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
        }
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(SunBoltProjectile entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
