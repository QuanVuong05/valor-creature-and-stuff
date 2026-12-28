package com.valorcns.network;

import com.valorcns.ValorCnsMod;
import com.valorcns.assemble.AssembleRecipes;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Client to server: the player pressed Assemble in the Mechanical Workbench at {@code pos} for the item {@code item}. */
public class AssemblePacket {
    private final BlockPos pos;
    private final ResourceLocation item;

    public AssemblePacket(BlockPos pos, ResourceLocation item) {
        this.pos = pos;
        this.item = item;
    }

    public static void encode(AssemblePacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeResourceLocation(msg.item);
    }

    public static AssemblePacket decode(FriendlyByteBuf buf) {
        return new AssemblePacket(buf.readBlockPos(), buf.readResourceLocation());
    }

    public static void handle(AssemblePacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            // The player must be next to a workbench
            if (!player.level().isLoaded(msg.pos)
                    || !player.level().getBlockState(msg.pos).is(ValorCnsMod.MECHANICAL_WORKBENCH.get())
                    || player.distanceToSqr(Vec3.atCenterOf(msg.pos)) > 64.0D) {
                return;
            }
            Item result = ForgeRegistries.ITEMS.getValue(msg.item);
            if (result != null && AssembleRecipes.assemble(player, result)) {
                player.level().playSound(null, msg.pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        });
        context.setPacketHandled(true);
    }
}
