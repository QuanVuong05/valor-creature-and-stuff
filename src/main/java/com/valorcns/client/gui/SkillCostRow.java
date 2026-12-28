package com.valorcns.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * The row under the name and level of a skill in the weapon screens: [cooldown icon] Cooldown: 6.65s
 * [energy icon] Mana cost: 0. Not drawn for passives.
 */
public final class SkillCostRow {
    private static final ResourceLocation COOLDOWN_ICON = new ResourceLocation("valor_cns", "textures/gui/cooldown_icon.png");
    private static final ResourceLocation ENERGY_ICON = new ResourceLocation("valor_cns", "textures/gui/energy_cost_icon.png");
    /** Same colour as the pixels of cooldown_icon.png. */
    private static final int COOLDOWN_COLOR = 0xFF9A3E;
    private static final int ENERGY_COLOR = 0x83C2E0;
    private static final float TEXT_SCALE = 0.75F; // same size as the description text
    /** Icons are 8x8 images, drawn at the same scale as the text (6 px). */
    private static final int ICON = Math.round(8 * TEXT_SCALE);

    /** Draws the row at (x, y); alpha 0..1. cooldown is the text of the value ("6.65s"), mana the energy cost. */
    public static void draw(GuiGraphics g, Font font, int x, int y, float alpha, String cooldown, int mana) {
        if (alpha < 4 / 255.0F) {
            return;
        }
        int a = Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F) << 24;
        Component cd = Component.translatable("gui.valor_cns.header.cooldown").append(": " + cooldown);
        Component en = Component.translatable("gui.valor_cns.header.mana_cost").append(": " + mana);
        int cx = x;
        cx = icon(g, COOLDOWN_ICON, cx, y, alpha);
        cx = text(g, font, cd, cx, y, a | COOLDOWN_COLOR);
        cx += 6;
        cx = icon(g, ENERGY_ICON, cx, y, alpha);
        text(g, font, en, cx, y, a | ENERGY_COLOR);
    }

    private static int icon(GuiGraphics g, ResourceLocation texture, int x, int y, float alpha) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        g.blit(texture, x, y, ICON, ICON, 0.0F, 0.0F, 8, 8, 8, 8);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        return x + ICON + 2;
    }

    private static int text(GuiGraphics g, Font font, Component text, int x, int y, int argb) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(TEXT_SCALE, TEXT_SCALE, 1.0F);
        g.drawString(font, text, 0, 0, argb, false);
        g.pose().popPose();
        return x + Math.round(font.width(text) * TEXT_SCALE);
    }

    private SkillCostRow() {}
}
