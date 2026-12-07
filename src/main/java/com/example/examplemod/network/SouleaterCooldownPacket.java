package com.example.examplemod.network;

import com.example.examplemod.client.ClientSkillState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: cooldown left of the Souleater skill and its full length, for the HUD. */
public class SouleaterCooldownPacket {
    private final int left;
    private final int total;

    public SouleaterCooldownPacket(int left, int total) {
        this.left = left;
        this.total = total;
    }

    public static void encode(SouleaterCooldownPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.left);
        buf.writeInt(msg.total);
    }

    public static SouleaterCooldownPacket decode(FriendlyByteBuf buf) {
        return new SouleaterCooldownPacket(buf.readInt(), buf.readInt());
    }

    public static void handle(SouleaterCooldownPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSkillState.setSouleaterCooldown(msg.left, msg.total)));
        context.setPacketHandled(true);
    }
}
