package com.valorcns.network;

import com.valorcns.skill.ThunderstepSkill;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: the player pressed the Thunderstep cast key or the upgrade key. */
public class ThunderstepActionPacket {
    public static final int CAST = 0;
    public static final int UPGRADE = 1;
    public static final int CAST_BLAST = 2;
    public static final int UPGRADE_BLAST = 3;
    public static final int CAST_ULTIMATE = 4;
    public static final int UPGRADE_ULTIMATE = 5;

    private final int action;
    /** Movement keys at the moment of the press: forward (+1 W / -1 S) and strafe (+1 A / -1 D). */
    private final float forward;
    private final float strafe;
    /** Inventory slot of the fist an upgrade is for (-1 = the one in the main hand). */
    private final int slot;

    public ThunderstepActionPacket(int action) {
        this(action, 0.0F, 0.0F, -1);
    }

    /** Upgrade of the fist in the given inventory slot. */
    public static ThunderstepActionPacket upgrade(int action, int slot) {
        return new ThunderstepActionPacket(action, 0.0F, 0.0F, slot);
    }

    public ThunderstepActionPacket(int action, float forward, float strafe) {
        this(action, forward, strafe, -1);
    }

    private ThunderstepActionPacket(int action, float forward, float strafe, int slot) {
        this.action = action;
        this.forward = forward;
        this.strafe = strafe;
        this.slot = slot;
    }

    public static void encode(ThunderstepActionPacket message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.action);
        buffer.writeFloat(message.forward);
        buffer.writeFloat(message.strafe);
        buffer.writeByte(message.slot);
    }

    public static ThunderstepActionPacket decode(FriendlyByteBuf buffer) {
        return new ThunderstepActionPacket(buffer.readVarInt(), buffer.readFloat(), buffer.readFloat(), buffer.readByte());
    }

    public static void handle(ThunderstepActionPacket message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            net.minecraft.world.item.ItemStack target = message.slot >= 0 && message.slot < player.getInventory().getContainerSize()
                    ? player.getInventory().getItem(message.slot) : player.getMainHandItem();
            if (message.action == CAST) {
                ThunderstepSkill.tryCast(player, message.forward, message.strafe);
            } else if (message.action == UPGRADE) {
                ThunderstepSkill.tryUpgrade(player, target);
            } else if (message.action == CAST_BLAST) {
                com.valorcns.skill.ThunderBlastSkill.tryCast(player);
            } else if (message.action == UPGRADE_BLAST) {
                com.valorcns.skill.ThunderBlastSkill.tryUpgrade(player, target);
            } else if (message.action == CAST_ULTIMATE) {
                com.valorcns.skill.GatheringThunderSkill.tryCast(player);
            } else if (message.action == UPGRADE_ULTIMATE) {
                com.valorcns.skill.GatheringThunderSkill.tryUpgrade(player, target);
            }
        });
        ctx.setPacketHandled(true);
    }
}
