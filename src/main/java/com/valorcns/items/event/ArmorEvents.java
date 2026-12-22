package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.registry.ModAttributes;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The armor formula of the mod: DR = DEF / (DEF + 100), where DR is the part of the damage that is removed and DEF is
 * the armor (physical damage) or the magic armor (magic damage) of the target, after the penetration of the attacker.
 * <ul>
 *   <li>Physical damage (what the armor of vanilla reduces): (armor - lethality) * (1 - armor_penetration_percent).</li>
 *   <li>Magic damage: (magic armor - magic penetration) * (1 - magic_penetration_percent).</li>
 * </ul>
 * The armor of vanilla applies after the hurt event, so for the rest of that one hit the armor attribute is set to 0
 * by a transient modifier (removed again in the damage event, or at the end of the tick at the latest).
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class ArmorEvents {
    /** The constant of the formula. */
    public static final double CONSTANT = 100.0D;

    private static final UUID NO_VANILLA_ARMOR = UUID.fromString("5d0c7e18-9b4a-4f36-a2c1-7e8f3b6d9a40");
    /** Entities whose armor is turned off until their damage event. Only touched on the server thread. */
    private static final Set<LivingEntity> ZEROED = new HashSet<>();

    /** The part (0..1) of the damage that is removed by {@code def}. */
    public static double reduction(double def) {
        return def <= 0.0D ? 0.0D : def / (def + CONSTANT);
    }

    /** DEF = (G - P) * (1 - R): the flat penetration P first, then the percentage R of what is left. Never below 0. */
    public static double effective(double armor, double flat, double percent) {
        return Math.max(0.0D, armor - flat) * Math.max(0.0D, 1.0D - percent);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) {
            return;
        }
        restore(target); // never leaves it off from an earlier hit
        float amount = event.getAmount();
        if (amount <= 0.0F) {
            return;
        }
        DamageSource source = event.getSource();
        if (MailOfPainEvents.isTrueDamage(source)) {
            return; // true damage ignores armor and magic armor
        }
        if (MagicArmorEvents.isMagic(source)) {
            AttributeInstance magicArmor = target.getAttribute(ModAttributes.MAGIC_ARMOR.get());
            if (magicArmor == null) {
                return;
            }
            double pen = 0.0D;
            double penPercent = 0.0D;
            if (source.getEntity() instanceof LivingEntity attacker) {
                pen = value(attacker, ModAttributes.MAGIC_PENETRATION.get());
                penPercent = value(attacker, ModAttributes.MAGIC_PENETRATION_PERCENT.get());
            }
            event.setAmount((float) (amount * (1.0D - reduction(effective(magicArmor.getValue(), pen, penPercent)))));
            return;
        }
        if (source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            return;
        }
        // physical damage
        AttributeInstance armorAttr = target.getAttribute(Attributes.ARMOR);
        if (armorAttr == null) {
            return;
        }
        double armor = armorAttr.getValue();
        double lethality = 0.0D;
        double percent = 0.0D;
        if (source.getEntity() instanceof LivingEntity attacker) {
            lethality = value(attacker, ModAttributes.LETHALITY.get());
            percent = value(attacker, ModAttributes.ARMOR_PENETRATION_PERCENT.get());
        }
        event.setAmount((float) (amount * (1.0D - reduction(effective(armor, lethality, percent)))));
        if (armor > 0.0D) {
            // the armor formula of vanilla must not reduce the damage a second time
            armorAttr.removeModifier(NO_VANILLA_ARMOR);
            armorAttr.addTransientModifier(new AttributeModifier(NO_VANILLA_ARMOR, "valor_cns:armor_formula", -1.0D,
                    AttributeModifier.Operation.MULTIPLY_TOTAL));
            ZEROED.add(target);
        }
    }

    /** The vanilla armor is already done when the damage event comes: the armor is back. */
    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void onDamage(LivingDamageEvent event) {
        restore(event.getEntity());
    }

    /** Safety net: nothing stays turned off after the tick (e.g. a hit that ends before the damage event). */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ZEROED.isEmpty()) {
            return;
        }
        for (LivingEntity entity : new HashSet<>(ZEROED)) {
            restore(entity);
        }
    }

    private static void restore(LivingEntity entity) {
        if (!ZEROED.remove(entity)) {
            return;
        }
        AttributeInstance armor = entity.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.removeModifier(NO_VANILLA_ARMOR);
        }
    }

    private static double value(LivingEntity entity, Attribute attribute) {
        AttributeInstance instance = entity.getAttribute(attribute);
        return instance == null ? 0.0D : instance.getValue();
    }

    private ArmorEvents() {}
}
