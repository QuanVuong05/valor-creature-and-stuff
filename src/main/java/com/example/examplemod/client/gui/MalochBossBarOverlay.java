package com.example.examplemod.client.gui;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.MalochEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * Custom boss bar for Maloch, built like the Bolt Baron one (all textures are 256x64 and share the same canvas).
 * - maloch_base.png: 5px strips = bar background (y 30) and health (y 35)
 * - maloch_overlay.png: frame drawn on top
 * In the demon state the frame is maloch_demonstate_overlay.png instead, and maloch_demonstate_title_overlay.png is
 * drawn on top of it: it drains from right to left as the demon state runs out.
 */
public class MalochBossBarOverlay implements IGuiOverlay {
    private static final ResourceLocation BASE =
            new ResourceLocation(ExampleMod.MODID, "textures/gui/maloch_base.png");
    private static final ResourceLocation OVERLAY =
            new ResourceLocation(ExampleMod.MODID, "textures/gui/maloch_overlay.png");
    private static final ResourceLocation OVERLAY_DEMON =
            new ResourceLocation(ExampleMod.MODID, "textures/gui/maloch_demonstate_overlay.png");
    private static final ResourceLocation TITLE_DEMON =
            new ResourceLocation(ExampleMod.MODID, "textures/gui/maloch_demonstate_title_overlay.png");

    private static final int TEX_W = 256;
    private static final int TEX_H = 64;

    // Bar region inside maloch_base.png
    private static final int BAR_U = 39;
    private static final int BAR_W = 178;
    private static final int BG_V = 30;
    private static final int HP_V = 35;
    private static final int SHIELD_V = 40; // the white strip: the shield
    private static final int BAR_H = 5;

    /** Distance from the top of the screen to the top of the 256x64 canvas. */
    private static final int TOP_OFFSET = 2;
    /** Height of the artwork of the frames, counted from the top of the canvas (the lowest drawn row + 1). */
    private static final int ART_BOTTOM = 54;
    /** Where the artwork of maloch_demonstate_title_overlay.png is: it drains like an energy bar, from right to left. */
    private static final int TITLE_U = 105;
    private static final int TITLE_W = 47;
    private static final double SHOW_RANGE = 64.0D;

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.options.hideGui) return;

        MalochEntity boss = findNearestBoss(mc);
        if (boss == null) return;

        float maxHealth = Math.max(1.0F, boss.getMaxHealth());
        float health = Mth.clamp(boss.getHealth(), 0.0F, maxHealth);
        boolean demon = boss.isDemonState();

        int x = (screenWidth - TEX_W) / 2;
        int y = getTop(mc);

        // 1) background of the bar
        g.blit(BASE, x + BAR_U, y + BG_V, BAR_U, BG_V, BAR_W, BAR_H, TEX_W, TEX_H);

        // 2) health drawn on top of the background, cropped from the right
        int hpWidth = Mth.clamp(Mth.ceil(BAR_W * health / maxHealth), 0, BAR_W);
        if (hpWidth > 0) {
            g.blit(BASE, x + BAR_U, y + BG_V, BAR_U, HP_V, hpWidth, BAR_H, TEX_W, TEX_H);
        }

        // 2b) the shield of the souls: the white strip of maloch_base.png (y 40), drawn from the end of the health to
        // the right (or against the right edge of the bar when there is no room left)
        float shield = boss.getSoulShield();
        if (shield > 0.0F) {
            int shieldWidth = Mth.clamp(Mth.ceil(BAR_W * shield / maxHealth), 1, BAR_W);
            int start = Math.min(hpWidth, BAR_W - shieldWidth);
            g.blit(BASE, x + BAR_U + start, y + BG_V, BAR_U + start, SHIELD_V, shieldWidth, BAR_H, TEX_W, TEX_H);
        }

        // 3) frame on top
        g.blit(demon ? OVERLAY_DEMON : OVERLAY, x, y, 0, 0, TEX_W, TEX_H, TEX_W, TEX_H);

        // 4) demon state: the title is an energy bar, it is cut from the right as the time left runs out
        if (demon) {
            float left = Mth.clamp((boss.getDemonStateTicks() - partialTick) / (float) MalochEntity.DEMON_STATE_TICKS,
                    0.0F, 1.0F);
            int width = Mth.clamp(Mth.ceil(TITLE_W * left), 0, TITLE_W);
            if (width > 0) {
                g.blit(TITLE_DEMON, x + TITLE_U, y, TITLE_U, 0, width, TEX_H, TEX_W, TEX_H);
            }
        }
    }

    /** Top of the canvas: below the Bolt Baron bar if that one is on screen too. */
    private static int getTop(Minecraft mc) {
        int bolt = BoltBaronBossBarOverlay.getBarBottom(mc);
        return bolt > 0 ? bolt : TOP_OFFSET;
    }

    /** True while this custom boss bar is being drawn (same conditions as render()). */
    public static boolean isShown(Minecraft mc) {
        return mc.level != null && mc.player != null && !mc.options.hideGui && findNearestBoss(mc) != null;
    }

    /** Space (GUI pixels from the top) taken by the bars on screen down to this one, 0 if this bar is not shown. */
    public static int getBarBottom(Minecraft mc) {
        if (!isShown(mc)) return 0;
        return getTop(mc) + ART_BOTTOM;
    }

    private static MalochEntity findNearestBoss(Minecraft mc) {
        MalochEntity best = null;
        double bestDist = SHOW_RANGE * SHOW_RANGE;
        for (var entity : mc.level.entitiesForRendering()) {
            if (entity instanceof MalochEntity boss && boss.isAlive()) {
                double d = boss.distanceToSqr(mc.player);
                if (d < bestDist) {
                    bestDist = d;
                    best = boss;
                }
            }
        }
        return best;
    }
}
