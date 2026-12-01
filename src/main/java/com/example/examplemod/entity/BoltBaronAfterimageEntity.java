package com.example.examplemod.entity;

import com.example.examplemod.init.ModEntities;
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
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Afterimage the Bolt Baron leaves where it was standing when it dashes. It uses the boss's own model and plays
 * the same animations the boss plays at that moment (the idle and the dash pose, with the same controllers and
 * blend times), then disappears. It never moves, cannot be hit and does not collide. The look (#61edff, 50%
 * transparent) is done by BoltBaronAfterimageRenderer.
 */
public class BoltBaronAfterimageEntity extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Boolean> IS_AWAKENED =
            SynchedEntityData.defineId(BoltBaronAfterimageEntity.class, EntityDataSerializers.BOOLEAN);

    /** How long the afterimage stays, in ticks (0.5s). */
    public static final int LIFETIME_TICKS = 10;

    // Same animation names the boss uses (see BoltBaronEntity)
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation IDLE_AWAKEN_ANIM = RawAnimation.begin().thenLoop("idle_awaken");
    private static final RawAnimation DASH_ANIM = RawAnimation.begin().thenPlay("dash");
    private static final RawAnimation DASH_AWAKEN_ANIM = RawAnimation.begin().thenPlay("dash_awaken");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public BoltBaronAfterimageEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /** Afterimage at (x, y, z) facing {@code yaw} (the boss's body yaw), in the given form. */
    public BoltBaronAfterimageEntity(Level level, double x, double y, double z, float yaw, boolean awakened) {
        this(ModEntities.BOLT_BARON_AFTERIMAGE.get(), level);
        this.setPos(x, y, z);
        this.setYRot(yaw);
        this.setXRot(0.0F);
        this.yRotO = yaw;
        this.xRotO = 0.0F;
        this.entityData.set(IS_AWAKENED, awakened);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(IS_AWAKENED, false);
    }

    public boolean isAwakened() {
        return this.entityData.get(IS_AWAKENED);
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

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Same two controllers as the boss: the idle underneath (it is what makes the awaken form float) ...
        controllers.add(new AnimationController<>(this, "movement", 5,
                state -> state.setAndContinue(this.isAwakened() ? IDLE_AWAKEN_ANIM : IDLE_ANIM)));
        // ... and the dash pose on top, started at once like the boss's triggered "dash" animation
        controllers.add(new AnimationController<>(this, "attack", 5,
                state -> state.setAndContinue(this.isAwakened() ? DASH_AWAKEN_ANIM : DASH_ANIM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
