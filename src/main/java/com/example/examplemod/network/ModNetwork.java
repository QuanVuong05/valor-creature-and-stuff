package com.example.examplemod.network;

import com.example.examplemod.ExampleMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ExampleMod.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private ModNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(0, SkillActionPacket.class, SkillActionPacket::encode, SkillActionPacket::decode,
                SkillActionPacket::handle);
        CHANNEL.registerMessage(1, UltimateCooldownPacket.class, UltimateCooldownPacket::encode, UltimateCooldownPacket::decode,
                UltimateCooldownPacket::handle);
        CHANNEL.registerMessage(2, SouleaterCooldownPacket.class, SouleaterCooldownPacket::encode, SouleaterCooldownPacket::decode,
                SouleaterCooldownPacket::handle);
        CHANNEL.registerMessage(3, SoulShieldPacket.class, SoulShieldPacket::encode, SoulShieldPacket::decode,
                SoulShieldPacket::handle);
        CHANNEL.registerMessage(4, DemonStatePacket.class, DemonStatePacket::encode, DemonStatePacket::decode,
                DemonStatePacket::handle);
    }
}
