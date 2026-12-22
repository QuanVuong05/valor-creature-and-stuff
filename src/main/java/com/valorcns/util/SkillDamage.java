package com.valorcns.util;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * Skill damage ("sát thương chiêu"): damage dealt by the skills of the weapons. It is never a basic attack for Valor Items:
 * it cannot be a critical hit and it does not trigger the on hit effects of the relics.
 * <ul>
 *   <li>{@link #physical}: physical damage (armor applies), type valor_cns:skill_physical;</li>
 *   <li>{@link #magic}: magic damage (magic armor applies), type valor_cns:skill_magic (recognised as magic by the relics);</li>
 *   <li>{@link #trueDamage}: true damage, type valor_cns:skill_true (in the tag valor_cns:true_damage).</li>
 * </ul>
 */
public final class SkillDamage {
    public static final ResourceLocation PHYSICAL_ID = new ResourceLocation("valor_cns", "skill_physical");
    public static final ResourceLocation MAGIC_ID = new ResourceLocation("valor_cns", "skill_magic");
    public static final ResourceLocation TRUE_ID = new ResourceLocation("valor_cns", "skill_true");

    private SkillDamage() {
    }

    private static DamageSource of(Entity attacker, ResourceLocation id) {
        Registry<DamageType> registry = attacker.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        return new DamageSource(registry.getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, id)), attacker, attacker);
    }

    public static DamageSource physical(Player attacker) {
        return of(attacker, PHYSICAL_ID);
    }

    public static DamageSource trueDamage(Player attacker) {
        return of(attacker, TRUE_ID);
    }

    /** Magic skill damage dealt by {@code attacker}, type valor_cns:skill_magic (Valor Items treats it as magic, no basic attack). */
    public static DamageSource magic(Entity attacker) {
        return of(attacker, MAGIC_ID);
    }

    /** True if the damage is skill damage of one of the types above . */
    public static boolean isSkillType(DamageSource source) {
        return source.typeHolder().unwrapKey()
                .map(key -> key.location().equals(PHYSICAL_ID) || key.location().equals(MAGIC_ID)
                        || key.location().equals(TRUE_ID)).orElse(false);
    }
}
