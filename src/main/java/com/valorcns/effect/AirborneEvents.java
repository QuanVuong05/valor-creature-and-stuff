package com.valorcns.effect;

import com.valorcns.ValorCnsMod;
import com.valorcns.init.ModEffects;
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
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID)
public class AirborneEvents {
    private static final String NO_AI_TAG = "valor_cns_airborne_no_ai";

    public static boolean isAirborne(LivingEntity entity) {
        return entity != null && entity.hasEffect(ModEffects.AIRBORNE.get());
    }

    public static boolean isStunned(LivingEntity entity) {
        return entity != null && entity.hasEffect(ModEffects.STUNNED.get());
    }

    public static boolean isResurrecting(LivingEntity entity) {
        return entity != null && entity.hasEffect(ModEffects.RESURRECTING.get());
    }

    /** Airborne, stunned or resurrecting: cannot move, attack, use items or skills. */
    public static boolean isDisabled(LivingEntity entity) {
        return isAirborne(entity) || isStunned(entity) || isResurrecting(entity);
    }

    /** True while a stacked effect is being re-applied by onStackable (so it does not stack again). */
    private static boolean stacking = false;

    /**
     * Airborne and Stunned add up: whatever applies one to an entity that already has it (any source, a skill, a boss,
     * a command), the new duration is added to what is left. The game alone would keep the longer of the two.
     */
    @SubscribeEvent
    public static void onStackable(MobEffectEvent.Applicable event) {
        LivingEntity entity = event.getEntity();
        if (stacking || entity.level().isClientSide) return;
        net.minecraft.world.effect.MobEffectInstance incoming = event.getEffectInstance();
        if (incoming.getEffect() != ModEffects.AIRBORNE.get() && incoming.getEffect() != ModEffects.STUNNED.get()) return;
        net.minecraft.world.effect.MobEffectInstance current = entity.getEffect(incoming.getEffect());
        if (current == null) return;
        event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        stacking = true;
        try {
            entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(incoming.getEffect(),
                    current.getDuration() + incoming.getDuration(), 0, incoming.isAmbient(), incoming.isVisible(),
                    incoming.showIcon()));
        } finally {
            stacking = false;
        }
    }

    // Stunned: the clients that see the entity are told (the game only sends the effects of the player himself)
    @SubscribeEvent
    public static void onStunnedAdded(MobEffectEvent.Added event) {
        if (event.getEffectInstance().getEffect() != ModEffects.STUNNED.get() || event.getEntity().level().isClientSide) return;
        syncStunned(event.getEntity(), event.getEffectInstance().getDuration());
    }

    @SubscribeEvent
    public static void onStunnedExpired(MobEffectEvent.Expired event) {
        if (event.getEffectInstance() == null || event.getEffectInstance().getEffect() != ModEffects.STUNNED.get()
                || event.getEntity().level().isClientSide) return;
        syncStunned(event.getEntity(), 0);
    }

    @SubscribeEvent
    public static void onStunnedRemoved(MobEffectEvent.Remove event) {
        if (event.getEffect() != ModEffects.STUNNED.get() || event.getEntity().level().isClientSide) return;
        syncStunned(event.getEntity(), 0);
    }

    private static void syncStunned(LivingEntity entity, int durationTicks) {
        com.valorcns.network.ModNetwork.CHANNEL.send(
                net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity),
                new com.valorcns.network.StunnedSyncPacket(entity.getId(), durationTicks));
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
        if (isDisabled(mob)) {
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
            mob.setDeltaMovement(0.0D, isStunned(mob) ? Math.min(motion.y, 0.0D) : motion.y, 0.0D);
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
        if (event.getSource().getEntity() instanceof LivingEntity attacker && isDisabled(attacker)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerAttack(AttackEntityEvent event) {
        if (isDisabled(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseItem(LivingEntityUseItemEvent.Start event) {
        if (isDisabled(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (isDisabled(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isDisabled(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (isDisabled(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (isDisabled(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (isDisabled(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (isDisabled(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof LivingEntity living && isDisabled(living)) {
            event.setCanceled(true);
        }
    }
}
