package com.valorcns.client.gui;

import com.valorcns.ValorCnsMod;
import com.valorcns.skill.DemonsCleaveSkill;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Draws the skill frame of the Demon's Cleave: the frame of the level with the icon in its centre (32x32 / 16x16). */
public final class SkillFrames {
    public static final int FRAME_SIZE = 32;
    static final ResourceLocation ICON =
            new ResourceLocation(ValorCnsMod.MODID, "textures/gui/skill/demons_cleave_icon.png");
    private static final ResourceLocation[] FRAMES = new ResourceLocation[DemonsCleaveSkill.MAX_LEVEL];

    static {
        for (int i = 0; i < FRAMES.length; i++) {
            FRAMES[i] = new ResourceLocation(ValorCnsMod.MODID, "textures/gui/skill/demons_cleave_frame_" + (i + 1) + ".png");
        }
    }

    static final ResourceLocation ULTIMATE_ICON =
            new ResourceLocation(ValorCnsMod.MODID, "textures/gui/skill/doomfall_icon.png");
    private static final ResourceLocation[] ULTIMATE_FRAMES = new ResourceLocation[com.valorcns.skill.DoomfallSkill.MAX_LEVEL];

    static {
        for (int i = 0; i < ULTIMATE_FRAMES.length; i++) {
            ULTIMATE_FRAMES[i] = new ResourceLocation(ValorCnsMod.MODID, "textures/gui/skill/ultimate_frame_" + (i + 1) + ".png");
        }
    }

    static final ResourceLocation SOULEATER_ICON =
            new ResourceLocation(ValorCnsMod.MODID, "textures/gui/skill/souleater_icon.png");

    private SkillFrames() {
    }

    /** Draws the frame with its top left corner at (x, y), scaled. */
    public static void draw(GuiGraphics g, int level, int x, int y, float scale) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.blit(FRAMES[Math.max(1, Math.min(level, FRAMES.length)) - 1], 0, 0, 0, 0, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE);
        g.blit(ICON, 8, 8, 0, 0, 16, 16, 16, 16);
        g.pose().popPose();
    }

    private static final net.minecraft.resources.ResourceLocation BANNED = new net.minecraft.resources.ResourceLocation(
            com.valorcns.ValorCnsMod.MODID, "textures/gui/skill/skill_banned.png");

    /** The "skill banned" sign over the icon of a frame drawn at (x, y) with the given scale (while the player is stunned). */
    public static void drawBanned(GuiGraphics g, int x, int y, float scale) {
        drawOver(g, BANNED, x, y, scale);
    }

    private static final net.minecraft.resources.ResourceLocation DISABLED = new net.minecraft.resources.ResourceLocation(
            com.valorcns.ValorCnsMod.MODID, "textures/gui/skill/skill_disable.png");

    /** The "skill locked" sign over the icon (the normal skills while Gathering Thunder is being cast). */
    public static void drawDisabled(GuiGraphics g, int x, int y, float scale) {
        drawOver(g, DISABLED, x, y, scale);
    }

    private static void drawOver(GuiGraphics g, net.minecraft.resources.ResourceLocation texture, int x, int y, float scale) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        // no extra opacity: the sign is drawn exactly as its texture is (its own alpha is kept)
        g.blit(texture, 8, 8, 0, 0, 16, 16, 16, 16);
        g.pose().popPose();
    }

    /** Same, for the Souleater: the frames of the levels (1 to 6) with its own icon. */
    public static void drawSouleater(GuiGraphics g, int level, int x, int y, float scale) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.blit(FRAMES[Math.max(1, Math.min(level, FRAMES.length)) - 1], 0, 0, 0, 0, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE);
        g.blit(SOULEATER_ICON, 8, 8, 0, 0, 16, 16, 16, 16);
        g.pose().popPose();
    }

    /** Same, for the ultimate (Doomfall): its own frames and icon. */
    public static void drawUltimate(GuiGraphics g, int level, int x, int y, float scale) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(scale, scale, 1.0F);
        g.blit(ULTIMATE_FRAMES[Math.max(1, Math.min(level, ULTIMATE_FRAMES.length)) - 1], 0, 0, 0, 0, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE);
        g.blit(ULTIMATE_ICON, 8, 8, 0, 0, 16, 16, 16, 16);
        g.pose().popPose();
    }
}
