package com.valorcns.items.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.valorcns.items.ValorItems;
import com.valorcns.items.item.LonginusSpearItem;
import com.valorcns.items.registry.ModEffects;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * Draws the icon of Shattered (armor_reduction_1 .. 4, by the level) above the head of the entities that have
 * the effect, 65% opaque like the one of Soul Prison. When the target has Soul Prison too, the two icons stand side by
 * side (this one on the right, see {@link SoulPrisonOverlay}).
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID, value = Dist.CLIENT)
public final class ArmorReductionOverlay {
    private static final ResourceLocation[] ICONS = new ResourceLocation[LonginusSpearItem.SHATTER_MAX_STACKS];
    private static final float ALPHA = 0.65F;
    private static final float HALF_SIZE = 0.25F;
    /** Sideways distance of the icon when it shares the place with another one. */
    static final float SIDE_SHIFT = 0.3F;

    static {
        for (int i = 0; i < ICONS.length; i++) {
            ICONS[i] = new ResourceLocation(ValorItems.MODID, "textures/mob_effect/armor_reduction_" + (i + 1) + ".png");
        }
    }

    private record Mark(long until, int level) {}

    /** entity id -> until when (game time of the client level) and at which level it has Shattered. */
    private static final java.util.Map<Integer, Mark> ACTIVE = new java.util.HashMap<>();

    public static void mark(int entityId, int level, int ticks) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            ACTIVE.put(entityId, new Mark(minecraft.level.getGameTime() + ticks, level));
        }
    }

    /** Level (1..4) of Shattered to show for the entity, 0 if none. */
    static int levelOf(LivingEntity entity, long now) {
        MobEffectInstance effect = entity.getEffect(ModEffects.SHATTERED.get());
        if (effect != null) {
            return Mth.clamp(effect.getAmplifier() + 1, 1, ICONS.length);
        }
        Mark mark = ACTIVE.get(entity.getId());
        if (mark == null) {
            return 0;
        }
        if (mark.until < now) {
            ACTIVE.remove(entity.getId());
            return 0;
        }
        return Mth.clamp(mark.level, 1, ICONS.length);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        float partial = event.getPartialTick();
        long now = minecraft.level.getGameTime();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || !living.isAlive() || living.isInvisible()) {
                continue;
            }
            int level = levelOf(living, now);
            if (level <= 0) {
                continue;
            }
            if (entity == camera.getEntity() && !camera.isDetached()) {
                continue; // first person: the icon would be inside the screen
            }
            double x = Mth.lerp(partial, entity.xOld, entity.getX()) - cam.x;
            double y = Mth.lerp(partial, entity.yOld, entity.getY()) - cam.y + entity.getBbHeight() + 0.55D;
            double z = Mth.lerp(partial, entity.zOld, entity.getZ()) - cam.z;

            PoseStack pose = new PoseStack();
            pose.mulPoseMatrix(event.getPoseStack().last().pose());
            pose.translate(x, y, z);
            pose.mulPose(camera.rotation());
            if (SoulPrisonOverlay.isShown(living, now)) {
                pose.translate(SIDE_SHIFT, 0.0F, 0.0F);
            }
            Matrix4f m = pose.last().pose();

            RenderSystem.setShaderTexture(0, ICONS[level - 1]);
            BufferBuilder buffer = Tesselator.getInstance().getBuilder();
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            buffer.vertex(m, HALF_SIZE, -HALF_SIZE, 0.0F).uv(0.0F, 1.0F).color(1.0F, 1.0F, 1.0F, ALPHA).endVertex();
            buffer.vertex(m, -HALF_SIZE, -HALF_SIZE, 0.0F).uv(1.0F, 1.0F).color(1.0F, 1.0F, 1.0F, ALPHA).endVertex();
            buffer.vertex(m, -HALF_SIZE, HALF_SIZE, 0.0F).uv(1.0F, 0.0F).color(1.0F, 1.0F, 1.0F, ALPHA).endVertex();
            buffer.vertex(m, HALF_SIZE, HALF_SIZE, 0.0F).uv(0.0F, 0.0F).color(1.0F, 1.0F, 1.0F, ALPHA).endVertex();
            Tesselator.getInstance().end();
        }

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private ArmorReductionOverlay() {}
}
