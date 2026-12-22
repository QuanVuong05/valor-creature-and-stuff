package com.valorcns.client.gui;

import com.valorcns.client.ClientSkillState;
import com.valorcns.client.SkillKeys;
import com.valorcns.skill.DoomfallSkill;
import com.valorcns.skill.SouleaterSkill;
import com.valorcns.skill.DemonsCleaveSkill;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * Skill frame of the Demon's Cleave while the sword is in the main hand, on the lower right of the screen, with
 * "[key]" under it, and the cooldown on the icon. The frame has the size of its texture, the position is relative
 * to the size of the screen.
 */
public class DemonsCleaveSkillOverlay implements IGuiOverlay {
    /** The frame is drawn at the size of its texture: one texture pixel = one GUI pixel (32x32). */
    private static final float FRAME_SCALE = 1.0F;
    /** Centre of the frame: this part of the width away from the right edge, and this part of the height from the top. */
    private static final float CENTER_FROM_RIGHT = 0.0547F;
    /** The skills are in one column: Doomfall on the top, Souleater in the middle, Demon Cleave at the bottom. */
    private static final float CENTER_Y = 0.829F;
    private static final float STEP_Y = 0.1545F;
    /** Space between the frame and the text under it, as a part of the screen height. */
    private static final float TEXT_GAP = 0.011F;

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !DemonsCleaveSkill.isHolding(mc.player)) return;
        ItemStack stack = mc.player.getMainHandItem();
        int level = DemonsCleaveSkill.getLevel(stack);

        float scale = FRAME_SCALE;
        int size = Math.round(SkillFrames.FRAME_SIZE * scale);
        int cx = screenWidth - Math.round(screenWidth * CENTER_FROM_RIGHT);
        int cy = Math.round(screenHeight * CENTER_Y);
        int textGap = Math.round(screenHeight * TEXT_GAP);
        int stepY = Math.round(screenHeight * STEP_Y);

        // The skill (right mouse button by default)
        float cooldown = mc.player.getCooldowns().getCooldownPercent(stack.getItem(), partialTick); // 1 -> 0
        drawSkill(g, mc, cx, cy, size, scale, textGap, 0, level, "[" + keyName(SkillKeys.SKILL) + "]", cooldown,
                cooldown * com.valorcns.util.SkillCooldown.apply(mc.player, DemonsCleaveSkill.COOLDOWN_TICKS) / 20.0F);

        // The ultimate, two steps above the skill, on the top (R by default)
        int ultLevel = DoomfallSkill.getLevel(stack);
        float ultCooldown = ClientSkillState.ultimatePercent(partialTick);
        drawSkill(g, mc, cx, cy - 2 * stepY, size, scale, textGap, 1, ultLevel,
                "[" + keyName(SkillKeys.ULTIMATE) + "]", ultCooldown, ClientSkillState.ultimateLeftTicks(partialTick) / 20.0F);

        // The Souleater, between them (V by default)
        int souleaterLevel = SouleaterSkill.getLevel(stack);
        float souleaterCooldown = ClientSkillState.souleaterPercent(partialTick);
        drawSkill(g, mc, cx, cy - stepY, size, scale, textGap, 2, souleaterLevel,
                "[" + keyName(SkillKeys.SOULEATER) + "]", souleaterCooldown, ClientSkillState.souleaterLeftTicks(partialTick) / 20.0F);
    }

    private static void drawSkill(GuiGraphics g, Minecraft mc, int cx, int cy, int size, float scale, int textGap,
                                  int kind, int level, String key, float cooldown, float remaining) {
        int x = cx - size / 2;
        int y = cy - size / 2;
        if (kind == 1) {
            SkillFrames.drawUltimate(g, level, x, y, scale);
        } else if (kind == 2) {
            SkillFrames.drawSouleater(g, level, x, y, scale);
        } else {
            SkillFrames.draw(g, level, x, y, scale);
        }
        if (com.valorcns.effect.AirborneEvents.isStunned(mc.player)) {
            SkillFrames.drawBanned(g, x, y, scale); // stunned: no skills
        }
        // "[RMB]" (the skill key) under the frame, gray
        g.drawCenteredString(mc.font, key, cx, y + size + textGap, 0xAAAAAA);

        if (cooldown > 0.0F) {
            // Slightly dark overlay on the icon, uncovered clockwise from the top as the cooldown runs out
            float iconSize = 16 * scale;
            float icx = x + 16 * scale; // centre of the icon (the icon is at 8,8 of the 32x32 frame)
            float icy = y + 16 * scale;
            drawClockwiseOverlay(g, icx, icy, iconSize / 2.0F, 1.0F - cooldown, 0xA6000000);

            // Whole seconds, with one decimal only for the last second
            String seconds = remaining > 1.0F ? String.valueOf((int) Math.ceil(remaining)) : String.format("%.1f", remaining);
            g.drawCenteredString(mc.font, seconds, Math.round(icx), Math.round(icy) - 4, 0xFFFFFF);
        }
    }

    /**
     * Fills a square (half = half of its side) around (cx, cy) with the colour, except for the part that a clock hand
     * starting at 12 o'clock has already swept clockwise ("swept" from 0 to 1 = a full turn).
     */
    static void drawClockwiseOverlay(GuiGraphics g, float cx, float cy, float half, float swept, int argb) {
        float start = Mth.clamp(swept, 0.0F, 1.0F) * 360.0F; // degrees, clockwise from 12 o'clock
        if (start >= 360.0F) return;
        int a = argb >>> 24, r = (argb >> 16) & 255, gr = (argb >> 8) & 255, b = argb & 255;
        Matrix4f pose = g.pose().last().pose();

        g.flush();
        RenderSystem.disableCull(); // the fan must not depend on its winding
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        buffer.vertex(pose, cx, cy, 0.0F).color(r, gr, b, a).endVertex();
        // From the hand to 12 o'clock again, in steps of 3 degrees, on the edge of the square
        for (float angle = start; ; angle += 3.0F) {
            float clamped = Math.min(angle, 360.0F);
            double rad = Math.toRadians(clamped);
            float dx = (float) Math.sin(rad);
            float dy = (float) -Math.cos(rad);
            float t = half / Math.max(Math.abs(dx), Math.abs(dy));
            buffer.vertex(pose, cx + dx * t, cy + dy * t, 0.0F).color(r, gr, b, a).endVertex();
            if (clamped >= 360.0F) break;
        }
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
    }

    /** Short name of the skill key: RMB / LMB / MMB for the mouse, the name of the key otherwise. */
    private static String keyName(net.minecraft.client.KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        if (key.getType() == InputConstants.Type.MOUSE) {
            switch (key.getValue()) {
                case 0: return "LMB";
                case 1: return "RMB";
                case 2: return "MMB";
                default: return "M" + (key.getValue() + 1);
            }
        }
        return mapping.getTranslatedKeyMessage().getString();
    }
}
