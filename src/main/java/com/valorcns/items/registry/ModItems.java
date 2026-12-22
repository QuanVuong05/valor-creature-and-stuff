package com.valorcns.items.registry;

import com.valorcns.items.ValorItems;
import com.valorcns.items.item.AmuletOfLongevityItem;
import com.valorcns.items.item.ApocalypseBladeItem;
import com.valorcns.items.item.ArcticOrbItem;
import com.valorcns.items.item.BerithsAgonyItem;
import com.valorcns.items.item.BlitzBladeItem;
import com.valorcns.items.item.ClavesSanctiItem;
import com.valorcns.items.item.BeastBladeItem;
import com.valorcns.items.item.DawningStarItem;
import com.valorcns.items.item.DeathSickleItem;
import com.valorcns.items.item.DevilsHandshakeItem;
import com.valorcns.items.item.FafnirsTalonItem;
import com.valorcns.items.item.FenrirsFangItem;
import com.valorcns.items.item.BoomstickItem;
import com.valorcns.items.item.FrostysRevengeItem;
import com.valorcns.items.item.HecatesDiademItem;
import com.valorcns.items.item.LonginusSpearItem;
import com.valorcns.items.item.OrbOfTheMagiItem;
import com.valorcns.items.item.RheasBlessingItem;
import com.valorcns.items.item.VirtueNecklaceItem;
import com.valorcns.items.item.HolyOfHoliesItem;
import com.valorcns.items.item.GaiasStandardItem;
import com.valorcns.items.item.HerculesMadnessItem;
import com.valorcns.items.item.MailOfPainItem;
import com.valorcns.items.item.MantleOfRaItem;
import com.valorcns.items.item.OdinsWillItem;
import com.valorcns.items.item.MuramasaItem;
import com.valorcns.items.item.RankbreakerItem;
import com.valorcns.items.item.StaffOfNullItem;
import com.valorcns.items.item.SoaringAuraItem;
import com.valorcns.items.item.UrielsBrandItem;
import com.valorcns.items.item.ZweihanderItem;
import com.valorcns.items.item.StikksStingItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ValorItems.MODID);

    public static final RegistryObject<Item> BLITZ_BLADE = ITEMS.register("blitz_blade",
            () -> new BlitzBladeItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> DEATH_SICKLE = ITEMS.register("death_sickle",
            () -> new DeathSickleItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> MAIL_OF_PAIN = ITEMS.register("mail_of_pain",
            () -> new MailOfPainItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> MANTLE_OF_RA = ITEMS.register("mantle_of_ra",
            () -> new MantleOfRaItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> ODINS_WILL = ITEMS.register("odins_will",
            () -> new OdinsWillItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> AMULET_OF_LONGEVITY = ITEMS.register("amulet_of_longevity",
            () -> new AmuletOfLongevityItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> GAIAS_STANDARD = ITEMS.register("gaias_standard",
            () -> new GaiasStandardItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> DEVILS_HANDSHAKE = ITEMS.register("devils_handshake",
            () -> new DevilsHandshakeItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> FENRIRS_FANG = ITEMS.register("fenrirs_fang",
            () -> new FenrirsFangItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> CLAVES_SANCTI = ITEMS.register("claves_sancti",
            () -> new ClavesSanctiItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> STIKKS_STING = ITEMS.register("stikks_sting",
            () -> new StikksStingItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> HERCULES_MADNESS = ITEMS.register("hercules_madness",
            () -> new HerculesMadnessItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> FAFNIRS_TALON = ITEMS.register("fafnirs_talon",
            () -> new FafnirsTalonItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> URIELS_BRAND = ITEMS.register("uriels_brand",
            () -> new UrielsBrandItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> MURAMASA = ITEMS.register("muramasa",
            () -> new MuramasaItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> STAFF_OF_NULL = ITEMS.register("staff_of_null",
            () -> new StaffOfNullItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> RANKBREAKER = ITEMS.register("rankbreaker",
            () -> new RankbreakerItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> ARCTIC_ORB = ITEMS.register("arctic_orb",
            () -> new ArcticOrbItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> SOARING_AURA = ITEMS.register("soaring_aura",
            () -> new SoaringAuraItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> BERITHS_AGONY = ITEMS.register("beriths_agony",
            () -> new BerithsAgonyItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> ZWEIHANDER = ITEMS.register("zweihander",
            () -> new ZweihanderItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> APOCALYPSE_BLADE = ITEMS.register("apocalypse_blade",
            () -> new ApocalypseBladeItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> FROSTYS_REVENGE = ITEMS.register("frostys_revenge",
            () -> new FrostysRevengeItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> BOOMSTICK = ITEMS.register("boomstick",
            () -> new BoomstickItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> HECATES_DIADEM = ITEMS.register("hecates_diadem",
            () -> new HecatesDiademItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> ORB_OF_THE_MAGI = ITEMS.register("orb_of_the_magi",
            () -> new OrbOfTheMagiItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> LONGINUS_SPEAR = ITEMS.register("longinus_spear",
            () -> new LonginusSpearItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> VIRTUE_NECKLACE = ITEMS.register("virtue_necklace",
            () -> new VirtueNecklaceItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> DAWNING_STAR = ITEMS.register("dawning_star",
            () -> new DawningStarItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> BEAST_BLADE = ITEMS.register("beast_blade",
            () -> new BeastBladeItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> RHEAS_BLESSING = ITEMS.register("rheas_blessing",
            () -> new RheasBlessingItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> HOLY_OF_HOLIES = ITEMS.register("holy_of_holies",
            () -> new HolyOfHoliesItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    private ModItems() {}
}
