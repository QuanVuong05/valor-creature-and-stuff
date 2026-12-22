package com.valorcns.network;

import com.valorcns.skill.DemonsCleaveSkill;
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
    /** Inventory slot of the weapon an upgrade is for (-1 = the weapon in the main hand). */
    private final int slot;

    public SkillActionPacket(int action) {
        this(action, -1);
    }

    public SkillActionPacket(int action, int slot) {
        this.action = action;
        this.slot = slot;
    }

    public static void encode(SkillActionPacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action);
        buf.writeByte(msg.slot);
    }

    public static SkillActionPacket decode(FriendlyByteBuf buf) {
        int action = buf.readByte();
        return new SkillActionPacket(action, buf.readByte());
    }

    public static void handle(SkillActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            net.minecraft.world.item.ItemStack target = msg.slot >= 0 && msg.slot < player.getInventory().getContainerSize()
                    ? player.getInventory().getItem(msg.slot) : player.getMainHandItem();
            if (msg.action == USE) {
                DemonsCleaveSkill.use(player);
            } else if (msg.action == UPGRADE) {
                DemonsCleaveSkill.upgrade(player, target);
            } else if (msg.action == USE_ULTIMATE) {
                com.valorcns.skill.DoomfallSkill.use(player);
            } else if (msg.action == UPGRADE_ULTIMATE) {
                com.valorcns.skill.DoomfallSkill.upgrade(player, target);
            } else if (msg.action == USE_SOULEATER) {
                com.valorcns.skill.SouleaterSkill.use(player);
            } else if (msg.action == UPGRADE_SOULEATER) {
                com.valorcns.skill.SouleaterSkill.upgrade(player, target);
            }
        });
        context.setPacketHandled(true);
    }
}
