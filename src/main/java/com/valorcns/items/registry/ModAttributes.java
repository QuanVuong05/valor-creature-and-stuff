package com.valorcns.items.registry;

import com.valorcns.items.ValorItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = ValorItems.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES, ValorItems.MODID);

    /** Magic armor: like armor, but only against magic damage (see MagicArmorEvents). */
    public static final RegistryObject<Attribute> MAGIC_ARMOR = ATTRIBUTES.register("magic_armor",
            () -> new RangedAttribute("attribute.valor_cns.magic_armor", 0.0D, 0.0D, 1000.0D).setSyncable(true));

    /** Damage of bows, crossbows and thrown tridents that is added on top of the damage of the projectile. */
    public static final RegistryObject<Attribute> RANGED_ATTACK = ATTRIBUTES.register("ranged_attack",
            () -> new RangedAttribute("attribute.valor_cns.ranged_attack", 0.0D, 0.0D, 1024.0D).setSyncable(true));

    /** Chance of a critical hit: 0 = 0%, 1 = 100%. */
    public static final RegistryObject<Attribute> CRIT_RATE = ATTRIBUTES.register("crit_rate",
            () -> new RangedAttribute("attribute.valor_cns.crit_rate", 0.0D, 0.0D, 10.0D).setSyncable(true));

    /** Damage multiplier of a critical hit: 2 = 200%. */
    public static final RegistryObject<Attribute> CRIT_DAMAGE = ATTRIBUTES.register("crit_damage",
            () -> new RangedAttribute("attribute.valor_cns.crit_damage", 2.0D, 1.0D, 100.0D).setSyncable(true));

    /**
     * Magic damage ("cong phep"), the magic counterpart of the attack damage: relics that deal magic damage scale from
     * it, and other relics add to it. Default 0 (the player has no magic damage of his own).
     */
    public static final RegistryObject<Attribute> MAGIC_DAMAGE = ATTRIBUTES.register("magic_damage",
            () -> new RangedAttribute("attribute.valor_cns.magic_damage", 0.0D, 0.0D, 100000.0D).setSyncable(true));

    /** Health regenerated every 5 seconds (a fifth of it every second, see HealthRegenEvents). */
    public static final RegistryObject<Attribute> HEALTH_REGEN = ATTRIBUTES.register("health_regen",
            () -> new RangedAttribute("attribute.valor_cns.health_regen", 0.0D, 0.0D, 100000.0D).setSyncable(true));

    /** The shield ("giap ao"): its base value is the points of shield the entity has now (see HerculesEvents). */
    public static final RegistryObject<Attribute> SHIELD = ATTRIBUTES.register("shield",
            () -> new RangedAttribute("attribute.valor_cns.shield", 0.0D, 0.0D, 100000.0D).setSyncable(true));

    /** Maximum mana. The base is 400; every experience level reached for the first time adds 10 (see ManaEvents). */
    public static final RegistryObject<Attribute> MAX_MANA = ATTRIBUTES.register("max_mana",
            () -> new RangedAttribute("attribute.valor_cns.max_mana", 400.0D, 0.0D, 1000000.0D).setSyncable(true));

    /** Mana: its base value is the mana the entity has now (never above max_mana). */
    public static final RegistryObject<Attribute> MANA = ATTRIBUTES.register("mana",
            () -> new RangedAttribute("attribute.valor_cns.mana", 0.0D, 0.0D, 1000000.0D).setSyncable(true));

    /** Mana regenerated every 5 seconds (a fifth of it every second): 40 for every player. */
    public static final RegistryObject<Attribute> MANA_REGEN = ATTRIBUTES.register("mana_regen",
            () -> new RangedAttribute("attribute.valor_cns.mana_regen", 40.0D, 0.0D, 1000000.0D).setSyncable(true));

    /** Lifesteal: part of the physical damage dealt that is healed back. 0.10 = 10%. */
    public static final RegistryObject<Attribute> LIFESTEAL = ATTRIBUTES.register("lifesteal",
            () -> new RangedAttribute("attribute.valor_cns.lifesteal", 0.0D, 0.0D, 100.0D).setSyncable(true));

    /** Magic lifesteal: part of the magic damage dealt that is healed back. 0.10 = 10%. */
    public static final RegistryObject<Attribute> MAGIC_LIFESTEAL = ATTRIBUTES.register("magic_lifesteal",
            () -> new RangedAttribute("attribute.valor_cns.magic_lifesteal", 0.0D, 0.0D, 100.0D).setSyncable(true));

    /** Magic shield ("giap ao phep"): like the shield, but only magic damage is stopped by it. Base value = points left. */
    public static final RegistryObject<Attribute> MAGIC_SHIELD = ATTRIBUTES.register("magic_shield",
            () -> new RangedAttribute("attribute.valor_cns.magic_shield", 0.0D, 0.0D, 100000.0D).setSyncable(true));

    /** Lethality: flat armor of the target that is ignored by the physical damage of the wearer (A - L). */
    public static final RegistryObject<Attribute> LETHALITY = ATTRIBUTES.register("lethality",
            () -> new RangedAttribute("attribute.valor_cns.lethality", 0.0D, 0.0D, 1000.0D).setSyncable(true));

    /** Percentage armor penetration: fraction of the target's armor ignored (0.0 = 0%, 1.0 = 100%). */
    public static final RegistryObject<Attribute> ARMOR_PENETRATION_PERCENT = ATTRIBUTES.register("armor_penetration_percent",
            () -> new RangedAttribute("attribute.valor_cns.armor_penetration_percent", 0.0D, 0.0D, 1.0D).setSyncable(true));

    /** Magic penetration ("xuyen giap phep"): flat magic armor of the target ignored by magic damage of the attacker. */
    public static final RegistryObject<Attribute> MAGIC_PENETRATION = ATTRIBUTES.register("magic_penetration",
            () -> new RangedAttribute("attribute.valor_cns.magic_penetration", 0.0D, 0.0D, 1000.0D).setSyncable(true));

    /** Percentage magic penetration: fraction of the magic armor of the target ignored (0.0 = 0%, 1.0 = 100%). */
    public static final RegistryObject<Attribute> MAGIC_PENETRATION_PERCENT = ATTRIBUTES.register("magic_penetration_percent",
            () -> new RangedAttribute("attribute.valor_cns.magic_penetration_percent", 0.0D, 0.0D, 1.0D).setSyncable(true));

    /** Damage bonus: fraction of extra damage dealt by the entity. 0.10 = +10% (see DamageModifierEvents). */
    public static final RegistryObject<Attribute> DAMAGE_BONUS = ATTRIBUTES.register("damage_bonus",
            () -> new RangedAttribute("attribute.valor_cns.damage_bonus", 0.0D, 0.0D, 1000.0D).setSyncable(true));

    /** Damage reduction ("mien thuong"): fraction of the damage taken that is removed. 0.10 = -10%, 1.0 = none taken. */
    public static final RegistryObject<Attribute> DAMAGE_REDUCTION = ATTRIBUTES.register("damage_reduction",
            () -> new RangedAttribute("attribute.valor_cns.damage_reduction", 0.0D, 0.0D, 1.0D).setSyncable(true));

    /** Backwards-compatibility alias for lethality. */
    @Deprecated
    public static final RegistryObject<Attribute> ARMOR_PENETRATION = LETHALITY;

    @SubscribeEvent
    public static void onAttributeModification(EntityAttributeModificationEvent event) {
        // every living entity can have magic armor (default 0), not only the player: mobs get it from commands,
        // datapacks or other mods, and Jade shows it
        for (EntityType<? extends net.minecraft.world.entity.LivingEntity> type : event.getTypes()) {
            if (!event.has(type, MAGIC_ARMOR.get())) {
                event.add(type, MAGIC_ARMOR.get());
            }
            if (!event.has(type, DAMAGE_BONUS.get())) {
                event.add(type, DAMAGE_BONUS.get());
            }
            if (!event.has(type, DAMAGE_REDUCTION.get())) {
                event.add(type, DAMAGE_REDUCTION.get());
            }
        }
        event.add(EntityType.PLAYER, RANGED_ATTACK.get());
        event.add(EntityType.PLAYER, CRIT_RATE.get());
        event.add(EntityType.PLAYER, CRIT_DAMAGE.get());
        event.add(EntityType.PLAYER, MAGIC_DAMAGE.get());
        event.add(EntityType.PLAYER, HEALTH_REGEN.get());
        event.add(EntityType.PLAYER, SHIELD.get());
        event.add(EntityType.PLAYER, MAX_MANA.get());
        event.add(EntityType.PLAYER, MANA.get());
        event.add(EntityType.PLAYER, MANA_REGEN.get());
        event.add(EntityType.PLAYER, LIFESTEAL.get());
        event.add(EntityType.PLAYER, MAGIC_SHIELD.get());
        event.add(EntityType.PLAYER, MAGIC_LIFESTEAL.get());
        event.add(EntityType.PLAYER, LETHALITY.get());
        event.add(EntityType.PLAYER, ARMOR_PENETRATION_PERCENT.get());
        event.add(EntityType.PLAYER, MAGIC_PENETRATION.get());
        event.add(EntityType.PLAYER, MAGIC_PENETRATION_PERCENT.get());
    }

    private ModAttributes() {}
}
