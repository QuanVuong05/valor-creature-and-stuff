package com.valorcns.items.compat.jade;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec2;
import snownee.jade.api.ui.Element;

/** The full armor icon of Minecraft, tinted purple. */
public class MagicArmorIcon extends Element {
    private static final ResourceLocation ICONS = new ResourceLocation("textures/gui/icons.png");

    @Override
    public Vec2 getSize() {
        // the width includes the gap before the number, so that the number lines up with the ones of Jade
        return new Vec2(16.0F, 9.0F);
    }

    @Override
    public void render(GuiGraphics graphics, float x, float y, float maxX, float maxY) {
        // 8x8 like the icons of Jade (the armor icon of Minecraft is 9x9), light purple
        graphics.setColor(1.0F, 0.62F, 1.0F, 1.0F);
        graphics.blit(ICONS, (int) x, (int) y + 1, 8, 8, 34.0F, 9.0F, 9, 9, 256, 256);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }
}
