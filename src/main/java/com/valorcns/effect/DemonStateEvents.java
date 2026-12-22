package com.valorcns.effect;

import com.valorcns.ValorCnsMod;
import com.valorcns.skill.DemonState;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** What the Demon State (see DemonState) does to a player: the attacks of the player become true damage and heal the player. */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID)
public class DemonStateEvents {
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingAttack(LivingAttackEvent event) {
        DamageSource source = event.getSource();
        // Only the direct hits of the player (basic attacks, Better Combat swings): not arrows, thorns, or the true damage itself
        if (!(source.getEntity() instanceof Player player) || source.getDirectEntity() != player) return;
        LivingEntity target = event.getEntity();
        if (target == player || player.level().isClientSide || !DemonState.isActive(player)) return;
        if (DemonState.isTrueDamage(source) || com.valorcns.util.SkillDamage.isSkillType(source)) return; // skills are no basic attacks
        DamageSource trueSource = DemonState.basicTrueDamage(player); // counts as a melee basic attack of Valor Items
        if (trueSource == null) return; // valor_cns is not loaded: normal damage

        // Same hit, as true damage: the normal one is cancelled
        event.setCanceled(true);
        target.invulnerableTime = 0; // the hit must land
        if (target.hurt(trueSource, event.getAmount())) {
            player.heal(player.getMaxHealth() * DemonState.BASIC_HEAL_PERCENT);
        }
    }
}
