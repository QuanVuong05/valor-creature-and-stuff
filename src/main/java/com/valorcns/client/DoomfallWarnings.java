package com.valorcns.client;

import com.valorcns.ValorCnsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * The warning on the ground where a Doomfall lands: the base (the whole area) shows up as soon as the skill is cast, and
 * a ring starts small inside it and grows to the size of the base by the time the player lands.
 */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, value = Dist.CLIENT)
public final class DoomfallWarnings {
    private static final ResourceLocation BASE = new ResourceLocation(ValorCnsMod.MODID, "textures/misc/doomfall_base_warning.png");
    private static final ResourceLocation OVERLAY = new ResourceLocation(ValorCnsMod.MODID, "textures/misc/doomfall_overlay_warning.png");
    /** #ff1100, the colour of the old warning ring. */
    private static final float R = 0xFB / 255.0F;
    private static final float G = 0x6A / 255.0F;
    private static final float B = 0x59 / 255.0F;
    /** The ring starts at this part of the size of the base. */
    private static final double RING_START = 0.1D;
    /** The circle of the 127 px textures has a radius of 64 px. */
    private static final double TEX_RADIUS_PX = 64.0D;
    private static final double TEX_HALF_PX = 63.5D;

    private record Warning(Vec3 pos, double radius, long start, int ticks, int followId, int rgb) {
    }

    private static final List<Warning> WARNINGS = new ArrayList<>();

    private DoomfallWarnings() {
    }

    public static void add(double x, double y, double z, double radius, int ticks) {
        add(x, y, z, radius, ticks, -1);
    }

    /** {@code followId} >= 0: the circle follows that entity on the ground (Gathering Thunder). */
    public static void add(double x, double y, double z, double radius, int ticks, int followId) {
        add(x, y, z, radius, ticks, followId, 0xFB6A59);
    }

    public static void add(double x, double y, double z, double radius, int ticks, int followId, int rgb) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        WARNINGS.add(new Warning(new Vec3(x, y, z), radius, mc.level.getGameTime(), ticks, followId, rgb));
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (WARNINGS.isEmpty() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            WARNINGS.clear();
            return;
        }
        float partial = event.getPartialTick();
        Vec3 cam = event.getCamera().getPosition();
        Matrix4f pose = event.getPoseStack().last().pose();
        for (Iterator<Warning> it = WARNINGS.iterator(); it.hasNext(); ) {
            Warning w = it.next();
            double elapsed = mc.level.getGameTime() - w.start() + partial;
            if (elapsed > w.ticks() + 1.0D) { // it has landed
                it.remove();
                continue;
            }
            double progress = Math.min(1.0D, Math.max(0.0D, elapsed / w.ticks()));
            Vec3 pos = w.pos();
            float cr = ((w.rgb() >> 16) & 0xFF) / 255.0F, cg = ((w.rgb() >> 8) & 0xFF) / 255.0F, cb = (w.rgb() & 0xFF) / 255.0F;
            if (w.followId() >= 0) {
                net.minecraft.world.entity.Entity target = mc.level.getEntity(w.followId());
                if (target != null) {
                    // under the entity: x/z of the entity (smooth), y of the ground below it
                    double fx = net.minecraft.util.Mth.lerp(partial, target.xo, target.getX());
                    double fz = net.minecraft.util.Mth.lerp(partial, target.zo, target.getZ());
                    double fy = net.minecraft.util.Mth.lerp(partial, target.yo, target.getY());
                    net.minecraft.core.BlockPos.MutableBlockPos bp = new net.minecraft.core.BlockPos.MutableBlockPos(
                            net.minecraft.util.Mth.floor(fx), net.minecraft.util.Mth.floor(fy), net.minecraft.util.Mth.floor(fz));
                    int minY = mc.level.getMinBuildHeight();
                    while (bp.getY() > minY && mc.level.getBlockState(bp).getCollisionShape(mc.level, bp).isEmpty()) {
                        bp.move(0, -1, 0);
                    }
                    double groundY = bp.getY() + 1.0D;
                    pos = new Vec3(fx, Math.min(groundY, w.pos().y + 64.0D), fz);
                }
            }
            double x = pos.x - cam.x;
            double y = pos.y + 0.04D - cam.y;
            double z = pos.z - cam.z;
            // the base: the whole area
            double baseHalf = w.radius() / TEX_RADIUS_PX * TEX_HALF_PX;
            CleaveIndicator.drawDecal(pose, BASE, x, y, z, 0.0D, 1.0D, 1.0D, 0.0D, baseHalf, baseHalf, -baseHalf, cr, cg, cb,
                    com.valorcns.skill.DoomfallSkill.HEIGHT_ABOVE, com.valorcns.skill.DoomfallSkill.HEIGHT_BELOW);
            // the ring: small at the start, as big as the base at the landing
            double ringRadius = w.radius() * (RING_START + (1.0D - RING_START) * progress);
            double ringHalf = ringRadius / TEX_RADIUS_PX * TEX_HALF_PX;
            CleaveIndicator.drawDecal(pose, OVERLAY, x, y + 0.01D, z, 0.0D, 1.0D, 1.0D, 0.0D, ringHalf, ringHalf, -ringHalf, cr, cg, cb,
                    com.valorcns.skill.DoomfallSkill.HEIGHT_ABOVE, com.valorcns.skill.DoomfallSkill.HEIGHT_BELOW);
        }
    }
}
