package com.example.examplemod.effect;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.init.ModEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Server side rules of the Airborne effect: it launches the entity when it is applied, switches the AI of mobs off while
 * it lasts, and stops the entity from doing anything: no attacks (including the Better Combat ones, which end in the
 * normal player attack), no using items, no right clicks, no breaking or placing blocks.
 */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public class AirborneEvents {
    private static final String NO_AI_TAG = "examplemod_airborne_no_ai";

    public static boolean isAirborne(LivingEntity entity) {
        return entity != null && entity.hasEffect(ModEffects.AIRBORNE.get());
    }

    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (event.getEffectInstance().getEffect() != ModEffects.AIRBORNE.get()) return;
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide) return;
        AirborneEffect.launch(entity, event.getEffectInstance().getDuration());
    }

    /**
     * Mobs: their goals are switched off while airborne (without NoAI, which would freeze them in the air and keep the
     * launch until the effect ends), and their horizontal motion is removed after every tick.
     */
    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide) return;
        if (isAirborne(mob)) {
            if (!mob.getPersistentData().getBoolean(NO_AI_TAG)) {
                mob.getPersistentData().putBoolean(NO_AI_TAG, true);
            }
            for (Goal.Flag flag : Goal.Flag.values()) {
                mob.goalSelector.disableControlFlag(flag);
                mob.targetSelector.disableControlFlag(flag);
            }
            mob.setTarget(null);
            mob.getNavigation().stop();
            mob.setJumping(false);
            mob.setXxa(0.0F);
            mob.setZza(0.0F);
            Vec3 motion = mob.getDeltaMovement();
            mob.setDeltaMovement(0.0D, motion.y, 0.0D);
        } else if (mob.getPersistentData().getBoolean(NO_AI_TAG)) {
            for (Goal.Flag flag : Goal.Flag.values()) {
                mob.goalSelector.enableControlFlag(flag);
                mob.targetSelector.enableControlFlag(flag);
            }
            mob.getPersistentData().remove(NO_AI_TAG);
        }
    }

    // ------------------------------------------------------------------ nothing can be done while airborne
    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker && isAirborne(attacker)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerAttack(AttackEntityEvent event) {
        if (isAirborne(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseItem(LivingEntityUseItemEvent.Start event) {
        if (isAirborne(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (isAirborne(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isAirborne(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (isAirborne(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (isAirborne(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (isAirborne(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (isAirborne(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof LivingEntity living && isAirborne(living)) {
            event.setCanceled(true);
        }
    }
}
