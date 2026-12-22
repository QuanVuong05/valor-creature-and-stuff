package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.config.ValorConfig;
import com.valorcns.items.item.FrostysRevengeItem;
import com.valorcns.items.registry.ModAttributes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Frosty's Revenge.
 *
 * <p>"Frozen Heart" (Giá Băng): a basic attack or a skill of the wearer that deals damage slows the target: the first
 * hit gives Slowness II, a hit while it is slowed gives Slowness III (2 stacks), every hit restarts the duration.
 * The slowness shows no particles.
 *
 * <p>"Freezing" (Tê Cóng): a skill that hits an enemy deals additional magic damage, with a cooldown. The extra damage
 * is internal damage of this mod: it is no basic attack and no skill, so it triggers nothing again.
 *
 * <p>Skill = damage of the skills of Valor's Creature & Stuff (valor_cns): damage types valor_cns:skill_physical /
 * valor_cns:skill_true, or magic damage whose direct entity is the player himself or an entity of valor_cns (see
 * com.valorcns.util.SkillDamage). The mod does not depend on valor_cns.
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class FrostysRevengeEvents {
    private static final String FREEZING_COOLDOWN_END_TAG = "ValorFreezingCooldownEnd";

    private static final ResourceLocation SKILL_PHYSICAL = new ResourceLocation("valor_cns", "skill_physical");
    private static final ResourceLocation SKILL_MAGIC = new ResourceLocation("valor_cns", "skill_magic");
    private static final ResourceLocation SKILL_TRUE = new ResourceLocation("valor_cns", "skill_true");
    private static final String SKILL_MOD_ID = "valor_cns";

    /** Slowness II (amplifier 1) for the first stack, Slowness III (amplifier 2) for the second one. */
    private static final int STACK_ONE_AMPLIFIER = 1;
    private static final int STACK_TWO_AMPLIFIER = 2;

    @SubscribeEvent
    public static void onHit(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || BasicProjectiles.isInternal()) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target == player || target instanceof ArmorStand || event.getAmount() <= 0.0F) {
            return;
        }
        DamageSource source = event.getSource();
        boolean basic = LifestealEvents.isBasicAttack(source, player);
        boolean skill = !basic && isSkillDamage(source, player);
        if (!basic && !skill) {
            return;
        }
        int level = FrostysRevengeItem.getEquippedLevel(player);
        if (level <= 0) {
            return;
        }
        applyFrozenHeart(target, level);
        if (skill) {
            applyFreezing(player, target, level);
        }
    }

    private static void applyFrozenHeart(LivingEntity target, int level) {
        int duration = Math.max(1, (int) Math.round(ValorConfig.frozenHeartSeconds(level) * 20.0D));
        MobEffectInstance current = target.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        boolean stacked = current != null && current.getAmplifier() >= STACK_ONE_AMPLIFIER && current.getDuration() > 0;
        // not ambient, no particles (visible = false), the icon is kept
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration,
                stacked ? STACK_TWO_AMPLIFIER : STACK_ONE_AMPLIFIER, false, false, true));
    }

    private static void applyFreezing(ServerPlayer player, LivingEntity target, int level) {
        var data = player.getPersistentData();
        long now = player.level().getGameTime();
        if (data.getLong(FREEZING_COOLDOWN_END_TAG) > now) {
            return;
        }
        var magic = player.getAttribute(ModAttributes.MAGIC_DAMAGE.get());
        double damage = ValorConfig.freezingDamage(level)
                + (magic == null ? 0.0D : magic.getValue()) * ValorConfig.freezingMagicPercent() / 100.0D;
        if (damage <= 0.0D) {
            return;
        }
        data.putLong(FREEZING_COOLDOWN_END_TAG,
                now + Math.max(0, (int) Math.round(ValorConfig.freezingCooldownSeconds() * 20.0D)));
        BlitzBladeEvents.dealMagicDamage(target, player, (float) damage, true);
    }

    /** Damage of a skill of valor_cns dealt by {@code player} (never a basic attack, never damage of this mod). */
    static boolean isSkillDamage(DamageSource source, ServerPlayer player) {
        if (source.getEntity() != player) {
            return false;
        }
        var key = source.typeHolder().unwrapKey();
        if (key.isPresent()) {
            ResourceLocation id = key.get().location();
            if (id.equals(SKILL_PHYSICAL) || id.equals(SKILL_MAGIC) || id.equals(SKILL_TRUE)) {
                return true;
            }
        }
        if (!source.is(DamageTypes.INDIRECT_MAGIC)) {
            return false;
        }
        Entity direct = source.getDirectEntity();
        if (direct == player) {
            return true; // SkillDamage.magic(player)
        }
        if (direct == null) {
            return false;
        }
        ResourceLocation type = ForgeRegistries.ENTITY_TYPES.getKey(direct.getType());
        return type != null && SKILL_MOD_ID.equals(type.getNamespace()); // e.g. the thunder orb of a skill
    }

    private FrostysRevengeEvents() {}
}
