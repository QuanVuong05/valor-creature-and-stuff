package com.valorcns.api;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.Event;

/**
 * Posted on the Forge event bus (server side) the moment a player casts a skill of a weapon of Valor's Creature & Stuff
 * (the skill has started: cooldown set, free casts used). Not cancellable.
 *
 * Mods that cannot depend on this one can read the persistent data of the player instead:
 * {@link #LAST_SKILL_TICK_TAG} (long, game time of the last cast) and {@link #LAST_SKILL_TAG} (string, id of that skill).
 */
public class SkillCastEvent extends Event {
    public static final String LAST_SKILL_TICK_TAG = "ValorCnsLastSkillTick";
    public static final String LAST_SKILL_TAG = "ValorCnsLastSkill";

    private final ServerPlayer player;
    private final String skill;
    private final boolean ultimate;

    public SkillCastEvent(ServerPlayer player, String skill, boolean ultimate) {
        this.player = player;
        this.skill = skill;
        this.ultimate = ultimate;
    }

    public ServerPlayer getPlayer() { return player; }

    /** Id of the skill: demons_cleave, souleater, doomfall, thunderstep, thunder_blast or gathering_thunder. */
    public String getSkill() { return skill; }

    /** True for the ultimate of the weapon (Doomfall, Gathering Thunder). */
    public boolean isUltimate() { return ultimate; }
}
