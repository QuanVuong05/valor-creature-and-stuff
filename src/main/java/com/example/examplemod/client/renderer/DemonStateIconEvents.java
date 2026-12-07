package com.example.examplemod.client.renderer;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.ClientSkillState;
import com.example.examplemod.client.ModRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** The Demon State icon floats over the head of a player in the Demon State (same as over Maloch), facing the camera, unlit. */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public class DemonStateIconEvents {
    private static final ResourceLocation ICON = new ResourceLocation(ExampleMod.MODID, "textures/entity/demon_state.png");
    private static final float ICON_SIZE = 0.7F; // blocks
    private static final float HEIGHT_OVER_HEAD = 0.55F; // from the top of the player to the centre of the icon
    private static final int FULL_BRIGHT = 15728880;

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player) || !player.isAlive() || player.isInvisible()
                || !ClientSkillState.isDemonState(player.getId())) {
            return;
        }
        PoseStack poseStack = event.getPoseStack();
        float bob = Mth.sin((player.tickCount + event.getPartialTick()) * 0.15F) * 0.04F;
        poseStack.pushPose();
        poseStack.translate(0.0D, player.getBbHeight() + HEIGHT_OVER_HEAD + bob, 0.0D);
        poseStack.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        poseStack.scale(ICON_SIZE, ICON_SIZE, ICON_SIZE);
        Matrix4f pose = poseStack.last().pose();
        Matrix3f normal = poseStack.last().normal();
        VertexConsumer consumer = event.getMultiBufferSource().getBuffer(ModRenderTypes.unlitDecal(ICON));
        vertex(consumer, pose, normal, -0.5F, -0.5F, 0.0F, 1.0F);
        vertex(consumer, pose, normal, 0.5F, -0.5F, 1.0F, 1.0F);
        vertex(consumer, pose, normal, 0.5F, 0.5F, 1.0F, 0.0F);
        vertex(consumer, pose, normal, -0.5F, 0.5F, 0.0F, 0.0F);
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer consumer, Matrix4f pose, Matrix3f normal, float x, float y, float u, float v) {
        consumer.vertex(pose, x, y, 0.0F).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(FULL_BRIGHT)
                .normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
    }
}
