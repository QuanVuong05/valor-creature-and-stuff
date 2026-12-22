package com.valorcns.client.gui;

import com.valorcns.ValorCnsMod;
import com.valorcns.client.ClientThunderstepState;
import com.valorcns.client.SkillKeys;
import com.valorcns.item.ThunderLordFistItem;
import com.valorcns.skill.GatheringThunderSkill;
import com.valorcns.skill.ThunderBlastSkill;
import com.valorcns.skill.ThunderstepSkill;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * Skill slot of Thunderstep while the fist is held: same place and style as the Demon's Cleave slot (frame of the level,
 * icon, clockwise cooldown, "[key]" under it), plus the 6 marks of the passive above the frame.
 */
public class ThunderstepOverlay implements IGuiOverlay {
    /** Frame by skill level (1..6): "N_upgraded", the last one is the fully upgraded frame. */
    private static final ResourceLocation[] FRAMES = {
            tex("thunderstep_1_upgraded_skill_frame"),
            tex("thunderstep_2_upgraded_skill_frame"),
            tex("thunderstep_3_upgraded_skill_frame"),
            tex("thunderstep_4_upgraded_skill_frame"),
            tex("thunderstep_5_upgraded_skill_frame"),
            tex("thunderstep_fully_upgraded_skill_frame")
    };
    private static final ResourceLocation ICON = tex("thunderstep_icon");
    private static final ResourceLocation FREE_ICON = tex("amped_thunderstep_icon");

    private static final ResourceLocation ULT_ICON = tex("gathering_thunder_icon");
    private static final ResourceLocation BLAST_ICON = tex("thunder_blast_icon");
    private static final ResourceLocation BLAST_FREE_ICON = tex("amped_thunder_blast_icon");
    /** Vertical distance between two slots (same as the Demon's Cleave slots). */
    private static final float STEP_Y = 0.1545F;

    private static final int FRAME_SIZE = 32;
    /** Same slot as the Demon's Cleave skill (see DemonsCleaveSkillOverlay). */
    private static final float CENTER_FROM_RIGHT = 0.0547F;
    private static final float CENTER_Y = 0.829F;
    private static final float TEXT_GAP = 0.011F;

    private static final int AMPED_FRAMES = 10;
    private static final int AMPED_FRAME_TICKS = 2;
    private static final ResourceLocation[] AMPED_OVERLAY = new ResourceLocation[AMPED_FRAMES];

    static {
        for (int i = 0; i < AMPED_FRAMES; i++) {
            AMPED_OVERLAY[i] = new ResourceLocation(ValorCnsMod.MODID, "textures/gui/skill/amped_lightning_overlay_" + i + ".png");
        }
    }

    /** The lightning that plays over the icon of a skill while its free cast (6 stacks) is ready: 64x64 centred on the slot. */
    private static void drawAmpedOverlay(GuiGraphics g, int x, int y) {
        int frame = (int) ((ClientThunderstepState.clientTicks / AMPED_FRAME_TICKS) % AMPED_FRAMES);
        g.blit(AMPED_OVERLAY[frame], x + FRAME_SIZE / 2 - 32, y + FRAME_SIZE / 2 - 32, 0, 0, 64, 64, 64, 64);
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(ValorCnsMod.MODID, "textures/gui/skill/" + name + ".png");
    }

    public static ResourceLocation frameTexture(int level) {
        return FRAMES[Math.max(1, Math.min(level, FRAMES.length)) - 1];
    }

    public static ResourceLocation iconTexture() {
        return ICON;
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !(mc.player.getMainHandItem().getItem() instanceof ThunderLordFistItem)) return;

        int level = Math.max(1, Math.min(ThunderstepSkill.getLevel(mc.player.getMainHandItem()), ThunderstepSkill.MAX_LEVEL));
        int blastLevel = Math.max(1, Math.min(ThunderBlastSkill.getLevel(mc.player.getMainHandItem()), ThunderBlastSkill.MAX_LEVEL));
        int cx = screenWidth - Math.round(screenWidth * CENTER_FROM_RIGHT);
        int cy = Math.round(screenHeight * CENTER_Y);
        int x = cx - FRAME_SIZE / 2;
        int y = cy - FRAME_SIZE / 2;

        // Gathering Thunder (ultimate), two steps above Thunderstep (R by default)
        int ultLevel = Math.max(1, Math.min(GatheringThunderSkill.getLevel(mc.player.getMainHandItem()), GatheringThunderSkill.MAX_LEVEL));
        drawSlot(g, mc, cx, cy - 2 * Math.round(screenHeight * STEP_Y), tex("ultimate_frame_" + ultLevel), ULT_ICON,
                ClientThunderstepState.ultRemainingFraction(partialTick), ClientThunderstepState.ultRemainingTicks(partialTick),
                "[" + SkillKeys.ULTIMATE.getTranslatedKeyMessage().getString() + "]", screenHeight, false);

        // Thunder Blast, one step above Thunderstep (V by default)
        int blastCy = cy - Math.round(screenHeight * STEP_Y);
        drawSlot(g, mc, cx, blastCy, blastLevel, ClientThunderstepState.hasFreeCast ? BLAST_FREE_ICON : BLAST_ICON,
                ClientThunderstepState.blastRemainingFraction(partialTick), ClientThunderstepState.blastRemainingTicks(partialTick),
                "[" + SkillKeys.SOULEATER.getTranslatedKeyMessage().getString() + "]", screenHeight);

        drawSlot(g, mc, cx, cy, level, ClientThunderstepState.hasFreeCast ? FREE_ICON : ICON,
                ClientThunderstepState.remainingFraction(partialTick), ClientThunderstepState.remainingTicks(partialTick),
                "[" + SkillKeys.SKILL.getTranslatedKeyMessage().getString() + "]", screenHeight);
    }

    /** One slot: frame of the level, icon, clockwise cooldown (not while a free cast is ready) and the key under it. */
    private static void drawSlot(GuiGraphics g, Minecraft mc, int cx, int cy, int level, ResourceLocation icon,
                                 float fraction, float remainingTicks, String key, int screenHeight) {
        drawSlot(g, mc, cx, cy, frameTexture(level), icon, fraction, remainingTicks, key, screenHeight, true);
    }

    /** {@code normal}: a normal skill (free cast, locked during Gathering Thunder); the ultimate is neither. */
    private static void drawSlot(GuiGraphics g, Minecraft mc, int cx, int cy, ResourceLocation frame, ResourceLocation icon,
                                 float fraction, float remainingTicks, String key, int screenHeight, boolean normal) {
        int x = cx - FRAME_SIZE / 2;
        int y = cy - FRAME_SIZE / 2;
        g.blit(frame, x, y, 0, 0, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE, FRAME_SIZE);
        g.blit(icon, x + 8, y + 8, 0, 0, 16, 16, 16, 16);
        if (normal && ClientThunderstepState.hasFreeCast) {
            drawAmpedOverlay(g, x, y); // Thunder Conductor is full: the free cast is ready
        }
        if (normal && ClientThunderstepState.ultPhase != 0) {
            SkillFrames.drawDisabled(g, x, y, 1.0F); // Gathering Thunder is being cast: the normal skills are locked
        }
        if (com.valorcns.effect.AirborneEvents.isStunned(mc.player)) {
            SkillFrames.drawBanned(g, x, y, 1.0F); // stunned: no skills
        }

        if (!(normal && ClientThunderstepState.hasFreeCast) && fraction > 0.0F) {
            DemonsCleaveSkillOverlay.drawClockwiseOverlay(g, x + 16, y + 16, 8.0F, 1.0F - fraction, 0xA6000000);
            float remaining = remainingTicks / 20.0F;
            String seconds = remaining > 1.0F ? String.valueOf((int) Math.ceil(remaining)) : String.format("%.1f", remaining);
            g.drawCenteredString(mc.font, seconds, cx, cy - 4, 0xFFFFFF);
        }
        g.drawCenteredString(mc.font, key, cx, y + FRAME_SIZE + Math.round(screenHeight * TEXT_GAP), 0xAAAAAA);
    }
}
