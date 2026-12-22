package com.valorcns.network;

import com.valorcns.skill.DoomfallSkill;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: the spot picked with the mouse (top-down view); sent right before the Doomfall cast. */
public class DoomfallTargetPacket {
    private final double x;
    private final double y;
    private final double z;

    public DoomfallTargetPacket(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static void encode(DoomfallTargetPacket m, FriendlyByteBuf buf) {
        buf.writeDouble(m.x);
        buf.writeDouble(m.y);
        buf.writeDouble(m.z);
    }

    public static DoomfallTargetPacket decode(FriendlyByteBuf buf) {
        return new DoomfallTargetPacket(buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void handle(DoomfallTargetPacket m, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) DoomfallSkill.setTarget(player, new Vec3(m.x, m.y, m.z));
        });
        ctx.setPacketHandled(true);
    }
}
