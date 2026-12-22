package com.valorcns.entity;

import com.valorcns.init.ModSounds;
import com.valorcns.init.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraftforge.network.NetworkHooks;

import java.util.UUID;

/**
 * Basic attack projectile of the Bolt Baron (normal form).
 * Flies in a straight line without gravity, stops at terrain, hits the first valid enemy and disappears
 * after {@link #RANGE} blocks. Rendered by LightningProjectileRenderer (model lightning_projectile.json, no shading).
 */
public class LightningProjectileEntity extends Entity implements net.minecraft.world.entity.TraceableEntity {
    /** Same range as the boss' basic attack. */
    public static final double RANGE = 10.0D;
    /** Range of the bolts of Thunder Lord's Fist (shot by a player). */
    public static final double PLAYER_RANGE = 8.0D;
    /** Blocks per tick. */
    private static final double SPEED = 1.5D;

    private UUID ownerUUID = null;
    private double traveled = 0.0D;
    /** > 0: shot by a player (Thunder Lord's Fist); 0: shot by the Bolt Baron, whose own code works out the damage. */
    private float playerDamage = 0.0F;

    public LightningProjectileEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public LightningProjectileEntity(Level level, LivingEntity owner, Vec3 origin, Vec3 direction) {
        this(ModEntities.LIGHTNING_PROJECTILE.get(), level);
        this.ownerUUID = owner.getUUID();
        Vec3 dir = direction.normalize();
        this.setPos(origin.x, origin.y - this.getBbHeight() * 0.5D, origin.z);
        this.setDeltaMovement(dir.scale(SPEED));

        double horizontal = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        float yaw = (float) (Mth.atan2(-dir.x, dir.z) * (180.0D / Math.PI));
        float pitch = (float) (-(Mth.atan2(dir.y, horizontal) * (180.0D / Math.PI)));
        this.setYRot(yaw);
        this.setXRot(pitch);
        this.yRotO = yaw;
        this.xRotO = pitch;
    }

    /** A shot of a player: same flight as the boss' bolt, the damage is dealt as magic damage when it hits. */
    public LightningProjectileEntity(Level level, LivingEntity owner, Vec3 origin, Vec3 direction, float damage) {
        this(level, owner, origin, direction);
        this.playerDamage = damage;
    }

    /** Needed by Valor Items: a projectile of a player counts as his basic attack (entity tag valor_cns:basic_projectiles). */
    @Override
    public Entity getOwner() {
        if (this.ownerUUID != null && this.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            return serverLevel.getEntity(this.ownerUUID);
        }
        return null;
    }

    @Override
    protected void defineSynchedData() {
    }

    private Vec3 center() {
        return this.position().add(0.0D, this.getBbHeight() * 0.5D, 0.0D);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = this.getDeltaMovement();

        if (this.level().isClientSide()) {
            // A plain Entity is not interpolated by the client: advance it by its velocity (received with the
            // spawn packet); the server's position packets only correct it. Removal comes from the server.
            this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
            return;
        }
        if (!(this.level() instanceof ServerLevel serverLevel)) return;

        Entity ownerEntity = this.ownerUUID != null ? serverLevel.getEntity(this.ownerUUID) : null;
        BoltBaronEntity owner = ownerEntity instanceof BoltBaronEntity b && b.isAlive() ? b : null;
        net.minecraft.server.level.ServerPlayer shooter = this.playerDamage > 0.0F
                && ownerEntity instanceof net.minecraft.server.level.ServerPlayer p && p.isAlive() ? p : null;
        if (owner == null && shooter == null) {
            this.discard();
            return;
        }

        Vec3 start = this.center();
        double range = this.playerDamage > 0.0F ? PLAYER_RANGE : RANGE;
        double step = Math.min(SPEED, range - this.traveled);
        Vec3 end = start.add(motion.normalize().scale(step));

        // Stops at terrain
        BlockHitResult blockHit = serverLevel.clip(new ClipContext(start, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean blocked = blockHit.getType() != HitResult.Type.MISS;
        Vec3 limit = blocked ? blockHit.getLocation() : end;

        // Same hit area as the old instant bolt: ray + 1 block candidate box, default 0.3 pick margin
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(serverLevel, this, start, limit,
                new AABB(start, limit).inflate(1.0D),
                e -> e instanceof LivingEntity le && (owner != null ? owner.isValidProjectileTarget(le)
                        : le != shooter && le.isAlive() && !le.isSpectator() && !shooter.isAlliedTo(le)
                                && !(le instanceof net.minecraft.world.entity.player.Player other && !shooter.canHarmPlayer(other))));
        if (entityHit != null && entityHit.getEntity() instanceof LivingEntity hit) {
            Vec3 p = entityHit.getLocation();
            if (owner != null) {
                owner.onBasicProjectileHit(hit);
            } else {
                hit.invulnerableTime = 0; // the bolt ignores the invulnerability frames
                if (hit.hurt(serverLevel.damageSources().indirectMagic(this, shooter), this.playerDamage)) {
                    serverLevel.playSound(null, hit.getX(), hit.getY(), hit.getZ(),
                            ModSounds.LIGHTNING_PROJECTILE_HIT.get(), net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
                    com.valorcns.skill.ThunderstepSkill.addStack(shooter); // passive: 6 hits = a free Thunderstep
                    com.valorcns.skill.GatheringThunderSkill.onBasicHit(shooter, hit); // transformed: +1 mark, chain lightning
                }
            }
            this.discard();
            return;
        }
        if (blocked) {
            this.discard();
            return;
        }

        this.setPos(end.x, end.y - this.getBbHeight() * 0.5D, end.z);
        this.traveled += step;
        if (this.traveled >= range - 1.0E-4D) {
            this.discard(); // end of range: disappears
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) {
            this.ownerUUID = tag.getUUID("Owner");
        }
        this.traveled = tag.getDouble("Traveled");
        this.playerDamage = tag.getFloat("PlayerDamage");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (this.ownerUUID != null) {
            tag.putUUID("Owner", this.ownerUUID);
        }
        tag.putDouble("Traveled", this.traveled);
        tag.putFloat("PlayerDamage", this.playerDamage);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
