package com.example.examplemod.skill;

import com.example.examplemod.init.ModEffects;
import com.example.examplemod.init.ModParticles;
import com.example.examplemod.init.ModSounds;
import com.example.examplemod.item.DemonsCleaveItem;
import com.example.examplemod.network.ModNetwork;
import com.example.examplemod.network.UltimateCooldownPacket;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Doomfall (Luyen Nguc), the ultimate of the Demon's Brand and of Maloch: the player leaps to the spot he looks at, a
 * domain opens there (knocks the enemies up, 15 to 30 bonus armor and magic armor while it lasts, hurts / slows /
 * heals once per enemy that touches it), and shortly after landing a 360 degree slash hits everything around.
 * Levels 1 to 3 (saved in the item), cooldown 50s / 45s / 40s, an upgrade costs 10 levels of experience.
 */
public final class DoomfallSkill {
    public static final int MAX_LEVEL = 3;
    public static final int UPGRADE_COST_LEVELS = 10;
    public static final double CLEAVE_RATIO = 2.5D; // + 250% attack
    public static final double DOMAIN_RATIO = 0.6D; // + 60% attack

    public static final double MAX_DISTANCE = 30.0D; // the farthest spot of the leap
    public static final double DOMAIN_RADIUS = 16.0D; // same as the Maloch domain
    public static final double SLASH_RADIUS = 14.5D;
    private static final double SLASH_PARTICLE_RADIUS = 14.0D;
    private static final double ULT_PARTICLE_ARC_RATIO = 57.76D / 64.0D;
    private static final double SLASH_HEIGHT = 1.0D;
    private static final double LEAP_ARC = 6.0D; // blocks of height at the middle of the leap
    public static final int LEAP_TICKS = 14;
    public static final int SLASH_DELAY_TICKS = 9; // after landing
    /** Ticks of the cast (leap + wait): the camera and the movement of the player are locked. */
    public static final int CAST_TICKS = LEAP_TICKS + SLASH_DELAY_TICKS + 1;
    public static final int DOMAIN_TICKS = 120; // 6s
    private static final double HEIGHT_BELOW = 3.0D;
    private static final double HEIGHT_ABOVE = 4.0D;
    private static final int AIRBORNE_TICKS = 26;
    private static final int SLOW_TICKS = 40; // 2s
    private static final int SLOW_AMPLIFIER = 2; // Slowness III = 45%
    private static final int MAX_HEAL_TARGETS = 5;
    private static final float HEAL_PERCENT = 0.08F;

    private static final String TAG_LEVEL = "DoomfallSkillLevel";
    private static final String TAG_COOLDOWN_END = "examplemod_doomfall_cooldown_end";
    private static final ResourceLocation MAGIC_ARMOR_ID = new ResourceLocation("valor_items", "magic_armor");
    private static final UUID ARMOR_UUID = UUID.fromString("c3d1a4e2-5b7f-4d8a-9e60-1a2b3c4d5e6f");
    private static final UUID MAGIC_ARMOR_UUID = UUID.fromString("d4e2b5f3-6c80-4e9b-8f71-2b3c4d5e6f70");

    private DoomfallSkill() {
    }

    // ------------------------------------------------------------------ levels
    public static int getLevel(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) return 1;
        return Mth.clamp(stack.getTag().getInt(TAG_LEVEL), 1, MAX_LEVEL);
    }

    private static int idx(int level) {
        return Mth.clamp(level, 1, MAX_LEVEL) - 1;
    }

    /** Doomfall's Cleave: 6.5 / 9.75 / 13 (+250% attack) */
    public static double cleaveDamage(int level) {
        return new double[]{6.5D, 9.75D, 13.0D}[idx(level)];
    }

    /** Doomfall's Domain: 1.5 / 2.25 / 3 (+60% attack) */
    public static double domainDamage(int level) {
        return new double[]{1.5D, 2.25D, 3.0D}[idx(level)];
    }

    /** Bonus dual armor (armor and magic armor): 15 / 22.5 / 30 */
    public static double bonusArmor(int level) {
        return new double[]{15.0D, 22.5D, 30.0D}[idx(level)];
    }

    /** Cooldown: 50s / 45s / 40s */
    public static int cooldownTicks(int level) {
        return new int[]{1000, 900, 800}[idx(level)];
    }

    // ------------------------------------------------------------------ state
    private static final class Cast {
        int ticks;
        final Vec3 start;
        final Vec3 dest;
        final int level;

        Cast(Vec3 start, Vec3 dest, int level) {
            this.start = start;
            this.dest = dest;
            this.level = level;
        }
    }

    private static final class Domain {
        final Vec3 center;
        int ticksLeft = DOMAIN_TICKS;
        final Set<UUID> touched = new HashSet<>();
        int healed;
        final int level;

        Domain(Vec3 center, int level) {
            this.center = center;
            this.level = level;
        }
    }

    private static final Map<UUID, Cast> CASTS = new HashMap<>();
    private static final Map<UUID, Domain> DOMAINS = new HashMap<>();

    public static boolean isCasting(ServerPlayer player) {
        return CASTS.containsKey(player.getUUID());
    }

    // ------------------------------------------------------------------ cooldown (kept apart from the item cooldown of the other skill)
    public static int cooldownLeft(ServerPlayer player) {
        long end = player.getPersistentData().getLong(TAG_COOLDOWN_END);
        return (int) Math.max(0L, end - player.level().getGameTime());
    }

    /** Tells the client how much cooldown is left (HUD). */
    public static void syncCooldown(ServerPlayer player, int total) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new UltimateCooldownPacket(cooldownLeft(player), total));
    }

    // ------------------------------------------------------------------ use
    public static void use(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof DemonsCleaveItem) || !player.isAlive() || player.isSpectator()) return;
        if (player.hasEffect(ModEffects.AIRBORNE.get())) return;
        if (isCasting(player) || DemonsCleaveSkill.isCasting(player) || SouleaterSkill.isCasting(player) || cooldownLeft(player) > 0) return;
        int level = getLevel(stack);
        int cooldown = cooldownTicks(level);
        player.getPersistentData().putLong(TAG_COOLDOWN_END, player.level().getGameTime() + cooldown);
        syncCooldown(player, cooldown);

        ServerLevel serverLevel = player.serverLevel();
        Vec3 dest = computeDestination(serverLevel, player);
        CASTS.put(player.getUUID(), new Cast(player.position(), dest, level));
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MALOCH_ULTIMATE.get(),
                SoundSource.PLAYERS, 4.0F, 1.0F);
        player.swing(InteractionHand.MAIN_HAND, true);
        // Warning ring on the spot, growing to the size of the domain until the landing
        for (ServerPlayer viewer : serverLevel.players()) {
            if (viewer.distanceToSqr(player) <= 128.0D * 128.0D || viewer.distanceToSqr(dest.x, dest.y, dest.z) <= 128.0D * 128.0D) {
                serverLevel.sendParticles(viewer, ModParticles.ULTIMATE_WARNING_AREA_PARTICLE.get(), true,
                        dest.x, dest.y, dest.z, 0, DOMAIN_RADIUS, LEAP_TICKS, 0.0D, 1.0D);
            }
        }
    }

    /** The spot the player looks at (at most MAX_DISTANCE away), put on the ground. */
    private static Vec3 computeDestination(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(MAX_DISTANCE));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 spot = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
        double startY = Math.max(player.getY(), spot.y) + 0.5D;
        BlockHitResult ground = level.clip(new ClipContext(new Vec3(spot.x, startY, spot.z), new Vec3(spot.x, startY - 64.0D, spot.z),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double y = ground.getType() == HitResult.Type.MISS ? player.getY() : ground.getLocation().y;
        return new Vec3(spot.x, y, spot.z);
    }

    // ------------------------------------------------------------------ tick
    public static void tick(ServerPlayer player) {
        Cast cast = CASTS.get(player.getUUID());
        if (cast != null) {
            tickCast(player, cast);
        }
        Domain domain = DOMAINS.get(player.getUUID());
        if (domain != null) {
            tickDomain(player, domain);
        }
    }

    private static void tickCast(ServerPlayer player, Cast cast) {
        ServerLevel level = player.serverLevel();
        if (!player.isAlive()) {
            CASTS.remove(player.getUUID());
            player.noPhysics = false;
            return;
        }
        cast.ticks++;
        if (cast.ticks <= LEAP_TICKS) {
            double p = (double) cast.ticks / LEAP_TICKS;
            Vec3 pos = cast.start.lerp(cast.dest, p).add(0.0D, LEAP_ARC * Math.sin(Math.PI * p), 0.0D);
            player.noPhysics = true; // flies through whatever is in the way
            player.connection.teleport(pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0.0F;
        }
        if (cast.ticks == LEAP_TICKS) {
            player.noPhysics = false;
            for (int i = 0; i < 12 && !level.noCollision(player); i++) {
                player.connection.teleport(player.getX(), player.getY() + 1.0D, player.getZ(), player.getYRot(), player.getXRot());
            }
            player.fallDistance = 0.0F;
            createDomain(player, cast.level);
        }
        if (cast.ticks == LEAP_TICKS + SLASH_DELAY_TICKS) {
            CASTS.remove(player.getUUID());
            slash(player, cast.level);
        }
    }

    // ------------------------------------------------------------------ domain
    private static void createDomain(ServerPlayer player, int level) {
        ServerLevel serverLevel = player.serverLevel();
        Domain domain = new Domain(player.position(), level);
        DOMAINS.put(player.getUUID(), domain);
        setArmor(player, level, true);
        for (ServerPlayer viewer : serverLevel.players()) {
            if (viewer.distanceToSqr(player) <= 128.0D * 128.0D) {
                serverLevel.sendParticles(viewer, ModParticles.MALOCH_ULTIMATE_AREA_PARTICLE.get(), true,
                        domain.center.x, domain.center.y, domain.center.z, 0, player.getYRot(), DOMAIN_TICKS, DOMAIN_RADIUS, 1.0D);
            }
        }
        for (LivingEntity enemy : domainEnemies(player, domain, false)) {
            touch(player, domain, enemy);
            if (enemy.isAlive()) {
                enemy.addEffect(new MobEffectInstance(ModEffects.AIRBORNE.get(), AIRBORNE_TICKS, 0, false, false, true));
            }
        }
    }

    private static void tickDomain(ServerPlayer player, Domain domain) {
        if (!player.isAlive() || --domain.ticksLeft <= 0) {
            endDomain(player);
            return;
        }
        for (LivingEntity enemy : domainEnemies(player, domain, true)) {
            touch(player, domain, enemy);
        }
    }

    private static void endDomain(ServerPlayer player) {
        DOMAINS.remove(player.getUUID());
        setArmor(player, 1, false);
    }

    private static List<LivingEntity> domainEnemies(ServerPlayer player, Domain domain, boolean onlyNew) {
        double r = DOMAIN_RADIUS;
        Vec3 c = domain.center;
        AABB area = new AABB(c.x - r, c.y - HEIGHT_BELOW, c.z - r, c.x + r, c.y + HEIGHT_ABOVE, c.z + r);
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, area, e -> {
            if (!DemonsCleaveSkill.isValidTarget(player, e)) return false;
            if (onlyNew && domain.touched.contains(e.getUUID())) return false;
            double dx = e.getX() - c.x;
            double dz = e.getZ() - c.z;
            return dx * dx + dz * dz <= r * r;
        });
    }

    /** First touch of the domain: damage (true damage in the Demon State), Slowness III 2s, heals 8% (max 5 targets). */
    private static void touch(ServerPlayer player, Domain domain, LivingEntity enemy) {
        if (!domain.touched.add(enemy.getUUID())) return;
        DamageSource source = DemonState.isActive(player) ? DemonState.trueDamage(player) : null;
        if (source == null) source = player.damageSources().playerAttack(player);
        float damage = (float) (domainDamage(domain.level) + player.getAttributeValue(Attributes.ATTACK_DAMAGE) * DOMAIN_RATIO);
        enemy.invulnerableTime = 0;
        boolean damaged = enemy.hurt(source, damage);
        enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, SLOW_AMPLIFIER, false, false, true));
        if (damaged && domain.healed < MAX_HEAL_TARGETS) {
            domain.healed++;
            player.heal(player.getMaxHealth() * HEAL_PERCENT);
        }
    }

    /** Bonus armor and magic armor (valor_items:magic_armor) while the domain is open. */
    private static void setArmor(Player player, int level, boolean on) {
        setBonus(player, Attributes.ARMOR, ARMOR_UUID, "Doomfall armor", bonusArmor(level), on);
        Attribute magic = ForgeRegistries.ATTRIBUTES.getValue(MAGIC_ARMOR_ID);
        if (magic != null) {
            setBonus(player, magic, MAGIC_ARMOR_UUID, "Doomfall magic armor", bonusArmor(level), on);
        }
    }

    private static void setBonus(Player player, Attribute attribute, UUID id, String name, double value, boolean on) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        if (on) {
            instance.addTransientModifier(new AttributeModifier(id, name, value, AttributeModifier.Operation.ADDITION));
        }
    }

    // ------------------------------------------------------------------ the slash
    /** 360 degree slash around the player: the Demon State starts if it hits, heals 8% per target (max 5) when already in it. */
    private static void slash(ServerPlayer player, int skillLevel) {
        ServerLevel level = player.serverLevel();
        AABB area = player.getBoundingBox().inflate(SLASH_RADIUS, 5.0D, SLASH_RADIUS);
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, area, e -> {
            if (!DemonsCleaveSkill.isValidTarget(player, e)) return false;
            double dx = e.getX() - player.getX();
            double dz = e.getZ() - player.getZ();
            return dx * dx + dz * dz <= SLASH_RADIUS * SLASH_RADIUS;
        });
        boolean wasInDemonState = DemonState.isActive(player);
        DamageSource source = wasInDemonState ? DemonState.trueDamage(player) : null;
        if (source == null) source = player.damageSources().playerAttack(player);
        float damage = (float) (cleaveDamage(skillLevel) + player.getAttributeValue(Attributes.ATTACK_DAMAGE) * CLEAVE_RATIO);
        int healed = 0;
        boolean hit = false;
        for (LivingEntity victim : victims) {
            victim.invulnerableTime = 0;
            if (victim.hurt(source, damage)) {
                hit = true;
                if (wasInDemonState && healed < MAX_HEAL_TARGETS) {
                    healed++;
                    player.heal(player.getMaxHealth() * DemonState.SKILL_HEAL_PERCENT);
                }
            }
        }
        if (hit) {
            DemonState.start(player);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MALOCH_DEMONS_CLEAVE_HIT.get(),
                    SoundSource.PLAYERS, 2.0F, 1.0F);
        }
        player.swing(InteractionHand.MAIN_HAND, true);
        double halfSize = SLASH_PARTICLE_RADIUS / ULT_PARTICLE_ARC_RATIO;
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(player) <= 128.0D * 128.0D) {
                level.sendParticles(viewer, ModParticles.ULT_DEMONS_CLEAVE_PARTICLE.get(), true,
                        player.getX(), player.getY() + SLASH_HEIGHT, player.getZ(), 0, halfSize, player.getYRot(), 0.0D, 1.0D);
            }
        }
    }

    /** The cast, the domain and its armor end with the death or the logout of the player. */
    public static void cancel(ServerPlayer player) {
        if (CASTS.remove(player.getUUID()) != null) {
            player.noPhysics = false;
        }
        if (DOMAINS.containsKey(player.getUUID())) {
            endDomain(player);
        }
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
