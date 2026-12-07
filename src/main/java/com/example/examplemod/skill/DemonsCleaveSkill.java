package com.example.examplemod.skill;

import com.example.examplemod.init.ModEffects;
import com.example.examplemod.init.ModParticles;
import com.example.examplemod.init.ModSounds;
import com.example.examplemod.item.DemonsCleaveItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Skill of the Demon's Cleave (server side logic): a half circle slash in front of the player, like the sweep of the
 * Maloch boss: the slash lands 15 ticks after the cast, and the player gets the Demon State (8s) if it hits. Damage = (7 + 1.4 per level above 1) + 300% of the attack damage of the player. 5s cooldown. The level
 * (1 to 6) is saved in the item, an upgrade costs 10 levels of experience.
 */
public final class DemonsCleaveSkill {
    public static final int MAX_LEVEL = 6;
    public static final int COOLDOWN_TICKS = 100; // 5s
    public static final int UPGRADE_COST_LEVELS = 10;
    public static final double ATTACK_RATIO = 3.0D; // + 300% attack
    public static final double RADIUS = 12.0D; // blocks, same as the boss
    private static final double HEIGHT = 5.0D;
    private static final double SLASH_HEIGHT = 1.0D; // blocks above the feet: the height of the slash
    private static final double PARTICLE_ARC_RATIO = 58.0D / 64.0D; // the arc of the texture, see MalochEntity
    private static final int AREA_TICKS = 6;
    private static final String TAG_LEVEL = "DemonsCleaveSkillLevel";

    private DemonsCleaveSkill() {
    }

    public static int getLevel(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) return 1;
        return Mth.clamp(stack.getTag().getInt(TAG_LEVEL), 1, MAX_LEVEL);
    }

    /** 7 / 8.4 / 9.8 / 11.2 / 12.6 / 14 */
    public static double baseDamage(int level) {
        return 7.0D + 1.4D * (Mth.clamp(level, 1, MAX_LEVEL) - 1);
    }

    public static boolean isHolding(Player player) {
        return player.getMainHandItem().getItem() instanceof DemonsCleaveItem;
    }

    /** The slash lands this many ticks after the cast, like the boss: its blend time (2) + 13 ticks of animation. */
    public static final int HIT_DELAY_TICKS = 2 + 13;
    /** The slash of a player that has been cast: ticks left until it lands, and the direction it was cast in. */
    private static final class Pending {
        int ticksLeft = HIT_DELAY_TICKS;
        final float yaw;

        Pending(float yaw) {
            this.yaw = yaw;
        }
    }

    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    /** The skill key was pressed: starts the skill, the slash comes HIT_DELAY_TICKS later (see tick). */
    public static void use(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof DemonsCleaveItem) || !player.isAlive() || player.isSpectator()) return;
        if (player.hasEffect(ModEffects.AIRBORNE.get())) return;
        if (player.getCooldowns().isOnCooldown(stack.getItem()) || PENDING.containsKey(player.getUUID())
                || DoomfallSkill.isCasting(player) || SouleaterSkill.isCasting(player)) return;
        player.getCooldowns().addCooldown(stack.getItem(), COOLDOWN_TICKS);
        PENDING.put(player.getUUID(), new Pending(player.getYRot()));

        ServerLevel level = player.serverLevel();
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MALOCH_DEMONS_CLEAVE.get(),
                SoundSource.PLAYERS, 2.0F, 1.0F); // the skill starts
        player.swing(InteractionHand.MAIN_HAND, true);

        // The half disc of the area shows up as soon as the skill starts, follows the player and stays until the slash
        // is over (count = 0: xSpeed = entity id, ySpeed = lifetime in ticks, zSpeed = radius in blocks)
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(player) <= 128.0D * 128.0D) {
                level.sendParticles(viewer, ModParticles.DEMON_SHOCKWAVE_PARTICLE.get(), true,
                        player.getX(), player.getY(), player.getZ(), 0, player.getId(), HIT_DELAY_TICKS + AREA_TICKS,
                        RADIUS, 1.0D);
            }
        }
    }

    /** Called every tick of every player on the server. */
    public static void tick(ServerPlayer player) {
        Pending pending = PENDING.get(player.getUUID());
        if (pending == null) return;
        if (--pending.ticksLeft > 0) return;
        PENDING.remove(player.getUUID());
        ItemStack stack = player.getMainHandItem();
        // The slash is lost if the player died, put the sword away or got knocked into the air meanwhile
        if (!player.isAlive() || !(stack.getItem() instanceof DemonsCleaveItem)
                || player.hasEffect(ModEffects.AIRBORNE.get())) {
            return;
        }
        resolve(player, stack, pending.yaw);
    }

    public static void cancel(ServerPlayer player) {
        PENDING.remove(player.getUUID());
    }

    /** The slash lands: half circle in front of the player, then the Demon State for 8s if it hit something. */
    private static void resolve(ServerPlayer player, ItemStack stack, float yaw) {
        ServerLevel level = player.serverLevel();
        // The direction of the cast: the slash goes where the player was facing when the skill started
        double fx = -Mth.sin(yaw * Mth.DEG_TO_RAD); // facing direction on the ground
        double fz = Mth.cos(yaw * Mth.DEG_TO_RAD);
        AABB area = player.getBoundingBox().inflate(RADIUS, HEIGHT, RADIUS);
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, area, e -> {
            if (!isValidTarget(player, e)) return false;
            double dx = e.getX() - player.getX();
            double dz = e.getZ() - player.getZ();
            if (dx * dx + dz * dz > RADIUS * RADIUS) return false; // circle on the ground
            return dx * fx + dz * fz >= 0.0D; // the half in front of the player
        });

        // The slash itself is dealt with the damage type the player has right now (true damage in the Demon State);
        // the Demon State starts once it has landed
        boolean wasInDemonState = DemonState.isActive(player);
        DamageSource source = wasInDemonState ? DemonState.trueDamage(player) : null;
        if (source == null) source = player.damageSources().playerAttack(player);
        float damage = (float) (baseDamage(getLevel(stack)) + player.getAttributeValue(Attributes.ATTACK_DAMAGE) * ATTACK_RATIO);
        int healedTargets = 0;
        boolean hit = false;
        for (LivingEntity victim : victims) {
            victim.invulnerableTime = 0;
            if (victim.hurt(source, damage)) {
                hit = true;
                if (wasInDemonState && healedTargets < DemonState.SKILL_HEAL_MAX_TARGETS) {
                    healedTargets++;
                    player.heal(player.getMaxHealth() * DemonState.SKILL_HEAL_PERCENT);
                }
            }
        }
        if (hit) {
            // (re)starts the 8s of the Demon State
            DemonState.start(player);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MALOCH_DEMONS_CLEAVE_HIT.get(),
                    SoundSource.PLAYERS, 2.0F, 1.0F);
        }

        // The half circle slash, same as the boss
        double halfSize = RADIUS / PARTICLE_ARC_RATIO;
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(player) <= 128.0D * 128.0D) {
                level.sendParticles(viewer, ModParticles.DEMONS_CLEAVE_PARTICLE.get(), true,
                        player.getX(), player.getY() + SLASH_HEIGHT, player.getZ(), 0, halfSize, yaw, 0.0D, 1.0D);
            }
        }
    }

    public static boolean isCasting(ServerPlayer player) {
        return PENDING.containsKey(player.getUUID());
    }

    public static boolean isValidTarget(ServerPlayer player, LivingEntity e) {
        if (e == player || !e.isAlive() || e instanceof Player || e instanceof ArmorStand) return false;
        if (e instanceof TamableAnimal pet && pet.isOwnedBy(player)) return false;
        return !e.isAlliedTo(player);
    }

    /** Upgrades the skill of the sword in the main hand by one level, for 10 levels of experience. */
    public static void upgrade(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof DemonsCleaveItem)) return;
        int level = getLevel(stack);
        if (level >= MAX_LEVEL) return;
        boolean free = player.getAbilities().instabuild;
        if (!free && player.experienceLevel < UPGRADE_COST_LEVELS) {
            player.displayClientMessage(Component.literal("You need " + UPGRADE_COST_LEVELS + " experience levels"), true);
            return;
        }
        if (!free) {
            player.giveExperienceLevels(-UPGRADE_COST_LEVELS);
        }
        stack.getOrCreateTag().putInt(TAG_LEVEL, level + 1);
        player.displayClientMessage(Component.literal("Demon's Cleave is now C" + (level + 1)), true);
    }
}
