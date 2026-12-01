package com.example.examplemod.entity;

import com.example.examplemod.init.ModEntities;
import com.example.examplemod.init.ModEffects;
import com.example.examplemod.init.ModParticles;
import com.example.examplemod.init.ModSounds;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import javax.annotation.Nullable;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Maloch: a melee boss.
 * - 1500 HP, 150 armor, 120 magic armor (valor_items:magic_armor), 30 attack damage, same speed as the Bolt Baron.
 * - Basic attack: melee swing, reach 7 blocks, 1.5 times slower than the Bolt Baron's basic attack.
 * - Ultimate (40s cooldown, animation 2.625s): immune to all damage and effects until it lands at ~1.63s. It winds up,
 *   leaps at 0.5s (the target's position is locked, max 40 blocks away, a warning ring shows the domain's size),
 *   flies there through the blocks and dives straight down onto the ground. There it creates a 16 block domain (6s)
 *   that launches the enemies in it up and, once per enemy, hurts (3), slows (Slowness III 2s) and heals the boss 8%
 *   (max 5). It may walk again at ~1.88s and at ~2.08s does a 360 degree slash 13 (+280% attack) like the demon cleave.
 *   Cast after a demon cleave when the demon state is off.
 * - Skill "sweep": a slash that hits everything in the HALF circle (12 blocks) in front of it, 140 (+300% attack) damage,
 *   5s cooldown. If the slash hits at least one target, the boss enters the DEMON STATE for 8 seconds: an icon shows
 *   above its head, every damage it deals is true damage (valor_items:true_damage) and every basic attack it lands
 *   heals it for 2% of its max health (the skills do not). A sweep cast while ALREADY in the demon state also heals it for 8% of its max health per
 *   target hit (max 5 targets = 40%), on top of the 2%.
 */
public class MalochEntity extends Monster implements GeoEntity {
    private static final Logger LOGGER = LogUtils.getLogger();

    // ------------------------------------------------------------------ stats
    public static final double MAX_HEALTH = 1500.0D;
    public static final double ARMOR = 150.0D;
    public static final double MAGIC_ARMOR = 120.0D; // valor_items:magic_armor
    public static final double ATTACK_DAMAGE = 60.0D;
    public static final double MOVEMENT_SPEED = 0.42D; // same as the Bolt Baron

    private static final ResourceLocation MAGIC_SHIELD_ID = new ResourceLocation("valor_items", "magic_armor");
    private static final ResourceLocation TRUE_DAMAGE_ID = new ResourceLocation("valor_items", "true_damage");

    // ------------------------------------------------------------------ basic attack
    private static final double BASIC_SLASH_DISTANCE = 0.0D; // blocks in front of the boss (0 = on the boss)
    private static final double BASIC_SLASH_HEIGHT = 3.25D; // blocks above the feet (centre of the slash)
    private static final double BASIC_SIDE_SLASH_HEIGHT = 2.1D; // the flat side slashes
    private static final double BASIC_SLASH_HALF_SIZE = 8.05D; // 1.15 x the original size (7)
    private static final double BASIC_RANGE = 7.0D; // melee reach, in blocks
    /** The swing still connects if the target stepped back a little during the wind-up. */
    private static final double BASIC_HIT_LEEWAY = 1.5D;
    /**
     * Ticks between the start of two basic attacks. The Bolt Baron attacks every 18 ticks (12 ticks of animation +
     * a 6 ticks step), Maloch is 1.5 times slower: 18 * 1.5 = 27 ticks (1.35s).
     */
    private static final int BASIC_COOLDOWN_TICKS = 27;

    // The "attack" controller blends in for 2 ticks, then the animation runs (attack_1/2/3 last 1.0s = 20 ticks: the
    // swing connects at ~0.5s and the arm goes back to the idle pose until 1.0s, nothing may cut it before)
    private static final int ATTACK_BLEND_TICKS = 2;
    private static final int BASIC_ANIM_TICKS = ATTACK_BLEND_TICKS + 20;
    /** The swing connects at 0.45s of the animation (arm and sword come down between 0.25s and 0.5s). */
    private static final int BASIC_HIT_TICKS = ATTACK_BLEND_TICKS + 9;

    // ------------------------------------------------------------------ sweep skill
    private static final double SWEEP_RADIUS = 12.0D; // blocks, circle around the boss
    /** Targets this far above / below the boss are out of the slash. */
    private static final double SWEEP_HEIGHT = 5.0D;
    private static final int SWEEP_COOLDOWN_TICKS = 100; // 5s
    private static final double SWEEP_BASE_DAMAGE = 14.0D; // damage = 14 + 300% attack
    private static final double SWEEP_ATTACK_RATIO = 3.0D;
    private static final float SWEEP_DEMON_HEAL_PERCENT = 0.08F; // per target hit, when the sweep is cast in the demon state
    private static final int SWEEP_DEMON_HEAL_MAX_TARGETS = 5; // 5 x 8% = 40% max health
    private static final double SWEEP_SLASH_HEIGHT = 3.0D; // blocks above the feet: the height the boss slashes at
    /** In demons_cleave_*.png the arc's outer radius is 58 px of the 64 px half-size of a frame. */
    private static final double SWEEP_PARTICLE_ARC_RATIO = 58.0D / 64.0D;
    /** In ult_demons_cleave_*.png (full circle slash) the outer radius is ~57.8 px of the 64 px half-size of a frame. */
    private static final double ULT_PARTICLE_ARC_RATIO = 57.76D / 64.0D;
    /** Damage range of the ultimate's 360 degree slash, blocks (the domain stays ULTIMATE_RADIUS). */
    private static final double ULTIMATE_SLASH_RADIUS = 14.5D;
    /** Radius of the arc the ultimate slash particle draws, blocks. */
    private static final double ULT_PARTICLE_ARC_RADIUS = 14.0D;
    // sweep animation lasts 1.25s = 25 ticks; the sword comes round between 0.5s and 0.75s: the slash lands at 0.65s
    private static final int SWEEP_ANIM_TICKS = ATTACK_BLEND_TICKS + 25;
    private static final int SWEEP_HIT_TICKS = ATTACK_BLEND_TICKS + 13;
    private static final int SWEEP_AREA_TICKS = SWEEP_HIT_TICKS + 6; // until the demons_cleave slash (6 ticks) is over

    // ------------------------------------------------------------------ ultimate
    private static final double ULTIMATE_RADIUS = 16.0D; // blocks: the domain and the 360 degree slash
    private static final int ULTIMATE_COOLDOWN_TICKS = 800; // 40s
    // Timeline (ticks since the skill started, 2 ticks of animation blend included), following the "ultimate"
    // animation (2.625s): it winds up, leaps at 0.5s, is at the top from 1.0s to ~1.3s, dives and lands at ~1.63s, spins
    // from 2.0s
    private static final int ULTIMATE_LEAP_TICK = ATTACK_BLEND_TICKS + 10; // 0.5s: the target spot is locked, the boss flies there
    private static final int ULTIMATE_PEAK_TICK = ATTACK_BLEND_TICKS + 20; // 1.0s: above the spot, it stays there until ~1.3s, then straight down
    private static final int ULTIMATE_DOMAIN_TICK = ATTACK_BLEND_TICKS + 33; // ~1.63s: lands, immunity ends, the domain appears
    private static final int ULTIMATE_MOVE_TICK = ATTACK_BLEND_TICKS + 38; // ~1.88s: the boss may walk again (stood still 0.25s after landing)
    private static final int ULTIMATE_SLASH_TICK = ATTACK_BLEND_TICKS + 42; // ~2.08s: 360 degree slash (0.45s after landing, as before)
    private static final int ULTIMATE_ANIM_TICKS = ATTACK_BLEND_TICKS + 53; // 2.625s
    private static final double ULTIMATE_MAX_DISTANCE = 40.0D; // the farthest the boss can fly to
    private static final double ULTIMATE_SLASH_BASE_DAMAGE = 13.0D; // damage = 13 + 280% attack
    private static final double ULTIMATE_SLASH_ATTACK_RATIO = 2.8D;
    // The domain: first touch only = 3 damage + Slowness III for 2s + 8% heal (max 5 enemies), lasts 6s
    private static final int DOMAIN_TICKS = 120; // 6s
    private static final double DOMAIN_ARMOR_BONUS = 50.0D; // armor and magic armor gained while the domain is open
    private static final UUID DOMAIN_ARMOR_ID = UUID.fromString("5b0c7c3e-8d52-4c1a-9a4e-3f6d2a1e7b90");
    private static final UUID DOMAIN_MAGIC_ARMOR_ID = UUID.fromString("a1f4d6c2-37b8-4e59-b0d3-9c2e5f8a6d14");
    private static final double DOMAIN_HEIGHT_BELOW = 3.0D; // blocks under / above the domain's floor that still touch it
    private static final double DOMAIN_HEIGHT_ABOVE = 4.0D;
    private static final float DOMAIN_TOUCH_DAMAGE = 3.0F;
    private static final int DOMAIN_SLOW_TICKS = 40; // 2s
    private static final int DOMAIN_SLOW_AMPLIFIER = 2; // Slowness III
    private static final int DOMAIN_AIRBORNE_TICKS = 26; // Airborne effect: about 1.3s in the air (about 7 blocks high)

    // DEMON STATE, entered when a sweep hit something. While it lasts (8s) everything the boss deals is true damage
    // and every basic attack it lands heals it for 2% of its max health.
    public static final int DEMON_STATE_TICKS = 160; // 8s
    private static final float DEMON_STATE_HEAL_PERCENT = 0.02F;
    /** Synced to the clients: draws the demon state icon above the boss's head. */
    private static final EntityDataAccessor<Boolean> DATA_DEMON_STATE =
            SynchedEntityData.defineId(MalochEntity.class, EntityDataSerializers.BOOLEAN);
    /** Synced: ticks left of the demon state, for the custom boss bar. */
    private static final EntityDataAccessor<Integer> DATA_DEMON_TICKS =
            SynchedEntityData.defineId(MalochEntity.class, EntityDataSerializers.INT);

    // ------------------------------------------------------------------ animations
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ATTACK_1_ANIM = RawAnimation.begin().thenPlay("attack_1");
    private static final RawAnimation ATTACK_2_ANIM = RawAnimation.begin().thenPlay("attack_2");
    private static final RawAnimation ATTACK_3_ANIM = RawAnimation.begin().thenPlay("attack_3");
    private static final RawAnimation SWEEP_ANIM = RawAnimation.begin().thenPlay("sweep");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final RawAnimation ULTIMATE_ANIM = RawAnimation.begin().thenPlay("ultimate");

    private enum Action { NONE, BASIC, SWEEP }

    // ------------------------------------------------------------------ state
    private int basicCooldown = 0;
    private int sweepCooldown = 0;
    private int ultimateCooldown = 0;
    private int ultimateTicks = -1; // ticks since the ultimate started, -1 = not casting
    private Vec3 ultimateStart = Vec3.ZERO; // where the boss took off
    private Vec3 ultimateDest = Vec3.ZERO; // where it lands (and where the domain appears)
    private boolean ultimateAfterSweep = false; // the ultimate follows the demon cleave it started
    private Vec3 domainCenter = Vec3.ZERO;
    // The boss bar is drawn client-side by MalochBossBarOverlay (custom textures), no vanilla ServerBossEvent.
    private int domainTicks = 0;
    private final Set<UUID> domainTouched = new HashSet<>();
    private int domainHealed = 0;
    private int actionLock = 0; // ticks left of the attack animation: nothing else starts before it is over
    private int hitTimer = 0; // ticks until the current action lands
    private Action pendingAction = Action.NONE;
    private UUID pendingTarget = null;
    private int demonStateTicks = 0;
    private int lastBasicAnim = -1;
    private int chaseTimer = 0;
    private static final int REGEN_DELAY_TICKS = 160; // 8s
    private static final int REGEN_INTERVAL_TICKS = 10; // 0.5s
    private static final float REGEN_PERCENT = 0.02F;
    private int ticksSinceDamage = 0;
    private int ticksWithoutTarget = 0; // how long no target has been in range
    private int regenTimer = 0;

    public MalochEntity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired(); // a boss must not despawn
        // Magic armor: valor_items:magic_armor (only if the mod is loaded and gives the attribute to this entity)
        Attribute magicShield = ForgeRegistries.ATTRIBUTES.getValue(MAGIC_SHIELD_ID);
        if (magicShield != null) {
            AttributeInstance instance = this.getAttribute(magicShield);
            if (instance != null) {
                instance.setBaseValue(MAGIC_ARMOR);
            }
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        AttributeSupplier.Builder builder = Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.MOVEMENT_SPEED, MOVEMENT_SPEED)
                .add(Attributes.ATTACK_DAMAGE, ATTACK_DAMAGE)
                .add(Attributes.ARMOR, ARMOR)
                .add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D); // no knockback
        // Make sure the entity has the magic armor attribute, with its value
        Attribute magicShield = ForgeRegistries.ATTRIBUTES.getValue(MAGIC_SHIELD_ID);
        if (magicShield != null) {
            builder.add(magicShield, MAGIC_ARMOR);
        }
        return builder;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // Stroll only when idle without a target (the fight itself is driven by tick())
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.8D) {
            @Override
            public boolean canUse() {
                return MalochEntity.this.getTarget() == null && super.canUse();
            }
        });
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** The wings span 12 blocks: keep the model from being culled when the (narrow) hitbox leaves the screen. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(5.0D, 1.5D, 5.0D);
    }

    // ------------------------------------------------------------------ demon state
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_DEMON_STATE, false);
        this.entityData.define(DATA_DEMON_TICKS, 0);
    }

    /** Ticks left of the demon state (synced, readable on both sides). */
    public int getDemonStateTicks() {
        return this.entityData.get(DATA_DEMON_TICKS);
    }

    /** True while the boss is in the demon state (synced, readable on both sides). */
    public boolean isDemonState() {
        return this.entityData.get(DATA_DEMON_STATE);
    }

    /** Damage source of everything the boss deals: true damage in the demon state, normal damage otherwise. */
    private DamageSource createDamageSource() {
        if (this.demonStateTicks > 0) {
            Registry<DamageType> registry = this.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
            Optional<Holder.Reference<DamageType>> type =
                    registry.getHolder(ResourceKey.create(Registries.DAMAGE_TYPE, TRUE_DAMAGE_ID));
            if (type.isPresent()) {
                return new DamageSource(type.get(), this, this);
            }
            LOGGER.warn("Damage type {} not found (is valor_items loaded?): Maloch deals normal damage instead", TRUE_DAMAGE_ID);
        }
        return this.damageSources().mobAttack(this);
    }

    /** @param basicAttack only the basic attack heals 2% max health in the demon state (the skills have their own heals) */
    private boolean dealDamage(LivingEntity victim, float amount, boolean basicAttack) {
        victim.invulnerableTime = 0; // every hit of the boss must land
        boolean damaged = victim.hurt(this.createDamageSource(), amount);
        // Demon state: every basic attack heals the boss for 2% of its max health
        if (damaged && basicAttack && this.demonStateTicks > 0) {
            this.heal(this.getMaxHealth() * DEMON_STATE_HEAL_PERCENT);
        }
        return damaged;
    }

    // ------------------------------------------------------------------ AI
    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide() || !this.isAlive()) {
            return;
        }

        if (this.basicCooldown > 0) this.basicCooldown--;
        if (this.sweepCooldown > 0) this.sweepCooldown--;
        if (this.ultimateCooldown > 0) this.ultimateCooldown--;
        if (this.actionLock > 0) this.actionLock--;
        if (this.demonStateTicks > 0) this.demonStateTicks--;
        this.entityData.set(DATA_DEMON_STATE, this.demonStateTicks > 0);
        this.entityData.set(DATA_DEMON_TICKS, this.demonStateTicks);

        // The strike of the current action lands
        if (this.hitTimer > 0 && --this.hitTimer == 0) {
            this.resolveAction();
        }

        // Ultimate timeline and domain keep running whether there is a target or not
        if (this.level() instanceof ServerLevel serverLevel) {
            this.tickUltimate(serverLevel);
            this.tickDomain(serverLevel);
        }
        this.tickRegen();

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        double dist = this.distanceTo(target);

        // The attack animation is playing: stand still, keep facing the target until the strike lands
        if (this.actionLock > 0) {
            if (this.ultimateTicks >= ULTIMATE_MOVE_TICK) {
                // The ultimate lets the boss walk again from 1.5s (nothing else starts before the animation is over)
                if (dist > BASIC_RANGE && --this.chaseTimer <= 0) {
                    this.chaseTimer = 5;
                    this.getNavigation().moveTo(target, 1.0D);
                }
            } else {
                this.getNavigation().stop();
                // The demon cleave is locked on the direction it started in: no turning once the sword is up
                if (this.hitTimer > 0 && this.pendingAction != Action.SWEEP) {
                    this.faceTarget(target);
                }
            }
            return;
        }

        this.faceTarget(target);

        // Ultimate: when there is no demon state yet the boss cleaves first and the ultimate follows (hit or miss);
        // with the demon state already on (or no cleave available) it goes straight to the ultimate.
        if (this.ultimateCooldown <= 0 && (this.ultimateAfterSweep || dist <= ULTIMATE_RADIUS)) {
            this.getNavigation().stop();
            if (this.ultimateAfterSweep || this.demonStateTicks > 0 || this.sweepCooldown > 0 || dist > SWEEP_RADIUS) {
                this.startUltimate();
            } else {
                this.ultimateAfterSweep = true;
                this.startSweep();
            }
            return;
        }

        if (this.sweepCooldown <= 0 && dist <= SWEEP_RADIUS) {
            this.getNavigation().stop();
            this.startSweep();
        } else if (dist <= BASIC_RANGE) {
            this.getNavigation().stop();
            if (this.basicCooldown <= 0) {
                this.startBasicAttack(target);
            }
        } else if (--this.chaseTimer <= 0) {
            // Out of reach: run at the target (the path is refreshed every 5 ticks)
            this.chaseTimer = 5;
            this.getNavigation().moveTo(target, 1.0D);
        }
    }

    private void faceTarget(LivingEntity t) {
        double dx = t.getX() - this.getX();
        double dz = t.getZ() - this.getZ();
        if (dx * dx + dz * dz < 1.0E-4D) return;
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        this.setYRot(yaw);
        this.setYHeadRot(yaw);
        this.setYBodyRot(yaw);
    }

    private void startBasicAttack(LivingEntity target) {
        // attack_1 / attack_2 / attack_3 at random, never the same twice in a row
        int id = this.random.nextInt(3);
        if (id == this.lastBasicAnim) {
            id = (id + 1 + this.random.nextInt(2)) % 3;
        }
        this.lastBasicAnim = id;
        this.triggerAnim("attack", "attack_" + (id + 1));

        this.basicCooldown = BASIC_COOLDOWN_TICKS;
        this.actionLock = BASIC_ANIM_TICKS; // the next basic attack waits for the animation to end
        this.hitTimer = BASIC_HIT_TICKS;
        this.pendingAction = Action.BASIC;
        this.pendingTarget = target.getUUID();
        this.playSound(ModSounds.MALOCH_SLASH.get(), 1.5F, 1.0F); // the swing
    }

    private void startSweep() {
        this.triggerAnim("attack", "sweep");
        this.sweepCooldown = SWEEP_COOLDOWN_TICKS;
        this.actionLock = SWEEP_ANIM_TICKS;
        this.hitTimer = SWEEP_HIT_TICKS;
        this.pendingAction = Action.SWEEP;
        this.pendingTarget = null;
        this.playSound(ModSounds.MALOCH_DEMONS_CLEAVE.get(), 2.0F, 1.0F); // the skill starts

        // The half disc of the sweep area shows up as soon as the skill starts and stays until the slash is over.
        // count = 0: xSpeed = entity id (it follows the boss), ySpeed = lifetime (ticks), zSpeed = radius (blocks).
        if (this.level() instanceof ServerLevel level) {
            for (ServerPlayer viewer : level.players()) {
                if (viewer.distanceToSqr(this) <= 128.0D * 128.0D) {
                    level.sendParticles(viewer, ModParticles.DEMON_SHOCKWAVE_PARTICLE.get(), true,
                            this.getX(), this.getY(), this.getZ(), 0, this.getId(), SWEEP_AREA_TICKS, SWEEP_RADIUS, 1.0D);
                }
            }
        }
    }

    private void resolveAction() {
        Action action = this.pendingAction;
        this.pendingAction = Action.NONE;
        if (!(this.level() instanceof ServerLevel serverLevel) || !this.isAlive()) {
            return;
        }
        if (action == Action.BASIC) {
            this.resolveBasicAttack(serverLevel);
        } else if (action == Action.SWEEP) {
            this.resolveSweep(serverLevel);
        }
    }

    /** The swing lands on the target if it is still within reach (7 blocks, plus a small leeway). */
    private void resolveBasicAttack(ServerLevel level) {
        if (this.pendingTarget == null || !(level.getEntity(this.pendingTarget) instanceof LivingEntity target)
                || !target.isAlive() || !this.isValidEnemy(target)) {
            return;
        }
        this.sendBasicSlash(level, target); // the slash shows even if the target stepped away
        if (this.distanceTo(target) > BASIC_RANGE + BASIC_HIT_LEEWAY) {
            return; // it got away
        }
        this.dealDamage(target, (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE), true);
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                ModSounds.MALOCH_SLASH_HIT.get(), SoundSource.HOSTILE, 1.5F, 1.0F);
    }

    /** The slash of the basic attack: in front of the boss at chest height, facing the boss. */
    private void sendBasicSlash(ServerLevel level, LivingEntity target) {
        // The way the boss swings = the way its body (and so the animation) faces
        float yawDeg = this.yBodyRot;
        double yaw = Math.toRadians(yawDeg);
        double x = this.getX() - Math.sin(yaw) * BASIC_SLASH_DISTANCE;
        double z = this.getZ() + Math.cos(yaw) * BASIC_SLASH_DISTANCE;
        double y = this.getY() + (this.lastBasicAnim == 1 ? BASIC_SLASH_HEIGHT : BASIC_SIDE_SLASH_HEIGHT);
        // In the demon state the slash has its own texture (demonstate_slash), otherwise the usual one (maloch_slash)
        SimpleParticleType slash = this.demonStateTicks > 0
                ? ModParticles.DEMONSTATE_SLASH_PARTICLE.get() : ModParticles.MALOCH_SLASH_PARTICLE.get();
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(this) <= 128.0D * 128.0D) {
                level.sendParticles(viewer, slash, true, x, y, z, 0,
                        BASIC_SLASH_HALF_SIZE, yawDeg, (double) this.lastBasicAnim, 1.0D);
            }
        }
    }

    private void resolveSweep(ServerLevel level) {
        boolean hit = this.resolveSlash(level, SWEEP_RADIUS, true, SWEEP_BASE_DAMAGE, SWEEP_ATTACK_RATIO);
        if (hit) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.MALOCH_DEMONS_CLEAVE_HIT.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
        }

        // Visual: the demons_cleave half circle at the boss's slash height, as big as the sweep range.
        // (The half disc on the ground under it is spawned when the skill starts, see startSweep.)
        // count = 0: xSpeed carries the half-size of the frame (blocks), ySpeed the boss's yaw (degrees).
        this.sendCleave(level, SWEEP_RADIUS, this.getYRot());
    }

    /** One demons_cleave half circle at the boss's slash height, sized for the given range. */
    private void sendCleave(ServerLevel level, double range, float yaw) {
        this.sendCleave(level, ModParticles.DEMONS_CLEAVE_PARTICLE.get(), SWEEP_PARTICLE_ARC_RATIO, range, yaw);
    }

    private void sendCleave(ServerLevel level, SimpleParticleType particle, double arcRatio, double range, float yaw) {
        double halfSize = range / arcRatio;
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(this) <= 128.0D * 128.0D) {
                level.sendParticles(viewer, particle, true,
                        this.getX(), this.getY() + SWEEP_SLASH_HEIGHT, this.getZ(), 0, halfSize, yaw, 0.0D, 1.0D);
            }
        }
    }

    /**
     * A slash that hits every enemy in the circle (or only in the half circle in front of the boss). If it hits at
     * least one, the boss enters the demon state (8s). A slash cast while already in the demon state heals 8% max
     * health per target hit (max 5).
     */
    /** @return true if the slash hit at least one enemy */
    private boolean resolveSlash(ServerLevel level, double reach, boolean halfCircle, double baseDamage, double attackRatio) {
        float yaw = this.getYRot();
        double fx = -Mth.sin(yaw * Mth.DEG_TO_RAD); // facing direction on the ground
        double fz = Mth.cos(yaw * Mth.DEG_TO_RAD);
        AABB area = this.getBoundingBox().inflate(reach, SWEEP_HEIGHT, reach);
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, area, e -> {
            if (!this.isValidEnemy(e)) return false;
            double dx = e.getX() - this.getX();
            double dz = e.getZ() - this.getZ();
            if (dx * dx + dz * dz > reach * reach) return false; // circle on the ground
            return !halfCircle || dx * fx + dz * fz >= 0.0D; // the half in front of the boss, or all around
        });

        boolean wasInDemonState = this.demonStateTicks > 0; // the slash that opens the demon state does not heal
        float damage = (float) (baseDamage + this.getAttributeValue(Attributes.ATTACK_DAMAGE) * attackRatio);
        // The slash itself is dealt with the damage type the boss has right now; the demon state starts once it has landed
        int healedTargets = 0;
        for (LivingEntity victim : victims) {
            boolean damaged = this.dealDamage(victim, damage, false);
            if (damaged && wasInDemonState && healedTargets < SWEEP_DEMON_HEAL_MAX_TARGETS) {
                healedTargets++;
                this.heal(this.getMaxHealth() * SWEEP_DEMON_HEAL_PERCENT);
            }
        }
        if (!victims.isEmpty()) {
            this.demonStateTicks = DEMON_STATE_TICKS; // (re)starts the 8s
        }
        return !victims.isEmpty();
    }

    // ------------------------------------------------------------------ ultimate
    private void startUltimate() {
        this.triggerAnim("attack", "ultimate");
        this.ultimateCooldown = ULTIMATE_COOLDOWN_TICKS;
        this.ultimateAfterSweep = false;
        this.actionLock = ULTIMATE_ANIM_TICKS;
        this.hitTimer = 0;
        this.pendingAction = Action.NONE;
        this.pendingTarget = null;
        this.ultimateTicks = 0; // immune from now on, see isUltimateImmune()
        this.getNavigation().stop();
        // Immune to every effect too: remove the harmful ones the boss already has
        for (MobEffectInstance effect : new ArrayList<>(this.getActiveEffects())) {
            if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                this.removeEffect(effect.getEffect());
            }
        }
        this.playSound(ModSounds.MALOCH_ULTIMATE.get(), 4.0F, 1.0F); // the ultimate starts
    }

    /** Invulnerable to all damage and effects from the start of the ultimate until the domain appears (1s). */
    private boolean isUltimateImmune() {
        return this.ultimateTicks >= 0 && this.ultimateTicks < ULTIMATE_DOMAIN_TICK;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        // Immune to fire (and lava) all the time, to everything during the first second of the ultimate
        return this.isUltimateImmune() || source.is(DamageTypeTags.IS_FIRE) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    /** Immune to knockback (on top of the knockback resistance attribute, in case a hit ignores it). */
    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !this.isUltimateImmune() && super.canBeAffected(effect);
    }

    private void tickUltimate(ServerLevel level) {
        if (this.ultimateTicks < 0) return;
        this.ultimateTicks++;
        if (this.ultimateTicks == ULTIMATE_LEAP_TICK) {
            // The spot is locked now: the target's position (at most 40 blocks away), always down to the ground
            this.ultimateStart = this.position();
            this.ultimateDest = this.computeUltimateDestination(level);
            this.noPhysics = true; // flies through everything
            this.setNoGravity(true);
            this.spawnTakeoffDust(level);
            for (ServerPlayer viewer : level.players()) {
                if (viewer.distanceToSqr(this) <= 128.0D * 128.0D || viewer.distanceToSqr(this.ultimateDest.x,
                        this.ultimateDest.y, this.ultimateDest.z) <= 128.0D * 128.0D) {
                    // Warning: the ultimate_area disc grows to the size of the domain over the time left before
                    // landing, then disappears: count = 0, xSpeed = radius, ySpeed = lifetime (ticks)
                    level.sendParticles(viewer, ModParticles.ULTIMATE_WARNING_AREA_PARTICLE.get(), true,
                            this.ultimateDest.x, this.ultimateDest.y, this.ultimateDest.z, 0, ULTIMATE_RADIUS,
                            ULTIMATE_DOMAIN_TICK - ULTIMATE_LEAP_TICK, 0.0D, 1.0D);
                }
            }
        }
        if (this.ultimateTicks > ULTIMATE_LEAP_TICK && this.ultimateTicks < ULTIMATE_DOMAIN_TICK) {
            // Flight to the spot until the peak, then it stays above it and the animation dives straight down
            double progress = Mth.clamp((double) (this.ultimateTicks - ULTIMATE_LEAP_TICK)
                    / (ULTIMATE_PEAK_TICK - ULTIMATE_LEAP_TICK), 0.0D, 1.0D);
            Vec3 p = this.ultimateStart.lerp(this.ultimateDest, progress);
            this.setPos(p.x, p.y, p.z);
            this.setDeltaMovement(Vec3.ZERO);
            this.fallDistance = 0.0F;
        }
        if (this.ultimateTicks == ULTIMATE_DOMAIN_TICK) {
            // Lands on the ground whatever was in the way
            this.setPos(this.ultimateDest.x, this.ultimateDest.y, this.ultimateDest.z);
            this.setDeltaMovement(Vec3.ZERO);
            this.noPhysics = false;
            this.setNoGravity(false);
            this.fallDistance = 0.0F;
            for (int i = 0; i < 12 && !level.noCollision(this); i++) {
                this.setPos(this.getX(), this.getY() + 1.0D, this.getZ()); // pushed out of the blocks it landed in
            }
            this.createDomain(level);
        }
        if (this.ultimateTicks == ULTIMATE_SLASH_TICK) {
            this.resolveUltimateSlash(level);
        }
        if (this.ultimateTicks >= ULTIMATE_ANIM_TICKS) {
            this.ultimateTicks = -1;
        }
    }

    /** The target's position (limited to 40 blocks from the boss), put on the ground below it. */
    private Vec3 computeUltimateDestination(ServerLevel level) {
        Vec3 from = this.position();
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            return from;
        }
        double x = target.getX();
        double z = target.getZ();
        double dx = x - from.x;
        double dz = z - from.z;
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d > ULTIMATE_MAX_DISTANCE) {
            x = from.x + dx / d * ULTIMATE_MAX_DISTANCE;
            z = from.z + dz / d * ULTIMATE_MAX_DISTANCE;
        }
        double startY = Math.max(from.y, target.getY()) + 0.5D;
        BlockHitResult ground = level.clip(new ClipContext(new Vec3(x, startY, z), new Vec3(x, startY - 64.0D, z),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        double y = ground.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? target.getY() : ground.getLocation().y;
        return new Vec3(x, y, z);
    }

    /** 360 degree slash: same as the demon cleave but all around the boss, range of the ultimate. */
    private void resolveUltimateSlash(ServerLevel level) {
        boolean hit = this.resolveSlash(level, ULTIMATE_SLASH_RADIUS, false, ULTIMATE_SLASH_BASE_DAMAGE, ULTIMATE_SLASH_ATTACK_RATIO);
        if (hit) {
            // Same sound as the demon cleave when it hits (once, whatever the number of targets)
            level.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.MALOCH_DEMONS_CLEAVE_HIT.get(), SoundSource.HOSTILE, 2.0F, 1.0F);
        }
        // One full circle slash (ult_demons_cleave), sweeping clockwise seen from above
        this.sendCleave(level, ModParticles.ULT_DEMONS_CLEAVE_PARTICLE.get(), ULT_PARTICLE_ARC_RATIO,
                ULT_PARTICLE_ARC_RADIUS, this.getYRot());
    }

    /** The domain: launches every enemy in it, then hurts / slows / heals the boss once per enemy that touches it. */
    private void createDomain(ServerLevel level) {
        this.domainCenter = this.position();
        this.domainTicks = DOMAIN_TICKS;
        this.domainTouched.clear();
        this.domainHealed = 0;
        this.setDomainArmor(true);

        // Full disc on the ground (maloch_ultimate_area), fixed where the boss landed: count = 0, xSpeed = yaw in
        // degrees (the way the top of the picture points), ySpeed = lifetime, zSpeed = radius
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(this) <= 128.0D * 128.0D) {
                level.sendParticles(viewer, ModParticles.MALOCH_ULTIMATE_AREA_PARTICLE.get(), true,
                        this.domainCenter.x, this.domainCenter.y, this.domainCenter.z, 0, this.getYRot(), DOMAIN_TICKS,
                        ULTIMATE_RADIUS, 1.0D);
            }
        }

        for (LivingEntity enemy : this.domainEnemies(level, false)) {
            this.touchDomain(enemy);
            if (enemy.isAlive()) {
                // Airborne: launched up in the air, helpless until they come back down
                enemy.addEffect(new MobEffectInstance(ModEffects.AIRBORNE.get(), DOMAIN_AIRBORNE_TICKS, 0, false, false,
                        true));
            }
        }
    }

    private void tickDomain(ServerLevel level) {
        if (this.domainTicks <= 0) return;
        this.domainTicks--;
        if (this.domainTicks <= 0) {
            this.setDomainArmor(false); // the domain is over: the bonus armor goes away
        }
        for (LivingEntity enemy : this.domainEnemies(level, true)) {
            this.touchDomain(enemy);
        }
    }

    /** +50 armor and +50 magic armor (valor_items:magic_armor) while the domain is open, removed when it closes. */
    private void setDomainArmor(boolean on) {
        this.setBonus(Attributes.ARMOR, DOMAIN_ARMOR_ID, "Maloch domain armor", on);
        Attribute magicShield = ForgeRegistries.ATTRIBUTES.getValue(MAGIC_SHIELD_ID);
        if (magicShield != null) {
            this.setBonus(magicShield, DOMAIN_MAGIC_ARMOR_ID, "Maloch domain magic armor", on);
        }
    }

    private void setBonus(Attribute attribute, UUID id, String name, boolean on) {
        AttributeInstance instance = this.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        if (on) {
            instance.addTransientModifier(new AttributeModifier(id, name, DOMAIN_ARMOR_BONUS,
                    AttributeModifier.Operation.ADDITION));
        }
    }

    /** Enemies standing in the domain (circle on the ground), optionally only the ones that have not touched it yet. */
    private List<LivingEntity> domainEnemies(ServerLevel level, boolean onlyNew) {
        double r = ULTIMATE_RADIUS;
        Vec3 c = this.domainCenter;
        AABB area = new AABB(c.x - r, c.y - DOMAIN_HEIGHT_BELOW, c.z - r, c.x + r, c.y + DOMAIN_HEIGHT_ABOVE, c.z + r);
        return level.getEntitiesOfClass(LivingEntity.class, area, e -> {
            if (!this.isValidEnemy(e)) return false;
            if (onlyNew && this.domainTouched.contains(e.getUUID())) return false;
            double dx = e.getX() - c.x;
            double dz = e.getZ() - c.z;
            return dx * dx + dz * dz <= r * r;
        });
    }

    /** First touch of the domain: 3 damage (true damage in the demon state), Slowness III for 2s, heals the boss 8%. */
    private void touchDomain(LivingEntity enemy) {
        if (!this.domainTouched.add(enemy.getUUID())) return;
        boolean damaged = this.dealDamage(enemy, DOMAIN_TOUCH_DAMAGE, false);
        enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, DOMAIN_SLOW_TICKS, DOMAIN_SLOW_AMPLIFIER,
                false, false, true) /* no smoke particles, the icon stays */);
        if (damaged && this.domainHealed < SWEEP_DEMON_HEAL_MAX_TARGETS) {
            this.domainHealed++;
            this.heal(this.getMaxHealth() * SWEEP_DEMON_HEAL_PERCENT);
        }
    }

    /**
     * Dust thrown outwards from the boss when it leaves the ground, like the Bolt Baron shockwave dust: 24 puffs, each
     * one a random one of the 3 dust sizes (#fcca74 at 50% opacity, see DomainDustParticle). Sent to every player
     * within 128 blocks; count = 0 so the offsets are the velocity of the puff.
     */
    private void spawnTakeoffDust(ServerLevel level) {
        for (int i = 0; i < 24; i++) {
            double a = (i + this.random.nextDouble()) / 24.0D * (Math.PI * 2.0D);
            double speed = 0.5D + this.random.nextDouble() * 0.5D;
            var dust = switch (this.random.nextInt(3)) {
                case 0 -> ModParticles.DOMAIN_DUST_PARTICLE.get();
                case 1 -> ModParticles.DOMAIN_DUST_MEDIUM_PARTICLE.get();
                default -> ModParticles.DOMAIN_DUST_SMALL_PARTICLE.get();
            };
            for (ServerPlayer viewer : level.players()) {
                if (viewer.distanceToSqr(this) <= 128.0D * 128.0D) {
                    level.sendParticles(viewer, dust, true, this.getX(), this.getY() + 0.2D, this.getZ(), 0,
                            Math.cos(a), 0.05D, Math.sin(a), speed);
                }
            }
        }
    }

    /**
     * Out-of-combat regeneration, like the Bolt Baron: once the boss has gone 8s without taking damage AND 8s without
     * any target in range, it heals 2% of its max health every 0.5s.
     */
    private void tickRegen() {
        if (this.ticksSinceDamage < REGEN_DELAY_TICKS) {
            this.ticksSinceDamage++;
        }
        if (this.hasTargetInRange()) {
            this.ticksWithoutTarget = 0; // a target is around: the 8s restart
        } else if (this.ticksWithoutTarget < REGEN_DELAY_TICKS) {
            this.ticksWithoutTarget++;
        }
        boolean canRegen = this.ticksSinceDamage >= REGEN_DELAY_TICKS && this.ticksWithoutTarget >= REGEN_DELAY_TICKS;
        if (!canRegen) {
            this.regenTimer = 0;
        } else if (this.getHealth() < this.getMaxHealth()) {
            if (++this.regenTimer >= REGEN_INTERVAL_TICKS) {
                this.regenTimer = 0;
                this.heal(this.getMaxHealth() * REGEN_PERCENT);
            }
        }
    }

    private boolean hasTargetInRange() {
        double range = this.getAttributeValue(Attributes.FOLLOW_RANGE);
        LivingEntity current = this.getTarget();
        if (current != null && current.isAlive() && this.distanceToSqr(current) <= range * range) {
            return true;
        }
        return this.level().getNearestPlayer(this.getX(), this.getY(), this.getZ(), range,
                e -> e instanceof Player p && p.isAlive() && !p.isCreative() && !p.isSpectator()) != null;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean damaged = super.hurt(source, amount);
        if (damaged) {
            // Real damage taken: stop regenerating and restart the 8s timer
            this.ticksSinceDamage = 0;
            this.regenTimer = 0;
        }
        return damaged;
    }

    private boolean isValidEnemy(LivingEntity e) {
        if (e == this || !e.isAlive() || e instanceof MalochEntity) return false;
        return !(e instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    // ------------------------------------------------------------------ save data
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("DemonStateTicks", this.demonStateTicks);
        tag.putInt("SweepCooldown", this.sweepCooldown);
        tag.putInt("UltimateCooldown", this.ultimateCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.demonStateTicks = tag.getInt("DemonStateTicks");
        this.sweepCooldown = tag.getInt("SweepCooldown");
        this.ultimateCooldown = tag.getInt("UltimateCooldown");
    }

    // ------------------------------------------------------------------ GeckoLib
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Walk / idle
        controllers.add(new AnimationController<>(this, "movement", 5, state -> {
            if (state.isMoving()) {
                return state.setAndContinue(WALK_ANIM);
            }
            return state.setAndContinue(IDLE_ANIM);
        }));
        // Attacks (triggered by the server)
        controllers.add(new AnimationController<>(this, "attack", ATTACK_BLEND_TICKS, state -> PlayState.STOP)
                .triggerableAnim("attack_1", ATTACK_1_ANIM)
                .triggerableAnim("attack_2", ATTACK_2_ANIM)
                .triggerableAnim("attack_3", ATTACK_3_ANIM)
                .triggerableAnim("sweep", SWEEP_ANIM)
                .triggerableAnim("ultimate", ULTIMATE_ANIM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
