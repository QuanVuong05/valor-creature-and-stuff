package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.config.ValorConfig;
import com.valorcns.items.item.ApocalypseBladeItem;
import com.valorcns.items.registry.ModAttributes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Apocalypse Blade: "Elemental Power" (Sức Mạnh Nguyên Tố). After the wearer casts a skill of Valor's Creature & Stuff
 * (valor_cns), his NEXT normal attack that hits within a few seconds deals additional magic damage
 * (a percent of his attack damage + a percent of his magic damage). Only one attack is empowered per skill cast, and
 * the passive has a cooldown. Magic armor applies; the extra damage never crits and does not count as a basic attack,
 * so it cannot trigger the other passives again.
 *
 * <p>The skill casts are read from the persistent data of the player, which valor_cns writes the moment a skill
 * starts (see com.valorcns.api.SkillCastEvent): this mod does not depend on valor_cns. The skill damage of valor_cns
 * is never a basic attack, so the cast itself cannot use up the empowered attack.
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class ElementalPowerEvents {
    /** Game time of the last skill cast of the player (long), written by valor_cns. */
    private static final String LAST_SKILL_TICK_TAG = "ValorCnsLastSkillTick";
    /** The skill cast (its game time) whose empowered attack has been used. */
    private static final String USED_SKILL_TICK_TAG = "ValorElementalUsedSkillTick";
    private static final String COOLDOWN_END_TAG = "ValorElementalCooldownEnd";

    @SubscribeEvent
    public static void onHit(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)
                || !LifestealEvents.isBasicAttack(event.getSource(), player)) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target == player || target instanceof ArmorStand || event.getAmount() <= 0.0F) {
            return;
        }
        var data = player.getPersistentData();
        long cast = data.getLong(LAST_SKILL_TICK_TAG);
        if (cast <= 0L || cast == data.getLong(USED_SKILL_TICK_TAG)) {
            return; // no skill cast, or its empowered attack is already used
        }
        long now = player.level().getGameTime();
        long window = Math.max(1L, Math.round(ValorConfig.elementalWindowSeconds() * 20.0D));
        if (now < cast || now - cast > window) {
            return; // the time after the skill is over
        }
        if (ApocalypseBladeItem.getEquippedLevel(player) <= 0 || data.getLong(COOLDOWN_END_TAG) > now) {
            return;
        }
        var magic = player.getAttribute(ModAttributes.MAGIC_DAMAGE.get());
        double damage = player.getAttributeValue(Attributes.ATTACK_DAMAGE) * ValorConfig.elementalAttackPercent() / 100.0D
                + (magic == null ? 0.0D : magic.getValue()) * ValorConfig.elementalMagicPercent() / 100.0D;
        if (damage <= 0.0D) {
            return;
        }
        data.putLong(USED_SKILL_TICK_TAG, cast);
        data.putLong(COOLDOWN_END_TAG,
                now + Math.max(0, (int) Math.round(ValorConfig.elementalCooldownSeconds() * 20.0D)));
        BlitzBladeEvents.dealMagicDamage(target, player, (float) damage, true);
    }

    private ElementalPowerEvents() {}
}
