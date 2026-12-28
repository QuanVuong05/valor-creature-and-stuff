package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.item.BladeOfEternityItem;
import com.valorcns.items.network.ModNetwork;
import com.valorcns.items.network.NirvanaStatePacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.network.PacketDistributor;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.level.GameType;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Blade of Eternity - "Nirvana" (Phuc Sinh): the death of the wearer is cancelled; for 3 s the player is a spectator
 * held at the place where they fell, then they return there with 30% max health. Cooldown 150 s (survives death and
 * relogging). Deaths that bypass invulnerability (void, /kill) are not saved.
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class BladeOfEternityEvents {
    /** Half width of the particle quad and the height of its center above the feet: the lower edge of the quad stays
     *  at -0.6 (as it was with half width 1.5 and center 0.9), so a bigger particle grows upward, not into the ground. */
    private static final double PARTICLE_HALF_SIZE = 2.25D;
    private static final double PARTICLE_CENTER_Y = 0.9D - 1.5D + PARTICLE_HALF_SIZE;

    private static final String COOLDOWN_END_TAG = "ValorNirvanaCooldownEnd";
    private static final String REVIVE_END_TAG = "ValorNirvanaReviveEnd";
    private static final String MODE_TAG = "ValorNirvanaMode";
    private static final String X_TAG = "ValorNirvanaX";
    private static final String Y_TAG = "ValorNirvanaY";
    private static final String Z_TAG = "ValorNirvanaZ";
    private static final String YAW_TAG = "ValorNirvanaYaw";
    private static final String PITCH_TAG = "ValorNirvanaPitch";

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide) {
            return;
        }
        var data = player.getPersistentData();
        long now = player.level().getGameTime();
        if (data.getLong(REVIVE_END_TAG) != 0L || data.getLong(COOLDOWN_END_TAG) > now
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || !BladeOfEternityItem.isEquipped(player)) {
            return;
        }
        event.setCanceled(true);
        int delay = Math.max(1, (int) Math.round(BladeOfEternityItem.NIRVANA_DELAY_SECONDS * 20.0D));
        data.putLong(REVIVE_END_TAG, now + delay);
        data.putLong(COOLDOWN_END_TAG, now + BladeOfEternityItem.NIRVANA_COOLDOWN_SECONDS * 20L);
        data.putInt(MODE_TAG, player.gameMode.getGameModeForPlayer().getId());
        data.putDouble(X_TAG, player.getX());
        data.putDouble(Y_TAG, player.getY());
        data.putDouble(Z_TAG, player.getZ());
        data.putFloat(YAW_TAG, player.getYRot());
        data.putFloat(PITCH_TAG, player.getXRot());
        player.setHealth(1.0F);
        player.clearFire();
        player.setGameMode(GameType.SPECTATOR);
        // locked like stunned while waiting (own effect: no stun particles), no particles, no icon
        player.addEffect(new MobEffectInstance(com.valorcns.init.ModEffects.RESURRECTING.get(), delay + 10, 0, false, false, false));
        sync(player);
    }

    private static void sync(ServerPlayer player) {
        int left = (int) Math.max(0L,
                player.getPersistentData().getLong(COOLDOWN_END_TAG) - player.level().getGameTime());
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new NirvanaStatePacket(left, BladeOfEternityItem.NIRVANA_COOLDOWN_SECONDS * 20));
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        var data = player.getPersistentData();
        long end = data.getLong(REVIVE_END_TAG);
        if (end == 0L) {
            return;
        }
        if (player.level().getGameTime() >= end) {
            finish(player);
            return;
        }
        long left = end - player.level().getGameTime();
        player.displayClientMessage(Component.translatable("message.valor_cns.nirvana.resurrect",
                String.format(java.util.Locale.ROOT, "%.1f", left / 20.0D)), true);
        // held where they fell
        double x = data.getDouble(X_TAG);
        double y = data.getDouble(Y_TAG);
        double z = data.getDouble(Z_TAG);
        if (player.distanceToSqr(x, y, z) > 0.0004D) {
            player.teleportTo(x, y, z);
        }
    }

    private static void finish(ServerPlayer player) {
        var data = player.getPersistentData();
        data.putLong(REVIVE_END_TAG, 0L);
        player.removeEffect(com.valorcns.init.ModEffects.RESURRECTING.get());
        GameType mode = GameType.byId(data.getInt(MODE_TAG));
        player.setGameMode(mode == GameType.SPECTATOR ? GameType.SURVIVAL : mode);
        player.teleportTo(data.getDouble(X_TAG), data.getDouble(Y_TAG), data.getDouble(Z_TAG));
        player.setYRot(data.getFloat(YAW_TAG));
        player.setXRot(data.getFloat(PITCH_TAG));
        player.clearFire();
        player.fallDistance = 0.0F;
        player.setDeltaMovement(0.0D, 0.0D, 0.0D);
        player.hurtMarked = true;
        player.setHealth((float) (player.getMaxHealth() * BladeOfEternityItem.NIRVANA_HEALTH_PERCENT / 100.0D));
        player.invulnerableTime = 40;
        if (player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            // count 0: "speed" x carries the half width of the quad (4.5 blocks wide)
            serverLevel.sendParticles(com.valorcns.items.registry.ModParticles.RESURRECTION.get(),
                    player.getX(), player.getY() + PARTICLE_CENTER_Y, player.getZ(),
                    0, PARTICLE_HALF_SIZE, 0.0D, 0.0D, 1.0D);
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                net.minecraft.sounds.SoundEvents.TOTEM_USE, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** Logging in during the 3 s: the revive is finished at once. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && player.getPersistentData().getLong(REVIVE_END_TAG) != 0L) {
            finish(player);
        }
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    /** The cooldown survives death. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        event.getEntity().getPersistentData().putLong(COOLDOWN_END_TAG,
                event.getOriginal().getPersistentData().getLong(COOLDOWN_END_TAG));
    }

    private BladeOfEternityEvents() {}
}
