package com.valorcns.entity;

import com.valorcns.init.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

/**
 * Afterimage a player leaves in front of them at the end of Thunderstep (like the Bolt Baron's). It shows the skin of
 * the player in a dash pose as a #61edff 50% silhouette, stays 0.5 seconds, never moves and cannot be hit. The owner
 * does not see it in first person (PlayerAfterimageRenderer), everybody else does.
 */
public class PlayerAfterimageEntity extends Entity {
    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(PlayerAfterimageEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    /** Client only: the stand-in player the afterimage is drawn with (see the renderer), made the first time it is drawn. */
    public Object clientGhost;
    public boolean clientGhostFailed;

    /** How long the afterimage stays, in ticks (0.5s). */
    public static final int LIFETIME_TICKS = 10;

    public PlayerAfterimageEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public PlayerAfterimageEntity(Level level, UUID owner, double x, double y, double z, float yaw) {
        this(ModEntities.PLAYER_AFTERIMAGE.get(), level);
        this.setPos(x, y, z);
        this.setYRot(yaw);
        this.setXRot(0.0F);
        this.yRotO = yaw;
        this.xRotO = 0.0F;
        this.entityData.set(OWNER, Optional.of(owner));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(OWNER, Optional.empty());
    }

    @Nullable
    public UUID getOwnerId() {
        return this.entityData.get(OWNER).orElse(null);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount >= LIFETIME_TICKS) {
            this.discard(); // client and server alike
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
