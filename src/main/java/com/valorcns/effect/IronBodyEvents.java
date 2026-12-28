package com.valorcns.effect;

import com.valorcns.ValorCnsMod;
import com.valorcns.init.ModEffects;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Iron Body: what it makes the entity immune to (see IronBodyEffect). */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID)
public final class IronBodyEvents {
    private static final List<Supplier<MobEffect>> IMMUNE = List.of(
            ModEffects.AIRBORNE::get,
            ModEffects.STUNNED::get,
            () -> MobEffects.MOVEMENT_SLOWDOWN,
            () -> MobEffects.DIG_SLOWDOWN,
            () -> MobEffects.LEVITATION,
            () -> MobEffects.BLINDNESS,
            () -> MobEffects.DARKNESS,
            () -> MobEffects.CONFUSION);

    private static boolean isImmune(MobEffect effect) {
        for (Supplier<MobEffect> immune : IMMUNE) {
            if (immune.get() == effect) {
                return true;
            }
        }
        return false;
    }

    /** Any source (skill, boss, potion, command): the effect is simply not applied while Iron Body is on. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onApplicable(MobEffectEvent.Applicable event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !entity.hasEffect(ModEffects.IRON_BODY.get())) {
            return;
        }
        if (isImmune(event.getEffectInstance().getEffect())) {
            event.setResult(Event.Result.DENY);
        }
    }

    /** Iron Body starts: the immune effects the entity already has are removed. */
    @SubscribeEvent
    public static void onAdded(MobEffectEvent.Added event) {
        if (!event.getEntity().level().isClientSide
                && event.getEffectInstance().getEffect() == ModEffects.IRON_BODY.get()) {
            cleanse(event.getEntity());
        }
    }

    static void cleanse(LivingEntity entity) {
        for (Supplier<MobEffect> immune : IMMUNE) {
            MobEffect effect = immune.get();
            if (entity.hasEffect(effect)) {
                entity.removeEffect(effect);
            }
        }
    }

    private IronBodyEvents() {}
}
