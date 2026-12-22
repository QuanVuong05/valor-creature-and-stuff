package com.valorcns.init;

import com.valorcns.ValorCnsMod;
import com.valorcns.entity.BoltBaronAfterimageEntity;
import com.valorcns.entity.BoltBaronEntity;
import com.valorcns.entity.LightningProjectileEntity;
import com.valorcns.entity.MalochEntity;
import com.valorcns.entity.ThunderOrbEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ValorCnsMod.MODID);

    public static final RegistryObject<EntityType<BoltBaronEntity>> BOLT_BARON =
            ENTITIES.register("bolt_baron",
                    () -> EntityType.Builder.of(BoltBaronEntity::new, MobCategory.MONSTER)
                            .sized(1.2F, 3.2F)
                            .build("bolt_baron"));

    public static final RegistryObject<EntityType<ThunderOrbEntity>> THUNDER_ORB =
            ENTITIES.register("thunder_orb",
                    () -> EntityType.Builder.<ThunderOrbEntity>of(ThunderOrbEntity::new, MobCategory.MISC)
                            .sized(0.8F, 0.8F)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .build("thunder_orb"));

    public static final RegistryObject<EntityType<LightningProjectileEntity>> LIGHTNING_PROJECTILE =
            ENTITIES.register("lightning_projectile",
                    () -> EntityType.Builder.<LightningProjectileEntity>of(LightningProjectileEntity::new, MobCategory.MISC)
                            .sized(0.25F, 0.25F)
                            .clientTrackingRange(64)
                            .updateInterval(1)
                            .noSummon()
                            .build("lightning_projectile"));

    /** One strike of the lightning skill of Thunder Lord's Fist (ported from valor_weapons). */
    public static final RegistryObject<EntityType<com.valorcns.entity.LightningStrikeEntity>> LIGHTNING_STRIKE =
            ENTITIES.register("lightning_strike",
                    () -> EntityType.Builder.<com.valorcns.entity.LightningStrikeEntity>of(
                                    com.valorcns.entity.LightningStrikeEntity::new, MobCategory.MISC)
                            .sized(0.1F, 0.1F)
                            .clientTrackingRange(10)
                            .updateInterval(20)
                            .fireImmune()
                            .noSave()
                            .noSummon()
                            .build("lightning_strike"));

    /** Afterimage of a player at the end of Thunderstep. */
    public static final RegistryObject<EntityType<com.valorcns.entity.PlayerAfterimageEntity>> PLAYER_AFTERIMAGE =
            ENTITIES.register("player_afterimage",
                    () -> EntityType.Builder.<com.valorcns.entity.PlayerAfterimageEntity>of(
                                    com.valorcns.entity.PlayerAfterimageEntity::new, MobCategory.MISC)
                            .sized(0.6F, 1.8F)
                            .clientTrackingRange(64)
                            .updateInterval(20)
                            .noSummon()
                            .build("player_afterimage"));

    public static final RegistryObject<EntityType<BoltBaronAfterimageEntity>> BOLT_BARON_AFTERIMAGE =
            ENTITIES.register("bolt_baron_afterimage",
                    () -> EntityType.Builder.<BoltBaronAfterimageEntity>of(BoltBaronAfterimageEntity::new, MobCategory.MISC)
                            .sized(1.2F, 3.8F)
                            .clientTrackingRange(64)
                            .updateInterval(20)
                            .noSummon()
                            .build("bolt_baron_afterimage"));

    public static final RegistryObject<EntityType<MalochEntity>> MALOCH =
            ENTITIES.register("maloch",
                    () -> EntityType.Builder.of(MalochEntity::new, MobCategory.MONSTER)
                            .sized(2.0F, 5.4F)
                            .clientTrackingRange(10)
                            .build("maloch"));

    /** Basic attack of Sun's Bow (ported from valor_weapons). */
    public static final RegistryObject<EntityType<com.valorcns.entity.SunBoltProjectile>> SUN_BOLT =
            ENTITIES.register("sun_bolt",
                    () -> EntityType.Builder.<com.valorcns.entity.SunBoltProjectile>of(
                                    com.valorcns.entity.SunBoltProjectile::new, MobCategory.MISC)
                            .sized(0.3F, 0.3F)
                            .clientTrackingRange(10)
                            .updateInterval(1)
                            .fireImmune()
                            .noSave()
                            .noSummon()
                            .build("sun_bolt"));

    /** Visual arrow of the arrow burst of Sun's Bow. */
    public static final RegistryObject<EntityType<com.valorcns.entity.SunArrowProjectile>> SUN_ARROW =
            ENTITIES.register("sun_arrow",
                    () -> EntityType.Builder.<com.valorcns.entity.SunArrowProjectile>of(
                                    com.valorcns.entity.SunArrowProjectile::new, MobCategory.MISC)
                            .sized(0.3F, 0.3F)
                            .clientTrackingRange(10)
                            .updateInterval(1)
                            .fireImmune()
                            .noSave()
                            .noSummon()
                            .build("sun_arrow"));
}
