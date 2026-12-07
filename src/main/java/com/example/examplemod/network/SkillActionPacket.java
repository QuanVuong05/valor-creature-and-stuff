package com.example.examplemod.network;

import com.example.examplemod.skill.DemonsCleaveSkill;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client to server: the player pressed the skill key (USE) or the upgrade button (UPGRADE) of the Demon's Cleave. */
public class SkillActionPacket {
    public static final int USE = 0;
    public static final int UPGRADE = 1;
    public static final int USE_ULTIMATE = 2;
    public static final int UPGRADE_ULTIMATE = 3;
    public static final int USE_SOULEATER = 4;
    public static final int UPGRADE_SOULEATER = 5;

    private final int action;

    public SkillActionPacket(int action) {
        this.action = action;
    }

    public static void encode(SkillActionPacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action);
    }

    public static SkillActionPacket decode(FriendlyByteBuf buf) {
        return new SkillActionPacket(buf.readByte());
    }

    public static void handle(SkillActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            if (msg.action == USE) {
                DemonsCleaveSkill.use(player);
            } else if (msg.action == UPGRADE) {
                DemonsCleaveSkill.upgrade(player);
            } else if (msg.action == USE_ULTIMATE) {
                com.example.examplemod.skill.DoomfallSkill.use(player);
            } else if (msg.action == UPGRADE_ULTIMATE) {
                com.example.examplemod.skill.DoomfallSkill.upgrade(player);
            } else if (msg.action == USE_SOULEATER) {
                com.example.examplemod.skill.SouleaterSkill.use(player);
            } else if (msg.action == UPGRADE_SOULEATER) {
                com.example.examplemod.skill.SouleaterSkill.upgrade(player);
            }
        });
        context.setPacketHandled(true);
    }
}
