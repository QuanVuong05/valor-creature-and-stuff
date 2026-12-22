package com.valorcns.skill;

import com.valorcns.init.ModSounds;
import com.valorcns.entity.ThunderOrbEntity;
import com.valorcns.util.FistUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import com.valorcns.item.ThunderLordFistItem;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Thunder Blast (Cuong Loi Kich) - second active skill of Thunder Lord's Fist: the Bolt Baron's Thunder Orb.
 *
 * Launches an orb along the look direction. It stops at the first enemy / wall or at its max range (the reach of the
 * empowered attack), waits a moment and explodes: knocks back and deals flat damage (by level) + 30% of the magic damage.
 * Shares the passive of Thunderstep (a free cast when the 6 thunder marks are full) and also empowers the next attack.
 * The level is stored on the item (like Thunderstep's); the cooldown is per player.
 */
public final class ThunderBlastSkill {
    public static final int STARTING_LEVEL = 1;
    public static final int MAX_LEVEL = 6;
    /** Cooldown by level 1..6: 9, 8.6, 8.2, 7.8, 7.4 and 7 seconds. */
    private static final int[] COOLDOWNS = {180, 172, 164, 156, 148, 140};
    private static final double[] DAMAGE = {2.5D, 3.0D, 3.5D, 4.0D, 4.5D, 5.0D};
    public static final double MAGIC_DAMAGE_SCALE = 0.30D;
    public static final double RANGE = FistCombat.EMPOWERED_RANGE;

    private static final String TAG_LEVEL = "ThunderBlastSkillLevel";
    private static final Map<UUID, Long> COOLDOWN_END = new HashMap<>();

    private ThunderBlastSkill() {
    }

    public static double damageAtLevel(int level) {
        return DAMAGE[Mth.clamp(level, 1, MAX_LEVEL) - 1];
    }

    public static int cooldownTicks(int level) {
        return COOLDOWNS[Mth.clamp(level, 1, MAX_LEVEL) - 1];
    }

    public static int getLevel(ItemStack stack) {
        if (!stack.hasTag()) return STARTING_LEVEL;
        return Mth.clamp(stack.getTag().getInt(TAG_LEVEL), STARTING_LEVEL, MAX_LEVEL);
    }

    public static int getLevel(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        return stack.getItem() instanceof ThunderLordFistItem ? getLevel(stack) : STARTING_LEVEL;
    }

    /** Remaining cooldown in ticks (0 = ready), cut to the longest cooldown in case it is left over from another world. */
    public static int cooldownRemaining(ServerPlayer player) {
        long now = player.level().getGameTime();
        long left = COOLDOWN_END.getOrDefault(player.getUUID(), 0L) - now;
        return (int) Mth.clamp(left, 0L, COOLDOWNS[0]);
    }

    public static void tryCast(ServerPlayer player) {
        if (!ThunderstepSkill.holdingFist(player) || player.isSpectator() || !player.isAlive()
                || com.valorcns.effect.AirborneEvents.isDisabled(player) || GatheringThunderSkill.isCasting(player)) {
            return;
        }
        long now = player.level().getGameTime();
        int level = getLevel(player);
        if (!ThunderstepSkill.consumeFreeCast(player)) {
            if (cooldownRemaining(player) > 0) {
                return;
            }
            COOLDOWN_END.put(player.getUUID(), now + com.valorcns.util.SkillCooldown.apply(player, cooldownTicks(level)));
        }

        com.valorcns.util.SkillCasts.cast(player, "thunder_blast", false);
        float damage = (float) (DAMAGE[level - 1] + FistUtil.getMagicDamage(player) * MAGIC_DAMAGE_SCALE);
        Vec3 dir = player.getLookAngle();
        player.level().addFreshEntity(ThunderOrbEntity.forPlayer(player.level(), player, dir, damage, RANGE));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.LIGHTNING_PROJECTILE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);

        FistCombat.grantLightningStrike(player); // next attack = Lightning Strike
        ThunderstepSkill.sync(player);
    }

    public static void tryUpgrade(ServerPlayer player) {
        tryUpgrade(player, player.getMainHandItem());
    }

    /** Upgrades the given fist (the one the player pointed at in the inventory). */
    public static void tryUpgrade(ServerPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof ThunderLordFistItem)) {
            return;
        }
        int level = getLevel(stack);
        if (level >= MAX_LEVEL) {
            player.displayClientMessage(Component.translatable("message.valor_cns.thunder_blast.max"), true);
            return;
        }
        int cost = ThunderstepSkill.UPGRADE_COST_LEVELS;
        if (!player.isCreative() && player.experienceLevel < cost) {
            player.displayClientMessage(Component.translatable("message.valor_cns.thunder_blast.need_xp", cost), true);
            return;
        }
        if (!player.isCreative()) {
            player.giveExperienceLevels(-cost);
        }
        stack.getOrCreateTag().putInt(TAG_LEVEL, level + 1);
        player.displayClientMessage(Component.translatable("message.valor_cns.thunder_blast.upgraded", level + 1), true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
        ThunderstepSkill.sync(player);
    }

    static void clear() {
        COOLDOWN_END.clear();
    }

    static void forget(ServerPlayer player) {
        COOLDOWN_END.remove(player.getUUID());
    }
}
