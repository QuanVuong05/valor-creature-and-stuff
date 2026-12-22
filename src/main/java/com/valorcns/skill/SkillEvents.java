package com.valorcns.skill;

import com.valorcns.ValorCnsMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Runs the delayed slash of the Demon's Cleave skill. */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID)
public class SkillEvents {
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            DemonsCleaveSkill.tick(player);
            DoomfallSkill.tick(player);
            SouleaterSkill.tick(player);
            DemonState.tick(player);
            DemonState.updatePenetration(player);
            lockModelRotation(player);
        }
    }

    /** Where the player was facing when the current cast started (server side, per player). */
    private static final java.util.Map<java.util.UUID, Float> CAST_YAW = new java.util.HashMap<>();

    /** During a cast the model of the player (body and head) keeps facing the cast direction for everyone who sees it. */
    private static void lockModelRotation(ServerPlayer player) {
        boolean casting = DemonsCleaveSkill.isCasting(player) || DoomfallSkill.isCasting(player)
                || SouleaterSkill.isCasting(player);
        if (!casting) {
            CAST_YAW.remove(player.getUUID());
            return;
        }
        float yaw = CAST_YAW.computeIfAbsent(player.getUUID(), id -> player.getYRot());
        player.yBodyRot = yaw;
        player.yBodyRotO = yaw;
        player.yHeadRot = yaw;
        player.yHeadRotO = yaw;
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

    // ---------------------------------------------------------------- Doomfall: immune until the landing
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onAttack(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (DoomfallSkill.isImmune(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onHurt(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        if (DoomfallSkill.isImmune(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onDamage(net.minecraftforge.event.entity.living.LivingDamageEvent event) {
        if (DoomfallSkill.isImmune(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onKnockBack(net.minecraftforge.event.entity.living.LivingKnockBackEvent event) {
        if (DoomfallSkill.isImmune(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void onEffect(net.minecraftforge.event.entity.living.MobEffectEvent.Applicable event) {
        if (DoomfallSkill.isImmune(event.getEntity())
                && event.getEffectInstance().getEffect().getCategory() != net.minecraft.world.effect.MobEffectCategory.BENEFICIAL) {
            event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        }
    }
}
