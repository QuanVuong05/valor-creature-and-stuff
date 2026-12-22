package com.valorcns.util;

import com.valorcns.init.ModAttributes;
import net.minecraft.world.entity.player.Player;

/** Skill Cooldown Reduction (attribute valor_cns:scr): the cooldown of a skill is reduced by SCR: base - (base x SCR). */
public final class SkillCooldown {
    /** Maximum SCR: 40%. */
    public static final double MAX_SCR = 0.4D;

    private SkillCooldown() {
    }

    /** SCR of the player as a fraction (0.4 = 40%), 0 to 0.4. */
    public static double scr(Player player) {
        if (player == null || player.getAttribute(ModAttributes.SCR.get()) == null) return 0.0D;
        return Math.max(0.0D, Math.min(MAX_SCR, player.getAttributeValue(ModAttributes.SCR.get())));
    }

    /** {@code baseTicks} with the SCR of the player: 960 ticks (48 s) with 40% SCR = 576 ticks (28.8 s). */
    public static int apply(Player player, int baseTicks) {
        return (int) Math.max(0L, Math.round(baseTicks - baseTicks * scr(player))); // base - (base x SCR)
    }
}
