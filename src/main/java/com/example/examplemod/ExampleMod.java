package com.example.examplemod;

import com.mojang.logging.LogUtils;
import com.example.examplemod.client.gui.BoltBaronBossBarOverlay;
import com.example.examplemod.client.gui.DemonsCleaveSkillOverlay;
import com.example.examplemod.client.gui.MalochBossBarOverlay;
import com.example.examplemod.network.ModNetwork;
import com.example.examplemod.client.particle.DemonShockwaveParticle;
import com.example.examplemod.client.particle.DomainAuraParticle;
import com.example.examplemod.client.particle.DomainShockwaveParticle;
import com.example.examplemod.client.particle.DomainImpactParticle;
import com.example.examplemod.client.particle.FlameHeatParticle;
import com.example.examplemod.client.particle.DomainDustParticle;
import com.example.examplemod.client.particle.DomainRimParticle;
import com.example.examplemod.client.particle.MalochUltimateAreaParticle;
import com.example.examplemod.client.particle.UltimateWarningAreaParticle;
import com.example.examplemod.client.particle.DemonsCleaveParticle;
import com.example.examplemod.client.particle.MalochSlashParticle;
import com.example.examplemod.client.particle.MalochSlashParticle;
import com.example.examplemod.client.particle.DustParticle;
import com.example.examplemod.client.particle.DustTornadoParticle;
import com.example.examplemod.client.particle.EyeSparkParticle;
import com.example.examplemod.client.particle.SoulAbsorbRingParticle;
import com.example.examplemod.client.particle.SoulOrbitParticle;
import com.example.examplemod.client.particle.SoulTrailParticle;
import com.example.examplemod.client.particle.UltimateAreaParticle;
import com.example.examplemod.client.particle.ElectricAuraParticle;
import com.example.examplemod.client.particle.ExplosionRingParticle;
import com.example.examplemod.client.particle.LightningBoltParticle;
import com.example.examplemod.client.particle.LightningSparkParticle;
import com.example.examplemod.client.particle.ThunderOrbExplosionParticle;
import com.example.examplemod.client.particle.ThunderLineParticle;
import com.example.examplemod.client.particle.ThunderStrikeParticle;
import com.example.examplemod.client.renderer.BoltBaronAfterimageRenderer;
import com.example.examplemod.client.renderer.BoltBaronRenderer;
import com.example.examplemod.client.renderer.LightningProjectileRenderer;
import com.example.examplemod.client.renderer.MalochRenderer;
import com.example.examplemod.client.renderer.ThunderOrbRenderer;
import com.example.examplemod.entity.BoltBaronEntity;
import com.example.examplemod.entity.MalochEntity;
import com.example.examplemod.item.CustomSpawnEggItem;
import com.example.examplemod.item.DemonsCleaveItem;
import com.example.examplemod.init.ModEffects;
import com.example.examplemod.init.ModSounds;
import com.example.examplemod.init.ModEntities;
import com.example.examplemod.init.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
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

// The value here should match an entry in the META-INF/mods.toml file
@Mod(ExampleMod.MODID)
public class ExampleMod
{
    // Define mod id in a common place for everything to reference
    public static final String MODID = "examplemod";
    // Directly reference a slf4j logger
    private static final Logger LOGGER = LogUtils.getLogger();
    // Create a Deferred Register to hold Blocks which will all be registered under the "examplemod" namespace
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    // Create a Deferred Register to hold Items which will all be registered under the "examplemod" namespace
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    // Create a Deferred Register to hold CreativeModeTabs which will all be registered under the "examplemod" namespace
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // Creates a new Block with the id "examplemod:example_block", combining the namespace and path
    public static final RegistryObject<Block> EXAMPLE_BLOCK = BLOCKS.register("example_block", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)));
    // Creates a new BlockItem with the id "examplemod:example_block", combining the namespace and path
    public static final RegistryObject<Item> EXAMPLE_BLOCK_ITEM = ITEMS.register("example_block", () -> new BlockItem(EXAMPLE_BLOCK.get(), new Item.Properties()));

    // Creates a new food item with the id "examplemod:example_id", nutrition 1 and saturation 2
    public static final RegistryObject<Item> EXAMPLE_ITEM = ITEMS.register("example_item", () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
            .alwaysEat().nutrition(1).saturationMod(2f).build())));

    public static final RegistryObject<Item> BOLT_BARON_SPAWN_EGG = ITEMS.register("bolt_baron_spawn_egg",
            () -> new CustomSpawnEggItem(ModEntities.BOLT_BARON, new Item.Properties()));

    // Maloch spawn egg: custom texture (textures/item/maloch_spawn_egg.png), CustomSpawnEggItem = no colour tint
    public static final RegistryObject<Item> MALOCH_SPAWN_EGG = ITEMS.register("maloch_spawn_egg",
            () -> new CustomSpawnEggItem(ModEntities.MALOCH, new Item.Properties()));

    // Demon's Cleave: the weapon Maloch drops when it dies (data/examplemod/loot_tables/entities/maloch.json)
    public static final RegistryObject<Item> DEMONS_CLEAVE = ITEMS.register("demons_cleave", DemonsCleaveItem::new);

    // Creates a creative tab with the id "examplemod:example_tab" for the example item, that is placed after the combat tab
    public static final RegistryObject<CreativeModeTab> EXAMPLE_TAB = CREATIVE_MODE_TABS.register("example_tab", () -> CreativeModeTab.builder()
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> EXAMPLE_ITEM.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(EXAMPLE_ITEM.get()); // Add the example item to the tab. For your own tabs, this method is preferred over the event
                output.accept(BOLT_BARON_SPAWN_EGG.get());
                output.accept(MALOCH_SPAWN_EGG.get());
                output.accept(DEMONS_CLEAVE.get());
            }).build());

    public ExampleMod()
    {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        // Register the Deferred Register to the mod event bus so blocks get registered
        BLOCKS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so items get registered
        ITEMS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so entities get registered
        ModEntities.ENTITIES.register(modEventBus);
        // Register the Deferred Register to the mod event bus so particles get registered
        ModParticles.PARTICLE_TYPES.register(modEventBus);
        // Register the Deferred Register to the mod event bus so mob effects get registered
        ModEffects.EFFECTS.register(modEventBus);

        ModSounds.SOUND_EVENTS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so tabs get registered
        CREATIVE_MODE_TABS.register(modEventBus);

        // Register ourselves for server and other game events we are interested in
        MinecraftForge.EVENT_BUS.register(this);

        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);

        // Register our mod's ForgeConfigSpec so that Forge can create and load the config file for us
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(final FMLCommonSetupEvent event)
    {
        // Some common setup code
        LOGGER.info("HELLO FROM COMMON SETUP");
        event.enqueueWork(ModNetwork::register);

        if (Config.logDirtBlock)
            LOGGER.info("DIRT BLOCK >> {}", ForgeRegistries.BLOCKS.getKey(Blocks.DIRT));

        LOGGER.info(Config.magicNumberIntroduction + Config.magicNumber);

        Config.items.forEach((item) -> LOGGER.info("ITEM >> {}", item.toString()));
    }

    // Add the example block item to the building blocks tab
    private void addCreative(BuildCreativeModeTabContentsEvent event)
    {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS)
            event.accept(EXAMPLE_BLOCK_ITEM);
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event)
    {
        // Do something when the server starts
        LOGGER.info("HELLO from server starting");
    }

    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class CommonModEvents
    {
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
            // Some client setup code
            LOGGER.info("HELLO FROM CLIENT SETUP");
            LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
        }

        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event)
        {
            event.registerEntityRenderer(ModEntities.BOLT_BARON.get(), BoltBaronRenderer::new);
            event.registerEntityRenderer(ModEntities.MALOCH.get(), MalochRenderer::new);
            event.registerEntityRenderer(ModEntities.BOLT_BARON_AFTERIMAGE.get(), BoltBaronAfterimageRenderer::new);
            event.registerEntityRenderer(ModEntities.THUNDER_ORB.get(), ThunderOrbRenderer::new);
            event.registerEntityRenderer(ModEntities.LIGHTNING_PROJECTILE.get(), LightningProjectileRenderer::new);
        }

        @SubscribeEvent
        public static void registerAdditionalModels(ModelEvent.RegisterAdditional event)
        {
            // Baked (but not tied to any block/item) so the projectile renderer can fetch it
            event.register(LightningProjectileRenderer.MODEL);
        }

        @SubscribeEvent
        public static void registerGuiOverlays(RegisterGuiOverlaysEvent event)
        {
            event.registerAboveAll("bolt_baron_boss_bar", new BoltBaronBossBarOverlay());
            event.registerAboveAll("maloch_boss_bar", new MalochBossBarOverlay());
            event.registerAboveAll("demons_cleave_skill", new DemonsCleaveSkillOverlay());
        }

        @SubscribeEvent
        public static void registerParticleProviders(RegisterParticleProvidersEvent event)
        {
            event.registerSpriteSet(ModParticles.LIGHTNING_BOLT_PARTICLE.get(), LightningBoltParticle.Provider::new);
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
            event.registerSpriteSet(ModParticles.MALOCH_ULTIMATE_AREA_PARTICLE.get(), MalochUltimateAreaParticle.Provider::new);
            event.registerSpriteSet(ModParticles.ULTIMATE_WARNING_AREA_PARTICLE.get(), UltimateWarningAreaParticle.Provider::new);
            event.registerSpriteSet(ModParticles.DOMAIN_AURA_PARTICLE.get(), DomainAuraParticle.Provider::new);
            event.registerSpriteSet(ModParticles.DOMAIN_SHOCKWAVE_PARTICLE.get(), DomainShockwaveParticle.Provider::new);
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
