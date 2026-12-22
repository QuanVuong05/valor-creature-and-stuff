package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.registry.ModAttributes;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Which damage is magic damage. The magic armor itself is applied in {@link ArmorEvents} (DR = DEF / (DEF + 600)). */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class MagicArmorEvents {

    private static final net.minecraft.resources.ResourceLocation SKILL_MAGIC =
            new net.minecraft.resources.ResourceLocation("valor_cns", "skill_magic");

    static boolean isMagic(DamageSource source) {
        return source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC)
                || source.typeHolder().unwrapKey().map(k -> k.location().equals(SKILL_MAGIC)).orElse(false);
    }

    private MagicArmorEvents() {}
}
