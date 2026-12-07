package com.example.examplemod.network;

import com.example.examplemod.client.ClientSkillState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server to client: the stacks of the soul shield of the entity with this id (so the other players see the effect too). */
public class SoulShieldPacket {
    private final int a;
    private final int b;

    public SoulShieldPacket(int a, int b) {
        this.a = a;
        this.b = b;
    }

    public static void encode(SoulShieldPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.a);
        buf.writeInt(msg.b);
    }

    public static SoulShieldPacket decode(FriendlyByteBuf buf) {
        return new SoulShieldPacket(buf.readInt(), buf.readInt());
    }

    public static void handle(SoulShieldPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSkillState.setSoulStacks(msg.a, msg.b)));
        context.setPacketHandled(true);
    }
}
