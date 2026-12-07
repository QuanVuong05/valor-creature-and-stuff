package com.example.examplemod.skill;

import com.example.examplemod.ExampleMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Runs the delayed slash of the Demon's Cleave skill. */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class SkillEvents {
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            DemonsCleaveSkill.tick(player);
            DoomfallSkill.tick(player);
            SouleaterSkill.tick(player);
            DemonState.tick(player);
            DemonState.updatePenetration(player);
        }
    }

    /** The Demon State and a slash that has not landed yet end with the death of the player. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DemonState.stop(player);
            DemonsCleaveSkill.cancel(player);
            DoomfallSkill.cancel(player);
            SouleaterSkill.cancel(player);
        }
    }

    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DemonsCleaveSkill.cancel(player);
            DoomfallSkill.cancel(player);
            SouleaterSkill.cancel(player);
        }
    }

    /** The HUD of the ultimate gets the cooldown that is left. */
    @SubscribeEvent
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            int left = DoomfallSkill.cooldownLeft(player);
            if (left > 0) DoomfallSkill.syncCooldown(player, left);
            int souleaterLeft = SouleaterSkill.cooldownLeft(player);
            if (souleaterLeft > 0) SouleaterSkill.syncCooldown(player, souleaterLeft);
        }
    }
}
