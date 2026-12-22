package com.valorcns.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.valorcns.ValorCnsMod;
import com.valorcns.skill.DemonsCleaveSkill;
import com.valorcns.skill.DoomfallSkill;
import com.valorcns.skill.SouleaterSkill;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * The area of the Demon's Cleave on the ground while the skill key is held: a half circle in front of the player,
 * blue while aiming, red while Alt is held (the cast is cancelled on release), green for 0.1s when it is released.
 */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, value = Dist.CLIENT)
public final class CleaveIndicator {
    /** Which skill is aimed: its texture and how the 127x127 texture is laid on the ground. */
    public enum Kind {
        /** Half circle, radius = the range; the flat edge (row 64) is at the player. */
        CLEAVE("textures/misc/demon_cleave_indicator.png"),
        /** Funnel drawn with the same scale on both axes: the far end (row 0) is the range, the marker at the bottom (row 64) is the player. */
        SOULEATER("textures/misc/souleater_indicator.png"),
        /** Circle of the area of the Doomfall (radius = DOMAIN_RADIUS) at the spot the player is looking at. */
        DOOMFALL("textures/misc/doomfall_indicator.png");

        final ResourceLocation texture;

        Kind(String path) {
            this.texture = new ResourceLocation(ValorCnsMod.MODID, path);
        }
    }
    private static final int AIM_COLOR = 0x57D1EB;
    private static final int CONFIRM_COLOR = 0x48E56E;
    private static final int CANCEL_COLOR = 0xFB6A59;
    /** The texture is 127x127: the half circle spans its whole width, its flat edge is at pixel row ~64. */
    private static final double TEX_SIZE = 127.0D;
    private static final double TEX_CENTER_ROW = 64.0D;

    private enum Mode { NONE, AIM, CONFIRM }

    private static Mode mode = Mode.NONE;
    private static Kind kind = Kind.CLEAVE;
    private static float fixedYaw;
    /** Doomfall: where the indicator stays once the key is released. */
    private static Vec3 fixedSpot = Vec3.ZERO;

    private CleaveIndicator() {
    }

    /** The key is held: the indicator follows where the player looks. */
    public static void aim(Kind newKind) {
        kind = newKind;
        mode = Mode.AIM;
    }

    /** The key was released: the indicator is green and stays where it was aimed. */
    public static void confirm(Kind newKind, float yaw) {
        confirm(newKind, yaw, Vec3.ZERO);
    }

    public static void confirm(Kind newKind, float yaw, Vec3 spot) {
        fixedSpot = spot;
        kind = newKind;
        mode = Mode.CONFIRM;
        fixedYaw = yaw;
    }

    public static void hide() {
        mode = Mode.NONE;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (mode == Mode.NONE || event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;

        float partial = event.getPartialTick();
        float yaw = mode == Mode.CONFIRM ? fixedYaw : player.getViewYRot(partial);
        Vec3 doomSpot = null;
        if (kind == Kind.DOOMFALL) {
            doomSpot = mode == Mode.CONFIRM ? fixedSpot : DoomfallTargeting.isActive()
                    ? DoomfallTargeting.pick(mc, partial)
                    : DoomfallSkill.computeDestination(mc.level, player, player.getEyePosition(partial), player.getViewVector(partial));
        }
        // Doomfall: no room for the player over there -> the red colour of "cannot"
        boolean blocked = doomSpot != null && mode != Mode.CONFIRM && !DoomfallSkill.canCastTo(mc.level, player, doomSpot);
        int rgb = mode == Mode.CONFIRM ? CONFIRM_COLOR : (Screen.hasAltDown() || blocked ? CANCEL_COLOR : AIM_COLOR);
        float r = ((rgb >> 16) & 0xFF) / 255.0F;
        float g = ((rgb >> 8) & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;

        Vec3 cam = event.getCamera().getPosition();
        Matrix4f pose = event.getPoseStack().last().pose();

        if (kind == Kind.DOOMFALL) {
            // the area around the spot the player is looking at (or the spot it was released at)
            Vec3 spot = doomSpot;
            if (DoomfallTargeting.isActive()) DoomfallTargeting.drawMask(pose, cam, mc);
            double half = DoomfallSkill.DOMAIN_RADIUS / 64.0D * 63.5D; // the circle of the texture has a radius of 64 px
            drawDecal(pose, kind.texture, spot.x - cam.x, spot.y + 0.04D - cam.y, spot.z - cam.z, 0.0D, 1.0D, 1.0D, 0.0D,
                    half, half, -half, r, g, b, DoomfallSkill.HEIGHT_ABOVE, DoomfallSkill.HEIGHT_BELOW);
            return;
        }

        double cx = Mth.lerp(partial, player.xo, player.getX()) - cam.x;
        double cy = Mth.lerp(partial, player.yo, player.getY()) + 0.04D - cam.y;
        double cz = Mth.lerp(partial, player.zo, player.getZ()) - cam.z;

        // blocks per pixel along the width (u) and the length (v) of the texture
        double scaleU;
        double scaleV;
        if (kind == Kind.SOULEATER) {
            // one scale for both axes (the texture is not distorted): 64 rows from the player to the far end = the range
            scaleU = SouleaterSkill.RANGE / TEX_CENTER_ROW;
            scaleV = scaleU;
        } else {
            scaleU = 2.0D * DemonsCleaveSkill.RADIUS / TEX_SIZE;
            scaleV = scaleU;
        }
        double rad = yaw * Mth.DEG_TO_RAD;
        double fx = -Math.sin(rad), fz = Math.cos(rad); // forward
        double rx = -Math.cos(rad), rz = -Math.sin(rad); // the right hand of the player
        double halfU = TEX_SIZE / 2.0D * scaleU;
        double vTop = TEX_CENTER_ROW * scaleV;
        double vBottom = -(TEX_SIZE - TEX_CENTER_ROW) * scaleV;
        // how far the ground may be over / under the feet: the vertical reach of the skill
        double stepUp = kind == Kind.SOULEATER ? SouleaterSkill.FAR_ABOVE : DemonsCleaveSkill.HEIGHT;
        double stepDown = kind == Kind.SOULEATER ? SouleaterSkill.BELOW : DemonsCleaveSkill.HEIGHT;
        drawDecal(pose, kind.texture, cx, cy, cz, rx, rz, fx, fz, halfU, vTop, vBottom, r, g, b, stepUp, stepDown);
    }

    /**
     * Draws a texture flat on the ground: (cx, cy, cz) is the centre relative to the camera, (rx, rz) the direction of the
     * width and (fx, fz) the direction of the length of the texture, u runs from -halfU to halfU and v from vTop to vBottom.
     */
    public static void drawDecal(Matrix4f pose, ResourceLocation texture, double cx, double cy, double cz, double rx, double rz,
                                 double fx, double fz, double halfU, double vTop, double vBottom, float r, float g, float b,
                                 double stepUp, double stepDown) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        // POSITION_TEX_COLOR throws away every pixel with alpha < 0.1 (the faint fill of the texture would vanish):
        // POSITION_TEX only discards alpha 0, the tint goes through the shader color
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(r, g, b, 1.0F);
        RenderSystem.setShaderTexture(0, texture);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        // The texture is cut into cells; each cell lies on the ground under it (see TerrainGrid)
        Minecraft mc = Minecraft.getInstance();
        Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
        double wx = cx + cam.x;
        double wy = cy + cam.y;
        double wz = cz + cam.z;
        TerrainGrid grid = TerrainGrid.build(mc.level, wx, wy, wz, rx, rz, fx, fz, halfU, vTop, vBottom, stepUp, stepDown);
        double offset = Mth.clamp(wy - grid.centreGround(), 0.02D, 0.07D);
        grid.emit((x, y, z, u, v, wall) -> {
            for (int k = 0; k < 4; k++) {
                buffer.vertex(pose, (float) x[k], (float) y[k], (float) z[k]).uv(u[k], v[k]).endVertex();
            }
        }, cam.x, cam.y, cam.z, offset);
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static void vertex(BufferBuilder buffer, Matrix4f pose, double cx, double cy, double cz, double rx, double rz,
                               double fx, double fz, double u, double v, float tu, float tv) {
        buffer.vertex(pose, (float) (cx + rx * u + fx * v), (float) cy, (float) (cz + rz * u + fz * v))
                .uv(tu, tv).endVertex();
    }
}
