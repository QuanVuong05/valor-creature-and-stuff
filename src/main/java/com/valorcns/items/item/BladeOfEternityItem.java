package com.valorcns.items.item;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import com.valorcns.items.registry.ModAttributes;
import com.valorcns.items.registry.ModItems;
import com.valorcns.items.relic.RelicAbility;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

/**
 * Blade of Eternity (Giáp Hộ Mệnh) - relic for the "items" Curios slot. It cannot be upgraded (one level).
 *
 * <p>Passive: +15 armor, +15 magic armor, +90 max health, +5% cooldown reduction.
 * <p>Unique passive "Nirvana" (Phục Sinh): when the wearer would die, they come back 3 s later where they fell with
 * 30% max health. Cooldown 150 s (see BladeOfEternityEvents).
 */
public class BladeOfEternityItem extends ValorItem {
    public static final String SLOT_ID = "items";

    public static final double ARMOR_BONUS = 15.0D;
    public static final double MAGIC_ARMOR_BONUS = 15.0D;
    public static final double MAX_HEALTH_BONUS = 90.0D;
    public static final double COOLDOWN_REDUCTION_PERCENT = 5.0D;

    // ---- Nirvana ----
    public static final double NIRVANA_DELAY_SECONDS = 3.0D;
    public static final double NIRVANA_HEALTH_PERCENT = 30.0D;
    public static final int NIRVANA_COOLDOWN_SECONDS = 150;

    /** The relic cannot be upgraded: a single level, no level shown, no upgrade button. */
    private static final int MAX_LEVEL = 1;

    public BladeOfEternityItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getMaxLevel() {
        return MAX_LEVEL;
    }

    @Override
    public int getUpgradeCost(int level) {
        return 0;
    }

    @Override
    public String getSlotId() {
        return SLOT_ID;
    }

    private static String percent(double value) {
        return DeathSickleItem.formatNumber(value) + "%";
    }

    @Override
    public List<RelicAbility> getAbilities() {
        return List.of(new RelicAbility(
                Component.translatable("ability.valor_cns.blade_of_eternity.nirvana.name"),
                level -> Component.translatable("ability.valor_cns.blade_of_eternity.nirvana.desc",
                        DeathSickleItem.formatNumber(NIRVANA_DELAY_SECONDS),
                        percent(NIRVANA_HEALTH_PERCENT),
                        NIRVANA_COOLDOWN_SECONDS),
                false,
                level -> List.of()));
    }

    @Override
    public List<Component> getStatLines() {
        return List.of(
                Component.translatable("stat.valor_cns.armor", "+" + DeathSickleItem.formatNumber(ARMOR_BONUS)),
                Component.translatable("stat.valor_cns.magic_armor",
                        "+" + DeathSickleItem.formatNumber(MAGIC_ARMOR_BONUS)),
                Component.translatable("stat.valor_cns.max_health",
                        "+" + DeathSickleItem.formatNumber(MAX_HEALTH_BONUS)),
                Component.translatable("stat.valor_cns.cooldown_reduction",
                        "+" + DeathSickleItem.formatNumber(COOLDOWN_REDUCTION_PERCENT) + "%"));
    }

    @Override
    public double getCooldownReductionPercent() {
        return COOLDOWN_REDUCTION_PERCENT;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                                        ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        modifiers.put(Attributes.ARMOR, new AttributeModifier(uuid,
                "valor_cns:blade_of_eternity_armor", ARMOR_BONUS, AttributeModifier.Operation.ADDITION));
        modifiers.put(ModAttributes.MAGIC_ARMOR.get(), new AttributeModifier(uuid,
                "valor_cns:blade_of_eternity_magic_armor", MAGIC_ARMOR_BONUS, AttributeModifier.Operation.ADDITION));
        modifiers.put(Attributes.MAX_HEALTH, new AttributeModifier(uuid,
                "valor_cns:blade_of_eternity_max_health", MAX_HEALTH_BONUS, AttributeModifier.Operation.ADDITION));
        Attribute scr = ForgeRegistries.ATTRIBUTES.getValue(SCR_ID);
        if (scr != null) {
            boolean fraction = scr instanceof RangedAttribute ranged && ranged.getMaxValue() <= 1.0D;
            modifiers.put(scr, new AttributeModifier(uuid, "valor_cns:blade_of_eternity_cooldown_reduction",
                    fraction ? COOLDOWN_REDUCTION_PERCENT / 100.0D : COOLDOWN_REDUCTION_PERCENT,
                    AttributeModifier.Operation.ADDITION));
        }
        return modifiers;
    }

    public static boolean isEquipped(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> !handler.findCurios(ModItems.BLADE_OF_ETERNITY.get()).isEmpty())
                .orElse(false);
    }
}
