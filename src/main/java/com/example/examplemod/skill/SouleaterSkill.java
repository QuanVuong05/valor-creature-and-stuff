package com.example.examplemod.skill;

import com.example.examplemod.init.ModEffects;
import com.example.examplemod.init.ModParticles;
import com.example.examplemod.init.ModSounds;
import com.example.examplemod.item.DemonsCleaveItem;
import com.example.examplemod.network.ModNetwork;
import com.example.examplemod.network.SouleaterCooldownPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Souleater (Doat Hon), a skill of the Demon's Brand with the mechanics of the Souleater of Maloch: 0.2s after the cast it
 * takes the souls of everything in a funnel in front of the player (3 blocks wide close, 9 at the far end, 14 blocks
 * long, 6 blocks up close and 14 at the far end, 2 blocks down): damage, Slowness II for 3s, and a shield of 7% of the
 * max health per soul (3 stacks at most, 5s, renewed by every soul). Every second 25% of the shield turns into healing
 * (50% of what melted). In the Demon State the damage is true damage. Levels 1 to 6 (saved in the item), an upgrade
 * costs 10 levels of experience.
 */
public final class SouleaterSkill {
    public static final int MAX_LEVEL = 6;
    public static final int UPGRADE_COST_LEVELS = 10;
    public static final double ATTACK_RATIO = 0.4D; // + 40% attack
    public static final int HIT_DELAY_TICKS = 4; // 0.2s

    private static final double RANGE = 14.0D;
    private static final double NEAR_WIDTH = 3.0D;
    private static final double FAR_WIDTH = 9.0D;
    private static final double BELOW = 2.0D;
    private static final double NEAR_ABOVE = 6.0D;
    private static final double FAR_ABOVE = 14.0D;
    private static final int SLOW_TICKS = 60; // 3s
    private static final int SLOW_AMPLIFIER = 1; // Slowness II
    private static final float SHIELD_PERCENT = 0.07F; // of the max health, per soul
    private static final int SHIELD_MAX_STACKS = 3;
    private static final int SHIELD_TICKS = 100; // 5s
    private static final float CONVERT_PERCENT = 0.25F; // of the shield, every second ...
    private static final float CONVERT_HEAL_RATIO = 0.5F; // ... becomes this much healing

    private static final String TAG_LEVEL = "SouleaterSkillLevel";
    private static final String TAG_COOLDOWN_END = "examplemod_souleater_cooldown_end";
    private static final ResourceLocation SHIELD_ID = new ResourceLocation("valor_items", "shield");
    private static final UUID SHIELD_UUID = UUID.fromString("e5f3c6a4-7d91-4fac-9a82-3c4d5e6f7081");

    private SouleaterSkill() {
    }

    // ------------------------------------------------------------------ levels
    public static int getLevel(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) return 1;
        return Mth.clamp(stack.getTag().getInt(TAG_LEVEL), 1, MAX_LEVEL);
    }

    private static int idx(int level) {
        return Mth.clamp(level, 1, MAX_LEVEL) - 1;
    }

    /** Souleater's damage: 1 / 1.2 / 1.4 / 1.6 / 1.8 / 2 (+40% attack) */
    public static double baseDamage(int level) {
        return new double[]{1.0D, 1.2D, 1.4D, 1.6D, 1.8D, 2.0D}[idx(level)];
    }

    /** Cooldown: 9s / 8.6s / 8.2s / 7.8s / 7.4s / 7s */
    public static int cooldownTicks(int level) {
        return new int[]{180, 172, 164, 156, 148, 140}[idx(level)];
    }

    // ------------------------------------------------------------------ state
    private static final class Pending {
        int ticksLeft = HIT_DELAY_TICKS;
        final float yaw;
        final int level;

        Pending(float yaw, int level) {
            this.yaw = yaw;
            this.level = level;
        }
    }

    private static final class Shield {
        float amount;
        int ticks = SHIELD_TICKS;
        int timer;
        float attributeValue = -1.0F;
        int sentStacks = -1;
    }

    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    private static final Map<UUID, Shield> SHIELDS = new HashMap<>();

    public static boolean isCasting(ServerPlayer player) {
        return PENDING.containsKey(player.getUUID());
    }

    // ------------------------------------------------------------------ cooldown (apart from the item cooldown of the other skill)
    public static int cooldownLeft(ServerPlayer player) {
        long end = player.getPersistentData().getLong(TAG_COOLDOWN_END);
        return (int) Math.max(0L, end - player.level().getGameTime());
    }

    public static void syncCooldown(ServerPlayer player, int total) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SouleaterCooldownPacket(cooldownLeft(player), total));
    }

    // ------------------------------------------------------------------ use
    public static void use(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof DemonsCleaveItem) || !player.isAlive() || player.isSpectator()) return;
        if (player.hasEffect(ModEffects.AIRBORNE.get())) return;
        if (isCasting(player) || DemonsCleaveSkill.isCasting(player) || DoomfallSkill.isCasting(player)
                || cooldownLeft(player) > 0) return;
        int level = getLevel(stack);
        int cooldown = cooldownTicks(level);
        player.getPersistentData().putLong(TAG_COOLDOWN_END, player.level().getGameTime() + cooldown);
        syncCooldown(player, cooldown);
        PENDING.put(player.getUUID(), new Pending(player.getYRot(), level));
        ServerLevel serverLevel = player.serverLevel();
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MALOCH_SOULEATER.get(),
                SoundSource.PLAYERS, 2.0F, 1.0F);
        player.swing(InteractionHand.MAIN_HAND, true);
    }

    // ------------------------------------------------------------------ tick
    public static void tick(ServerPlayer player) {
        Pending pending = PENDING.get(player.getUUID());
        if (pending != null && --pending.ticksLeft <= 0) {
            PENDING.remove(player.getUUID());
            if (player.isAlive() && player.getMainHandItem().getItem() instanceof DemonsCleaveItem
                    && !player.hasEffect(ModEffects.AIRBORNE.get())) {
                resolve(player, pending);
            }
        }
        tickShield(player);
    }

    private static double halfWidth(double forward) {
        double t = Mth.clamp(forward / RANGE, 0.0D, 1.0D);
        return (NEAR_WIDTH + (FAR_WIDTH - NEAR_WIDTH) * t) / 2.0D;
    }

    private static double above(double forward) {
        double t = Mth.clamp(forward / RANGE, 0.0D, 1.0D);
        return NEAR_ABOVE + (FAR_ABOVE - NEAR_ABOVE) * t;
    }

    /** The souls of everything in the funnel are taken: damage, Slowness II, and a shield per soul. */
    private static void resolve(ServerPlayer player, Pending pending) {
        ServerLevel level = player.serverLevel();
        double yaw = pending.yaw * Mth.DEG_TO_RAD;
        double fx = -Math.sin(yaw);
        double fz = Math.cos(yaw);
        AABB box = player.getBoundingBox().inflate(RANGE, 0.0D, RANGE)
                .expandTowards(0.0D, FAR_ABOVE, 0.0D).expandTowards(0.0D, -BELOW, 0.0D);
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, box, e -> {
            if (!DemonsCleaveSkill.isValidTarget(player, e)) return false;
            double dx = e.getX() - player.getX();
            double dz = e.getZ() - player.getZ();
            double forward = dx * fx + dz * fz;
            double side = Math.abs(dx * -fz + dz * fx);
            if (forward < 0.0D || forward > RANGE) return false;
            double dy = e.getY() - player.getY();
            return side <= halfWidth(forward) + e.getBbWidth() / 2.0D && dy >= -BELOW && dy <= above(forward);
        });

        // True damage in the Demon State
        DamageSource source = DemonState.isActive(player) ? DemonState.trueDamage(player) : null;
        if (source == null) source = player.damageSources().playerAttack(player);
        float damage = (float) (baseDamage(pending.level) + player.getAttributeValue(Attributes.ATTACK_DAMAGE) * ATTACK_RATIO);
        Vec3 mouth = player.position().add(fx * 0.3D, 1.0D, fz * 0.3D); // the souls fly into the chest of the player
        int souls = 0;
        for (LivingEntity victim : victims) {
            victim.invulnerableTime = 0;
            if (victim.hurt(source, damage)) {
                souls++;
            }
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, SLOW_AMPLIFIER, false, false, true));
            Vec3 from = victim.position().add(0.0D, victim.getBbHeight() * 0.5D, 0.0D);
            Vec3 way = mouth.subtract(from); // the particle reads end = start + this vector
            level.sendParticles(ModParticles.SOUL_TRAIL_PLAYER_PARTICLE.get(), from.x, from.y, from.z, 0, way.x, way.y, way.z, 1.0D);
        }
        if (souls > 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MALOCH_SOULEATER_HIT.get(),
                    SoundSource.PLAYERS, 2.0F, 1.0F);
            float stack = player.getMaxHealth() * SHIELD_PERCENT;
            Shield shield = SHIELDS.computeIfAbsent(player.getUUID(), id -> new Shield());
            float before = shield.amount;
            shield.amount = Math.min(stack * SHIELD_MAX_STACKS, shield.amount + stack * souls);
            shield.ticks = SHIELD_TICKS; // every soul renews the 5s
            player.setAbsorptionAmount(player.getAbsorptionAmount() + (shield.amount - before));
            updateAttribute(player, shield);
        }
    }

    /** The shield is absorption plus the valor_items:shield attribute (same as the shield of Maloch). */
    private static void updateAttribute(ServerPlayer player, Shield shield) {
        Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(SHIELD_ID);
        if (attribute == null) return; // valor_items is not loaded
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        if (shield.attributeValue == shield.amount) return;
        shield.attributeValue = shield.amount;
        instance.removeModifier(SHIELD_UUID);
        if (shield.amount > 0.0F) {
            instance.addTransientModifier(new AttributeModifier(SHIELD_UUID, "Souleater shield", shield.amount,
                    AttributeModifier.Operation.ADDITION));
        }
    }

    /** Every second 25% of the shield turns into healing (50% of what melted), the rest goes away after 5s. */
    private static void tickShield(ServerPlayer player) {
        Shield shield = SHIELDS.get(player.getUUID());
        if (shield == null) return;
        shield.amount = Math.min(shield.amount, player.getAbsorptionAmount()); // hits eat the shield first
        if (shield.amount <= 0.0F || !player.isAlive() || --shield.ticks <= 0) {
            endShield(player);
            return;
        }
        if (++shield.timer >= 20) {
            shield.timer = 0;
            float melted = shield.amount * CONVERT_PERCENT;
            shield.amount -= melted;
            player.setAbsorptionAmount(Math.max(0.0F, player.getAbsorptionAmount() - melted));
            player.heal(melted * CONVERT_HEAL_RATIO);
        }
        updateAttribute(player, shield);
        syncStacks(player, shield, false);
    }

    /** Tells everyone who sees the player how many souls circle him (when it changes, and once a second for new viewers). */
    private static void syncStacks(ServerPlayer player, Shield shield, boolean force) {
        float stack = player.getMaxHealth() * SHIELD_PERCENT;
        int stacks = stack <= 0.0F || shield.amount <= 0.0F ? 0
                : Math.min(SHIELD_MAX_STACKS, (int) Math.ceil(shield.amount / stack - 0.001F));
        if (force || stacks != shield.sentStacks || player.tickCount % 20 == 0) {
            shield.sentStacks = stacks;
            ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                    new com.example.examplemod.network.SoulShieldPacket(player.getId(), stacks));
        }
    }

    private static void endShield(ServerPlayer player) {
        Shield shield = SHIELDS.remove(player.getUUID());
        if (shield == null) return;
        player.setAbsorptionAmount(Math.max(0.0F, player.getAbsorptionAmount() - Math.max(0.0F, shield.amount)));
        shield.amount = 0.0F;
        updateAttribute(player, shield);
        syncStacks(player, shield, true);
    }

    /** The cast and the shield end with the death or the logout of the player. */
    public static void cancel(ServerPlayer player) {
        PENDING.remove(player.getUUID());
        endShield(player);
    }

    // ------------------------------------------------------------------ upgrade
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
    }
}
