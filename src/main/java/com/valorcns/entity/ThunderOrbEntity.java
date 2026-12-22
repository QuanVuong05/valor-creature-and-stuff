package com.valorcns.entity;

import com.valorcns.init.ModSounds;
import com.valorcns.init.ModEntities;
import com.valorcns.init.ModParticles;
import com.valorcns.util.FistUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ThunderOrbEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Boolean> IS_EXPLODING =
            SynchedEntityData.defineId(ThunderOrbEntity.class, EntityDataSerializers.BOOLEAN);
    /** Player orb only: the orb has stopped (enemy hit, wall or max range) and waits for its detonation. */
    private static final EntityDataAccessor<Boolean> PLAYER_ORB =
            SynchedEntityData.defineId(ThunderOrbEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> STOPPED =
            SynchedEntityData.defineId(ThunderOrbEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> HALTED =
            SynchedEntityData.defineId(ThunderOrbEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final RawAnimation EXPLODE_ANIM = RawAnimation.begin().thenPlay("explode");
    private static final RawAnimation SPIN_ANIM = RawAnimation.begin().thenLoop("spin");
    private static final RawAnimation BLAST_NOW_ANIM = RawAnimation.begin().thenPlay("blast_now");
    private static final RawAnimation BLAST_END_ANIM = RawAnimation.begin().thenPlay("blast_end");

    private Vec3 startPos = Vec3.ZERO;
    private Vec3 shootDirection = Vec3.ZERO;
    private UUID ownerUUID = null;
    private float magicPower = 0.0F;
    private int explodeTicks = 0;
    /** Enemies caught on the orb's path: they ride along with it until it detonates at max range. */
    private final List<LivingEntity> carried = new ArrayList<>();
    private static final double MAX_DISTANCE = 14.0D;
    /** Flight range of this orb (14 for the boss, the shot's own range for a player's Thunder Blast). */
    private double maxDistance = MAX_DISTANCE;
    /** Thunder Blast of a player: stops at the first enemy / wall, detonates a moment later, knocks back. */
    private boolean playerOrb = false;
    private float playerDamage = 0.0F;
    /** A player's orb waits this long (0.2s) after it stops before it explodes. */
    private static final int PLAYER_BLAST_DELAY = 4;
    /** ... and is gone this many ticks after it stopped (the shrink at the end of the "blast_end" animation). */
    private static final int PLAYER_REMOVE_DELAY = 7;
    /** Scale of the explosion particle of a player's orb (the boss's is 1.0). */
    /** A caught enemy farther than this from the orb (stuck behind something) is let go. */
    private static final double CARRY_LET_GO = 3.0D;
    /** Duration of the Stunned effect given by the blast: 0.5s. */
    private static final int STUN_TICKS = 10;
    private static final double PLAYER_PARTICLE_SCALE = 0.75D;
    private int haltedAt = -1;
    private int explodedAt = -1;
    // The "explode" animation plays from the moment the orb is fired: it spins, the explosion lands at 0.54s,
    // it shrinks at 0.58s and is gone at 0.67s. The orb covers its full range in exactly 11 ticks (0.55s) so the
    // detonation (particle + sound + damage) lines up with that keyframe.
    private static final int FLIGHT_TICKS = 11;
    private static final double FLY_SPEED = MAX_DISTANCE / FLIGHT_TICKS;
    private static final int REMOVE_TICK = 14; // after scale reaches 0 at 0.667s (13.3 ticks)

    public ThunderOrbEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = false;
        this.setNoGravity(true);
    }

    public ThunderOrbEntity(Level level, LivingEntity owner, Vec3 direction, float magicPower) {
        this(ModEntities.THUNDER_ORB.get(), level);
        this.ownerUUID = owner.getUUID();
        this.magicPower = magicPower;
        this.shootDirection = direction.normalize();
        this.setPos(owner.getX(), owner.getY() + owner.getEyeHeight() * 0.7D, owner.getZ());
        this.startPos = this.position();
        this.setDeltaMovement(this.shootDirection.scale(FLY_SPEED));
    }

    /** Thunder Blast of a player: flies {@code range} blocks along {@code direction}, then explodes for {@code damage}. */
    public static ThunderOrbEntity forPlayer(Level level, LivingEntity owner, Vec3 direction, float damage, double range) {
        ThunderOrbEntity orb = new ThunderOrbEntity(level, owner, direction, 0.0F);
        orb.playerOrb = true;
        orb.entityData.set(PLAYER_ORB, true);
        orb.playerDamage = damage;
        orb.maxDistance = range;
        return orb;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(IS_EXPLODING, false);
        this.entityData.define(HALTED, false);
        this.entityData.define(STOPPED, false);
        this.entityData.define(PLAYER_ORB, false);
    }

    public boolean isPlayerOrb() {
        return this.entityData.get(PLAYER_ORB);
    }

    /** Player orb: it no longer moves (wall or max range). */
    public boolean isStopped() {
        return this.entityData.get(STOPPED);
    }

    /** Player orb: the 0.2s countdown to the blast is running (set when it touches an enemy, a wall or its max range). */
    public boolean isHalted() {
        return this.entityData.get(HALTED);
    }

    public boolean isExploding() {
        return this.entityData.get(IS_EXPLODING);
    }

    public void setExploding(boolean exploding) {
        this.entityData.set(IS_EXPLODING, exploding);
    }

    @Override
    public void tick() {
        super.tick();

        if (this.isExploding()) {
            this.setDeltaMovement(Vec3.ZERO);
            this.explodeTicks++;
            // Removed once the animation has finished shrinking the orb (client and server alike)
            if (this.isPlayerOrb()) {
                // Gone once the shrink of the animation is over: 0.15s after an immediate blast, else 0.35s after the contact
                int removeAt = this.isStopped() ? this.explodedAt + 3 : this.haltedAt + PLAYER_REMOVE_DELAY;
                if (!this.level().isClientSide() && this.tickCount >= removeAt) {
                    this.discard();
                }
            } else if (this.tickCount >= REMOVE_TICK) {
                this.discard();
            }
            return;
        }

        // Initialize startPos if empty
        if (this.startPos.equals(Vec3.ZERO)) {
            this.startPos = this.position();
        }

        if (this.level().isClientSide()) {
            // A plain Entity is not interpolated by the client, so without this the orb would only jump to each
            // position packet (stutter at this speed). Like vanilla projectiles, the client advances it by its
            // velocity every tick (received with the spawn packet); the server's position packets just correct it.
            Vec3 motion = this.getDeltaMovement();
            if (this.isStopped()) {
                return; // stopped: wait for the detonation where the server put it
            }
            this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
            this.spawnTrailLine(motion);
            return;
        }

        if (this.playerOrb) {
            this.tickPlayerOrb();
            return;
        }

        double traveled = this.position().distanceTo(this.startPos);
        double step = Math.min(FLY_SPEED, this.maxDistance - traveled);

        // Stop at terrain
        Vec3 from = this.position();
        Vec3 to = from.add(this.shootDirection.scale(step + 0.4D));
        BlockHitResult blockHit = this.level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() != HitResult.Type.MISS) {
            Vec3 stop = blockHit.getLocation().subtract(this.shootDirection.scale(0.4D));
            this.setPos(stop.x, stop.y, stop.z);
            this.dragCarriedAlong();
            this.detonate();
            return;
        }

        // Fly forward with constant velocity, no gravity
        Vec3 next = from.add(this.shootDirection.scale(step));
        this.setPos(next.x, next.y, next.z);
        this.setDeltaMovement(this.shootDirection.scale(FLY_SPEED));

        // Grab every enemy the orb touches along the way and carry them with it
        List<LivingEntity> nearby = this.level().getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(1.0D), this::isEnemy);
        for (LivingEntity e : nearby) {
            if (!this.carried.contains(e)) {
                this.carried.add(e);
            }
        }
        this.dragCarriedAlong();

        // Reached max range (14 blocks): explode
        if (traveled + step >= this.maxDistance - 1.0E-3D) {
            this.detonate();
        }
    }

    /**
     * Thunder Blast: flies along the look direction. When it touches an enemy it flies on for 0.2s (carrying the enemies
     * it touched) and then explodes; at a wall or at its max range it stops and explodes 0.2s later.
     */
    private void tickPlayerOrb() {
        if (!this.isStopped()) {
            double traveled = this.position().distanceTo(this.startPos);
            double step = Math.min(FLY_SPEED, this.maxDistance - traveled);
            Vec3 from = this.position();
            Vec3 to = from.add(this.shootDirection.scale(step + 0.4D));
            BlockHitResult blockHit = this.level().clip(new ClipContext(from, to,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (blockHit.getType() != HitResult.Type.MISS) {
                Vec3 stop = blockHit.getLocation().subtract(this.shootDirection.scale(0.4D));
                this.setPos(stop.x, stop.y, stop.z);
                this.stopMoving(); // a wall: blasts right away, like the boss's orb
            } else {
                Vec3 next = from.add(this.shootDirection.scale(step));
                this.setPos(next.x, next.y, next.z);
                this.setDeltaMovement(this.shootDirection.scale(FLY_SPEED));
                LivingEntity owner = this.getOwner();
                // Everything the orb swept over this tick (from where it was to where it is, plus a margin), so an
                // enemy standing right next to the caster is caught as well
                AABB swept = this.getBoundingBox().minmax(this.getBoundingBox().move(from.subtract(next))).inflate(0.5D);
                List<LivingEntity> touched = this.level().getEntitiesOfClass(LivingEntity.class, swept,
                        t -> FistUtil.isValidTarget(owner, t));
                for (LivingEntity e : touched) {
                    if (!this.carried.contains(e)) {
                        this.carried.add(e);
                    }
                }
                // Touching an enemy starts the 0.2s countdown: the orb keeps flying (carrying it) and blasts when it ends.
                // Max range: blasts right away
                if (!touched.isEmpty()) {
                    this.arm();
                }
                if (traveled + step >= this.maxDistance - 1.0E-3D) {
                    this.stopMoving();
                }
            }
        }
        if (!this.isStopped()) {
            this.carryAlong(); // the caught enemies are taken along by the orb
        }
        if (this.isStopped() || (this.isHalted() && this.tickCount >= this.haltedAt + PLAYER_BLAST_DELAY)) {
            this.detonate();
        }
    }

    /** Starts the 0.2s countdown to the blast (once). */
    private void arm() {
        if (!this.isHalted()) {
            this.entityData.set(HALTED, true);
            this.haltedAt = this.tickCount;
        }
    }

    /** The orb stops flying (wall / max range): it blasts at once. */
    private void stopMoving() {
        this.entityData.set(STOPPED, true);
        this.setDeltaMovement(Vec3.ZERO);
    }

    /**
     * The enemies the orb caught move along with it: they get the orb's velocity every tick (so their own movement,
     * collisions and the client's interpolation make it look natural, no teleport) and keep their place relative to the
     * orb: nobody is pulled to its centre. One that is blocked and left behind lets go.
     */
    private void carryAlong() {
        Vec3 velocity = this.shootDirection.scale(FLY_SPEED);
        this.carried.removeIf(e -> !e.isAlive() || e.isRemoved() || e.distanceToSqr(this) > CARRY_LET_GO * CARRY_LET_GO);
        for (LivingEntity e : this.carried) {
            e.setDeltaMovement(velocity);
            e.fallDistance = 0.0F;
            e.hurtMarked = true;
        }
    }

    // Trail: exactly 5 streaks (3 cyan #61edff + 2 dark blue #1e92c0) left behind during the flight, one every 2 ticks.
    // Client side, so they sit exactly on the orb's smooth path.
    private static final int TRAIL_CYAN_LINES = 3;
    private static final int TRAIL_BLUE_LINES = 2;
    private static final int TRAIL_INTERVAL_TICKS = 2;
    private static final double TRAIL_SPREAD = 0.6D; // how far from the orb's path (sideways) a streak can be
    private int trailSpawned = 0;
    private int trailBlueMask = -1; // which of the 5 streaks are dark blue (random)

    private void spawnTrailLine(Vec3 motion) {
        int total = TRAIL_CYAN_LINES + TRAIL_BLUE_LINES;
        if (this.trailSpawned >= total || motion.lengthSqr() < 1.0E-6D) return;
        if (this.tickCount < 1 + this.trailSpawned * TRAIL_INTERVAL_TICKS) return; // next streak is not due yet

        if (this.trailBlueMask < 0) {
            this.trailBlueMask = 0;
            while (Integer.bitCount(this.trailBlueMask) < TRAIL_BLUE_LINES) {
                this.trailBlueMask |= 1 << this.random.nextInt(total);
            }
        }
        boolean blue = ((this.trailBlueMask >> this.trailSpawned) & 1) != 0;
        this.trailSpawned++;

        Vec3 dir = motion.normalize();
        // Random spot next to the orb's path: random offset with the part along the flight direction removed
        double ox = (this.random.nextDouble() * 2.0D - 1.0D) * TRAIL_SPREAD;
        double oy = (this.random.nextDouble() * 2.0D - 1.0D) * TRAIL_SPREAD;
        double oz = (this.random.nextDouble() * 2.0D - 1.0D) * TRAIL_SPREAD;
        double along = ox * dir.x + oy * dir.y + oz * dir.z;
        ox -= along * dir.x;
        oy -= along * dir.y;
        oz -= along * dir.z;

        SimpleParticleType line = blue ? ModParticles.THUNDER_LINE_BLUE_PARTICLE.get()
                                       : ModParticles.THUNDER_LINE_CYAN_PARTICLE.get();
        // The speeds carry the streak's direction = the orb's flight direction. The particle trails behind this point.
        this.level().addParticle(line, this.getX() + ox, this.getY() + this.getBbHeight() * 0.5D + oy, this.getZ() + oz,
                dir.x, dir.y, dir.z);
    }

    private LivingEntity getOwner() {
        if (this.ownerUUID != null && this.level() instanceof ServerLevel sl) {
            Entity e = sl.getEntity(this.ownerUUID);
            if (e instanceof LivingEntity le) return le;
        }
        return null;
    }

    private boolean isEnemy(LivingEntity e) {
        if (!e.isAlive() || e instanceof BoltBaronEntity) return false;
        if (this.ownerUUID != null && e.getUUID().equals(this.ownerUUID)) return false;
        return !(e instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    /** Pull carried enemies to the orb's position so they end up exactly at the end of the skill's range. */
    private void dragCarriedAlong() {
        double cx = this.getX();
        double cy = this.getY() + this.getBbHeight() * 0.5D;
        double cz = this.getZ();
        this.carried.removeIf(e -> !e.isAlive() || e.isRemoved());
        for (LivingEntity e : this.carried) {
            double ty = cy - e.getBbHeight() * 0.5D;
            double dx = cx - e.getX(), dy = ty - e.getY(), dz = cz - e.getZ();
            if (!this.level().noCollision(e, e.getBoundingBox().move(dx, dy, dz))) {
                // Not at the orb's height (low ceiling, floor): at least pull it sideways to the orb
                dy = 0.0D;
                if (!this.level().noCollision(e, e.getBoundingBox().move(dx, dy, dz))) {
                    continue; // would end up inside a wall, skip this tick
                }
                ty = e.getY();
            }
            e.setDeltaMovement(Vec3.ZERO);
            e.fallDistance = 0.0F;
            if (e instanceof ServerPlayer sp) {
                sp.connection.teleport(cx, ty, cz, sp.getYRot(), sp.getXRot());
            } else {
                e.moveTo(cx, ty, cz, e.getYRot(), e.getXRot());
            }
            e.hurtMarked = true;
        }
    }

    private void detonate() {
        if (this.isExploding()) return;
        this.setExploding(true);
        this.explodedAt = this.tickCount;
        this.setDeltaMovement(Vec3.ZERO);

        if (this.level() instanceof ServerLevel serverLevel) {
            if (this.playerOrb) {
                // count 0: the offsets reach the particle as its "speed", read there as the size factor
                serverLevel.sendParticles(ModParticles.THUNDER_ORB_EXPLOSION_PARTICLE.get(),
                        this.getX(), this.getY() + 0.5D, this.getZ(),
                        0, PLAYER_PARTICLE_SCALE, 0.0D, 0.0D, 1.0D);
            } else {
                serverLevel.sendParticles(ModParticles.THUNDER_ORB_EXPLOSION_PARTICLE.get(),
                        this.getX(), this.getY() + 0.5D, this.getZ(),
                        1, 0.0D, 0.0D, 0.0D, 0.0D);
            }

            serverLevel.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ModSounds.THUNDER_ORB_BLAST.get(), SoundSource.HOSTILE, 3.0F, 1.0F);

            // Explosion 4x4 blocks
            AABB explodeBox = AABB.ofSize(this.getBoundingBox().getCenter(), 4.0D, 4.0D, 4.0D);
            List<LivingEntity> targets = serverLevel.getEntitiesOfClass(LivingEntity.class, explodeBox, this::isEnemy);

            LivingEntity owner = this.getOwner();
            if (this.playerOrb) {
                targets = serverLevel.getEntitiesOfClass(LivingEntity.class, explodeBox, e -> FistUtil.isValidTarget(owner, e));
            }
            float damage = this.playerOrb ? this.playerDamage : 25.0F + 0.3F * this.magicPower;
            for (LivingEntity target : targets) {
                target.invulnerableTime = 0;
                // The orb of the player is a skill (Thunder Blast): skill_magic, no basic attack
                target.hurt(this.playerOrb && owner != null
                        ? com.valorcns.util.SkillDamage.magic(owner)
                        : this.damageSources().indirectMagic(this, owner), damage);
                // Stunned for 0.5s (10 ticks), only by the blast
                // (Stunned adds up to a stun the target already has, see AirborneEvents.onStackable)
                target.addEffect(new MobEffectInstance(com.valorcns.init.ModEffects.STUNNED.get(), STUN_TICKS, 0, false, false, true));
            }
        }
        if (this.playerOrb) {
            // The caught enemies stay where the blast is: no leftover speed from the carrying, no knockback of the hit
            for (LivingEntity e : this.carried) {
                e.setDeltaMovement(Vec3.ZERO);
                e.hurtMarked = true;
            }
        }
        this.carried.clear();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        if (compound.hasUUID("Owner")) {
            this.ownerUUID = compound.getUUID("Owner");
        }
        this.magicPower = compound.getFloat("MagicPower");
        this.explodeTicks = compound.getInt("ExplodeTicks");
        this.setExploding(compound.getBoolean("IsExploding"));
        this.playerOrb = compound.getBoolean("PlayerOrb");
        this.playerDamage = compound.getFloat("PlayerDamage");
        if (compound.contains("MaxDistance")) {
            this.maxDistance = compound.getDouble("MaxDistance");
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        if (this.ownerUUID != null) {
            compound.putUUID("Owner", this.ownerUUID);
        }
        compound.putFloat("MagicPower", this.magicPower);
        compound.putInt("ExplodeTicks", this.explodeTicks);
        compound.putBoolean("IsExploding", this.isExploding());
        compound.putBoolean("PlayerOrb", this.playerOrb);
        compound.putFloat("PlayerDamage", this.playerDamage);
        compound.putDouble("MaxDistance", this.maxDistance);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // The whole "explode" animation (spin -> explosion -> shrink -> vanish) plays once from the moment of the shot.
        controllers.add(new AnimationController<>(this, "controller", 0, state -> {
            if (this.isPlayerOrb()) {
                // Player's orb: spins while flying; 0.2s after touching an enemy (or at once at a wall / max range) it blasts and shrinks away
                if (this.isExploding() && this.isStopped()) return state.setAndContinue(BLAST_NOW_ANIM);
                return state.setAndContinue(this.isHalted() ? BLAST_END_ANIM : SPIN_ANIM);
            }
            return state.setAndContinue(EXPLODE_ANIM);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
