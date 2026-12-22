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
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;

/**
 * Orb of the Magi (Ngoc Dai Phap Su) - relic for the "items" Curios slot. It cannot be upgraded and has no level.
 *
 * <p>Passive: +14 magic damage, +10% cooldown reduction (valor_cns:scr), +500 max mana.
 * <p>Unique passive "Bide" (Truong Ton): every minute worn gives +1.2 magic damage and +12 max health, up to 10 stacks
 * (see OrbOfTheMagiEvents).
 * <p>Unique passive "From the Ashes" (Tuong Thuong Anh Hung): leveling up restores 20% health and 10% mana in 5 batches
 * during 3 seconds (see OrbOfTheMagiEvents).
 */
public class OrbOfTheMagiItem extends ValorItem {
    public static final String SLOT_ID = "items";

    public static final double MAGIC_DAMAGE_BONUS = 14.0D;
    public static final double MAX_MANA_BONUS = 500.0D;

    /** Cooldown reduction in percent, on the attribute valor_cns:scr (another mod; nothing happens if it is absent). */
    public static final double COOLDOWN_REDUCTION_PERCENT = 10.0D;

    // ---- Bide ----
    /** Seconds worn for every stack. */
    public static final int BIDE_INTERVAL_SECONDS = 60;
    public static final int BIDE_MAX_STACKS = 10;
    public static final double BIDE_MAGIC_DAMAGE_PER_STACK = 1.2D;
    public static final double BIDE_MAX_HEALTH_PER_STACK = 12.0D;

    // ---- From the Ashes ----
    public static final double ASHES_HEALTH_PERCENT = 20.0D;
    public static final double ASHES_MANA_PERCENT = 10.0D;
    public static final int ASHES_DURATION_SECONDS = 3;
    public static final int ASHES_BATCHES = 5;

    /** The relic cannot be upgraded: a single level, no level shown, no upgrade button. */
    private static final int MAX_LEVEL = 1;

    public OrbOfTheMagiItem(Properties properties) {
        super(properties);
    }

    @Override
    public double getCooldownReductionPercent() {
        return COOLDOWN_REDUCTION_PERCENT;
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

    @Override
    public List<RelicAbility> getAbilities() {
        return List.of(
                new RelicAbility(
                        Component.translatable("ability.valor_cns.orb_of_the_magi.bide.name"),
                        level -> Component.translatable("ability.valor_cns.orb_of_the_magi.bide.desc",
                                DeathSickleItem.formatNumber(BIDE_MAGIC_DAMAGE_PER_STACK),
                                DeathSickleItem.formatNumber(BIDE_MAX_HEALTH_PER_STACK),
                                BIDE_MAX_STACKS),
                        false,
                        level -> List.of()),
                new RelicAbility(
                        Component.translatable("ability.valor_cns.orb_of_the_magi.from_the_ashes.name"),
                        level -> Component.translatable("ability.valor_cns.orb_of_the_magi.from_the_ashes.desc",
                                DeathSickleItem.formatNumber(ASHES_HEALTH_PERCENT) + "%",
                                DeathSickleItem.formatNumber(ASHES_MANA_PERCENT) + "%",
                                ASHES_DURATION_SECONDS,
                                ASHES_BATCHES),
                        false,
                        level -> List.of()));
    }

    @Override
    public List<Component> getStatLines() {
        return List.of(
                Component.translatable("stat.valor_cns.magic_damage",
                        "+" + DeathSickleItem.formatNumber(MAGIC_DAMAGE_BONUS)),
                Component.translatable("stat.valor_cns.cooldown_reduction",
                        "+" + DeathSickleItem.formatNumber(COOLDOWN_REDUCTION_PERCENT) + "%"),
                Component.translatable("stat.valor_cns.max_mana",
                        "+" + DeathSickleItem.formatNumber(MAX_MANA_BONUS)));
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(SlotContext slotContext, UUID uuid,
                                                                        ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        modifiers.put(ModAttributes.MAGIC_DAMAGE.get(), new AttributeModifier(uuid,
                "valor_cns:orb_of_the_magi_magic_damage", MAGIC_DAMAGE_BONUS, AttributeModifier.Operation.ADDITION));
        modifiers.put(ModAttributes.MAX_MANA.get(), new AttributeModifier(uuid,
                "valor_cns:orb_of_the_magi_max_mana", MAX_MANA_BONUS, AttributeModifier.Operation.ADDITION));
        Attribute scr = ForgeRegistries.ATTRIBUTES.getValue(SCR_ID);
        if (scr != null) {
            // a fraction (0.1) if the attribute is limited to 0..1, otherwise the number of percent points (10)
            boolean fraction = scr instanceof RangedAttribute ranged && ranged.getMaxValue() <= 1.0D;
            modifiers.put(scr, new AttributeModifier(uuid, "valor_cns:orb_of_the_magi_cooldown_reduction",
                    fraction ? COOLDOWN_REDUCTION_PERCENT / 100.0D : COOLDOWN_REDUCTION_PERCENT,
                    AttributeModifier.Operation.ADDITION));
        }
        return modifiers;
    }

    public static boolean isEquipped(LivingEntity entity) {
        return CuriosApi.getCuriosInventory(entity).resolve()
                .map(handler -> !handler.findCurios(ModItems.ORB_OF_THE_MAGI.get()).isEmpty())
                .orElse(false);
    }
}
