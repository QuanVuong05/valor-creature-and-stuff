package com.valorcns.network;

import com.valorcns.client.ClientThunderstepState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: skill level, cooldown, passive stacks and free cast state for the HUD. */
public class ThunderstepSyncPacket {
    private final int level;
    private final int cooldownRemaining;
    private final int cooldownTotal;
    private final int stacks;
    private final boolean hasFreeCast;
    private final int blastLevel;
    private final int blastCooldownRemaining;
    private final int blastCooldownTotal;
    private final int ultLevel;
    private final int ultCooldownRemaining;
    private final int ultCooldownTotal;
    private final int ultPhase;
    private final int formRemaining;
    private final int empoweredRemaining;

    public ThunderstepSyncPacket(int level, int cooldownRemaining, int cooldownTotal, int stacks, boolean hasFreeCast,
                                 int blastLevel, int blastCooldownRemaining, int blastCooldownTotal,
                                 int ultLevel, int ultCooldownRemaining, int ultCooldownTotal, int ultPhase, int formRemaining, int empoweredRemaining) {
        this.formRemaining = formRemaining;
        this.empoweredRemaining = empoweredRemaining;
        this.ultLevel = ultLevel;
        this.ultCooldownRemaining = ultCooldownRemaining;
        this.ultCooldownTotal = ultCooldownTotal;
        this.ultPhase = ultPhase;
        this.blastLevel = blastLevel;
        this.blastCooldownRemaining = blastCooldownRemaining;
        this.blastCooldownTotal = blastCooldownTotal;
        this.level = level;
        this.cooldownRemaining = cooldownRemaining;
        this.cooldownTotal = cooldownTotal;
        this.stacks = stacks;
        this.hasFreeCast = hasFreeCast;
    }

    public static void encode(ThunderstepSyncPacket message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.level);
        buffer.writeVarInt(message.cooldownRemaining);
        buffer.writeVarInt(message.cooldownTotal);
        buffer.writeVarInt(message.stacks);
        buffer.writeBoolean(message.hasFreeCast);
        buffer.writeVarInt(message.blastLevel);
        buffer.writeVarInt(message.blastCooldownRemaining);
        buffer.writeVarInt(message.blastCooldownTotal);
        buffer.writeVarInt(message.ultLevel);
        buffer.writeVarInt(message.ultCooldownRemaining);
        buffer.writeVarInt(message.ultCooldownTotal);
        buffer.writeVarInt(message.ultPhase);
        buffer.writeVarInt(message.formRemaining);
        buffer.writeVarInt(message.empoweredRemaining);
    }

    public static ThunderstepSyncPacket decode(FriendlyByteBuf buffer) {
        return new ThunderstepSyncPacket(
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readBoolean(),
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readVarInt(),
                buffer.readVarInt()
        );
    }

    public static void handle(ThunderstepSyncPacket message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> ClientThunderstepState.update(message.level, message.cooldownRemaining, message.cooldownTotal, message.stacks, message.hasFreeCast,
                message.blastLevel, message.blastCooldownRemaining, message.blastCooldownTotal,
                message.ultLevel, message.ultCooldownRemaining, message.ultCooldownTotal, message.ultPhase,
                message.formRemaining, message.empoweredRemaining)));
        ctx.setPacketHandled(true);
    }
}
