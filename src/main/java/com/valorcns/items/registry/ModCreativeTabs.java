package com.valorcns.items.registry;

import com.valorcns.items.ValorItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ValorItems.MODID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("relics",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + ValorItems.MODID))
                    .icon(() -> new ItemStack(ModItems.BLITZ_BLADE.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.BLITZ_BLADE.get());
                        output.accept(ModItems.DEATH_SICKLE.get());
                        output.accept(ModItems.MAIL_OF_PAIN.get());
                        output.accept(ModItems.MANTLE_OF_RA.get());
                        output.accept(ModItems.ODINS_WILL.get());
                        output.accept(ModItems.AMULET_OF_LONGEVITY.get());
                        output.accept(ModItems.GAIAS_STANDARD.get());
                        output.accept(ModItems.DEVILS_HANDSHAKE.get());
                        output.accept(ModItems.FENRIRS_FANG.get());
                        output.accept(ModItems.CLAVES_SANCTI.get());
                        output.accept(ModItems.STIKKS_STING.get());
                        output.accept(ModItems.HERCULES_MADNESS.get());
                        output.accept(ModItems.FAFNIRS_TALON.get());
                        output.accept(ModItems.URIELS_BRAND.get());
                        output.accept(ModItems.RANKBREAKER.get());
                        output.accept(ModItems.MURAMASA.get());
                        output.accept(ModItems.STAFF_OF_NULL.get());
                        output.accept(ModItems.ARCTIC_ORB.get());
                        output.accept(ModItems.SOARING_AURA.get());
                        output.accept(ModItems.BERITHS_AGONY.get());
                        output.accept(ModItems.ZWEIHANDER.get());
                        output.accept(ModItems.APOCALYPSE_BLADE.get());
                        output.accept(ModItems.FROSTYS_REVENGE.get());
                        output.accept(ModItems.BOOMSTICK.get());
                        output.accept(ModItems.SHIELD_OF_THE_LOST.get());
                        output.accept(ModItems.MEDALLION_OF_TROY.get());
                        output.accept(ModItems.BLADE_OF_ETERNITY.get());
                        output.accept(ModItems.NEXUS_CRYSTAL.get());
                        output.accept(ModItems.RUBY.get());
                        output.accept(ModItems.MAGIC_RING.get());
                        output.accept(ModItems.RING_OF_VITALITY.get());
                        output.accept(ModItems.LAPIS_RING.get());
                        output.accept(ModItems.SHORT_SWORD.get());
                        output.accept(ModItems.DAGGER.get());
                        output.accept(ModItems.GLOVES.get());
                        output.accept(ModItems.CLEAVING_CLAYMORE.get());
                        output.accept(ModItems.BLOODIE_CLUB.get());
                        output.accept(ModItems.CHAIN_HAMMER.get());
                        output.accept(ModItems.ANCIENT_CLUB.get());
                        output.accept(ModItems.ASTRAL_SPEAR.get());
                        output.accept(ModItems.SHURIKEN.get());
                        output.accept(ModItems.HECATES_DIADEM.get());
                        output.accept(ModItems.ORB_OF_THE_MAGI.get());
                        output.accept(ModItems.LONGINUS_SPEAR.get());
                        output.accept(ModItems.VIRTUE_NECKLACE.get());
                        output.accept(ModItems.DAWNING_STAR.get());
                        output.accept(ModItems.BEAST_BLADE.get());
                        output.accept(ModItems.RHEAS_BLESSING.get());
                        output.accept(ModItems.HOLY_OF_HOLIES.get());
                    })
                    .build());

    private ModCreativeTabs() {}
}
