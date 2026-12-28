package com.valorcns;

import com.mojang.logging.LogUtils;
import com.valorcns.client.gui.BoltBaronBossBarOverlay;
import com.valorcns.client.gui.DemonsCleaveSkillOverlay;
import com.valorcns.client.gui.MalochBossBarOverlay;
import com.valorcns.network.ModNetwork;
import com.valorcns.client.particle.DemonShockwaveParticle;
import com.valorcns.client.particle.DomainAuraParticle;
import com.valorcns.client.particle.DomainShockwaveParticle;
import com.valorcns.client.particle.DomainImpactParticle;
import com.valorcns.client.particle.FlameHeatParticle;
import com.valorcns.client.particle.DomainDustParticle;
import com.valorcns.client.particle.DomainRimParticle;
import com.valorcns.client.particle.MalochUltimateAreaParticle;
import com.valorcns.client.particle.UltimateWarningAreaParticle;
import com.valorcns.client.particle.DemonsCleaveParticle;
import com.valorcns.client.particle.MalochSlashParticle;
import com.valorcns.client.particle.MalochSlashParticle;
import com.valorcns.client.particle.DustParticle;
import com.valorcns.client.particle.DustTornadoParticle;
import com.valorcns.client.particle.EyeSparkParticle;
import com.valorcns.client.particle.SoulAbsorbRingParticle;
import com.valorcns.client.particle.SoulOrbitParticle;
import com.valorcns.client.particle.SoulTrailParticle;
import com.valorcns.client.particle.UltimateAreaParticle;
import com.valorcns.client.particle.ElectricAuraParticle;
import com.valorcns.client.particle.ExplosionRingParticle;
import com.valorcns.client.particle.LightningBoltParticle;
import com.valorcns.client.particle.LightningSparkParticle;
import com.valorcns.client.particle.ThunderOrbExplosionParticle;
import com.valorcns.client.particle.ThunderLineParticle;
import com.valorcns.client.particle.ThunderStrikeParticle;
import com.valorcns.client.renderer.BoltBaronAfterimageRenderer;
import com.valorcns.client.renderer.BoltBaronRenderer;
import com.valorcns.client.renderer.LightningProjectileRenderer;
import com.valorcns.client.renderer.MalochRenderer;
import com.valorcns.client.renderer.ThunderOrbRenderer;
import com.valorcns.entity.BoltBaronEntity;
import com.valorcns.entity.MalochEntity;
import com.valorcns.item.CustomSpawnEggItem;
import com.valorcns.item.DemonsCleaveItem;
import com.valorcns.init.ModEffects;
import com.valorcns.init.ModSounds;
import com.valorcns.init.ModEntities;
import com.valorcns.init.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

// Valor's Creature & Stuff. The id must match mod_id in gradle.properties (and so the modId of META-INF/mods.toml)
@Mod(ValorCnsMod.MODID)
public class ValorCnsMod
{
    // Define mod id in a common place for everything to reference
    public static final String MODID = "valor_cns";
    // Directly reference a slf4j logger
    private static final Logger LOGGER = LogUtils.getLogger();
    // Create a Deferred Register to hold Items which will all be registered under the "valor_cns" namespace
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<net.minecraft.world.level.block.Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);

    public static final RegistryObject<net.minecraft.world.level.block.Block> MECHANICAL_WORKBENCH = BLOCKS.register("mechanical_workbench",
            () -> new com.valorcns.block.MechanicalWorkbenchBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .mapColor(net.minecraft.world.level.material.MapColor.METAL)
                    .strength(3.5F, 6.0F)
                    .sound(net.minecraft.world.level.block.SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)));
    public static final RegistryObject<Item> MECHANICAL_WORKBENCH_ITEM = ITEMS.register("mechanical_workbench",
            () -> new net.minecraft.world.item.BlockItem(MECHANICAL_WORKBENCH.get(), new Item.Properties()));
    // Create a Deferred Register to hold CreativeModeTabs which will all be registered under the "valor_cns" namespace
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<Item> BOLT_BARON_SPAWN_EGG = ITEMS.register("bolt_baron_spawn_egg",
            () -> new CustomSpawnEggItem(ModEntities.BOLT_BARON, new Item.Properties()));

    // Maloch spawn egg: custom texture (textures/item/maloch_spawn_egg.png), CustomSpawnEggItem = no colour tint
    public static final RegistryObject<Item> MALOCH_SPAWN_EGG = ITEMS.register("maloch_spawn_egg",
            () -> new CustomSpawnEggItem(ModEntities.MALOCH, new Item.Properties()));

    // Demon's Cleave: the weapon Maloch drops when it dies (data/valor_cns/loot_tables/entities/maloch.json)
    public static final RegistryObject<Item> DEMONS_CLEAVE = ITEMS.register("demons_cleave", DemonsCleaveItem::new);
    public static final RegistryObject<Item> THUNDER_LORD_FIST = ITEMS.register("thunder_lord_fist",
            () -> new com.valorcns.item.ThunderLordFistItem(new Item.Properties().durability(1800).rarity(net.minecraft.world.item.Rarity.EPIC)));
    public static final RegistryObject<Item> SUN_BOW = ITEMS.register("sun_bow",
            () -> new com.valorcns.item.SunBowItem(new Item.Properties().durability(1800).rarity(net.minecraft.world.item.Rarity.EPIC)));

    // The creative tab of the mod ("Valor's Creature & Stuff"), placed after the combat tab
    public static final RegistryObject<CreativeModeTab> MAIN_TAB = CREATIVE_MODE_TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.valor_cns.main")) // name of the tab, from the lang files
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> DEMONS_CLEAVE.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(BOLT_BARON_SPAWN_EGG.get());
                output.accept(MALOCH_SPAWN_EGG.get());
                output.accept(DEMONS_CLEAVE.get());
                output.accept(THUNDER_LORD_FIST.get());
                output.accept(SUN_BOW.get());
                output.accept(MECHANICAL_WORKBENCH_ITEM.get());
            }).build());

    public ValorCnsMod()
    {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        // Register the Deferred Register to the mod event bus so items get registered
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so entities get registered
        ModEntities.ENTITIES.register(modEventBus);
        // Register the Deferred Register to the mod event bus so particles get registered
        ModParticles.PARTICLE_TYPES.register(modEventBus);
        // Register the Deferred Register to the mod event bus so mob effects get registered
        ModEffects.EFFECTS.register(modEventBus);
        com.valorcns.init.ModAttributes.ATTRIBUTES.register(modEventBus);

        ModSounds.SOUND_EVENTS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so tabs get registered
        CREATIVE_MODE_TABS.register(modEventBus);
        // the relics, attributes and mechanics that used to be the mod Valor Items
        com.valorcns.items.ValorItems.init(modEventBus);
    }

    private void commonSetup(final FMLCommonSetupEvent event)
    {
        event.enqueueWork(ModNetwork::register);
    }

    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class CommonModEvents
    {
        /** Players get the Thunder Conductor stacks attribute (so other mods can read it). */
        @SubscribeEvent
        public static void addPlayerAttributes(net.minecraftforge.event.entity.EntityAttributeModificationEvent event)
        {
            event.add(net.minecraft.world.entity.EntityType.PLAYER, com.valorcns.init.ModAttributes.THUNDER_CONDUCTOR_STACKS.get());
            event.add(net.minecraft.world.entity.EntityType.PLAYER, com.valorcns.init.ModAttributes.SCR.get());
        }

        @SubscribeEvent
        public static void registerAttributes(EntityAttributeCreationEvent event)
        {
            event.put(ModEntities.BOLT_BARON.get(), BoltBaronEntity.createAttributes().build());
            event.put(ModEntities.MALOCH.get(), MalochEntity.createAttributes().build());
        }
    }

    // You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents
    {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event)
        {
            com.valorcns.client.SkillAnimations.register(); // PlayerAnimator layer for the skill animations (optional)
        }

        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event)
        {
            event.registerEntityRenderer(ModEntities.BOLT_BARON.get(), BoltBaronRenderer::new);
            event.registerEntityRenderer(ModEntities.MALOCH.get(), MalochRenderer::new);
            event.registerEntityRenderer(ModEntities.BOLT_BARON_AFTERIMAGE.get(), BoltBaronAfterimageRenderer::new);
            event.registerEntityRenderer(ModEntities.THUNDER_ORB.get(), ThunderOrbRenderer::new);
            event.registerEntityRenderer(ModEntities.PLAYER_AFTERIMAGE.get(), com.valorcns.client.renderer.PlayerAfterimageRenderer::new);
            event.registerEntityRenderer(ModEntities.LIGHTNING_PROJECTILE.get(), LightningProjectileRenderer::new);
            event.registerEntityRenderer(ModEntities.LIGHTNING_STRIKE.get(), com.valorcns.client.renderer.LightningStrikeRenderer::new);
            event.registerEntityRenderer(ModEntities.SUN_BOLT.get(), com.valorcns.client.renderer.SunBoltRenderer::new);
            event.registerEntityRenderer(ModEntities.SUN_ARROW.get(), com.valorcns.client.renderer.SunArrowRenderer::new);
        }

        @SubscribeEvent
        public static void addLayers(EntityRenderersEvent.AddLayers event)
        {
            var inHandRenderer = event.getContext().getItemInHandRenderer();
            for (String skin : event.getSkins()) {
                net.minecraft.client.renderer.entity.player.PlayerRenderer renderer = event.getSkin(skin);
                if (renderer != null) {
                    renderer.addLayer(new com.valorcns.client.renderer.OffhandFistLayer(renderer, inHandRenderer));
                }
            }
        }

        @SubscribeEvent
        public static void registerAdditionalModels(ModelEvent.RegisterAdditional event)
        {
            // Baked (but not tied to any block/item) so the projectile renderer can fetch it
            event.register(LightningProjectileRenderer.MODEL);
            event.register(com.valorcns.client.renderer.SunBoltRenderer.MODEL);
            event.register(com.valorcns.client.renderer.SunArrowRenderer.MODEL);
        }

        @SubscribeEvent
        public static void registerGuiOverlays(RegisterGuiOverlaysEvent event)
        {
            event.registerAboveAll("bolt_baron_boss_bar", new BoltBaronBossBarOverlay());
            event.registerAboveAll("maloch_boss_bar", new MalochBossBarOverlay());
            event.registerAboveAll("demons_cleave_skill", new DemonsCleaveSkillOverlay());
            event.registerAboveAll("thunderstep_skill", new com.valorcns.client.gui.ThunderstepOverlay());
            event.registerAboveAll("infinite_arrow_stacks", com.valorcns.client.gui.ArrowStackHud.OVERLAY);
        }

        @SubscribeEvent
        public static void registerParticleProviders(RegisterParticleProvidersEvent event)
        {
            event.registerSpriteSet(ModParticles.LIGHTNING_BOLT_PARTICLE.get(), LightningBoltParticle.Provider::new);
            event.registerSpriteSet(ModParticles.STUNNED_PARTICLE.get(), com.valorcns.client.particle.StunnedParticle.Provider::new);
            event.registerSpriteSet(ModParticles.LIGHTNING_HIT_PARTICLE.get(), com.valorcns.client.particle.LightningHitParticle.Provider::new);
            event.registerSpriteSet(ModParticles.THUNDER_ORB_EXPLOSION_PARTICLE.get(), ThunderOrbExplosionParticle.Provider::new);
            event.registerSpriteSet(ModParticles.THUNDER_STRIKE_PARTICLE.get(), ThunderStrikeParticle.Provider::new);
            event.registerSpriteSet(ModParticles.LIGHTNING_SPARK_PARTICLE.get(), LightningSparkParticle.Provider::new);
            event.registerSpriteSet(ModParticles.EXPLOSION_RING_PARTICLE.get(), ExplosionRingParticle.Provider::new);
            // Maloch's ultimate warning: the same ring in #ff1100 at 50% opacity
            event.registerSpriteSet(ModParticles.ULTIMATE_WARNING_RING_PARTICLE.get(),
                    sprites -> new ExplosionRingParticle.Provider(sprites, 1.0F, 0x11 / 255.0F, 0.0F, 0.5F));
            event.registerSpriteSet(ModParticles.DEMONS_CLEAVE_PARTICLE.get(), DemonsCleaveParticle.Provider::new);
            // Ultimate 360 degree cleave: a full circle slash drawn the same way (flat, at the slash height)
            event.registerSpriteSet(ModParticles.ULT_DEMONS_CLEAVE_PARTICLE.get(), DemonsCleaveParticle.Provider::new);
        event.registerSpriteSet(ModParticles.MALOCH_SLASH_PARTICLE.get(), MalochSlashParticle.Provider::new);
        // Same slash, other texture (demonstate_slash_0..3): Maloch's basic attack while it is in the demon state
        event.registerSpriteSet(ModParticles.DEMONSTATE_SLASH_PARTICLE.get(), MalochSlashParticle.Provider::new);
            event.registerSpriteSet(ModParticles.DEMON_SHOCKWAVE_PARTICLE.get(), DemonShockwaveParticle.Provider::new);
            event.registerSpriteSet(ModParticles.DEMONS_CLEAVE_PREP_PARTICLE.get(),
                    com.valorcns.client.particle.DemonsCleavePrepParticle.Provider::new);
            event.registerSpriteSet(ModParticles.MALOCH_ULTIMATE_AREA_PARTICLE.get(), MalochUltimateAreaParticle.Provider::new);
            event.registerSpriteSet(ModParticles.ULTIMATE_WARNING_AREA_PARTICLE.get(), UltimateWarningAreaParticle.Provider::new);
            event.registerSpriteSet(ModParticles.DOMAIN_AURA_PARTICLE.get(), DomainAuraParticle.Provider::new);
            event.registerSpriteSet(ModParticles.DOMAIN_SHOCKWAVE_PARTICLE.get(), DomainShockwaveParticle.Provider::new);
            event.registerSpriteSet(ModParticles.THUNDER_SHOCKWAVE_PARTICLE.get(), DomainShockwaveParticle.Provider::thunder);
            event.registerSpriteSet(ModParticles.DOMAIN_IMPACT_PARTICLE.get(), DomainImpactParticle.Provider::new);
            event.registerSpriteSet(ModParticles.FLAME_HEAT_PARTICLE.get(), FlameHeatParticle.Provider::new);
            event.registerSpriteSet(ModParticles.DOMAIN_DUST_PARTICLE.get(), DomainDustParticle::large);
            event.registerSpriteSet(ModParticles.DOMAIN_DUST_MEDIUM_PARTICLE.get(), DomainDustParticle::medium);
            event.registerSpriteSet(ModParticles.DOMAIN_DUST_SMALL_PARTICLE.get(), DomainDustParticle::small);
            event.registerSpriteSet(ModParticles.DOMAIN_RIM_PARTICLE.get(), DomainRimParticle.Provider::new);
            event.registerSpriteSet(ModParticles.DUST_PARTICLE.get(), DustParticle::large);
            event.registerSpriteSet(ModParticles.DUST_MEDIUM_PARTICLE.get(), DustParticle::medium);
            event.registerSpriteSet(ModParticles.DUST_SMALL_PARTICLE.get(), DustParticle::small);
            event.registerSpriteSet(ModParticles.TORNADO_DUST_PARTICLE.get(), DustTornadoParticle.TornadoProvider::new);
            event.registerSpriteSet(ModParticles.EYE_SPARK_PARTICLE.get(), EyeSparkParticle.Provider::new);
            event.registerSpriteSet(ModParticles.SOUL_TRAIL_PARTICLE.get(), SoulTrailParticle.Provider::new);
            event.registerSpriteSet(ModParticles.SOUL_TRAIL_PLAYER_PARTICLE.get(), sprites -> new SoulTrailParticle.Provider(sprites, 0.7F));
            event.registerSpriteSet(ModParticles.SOUL_ABSORB_RING_PARTICLE.get(), SoulAbsorbRingParticle.Provider::new);
            event.registerSpriteSet(ModParticles.SOUL_ORBIT_PARTICLE.get(), SoulOrbitParticle.Provider::new);
            event.registerSpriteSet(ModParticles.ULTIMATE_AREA_PARTICLE.get(), UltimateAreaParticle.Provider::new);
            event.registerSpriteSet(ModParticles.ELECTRIC_AURA_PARTICLE.get(), ElectricAuraParticle.Provider::new);
            event.registerSpriteSet(ModParticles.THUNDER_LINE_CYAN_PARTICLE.get(), ThunderLineParticle::cyan);
            event.registerSpriteSet(ModParticles.THUNDER_LINE_BLUE_PARTICLE.get(), ThunderLineParticle::blue);
        }
    }
}
