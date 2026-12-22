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
 * Berith's Agony (Mặt Nạ Berith) - relic for the "items" Curios slot.
 *
 * <p>Passive: +14 magic damage, +60 max health, +7.5% cooldown reduction. It cannot be upgraded.
 * <p>Unique passive "Torture" (Thống Khổ): a skill that hits gives the enemy the effect Torture: it takes magic damage
 * equal to 3% of its current health every second for 3 seconds. Cooldown 3 seconds (see TortureEvents, TortureEffect).
 */
public class BerithsAgonyItem extends ValorItem {
    public static final String SLOT_ID = "items";

    /** Cooldown reduction in percent, on the attribute valor_cns:scr (another mod; nothing happens if it is absent). */
    public static final double COOLDOWN_REDUCTION_PERCENT = 7.5D;

    public static final double MAGIC_DAMAGE_BONUS = 14.0D;
    public static final double MAX_HEALTH_BONUS = 60.0D;

    // ---- Torture ----
    /** Magic damage every second, in percent of the CURRENT health of the target. */
    public static final double TORTURE_PERCENT = 3.0D;
    public static final double TORTURE_SECONDS = 3.0D;
    public static final double TORTURE_COOLDOWN_SECONDS = 3.0D;

    /** The relic cannot be upgraded: a single level, no level shown, no upgrade button. */
    private static final int MAX_LEVEL = 1;

    public BerithsAgonyItem(Properties properties) {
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
                Component.translatable("ability.valor_cns.beriths_agony.torture.name"),
                level -> Component.translatable("ability.valor_cns.beriths_agony.torture.desc",
                        percent(TORTURE_PERCENT),
                        DeathSickleItem.formatNumber(TORTURE_SECONDS),
                        DeathSickleItem.formatNumber(TORTURE_COOLDOWN_SECONDS)),
                false,
                level -> List.of()));
    }

    @Override
    public List<Component> getStatLines() {
        return List.of(
                Component.translatable("stat.valor_cns.magic_damage",
                        "+" + DeathSickleItem.formatNumber(MAGIC_DAMAGE_BONUS)),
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
        modifiers.put(ModAttributes.MAGIC_DAMAGE.get(), new AttributeModifier(uuid,
                "valor_cns:beriths_agony_magic_damage", MAGIC_DAMAGE_BONUS,
                AttributeModifier.Operation.ADDITION));
        modifiers.put(Attributes.MAX_HEALTH, new AttributeModifier(uuid,
                "valor_cns:beriths_agony_max_health", MAX_HEALTH_BONUS,
                AttributeModifier.Operation.ADDITION));
        Attribute scr = ForgeRegistries.ATTRIBUTES.getValue(SCR_ID);
        if (scr != null) {
            // a fraction (0.075) if the attribute is limited to 0..1, otherwise the number of percent points (7.5)
            boolean fraction = scr instanceof RangedAttribute ranged && ranged.getMaxValue() <= 1.0D;
            modifiers.put(scr, new AttributeModifier(uuid, "valor_cns:beriths_agony_cooldown_reduction",
                    fraction ? COOLDOWN_REDUCTION_PERCENT / 100.0D : COOLDOWN_REDUCTION_PERCENT,
                    AttributeModifier.Operation.ADDITION));
        }
        return modifiers;
    }

    public static boolean isEquipped(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> !handler.findCurios(ModItems.BERITHS_AGONY.get()).isEmpty())
                .orElse(false);
    }
}
