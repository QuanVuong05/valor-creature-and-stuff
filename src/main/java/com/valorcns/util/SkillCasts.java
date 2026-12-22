package com.valorcns.util;

import com.valorcns.api.SkillCastEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;

/** Tells everybody that a player has just cast a skill: persistent data of the player + {@link SkillCastEvent}. */
public final class SkillCasts {
    private SkillCasts() {
    }

    public static void cast(ServerPlayer player, String skill, boolean ultimate) {
        player.getPersistentData().putLong(SkillCastEvent.LAST_SKILL_TICK_TAG, player.level().getGameTime());
        player.getPersistentData().putString(SkillCastEvent.LAST_SKILL_TAG, "valor_cns:" + skill);
        MinecraftForge.EVENT_BUS.post(new SkillCastEvent(player, skill, ultimate));
    }
}
