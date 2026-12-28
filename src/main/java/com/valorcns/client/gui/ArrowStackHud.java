package com.valorcns.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.valorcns.ValorCnsMod;
import com.valorcns.skill.SunBowCombat;
import com.valorcns.item.SunBowItem;
import com.valorcns.client.ClientSunBowData;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * Infinite Arrow stacks of Sun's Bow, shown above the middle of the hotbar while the bow is held.
 * textures/gui/infinite_arrow_stack_N.png (32x16) is drawn for N stacks (1..4); no stacks = nothing.
 */
public final class ArrowStackHud {
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[SunBowCombat.STACKS_NEEDED];

    static {
        for (int i = 0; i < TEXTURES.length; i++) {
            TEXTURES[i] = new ResourceLocation(ValorCnsMod.MODID, "textures/gui/infinite_arrow_stack_" + (i + 1) + ".png");
        }
    }

    /** The icon pulses the whole time the stacks last: its opacity goes down to 50% and back up, slowly at first and
     *  faster and faster as the time runs out. Every new stack renews the time, and so the pulse starts again. */
    private static final double TOTAL_MILLIS = SunBowCombat.STACK_DURATION_TICKS * 50.0D;
    private static final double START_HZ = 0.6D;
    private static final double END_HZ = 5.0D;
    private static final float MIN_ALPHA = 0.5F;

    private static final int TEXTURE_WIDTH = 32;
    private static final int TEXTURE_HEIGHT = 16;
    /** Drawn size relative to the texture. */
    private static final float SCALE = 1.5F;
    /** Distance from the bottom of the screen to the bottom of the icon. Raise it to move the icon up. */
    private static final int BOTTOM_OFFSET = 32;

    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTick, width, height) -> {
        Minecraft mc = gui.getMinecraft();
        int stacks = ClientSunBowData.stacks;
        if (mc.player == null || mc.options.hideGui || stacks < 1
                || !(mc.player.getMainHandItem().getItem() instanceof SunBowItem)) {
            return;
        }
        // Pulse: the frequency grows linearly from START_HZ to END_HZ, so the phase is its integral over the elapsed time
        double remaining = Math.max(0.0D, Math.min(TOTAL_MILLIS, ClientSunBowData.stacksExpireMillis - System.currentTimeMillis()));
        double elapsedSeconds = (TOTAL_MILLIS - remaining) / 1000.0D;
        double totalSeconds = TOTAL_MILLIS / 1000.0D;
        double phase = START_HZ * elapsedSeconds + (END_HZ - START_HZ) * elapsedSeconds * elapsedSeconds / (2.0D * totalSeconds);
        float alpha = MIN_ALPHA + (1.0F - MIN_ALPHA) * (float) (0.5D + 0.5D * Math.cos(2.0D * Math.PI * phase));
        ResourceLocation texture = TEXTURES[Math.min(stacks, TEXTURES.length) - 1];
        int drawWidth = Math.round(TEXTURE_WIDTH * SCALE);
        int drawHeight = Math.round(TEXTURE_HEIGHT * SCALE);
        int x = (width - drawWidth) / 2;
        int y = height - BOTTOM_OFFSET - drawHeight;

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        graphics.blit(texture, x, y, drawWidth, drawHeight, 0.0F, 0.0F, TEXTURE_WIDTH, TEXTURE_HEIGHT, TEXTURE_WIDTH, TEXTURE_HEIGHT);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    };

    private ArrowStackHud() {}
}
