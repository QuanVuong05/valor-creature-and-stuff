package com.valorcns.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The line of tags under the name of a skill / passive in the list of the weapon screens (like "Chuan, Hoi phuc" in
 * Lien Quan Mobile). Every tag is a lang key (gui.valor_cns.tag.*) with its own colour.
 */
public final class SkillTags {
    /** A tag: its text colour and the colour of its frame (drawn at 25% opacity), both RGB. */
    public record Tag(String langKey, int textColor, int frameColor) {
        public Tag(String langKey, int color) {
            this(langKey, color, color);
        }
    }

    public static final Tag TRUE = new Tag("gui.valor_cns.tag.true", 0xD7D889);
    public static final Tag RESTORATION = new Tag("gui.valor_cns.tag.restoration", 0x72C3AD);
    public static final Tag PHYSICAL = new Tag("gui.valor_cns.tag.physical", 0xE66A6E);
    /** Yellow text on a light blue frame. */
    public static final Tag SHIELD = new Tag("gui.valor_cns.tag.shield", 0xD7D889, 0x93E2EC);
    /** Light blue text on a yellow frame. */
    public static final Tag KNOCK_UP = new Tag("gui.valor_cns.tag.knock_up", 0x93E2EC, 0xD7D889);

    public static final Tag MAGIC = new Tag("gui.valor_cns.tag.magic", 0xA9ACFD);
    public static final Tag MOVEMENT = new Tag("gui.valor_cns.tag.movement", 0xD7D889, 0x93E2EC);
    public static final Tag KNOCKBACK = new Tag("gui.valor_cns.tag.knockback", 0x93E2EC, 0xD7D889);
    public static final Tag IRON_BODY = new Tag("gui.valor_cns.tag.iron_body", 0x93E2EC);

    private static final float SCALE = 0.85F;
    /** Space around the text inside the frame and between two frames (in unscaled pixels). */
    private static final int PAD_X = 5;
    /** How far the pointed ends are pulled in at the top and bottom row. */
    private static final int POINT_DEPTH = 3;
    /** Room above the text (accents of Vietnamese letters) and below it (dots, tails of g p q y). */
    private static final int PAD_TOP = 3;
    private static final int PAD_BOTTOM = 2;
    private static final int GAP = 3;

    /** Draws the tags side by side starting at (x, y); each one in a frame of its own colour at 25% opacity. */
    public static void draw(GuiGraphics g, Font font, int x, int y, float alpha, Tag... tags) {
        if (tags.length == 0 || alpha < 4 / 255.0F) {
            return;
        }
        float a = Math.max(0.0F, Math.min(1.0F, alpha));
        int textAlpha = Math.round(a * 255.0F) << 24;
        int frameAlpha = Math.round(a * 0.25F * 255.0F) << 24;
        g.pose().pushPose();
        g.pose().translate(x, y, 0.0F);
        g.pose().scale(SCALE, SCALE, 1.0F);
        int cx = 0;
        for (Tag tag : tags) {
            Component text = Component.translatable(tag.langKey());
            int w = font.width(text);
            // hexagon frame: flat top and bottom, the left and right ends come to a point (one row at a time)
            int top = -PAD_TOP;
            int rows = PAD_TOP + font.lineHeight + PAD_BOTTOM;
            int right = cx + w + PAD_X * 2;
            double mid = (rows - 1) / 2.0D;
            for (int r = 0; r < rows; r++) {
                int inset = (int) Math.round(POINT_DEPTH * Math.abs(r - mid) / Math.max(1.0D, mid));
                g.fill(cx + inset, top + r, right - inset, top + r + 1, frameAlpha | tag.frameColor());
            }
            g.drawString(font, text, cx + PAD_X, 0, textAlpha | tag.textColor(), false);
            cx += w + PAD_X * 2 + GAP;
        }
        g.pose().popPose();
    }

    private SkillTags() {}
}
