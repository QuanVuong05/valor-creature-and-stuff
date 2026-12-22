package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.effect.TortureEffect;
import com.valorcns.items.item.BerithsAgonyItem;
import com.valorcns.items.registry.ModEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Berith's Agony: "Torture" (Thong Kho). A skill that hits an enemy gives it the effect Torture for 3 seconds (3% of its
 * current health as magic damage every second, see TortureEffect). The passive has a cooldown of 3 seconds, counted for
 * the wearer; the enemies that the same skill hits in the same tick all get the effect. Normal attacks do not trigger it.
 * Skill = damage of the skills of Valor's Creature & Stuff, the same detection that the Frosty's Revenge uses.
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class TortureEvents {
    private static final String COOLDOWN_END_TAG = "ValorTortureCooldownEnd";
    private static final String LAST_PROC_TAG = "ValorTortureLastProc";

    @SubscribeEvent
    public static void onHit(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || BasicProjectiles.isInternal()) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target == player || target instanceof ArmorStand || event.getAmount() <= 0.0F
                || LifestealEvents.isBasicAttack(event.getSource(), player)
                || !FrostysRevengeEvents.isSkillDamage(event.getSource(), player)
                || !BerithsAgonyItem.isEquipped(player)) {
            return;
        }

        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();
        // cooldown of the wearer; a skill that hits several enemies in the same tick gives it to all of them
        if (now < data.getLong(COOLDOWN_END_TAG) && now != data.getLong(LAST_PROC_TAG)) {
            return;
        }
        if (now >= data.getLong(COOLDOWN_END_TAG)) {
            data.putLong(LAST_PROC_TAG, now);
            data.putLong(COOLDOWN_END_TAG,
                    now + Math.max(1, (int) Math.round(BerithsAgonyItem.TORTURE_COOLDOWN_SECONDS * 20.0D)));
        }

        int ticks = (int) Math.round(BerithsAgonyItem.TORTURE_SECONDS * 20.0D) + TortureEffect.EXTRA_TICKS;
        target.getPersistentData().putUUID(TortureEffect.OWNER_TAG, player.getUUID());
        // no particles (visible = false), the icon of the effect is kept
        target.addEffect(new MobEffectInstance(ModEffects.TORTURE.get(), ticks, 0, false, false, true));
    }

    private TortureEvents() {}
}
