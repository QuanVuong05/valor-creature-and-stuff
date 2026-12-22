package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.item.BeastBladeItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Beast Blade: "Blood Curse" (Huyet Yen). The physical damage that a skill deals (damage type valor_cns:skill_physical,
 * see SkillDamage) heals the wearer by 20% of the damage that was really dealt: after the armor of the target, and never
 * more than the health it had (the same way the lifesteal counts, see LifestealEvents). The lifesteal attribute does not
 * count skills, this passive does. Wearing two blades does not stack it.
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class BloodCurseEvents {
    /** Physical damage of the skills of the mod. */
    private static final ResourceKey<DamageType> SKILL_PHYSICAL =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("valor_cns", "skill_physical"));

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        if (!event.getSource().is(SKILL_PHYSICAL) || !(event.getSource().getEntity() instanceof ServerPlayer player)
                || event.getEntity() == player || !player.isAlive() || !BeastBladeItem.isEquipped(player)) {
            return;
        }
        LivingEntity target = event.getEntity();
        float dealt = Math.min(event.getAmount(), target.getHealth());
        if (dealt > 0.0F) {
            player.heal((float) (dealt * BeastBladeItem.BLOOD_CURSE_PERCENT / 100.0D));
        }
    }

    private BloodCurseEvents() {}
}
