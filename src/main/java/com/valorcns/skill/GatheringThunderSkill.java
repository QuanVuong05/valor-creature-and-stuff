package com.valorcns.skill;

import com.valorcns.init.ModSounds;
import com.valorcns.ValorCnsMod;
import com.valorcns.init.ModParticles;
import com.valorcns.item.ThunderLordFistItem;
import com.valorcns.util.BoltEffects;
import com.valorcns.util.FistUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Gathering Thunder (Ngao Khung Thien) - ultimate of Thunder Lord's Fist: the Bolt Baron's ultimate, smaller (12 blocks).
 *
 * Sequence (35 ticks): the player rises, hovers while 5 bolts strike random enemies around him (one every 0.25 s, each gives
 * a thunder mark and a short shield), then slams down; the landing hurts everything within 12 blocks.
 * During the sequence the basic attack and the two normal skills are locked. After the landing the player is transformed
 * for 8 seconds: basic attacks give 2 thunder marks and chain lightning; the empowered attack gets more bolts.
 * Levels 1..3 (stored on the item), cooldown 60 / 54 / 48 s.
 */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GatheringThunderSkill {
    public static final int STARTING_LEVEL = 1;
    public static final int MAX_LEVEL = 3;
    private static final int[] COOLDOWNS = {1200, 1080, 960};
    private static final double[] STRIKE_DAMAGE = {1.0D, 1.5D, 2.0D};
    private static final double[] SHIELD = {1.5D, 2.25D, 3.0D};
    private static final double[] LANDING_DAMAGE = {4.0D, 6.0D, 8.0D};
    private static final double[] BOUNCE_DAMAGE = {0.6D, 0.9D, 1.2D};
    public static final double STRIKE_MAGIC_SCALE = 0.10D;
    public static final double SHIELD_MAX_HEALTH_FRACTION = 0.05D;
    public static final double LANDING_MAGIC_SCALE = 0.40D;
    public static final double BOUNCE_MAGIC_SCALE = 0.06D;

    /** Range of the bolts and of the landing in blocks (the boss' ultimate has 20). */
    public static final double RANGE = 12.0D;

    /** Phases (also sent to the client, which moves the player vertically). */
    public static final int PHASE_NONE = 0;
    public static final int PHASE_ASCEND = 1;
    public static final int PHASE_HOVER = 2;
    public static final int PHASE_SLAM = 3;

    /**
     * Timing of the Bolt Baron's ultimate: it rises 8 blocks in 1.33 s (27 ticks), holds 0.1 s, then comes down. The bolts
     * start right after the cast, one every 0.25 s.
     */
    private static final int ASCEND_TICKS = 27;
    /** Height reached at the top. */
    public static final double ASCEND_HEIGHT = 8.0D;
    /** Blocks per tick while rising (the client moves the player). */
    public static final double ASCEND_SPEED = ASCEND_HEIGHT / ASCEND_TICKS;
    private static final int FIRST_STRIKE_TICK = 0;
    private static final int STRIKE_INTERVAL = 5;
    private static final int STRIKE_COUNT = 5;
    private static final int SLAM_TICK = ASCEND_TICKS + 2; // 0.1 s at the top
    /** The slam must have lasted this long before the ground counts (the player may still be on the ground at first). */
    private static final int SLAM_MIN_TICKS = 3;
    private static final int SLAM_MAX_TICKS = 40;
    /** The ring of the warning reaches the full size after this many ticks: about when the player lands. */
    private static final int WARNING_TICKS = SLAM_TICK + 4;
    private static final int SPEED_TICKS = 2 * 20;
    private static final int SHIELD_TICKS = 20;
    /** Duration of the transformation (Bolt Lord) after the landing; the HUD counts it down. */
    public static final int FORM_TICKS = 8 * 20;
    /** No fall damage for this long after the landing. */
    private static final int FALL_GRACE_TICKS = 10;

    private static final String TAG_LEVEL = "GatheringThunderSkillLevel";

    private static final class Cast {
        final long start;
        final int level;
        int phase = PHASE_ASCEND;
        int strikes = 0;
        int slamTicks = 0;
        /** Ground level where the skill was cast (the whirlwind of dust rises from there). */
        final double groundY;

        Cast(long start, int level, double groundY) {
            this.start = start;
            this.level = level;
            this.groundY = groundY;
        }
    }

    private static final class Form {
        final long end;
        final int level;

        Form(long end, int level) {
            this.end = end;
            this.level = level;
        }
    }

    private static final Map<UUID, Cast> CASTS = new HashMap<>();
    private static final Map<UUID, Form> FORMS = new HashMap<>();
    private static final Map<UUID, Long> COOLDOWN_END = new HashMap<>();
    private static final Map<UUID, Long> LANDED_AT = new HashMap<>();

    private GatheringThunderSkill() {
    }

    // ---------------------------------------------------------------- levels

    public static double strikeDamageAtLevel(int level) {
        return STRIKE_DAMAGE[Mth.clamp(level, 1, MAX_LEVEL) - 1];
    }

    public static double shieldAtLevel(int level) {
        return SHIELD[Mth.clamp(level, 1, MAX_LEVEL) - 1];
    }

    public static double landingDamageAtLevel(int level) {
        return LANDING_DAMAGE[Mth.clamp(level, 1, MAX_LEVEL) - 1];
    }

    public static double bounceDamageAtLevel(int level) {
        return BOUNCE_DAMAGE[Mth.clamp(level, 1, MAX_LEVEL) - 1];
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
        long left = COOLDOWN_END.getOrDefault(player.getUUID(), 0L) - player.level().getGameTime();
        return (int) Mth.clamp(left, 0L, COOLDOWNS[0]);
    }

    /** Phase of the cast sequence (PHASE_NONE when not casting). */
    public static int phase(ServerPlayer player) {
        Cast cast = CASTS.get(player.getUUID());
        return cast == null ? PHASE_NONE : cast.phase;
    }

    /** True during the rise / hover / slam: the basic attack and the normal skills are locked. */
    public static boolean isCasting(ServerPlayer player) {
        return CASTS.containsKey(player.getUUID());
    }

    /** Ticks left of the transformation after the landing (0 when there is none), for the HUD. */
    public static int formRemaining(ServerPlayer player) {
        Form form = FORMS.get(player.getUUID());
        return form == null ? 0 : (int) Math.max(0L, form.end - player.level().getGameTime());
    }

    /** True during the 8 seconds after the landing. */
    public static boolean isTransformed(ServerPlayer player) {
        Form form = FORMS.get(player.getUUID());
        return form != null && form.end > player.level().getGameTime();
    }

    // ---------------------------------------------------------------- cast

    public static void tryCast(ServerPlayer player) {
        if (!ThunderstepSkill.holdingFist(player) || player.isSpectator() || player.isPassenger() || !player.isAlive()
                || com.valorcns.effect.AirborneEvents.isDisabled(player) || isCasting(player)) {
            return;
        }
        if (cooldownRemaining(player) > 0) {
            return;
        }
        long now = player.level().getGameTime();
        int level = getLevel(player);
        COOLDOWN_END.put(player.getUUID(), now + com.valorcns.util.SkillCooldown.apply(player, cooldownTicks(level)));
        CASTS.put(player.getUUID(), new Cast(now, level, player.getY()));
        com.valorcns.util.SkillCasts.cast(player, "gathering_thunder", true);
        FORMS.remove(player.getUUID());

        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, SPEED_TICKS, 1, false, false, true)); // Speed II, no particles
        // Iron Body for the same time as the Speed II, no particles
        player.addEffect(new MobEffectInstance(com.valorcns.init.ModEffects.IRON_BODY.get(), SPEED_TICKS, 0, false, false, true));
        player.fallDistance = 0.0F;
        // The warning of the Demon's Brand ultimate (Doomfall) on the ground: the whole area, and a ring growing to it
        // by the time of the landing
        net.minecraft.server.level.ServerLevel serverLevel = player.serverLevel();
        com.valorcns.network.ModNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.NEAR.with(
                () -> new net.minecraftforge.network.PacketDistributor.TargetPoint(player.getX(), player.getY(), player.getZ(),
                        160.0D, serverLevel.dimension())),
                new com.valorcns.network.DoomfallWarningPacket(player.getX(), player.getY(), player.getZ(), (float) RANGE, WARNING_TICKS, player.getId(),
                        com.valorcns.network.DoomfallWarningPacket.THUNDER_COLOR));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.GATHERING_THUNDER.get(), SoundSource.PLAYERS, 1.5F, 1.0F);
        ThunderstepSkill.sync(player);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        Shock shock = SHOCKS.get(player.getUUID());
        if (shock != null && --shock.delay <= 0) {
            SHOCKS.remove(player.getUUID());
            shockwave(player.serverLevel(), shock.pos, player.getRandom());
        }
        Cast cast = CASTS.get(player.getUUID());
        if (cast == null) {
            return;
        }
        if (!player.isAlive() || player.isSpectator()) {
            CASTS.remove(player.getUUID());
            ThunderstepSkill.sync(player);
            return;
        }
        long elapsed = player.level().getGameTime() - cast.start;
        player.fallDistance = 0.0F;

        if (elapsed < WHIRLWIND_TICKS) {
            whirlwind(player, cast, (int) elapsed);
        }
        int phase = elapsed < ASCEND_TICKS ? PHASE_ASCEND : (elapsed < SLAM_TICK ? PHASE_HOVER : PHASE_SLAM);
        if (phase != cast.phase) {
            cast.phase = phase;
            ThunderstepSkill.sync(player);
        }

        if (cast.strikes < STRIKE_COUNT && elapsed >= FIRST_STRIKE_TICK
                && (elapsed - FIRST_STRIKE_TICK) % STRIKE_INTERVAL == 0 && elapsed <= FIRST_STRIKE_TICK + (STRIKE_COUNT - 1) * STRIKE_INTERVAL) {
            cast.strikes++;
            strike(player, cast);
        }

        if (phase == PHASE_SLAM) {
            cast.slamTicks++;
            if ((cast.slamTicks >= SLAM_MIN_TICKS && player.onGround()) || cast.slamTicks > SLAM_MAX_TICKS) {
                land(player, cast);
            }
        }
    }

    /** One bolt on a random enemy within 12 blocks: magic damage, 1 thunder mark and a short shield. */
    private static void strike(ServerPlayer player, Cast cast) {
        ServerLevel level = player.serverLevel();
        List<LivingEntity> enemies = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RANGE),
                e -> FistUtil.isValidTarget(player, e) && e.distanceToSqr(player) <= RANGE * RANGE);
        if (enemies.isEmpty()) {
            return;
        }
        LivingEntity target = enemies.get(player.getRandom().nextInt(enemies.size()));
        float damage = (float) (STRIKE_DAMAGE[cast.level - 1] + FistUtil.getMagicDamage(player) * STRIKE_MAGIC_SCALE);
        DamageSource source = com.valorcns.util.SkillDamage.magic(player);
        target.invulnerableTime = 0;
        target.hurt(source, damage);

        Vec3 from = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
        Vec3 to = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        BoltEffects.draw(level, player.getRandom(), from, to, true);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.LIGHTNING_PROJECTILE_HIT.get(), SoundSource.PLAYERS, 1.0F, 1.0F);

        ThunderstepSkill.addShield(player, SHIELD[cast.level - 1] + player.getMaxHealth() * SHIELD_MAX_HEALTH_FRACTION,
                level.getGameTime(), SHIELD_TICKS);
        ThunderstepSkill.addStacks(player, 1);
    }

    /** The slam ends: magic damage around, a ring and a tall bolt on the ground, and the 8 second transformation begins. */
    private static void land(ServerPlayer player, Cast cast) {
        UUID id = player.getUUID();
        CASTS.remove(id);
        long now = player.level().getGameTime();
        LANDED_AT.put(id, now);
        FORMS.put(id, new Form(now + FORM_TICKS, cast.level));
        player.fallDistance = 0.0F;

        ServerLevel level = player.serverLevel();
        float damage = (float) (LANDING_DAMAGE[cast.level - 1] + FistUtil.getMagicDamage(player) * LANDING_MAGIC_SCALE);
        DamageSource source = com.valorcns.util.SkillDamage.magic(player);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(RANGE, 3.0D, RANGE),
                e -> FistUtil.isValidTarget(player, e) && horizontalDistanceSqr(player, e) <= RANGE * RANGE)) {
            target.invulnerableTime = 0;
            target.hurt(source, damage);
        }

        // The ring and the dust follow the tall bolt 2 ticks later (like the Bolt Baron's finale)
        SHOCKS.put(id, new Shock(player.position(), 2));
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(player) <= 128.0D * 128.0D) {
                level.sendParticles(viewer, ModParticles.LIGHTNING_BOLT_PARTICLE.get(), true,
                        player.getX(), player.getY(), player.getZ(), 0, 14.0D, 0.0D, 0.0D, 1.0D);
            }
        }
        ThunderstepSkill.sync(player);
    }

    // ---------------------------------------------------------------- smoke (same as the Bolt Baron's ultimate)

    private static final int WHIRLWIND_TICKS = 30;
    private static final int WHIRLWIND_PARTICLE_LIFETIME = 20;
    private static final int WHIRLWIND_PARTICLES_PER_TICK = 16;
    /** The boss' whirlwind is 15 blocks wide for 20 blocks of range: the same proportion. */
    private static final double WHIRLWIND_RADIUS = RANGE * 0.75D;
    private static final double WHIRLWIND_RISE_SPEED = 0.4D;

    private static final class Shock {
        final Vec3 pos;
        int delay;

        Shock(Vec3 pos, int delay) {
            this.pos = pos;
            this.delay = delay;
        }
    }

    private static final Map<UUID, Shock> SHOCKS = new HashMap<>();

    /**
     * Dust spiralling upwards (an upside-down tornado), from the ground under the player: each particle follows its own
     * helix on the client, so only its start is sent (count = 0: x = lifetime, y = rise speed, z = starting radius).
     */
    private static void whirlwind(ServerPlayer player, Cast cast, int elapsed) {
        ServerLevel level = player.serverLevel();
        int life = Math.min(WHIRLWIND_PARTICLE_LIFETIME, WHIRLWIND_TICKS - elapsed);
        net.minecraft.util.RandomSource random = player.getRandom();
        for (int i = 0; i < WHIRLWIND_PARTICLES_PER_TICK; i++) {
            double radius = WHIRLWIND_RADIUS * (0.15D + random.nextDouble() * 0.85D);
            double rise = WHIRLWIND_RISE_SPEED * (0.8D + random.nextDouble() * 0.4D);
            for (ServerPlayer viewer : level.players()) {
                if (viewer.distanceToSqr(player) <= 128.0D * 128.0D) {
                    level.sendParticles(viewer, ModParticles.TORNADO_DUST_PARTICLE.get(), true,
                            player.getX(), cast.groundY + 0.2D, player.getZ(), 0, life, rise, radius, 1.0D);
                }
            }
        }
    }

    /** Ground ring (radius carried by xSpeed) plus dust thrown outwards, like the boss' finale. */
    private static void shockwave(ServerLevel level, Vec3 pos, net.minecraft.util.RandomSource random) {
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(pos.x, pos.y, pos.z) <= 128.0D * 128.0D) {
                level.sendParticles(viewer, ModParticles.EXPLOSION_RING_PARTICLE.get(), true,
                        pos.x, pos.y, pos.z, 0, RANGE, 0.0D, 0.0D, 1.0D);
            }
        }
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(pos.x, pos.y, pos.z) <= 128.0D * 128.0D) {
                level.sendParticles(viewer, ModParticles.THUNDER_SHOCKWAVE_PARTICLE.get(), true,
                        pos.x, pos.y + 0.05D, pos.z, 0, RANGE * 1.15D, 6.0D, 2.0D, 1.0D);
            }
        }
        for (int i = 0; i < 24; i++) {
            double a = (i + random.nextDouble()) / 24.0D * (Math.PI * 2.0D);
            double speed = 0.5D + random.nextDouble() * 0.5D;
            net.minecraft.core.particles.SimpleParticleType dust = switch (random.nextInt(3)) {
                case 0 -> ModParticles.DUST_PARTICLE.get();
                case 1 -> ModParticles.DUST_MEDIUM_PARTICLE.get();
                default -> ModParticles.DUST_SMALL_PARTICLE.get();
            };
            for (ServerPlayer viewer : level.players()) {
                if (viewer.distanceToSqr(pos.x, pos.y, pos.z) <= 128.0D * 128.0D) {
                    level.sendParticles(viewer, dust, true, pos.x, pos.y + 0.2D, pos.z,
                            0, Math.cos(a), 0.05D, Math.sin(a), speed);
                }
            }
        }
    }

    private static double horizontalDistanceSqr(LivingEntity a, LivingEntity b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    // ---------------------------------------------------------------- transformation (basic attacks)

    /** Reach of the transformed basic attack (same as the player projectile: 8 blocks). */
    private static final double BOLT_RANGE = com.valorcns.entity.LightningProjectileEntity.PLAYER_RANGE;

    /**
     * Transformed basic attack: an instant jagged bolt along the look direction (stops at walls) that hits the first enemy
     * on the line: the damage of the basic attack, the passive mark, +1 mark and the chain lightning.
     */
    public static void fireBolt(ServerPlayer player, Vec3 origin, Vec3 look, float damage) {
        ServerLevel level = player.serverLevel();
        Vec3 end = origin.add(look.scale(BOLT_RANGE));
        net.minecraft.world.phys.BlockHitResult block = level.clip(new net.minecraft.world.level.ClipContext(origin, end,
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        Vec3 limit = block.getType() != net.minecraft.world.phys.HitResult.Type.MISS ? block.getLocation() : end;
        net.minecraft.world.phys.EntityHitResult hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(
                level, player, origin, limit, new net.minecraft.world.phys.AABB(origin, limit).inflate(1.0D),
                e -> e instanceof LivingEntity le && FistUtil.isValidTarget(player, le));
        if (hit == null || !(hit.getEntity() instanceof LivingEntity target)) {
            BoltEffects.draw(level, player.getRandom(), origin, limit, true);
            return;
        }
        Vec3 impact = target.position().add(0.0D, target.getBbHeight() * 0.5D, 0.0D);
        BoltEffects.draw(level, player.getRandom(), origin, impact, true);
        target.invulnerableTime = 0;
        if (target.hurt(com.valorcns.util.BasicAttack.instant(level, player, origin), damage)) { // basic attack: triggers Valor Items
            level.playSound(null, target.getX(), target.getY(), target.getZ(),
                    ModSounds.LIGHTNING_PROJECTILE_HIT.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            ThunderstepSkill.addStack(player);
            onBasicHit(player, target);
        }
    }

    /** A bolt of the basic attack hit {@code hit}: +1 thunder mark (2 in total) and the chain lightning. */
    public static void onBasicHit(ServerPlayer shooter, LivingEntity hit) {
        Form form = FORMS.get(shooter.getUUID());
        if (form == null || form.end <= shooter.level().getGameTime() || !(shooter.level() instanceof ServerLevel level)) {
            return;
        }
        ThunderstepSkill.addStacks(shooter, 1);

        // Chain: hops one target at a time (3 ticks per hop), 5 blocks per hop, 5 targets in all
        float damage = (float) (BOUNCE_DAMAGE[form.level - 1] + FistUtil.getMagicDamage(shooter) * BOUNCE_MAGIC_SCALE);
        DamageSource source = com.valorcns.util.SkillDamage.magic(shooter);
        com.valorcns.util.ChainLightning.start(level, hit, Set.of(), 4,
                e -> FistUtil.isValidTarget(shooter, e),
                next -> {
                    next.invulnerableTime = 0;
                    next.hurt(source, damage);
                    level.playSound(null, next.getX(), next.getY(), next.getZ(),
                            ModSounds.LIGHTNING_PROJECTILE_HIT.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
                },
                (a, b) -> BoltEffects.draw(level, shooter.getRandom(), a, b, false));
    }

    /** The empowered attack hit: +1 thunder mark more while transformed (it gives 2 like a basic attack). */
    public static void onEmpoweredHit(ServerPlayer shooter) {
        if (isTransformed(shooter)) {
            ThunderstepSkill.addStacks(shooter, 1);
        }
    }

    /**
     * Sideways offsets (blocks) of the bolts of one wave of the empowered attack: 1 bolt, then 2, then 3 while transformed
     * (each keeps its own 4x4 area, side by side without overlapping); otherwise 1 bolt per wave.
     */
    public static double[] waveOffsets(ServerPlayer player, int wave) {
        if (!isTransformed(player)) {
            return new double[]{0.0D};
        }
        return switch (wave) {
            case 0 -> new double[]{0.0D};
            case 1 -> new double[]{-2.0D, 2.0D};
            default -> new double[]{-4.0D, 0.0D, 4.0D};
        };
    }

    // ---------------------------------------------------------------- upgrade

    public static void tryUpgrade(ServerPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof ThunderLordFistItem)) {
            return;
        }
        int level = getLevel(stack);
        if (level >= MAX_LEVEL) {
            player.displayClientMessage(Component.translatable("message.valor_cns.gathering_thunder.max"), true);
            return;
        }
        int cost = ThunderstepSkill.UPGRADE_COST_LEVELS;
        if (!player.isCreative() && player.experienceLevel < cost) {
            player.displayClientMessage(Component.translatable("message.valor_cns.gathering_thunder.need_xp", cost), true);
            return;
        }
        if (!player.isCreative()) {
            player.giveExperienceLevels(-cost);
        }
        stack.getOrCreateTag().putInt(TAG_LEVEL, level + 1);
        player.displayClientMessage(Component.translatable("message.valor_cns.gathering_thunder.upgraded", level + 1), true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
        ThunderstepSkill.sync(player);
    }

    // ---------------------------------------------------------------- events

    /** No fall damage during the sequence and right after the landing. */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            long landed = LANDED_AT.getOrDefault(player.getUUID(), -1000L);
            if (isCasting(player) || player.level().getGameTime() - landed <= FALL_GRACE_TICKS) {
                event.setCanceled(true);
            }
        }
    }

    static void clear() {
        CASTS.clear();
        FORMS.clear();
        COOLDOWN_END.clear();
        LANDED_AT.clear();
        SHOCKS.clear();
    }

    static void forget(UUID id) {
        CASTS.remove(id);
        FORMS.remove(id);
        COOLDOWN_END.remove(id);
        LANDED_AT.remove(id);
        SHOCKS.remove(id);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        clear();
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CASTS.remove(event.getEntity().getUUID());
        FORMS.remove(event.getEntity().getUUID());
    }
}
