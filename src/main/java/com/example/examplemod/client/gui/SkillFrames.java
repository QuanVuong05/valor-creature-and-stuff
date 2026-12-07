package com.example.examplemod.client.gui;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.skill.DemonsCleaveSkill;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Draws the skill frame of the Demon's Cleave: the frame of the level with the icon in its centre (32x32 / 16x16). */
public final class SkillFrames {
    public static final int FRAME_SIZE = 32;
    static final ResourceLocation ICON =
            new ResourceLocation(ExampleMod.MODID, "textures/gui/skill/demons_cleave_icon.png");
    private static final ResourceLocation[] FRAMES = new ResourceLocation[DemonsCleaveSkill.MAX_LEVEL];

    static {
        for (int i = 0; i < FRAMES.length; i++) {
            FRAMES[i] = new ResourceLocation(ExampleMod.MODID, "textures/gui/skill/demons_cleave_frame_" + (i + 1) + ".png");
        }
    }

    static final ResourceLocation ULTIMATE_ICON =
            new ResourceLocation(ExampleMod.MODID, "textures/gui/skill/doomfall_icon.png");
    private static final ResourceLocation[] ULTIMATE_FRAMES = new ResourceLocation[com.example.examplemod.skill.DoomfallSkill.MAX_LEVEL];

    static {
        for (int i = 0; i < ULTIMATE_FRAMES.length; i++) {
            ULTIMATE_FRAMES[i] = new ResourceLocation(ExampleMod.MODID, "textures/gui/skill/ultimate_frame_" + (i + 1) + ".png");
        }
    }

    static final ResourceLocation SOULEATER_ICON =
            new ResourceLocation(ExampleMod.MODID, "textures/gui/skill/souleater_icon.png");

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
