package com.valorcns.network;

import com.valorcns.ValorCnsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ValorCnsMod.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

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
        CHANNEL.registerMessage(5, PlayAnimationMessage.class, PlayAnimationMessage::encode, PlayAnimationMessage::decode,
                PlayAnimationMessage::handle);
        CHANNEL.registerMessage(6, DoomfallWarningPacket.class, DoomfallWarningPacket::encode, DoomfallWarningPacket::decode,
                DoomfallWarningPacket::handle);
        CHANNEL.registerMessage(7, DoomfallTargetPacket.class, DoomfallTargetPacket::encode, DoomfallTargetPacket::decode,
                DoomfallTargetPacket::handle);
        CHANNEL.registerMessage(8, FistSwingPacket.class, FistSwingPacket::encode, FistSwingPacket::decode,
                FistSwingPacket::handle);
        CHANNEL.registerMessage(9, ThunderstepActionPacket.class, ThunderstepActionPacket::encode,
                ThunderstepActionPacket::decode, ThunderstepActionPacket::handle);
        CHANNEL.registerMessage(10, ThunderstepSyncPacket.class, ThunderstepSyncPacket::encode,
                ThunderstepSyncPacket::decode, ThunderstepSyncPacket::handle);
        CHANNEL.registerMessage(11, StunnedSyncPacket.class, StunnedSyncPacket::encode,
                StunnedSyncPacket::decode, StunnedSyncPacket::handle);
        CHANNEL.registerMessage(12, ArrowStackSyncMessage.class, ArrowStackSyncMessage::encode,
                ArrowStackSyncMessage::decode, ArrowStackSyncMessage::handle);
        CHANNEL.registerMessage(13, SunBowLockMessage.class, SunBowLockMessage::encode,
                SunBowLockMessage::decode, SunBowLockMessage::handle);
        CHANNEL.registerMessage(14, AssemblePacket.class, AssemblePacket::encode, AssemblePacket::decode,
                AssemblePacket::handle);
    }
}
