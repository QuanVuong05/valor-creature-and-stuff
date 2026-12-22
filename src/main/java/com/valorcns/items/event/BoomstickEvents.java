package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.config.ValorConfig;
import com.valorcns.items.item.BoomstickItem;
import com.valorcns.items.registry.ModAttributes;
import com.valorcns.items.registry.ModParticles;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Boomstick - "Magic Echo" (Vang Vọng): the first target hit by a skill of the wearer explodes: the enemies in a small
 * square area around it (the target included) take magic damage, with a cooldown that starts when it triggers (so the
 * other targets of the same skill do not trigger it again). The blast is internal damage of this mod: it is no basic
 * attack and no skill, so it triggers nothing again (not even Magic Echo itself).
 *
 * <p>Skill = see {@link FrostysRevengeEvents#isSkillDamage}.
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class BoomstickEvents {
    private static final String COOLDOWN_END_TAG = "ValorMagicEchoCooldownEnd";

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
        if (LifestealEvents.isBasicAttack(source, player) || !FrostysRevengeEvents.isSkillDamage(source, player)) {
            return;
        }
        int level = BoomstickItem.getEquippedLevel(player);
        if (level <= 0) {
            return;
        }
        var data = player.getPersistentData();
        long now = player.level().getGameTime();
        if (data.getLong(COOLDOWN_END_TAG) > now) {
            return;
        }
        var magic = player.getAttribute(ModAttributes.MAGIC_DAMAGE.get());
        double damage = ValorConfig.magicEchoDamage(level)
                + (magic == null ? 0.0D : magic.getValue()) * ValorConfig.magicEchoMagicPercent() / 100.0D;
        if (damage <= 0.0D || !(player.level() instanceof ServerLevel level0)) {
            return;
        }
        data.putLong(COOLDOWN_END_TAG,
                now + Math.max(0, (int) Math.round(ValorConfig.magicEchoCooldownSeconds() * 20.0D)));

        Vec3 center = target.getBoundingBox().getCenter();
        double size = ValorConfig.magicEchoSize();
        List<LivingEntity> victims = level0.getEntitiesOfClass(LivingEntity.class,
                AABB.ofSize(center, size, size, size), entity -> isBlastTarget(entity, player, target));
        // count 0: the "speed" x carries the half width of the quad, so the visual always matches the blast (magicEchoSize)
        level0.sendParticles(ModParticles.BOOMSTICK_EXPLOSION.get(), center.x, center.y, center.z,
                0, size / 2.0D, 0.0D, 0.0D, 1.0D);
        // Flat shockwave on the ground under the target; count 0 so the "speed" x carries the radius (half of the blast)
        level0.sendParticles(ModParticles.BOOMSTICK_SHOCKWAVE.get(), center.x, target.getY() + 0.1D, center.z,
                0, size / 2.0D, 0.0D, 0.0D, 1.0D);
        for (LivingEntity victim : victims) {
            BlitzBladeEvents.dealMagicDamage(victim, player, (float) damage, true);
        }
    }

    /** The first target always takes the blast; the others are enemies of the wearer (like the chain lightning). */
    private static boolean isBlastTarget(LivingEntity entity, ServerPlayer player, LivingEntity primary) {
        if (entity == primary) {
            return entity.isAlive();
        }
        if (entity == player || !entity.isAlive() || entity.isInvulnerable()) {
            return false;
        }
        if (entity instanceof Player || entity instanceof ArmorStand || entity.isAlliedTo(player)) {
            return false;
        }
        if (entity instanceof OwnableEntity ownable && player.getUUID().equals(ownable.getOwnerUUID())) {
            return false;
        }
        return entity instanceof Enemy
                || (entity instanceof Mob mob && mob.getTarget() == player)
                || entity.getType() == primary.getType();
    }

    private BoomstickEvents() {}
}
