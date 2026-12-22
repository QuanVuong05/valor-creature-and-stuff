package com.valorcns.items.event;

import com.valorcns.items.ValorItems;
import com.valorcns.items.item.OrbOfTheMagiItem;
import com.valorcns.items.network.BideStatePacket;
import com.valorcns.items.network.ModNetwork;
import com.valorcns.items.registry.ModAttributes;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

/**
 * Orb of the Magi.
 * <ul>
 *   <li>Bide: every minute the orb is worn gives a stack (+1.2 magic damage, +12 max health), up to 10. The time
 *       counts only while the orb is worn; the progress is kept when it is taken off, and after dying. The bonus
 *       only works while the orb is worn (transient attribute modifiers, recalculated every second).</li>
 *   <li>From the Ashes: every time the experience level of the wearer goes up, he recovers 20% of his max health and
 *       10% of his max mana in 5 batches (a fifth of each every 0.6 seconds), 3 seconds in total. Leveling up
 *       again while recovering starts the 5 batches again (it does not stack).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = ValorItems.MODID)
public final class OrbOfTheMagiEvents {
    private static final String BIDE_SECONDS_TAG = "ValorBideSeconds";
    private static final String LAST_LEVEL_TAG = "ValorAshesLastLevel";
    private static final String ASHES_BATCHES_TAG = "ValorAshesBatchesLeft";
    private static final String ASHES_DELAY_TAG = "ValorAshesDelay";

    /** Ticks after respawning in which health and mana that were full stay full while the max values grow. */
    private static final int RESPAWN_WINDOW_TICKS = 60;
    private static final String RESPAWN_WINDOW_TAG = "ValorBideRespawnWindow";
    private static final String RESPAWN_LAST_MAX_HEALTH_TAG = "ValorBideRespawnMaxHealth";
    private static final String RESPAWN_LAST_MAX_MANA_TAG = "ValorBideRespawnMaxMana";

    private static final UUID BIDE_MAGIC_DAMAGE_UUID = UUID.fromString("3f6a9c1e-7d24-4b85-a0e3-91c5d28b7f46");
    private static final UUID BIDE_MAX_HEALTH_UUID = UUID.fromString("c82d5b07-1e94-4a63-b7f0-6a3e49d1c25a");

    // ---- Bide ----

    /** Stacks of Bide for this much time worn. */
    private static int stacksFor(int seconds) {
        return Math.min(OrbOfTheMagiItem.BIDE_MAX_STACKS, Math.max(0, seconds / OrbOfTheMagiItem.BIDE_INTERVAL_SECONDS));
    }

    private static void setModifier(Player player, Attribute attribute, UUID id, String name, double amount) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier current = instance.getModifier(id);
        if (amount <= 0.0D) {
            if (current != null) {
                instance.removeModifier(id);
            }
            return;
        }
        if (current != null && current.getAmount() == amount) {
            return;
        }
        if (current != null) {
            instance.removeModifier(id);
        }
        instance.addTransientModifier(new AttributeModifier(id, name, amount, AttributeModifier.Operation.ADDITION));
    }

    private static void tickBide(ServerPlayer player, CompoundTag data) {
        if (data.getInt(RESPAWN_WINDOW_TAG) > 0) {
            return; // right after respawning the Curios slots may not be loaded yet: "not worn" would be a false alarm
        }
        boolean worn = OrbOfTheMagiItem.isEquipped(player);
        int seconds = data.getInt(BIDE_SECONDS_TAG);
        int maxSeconds = OrbOfTheMagiItem.BIDE_MAX_STACKS * OrbOfTheMagiItem.BIDE_INTERVAL_SECONDS;
        if (worn && player.isAlive() && !player.isSpectator() && seconds < maxSeconds) {
            seconds++;
            data.putInt(BIDE_SECONDS_TAG, seconds);
        }
        int stacks = applyBideBonus(player, worn, seconds);
        // for the HUD (every second: it also covers logging in and taking the orb on or off)
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new BideStatePacket(stacks));
    }

    /** Puts the attribute modifiers of Bide for the time worn so far (none if the orb is not worn). Returns the stacks. */
    private static int applyBideBonus(ServerPlayer player, boolean worn, int seconds) {
        int stacks = worn ? stacksFor(seconds) : 0;
        setModifier(player, ModAttributes.MAGIC_DAMAGE.get(), BIDE_MAGIC_DAMAGE_UUID,
                "valor_cns:orb_of_the_magi_bide_magic_damage", stacks * OrbOfTheMagiItem.BIDE_MAGIC_DAMAGE_PER_STACK);
        setModifier(player, Attributes.MAX_HEALTH, BIDE_MAX_HEALTH_UUID,
                "valor_cns:orb_of_the_magi_bide_max_health", stacks * OrbOfTheMagiItem.BIDE_MAX_HEALTH_PER_STACK);
        return stacks;
    }

    /**
     * The seconds after respawning: the bonus comes back at once (every tick, so it is there the moment the Curios
     * slot is loaded) and health and mana that were full stay full when their maximum grows. Whoever was hurt in
     * the meantime is not healed.
     */
    private static void tickRespawnWindow(ServerPlayer player, CompoundTag data) {
        int left = data.getInt(RESPAWN_WINDOW_TAG);
        if (left <= 0) {
            return;
        }
        data.putInt(RESPAWN_WINDOW_TAG, left - 1);
        int seconds = data.getInt(BIDE_SECONDS_TAG);
        // Only put the bonus (back). A modifier that is already there (e.g. kept by a max health fix mod) is never
        // removed here: the slot not being loaded yet does not mean the orb was taken off. The normal tick removes it
        // after the window if the orb is really not worn.
        if (OrbOfTheMagiItem.isEquipped(player)) {
            applyBideBonus(player, true, seconds);
        }
        int stacks = stacksFor(seconds);
        if (left == 1 || left == RESPAWN_WINDOW_TICKS) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new BideStatePacket(stacks));
        }

        float maxHealth = player.getMaxHealth();
        if (player.isAlive() && player.getHealth() >= data.getFloat(RESPAWN_LAST_MAX_HEALTH_TAG) - 0.01F) {
            player.setHealth(maxHealth);
        }
        data.putFloat(RESPAWN_LAST_MAX_HEALTH_TAG, maxHealth);

        double maxMana = ManaEvents.getMaxMana(player);
        if (ManaEvents.getMana(player) >= data.getDouble(RESPAWN_LAST_MAX_MANA_TAG) - 0.01D) {
            ManaEvents.setMana(player, maxMana);
        }
        data.putDouble(RESPAWN_LAST_MAX_MANA_TAG, maxMana);
    }

    // ---- From the Ashes ----

    private static int batchDelayTicks() {
        return Math.max(1, OrbOfTheMagiItem.ASHES_DURATION_SECONDS * 20 / OrbOfTheMagiItem.ASHES_BATCHES);
    }

    private static void tickAshes(ServerPlayer player, CompoundTag data) {
        int level = player.experienceLevel;
        if (!data.contains(LAST_LEVEL_TAG)) {
            data.putInt(LAST_LEVEL_TAG, level); // the first time: the levels he already has do not count
        } else {
            int last = data.getInt(LAST_LEVEL_TAG);
            if (level != last) {
                data.putInt(LAST_LEVEL_TAG, level);
                if (level > last && player.isAlive() && OrbOfTheMagiItem.isEquipped(player)) {
                    data.putInt(ASHES_BATCHES_TAG, OrbOfTheMagiItem.ASHES_BATCHES);
                    data.putInt(ASHES_DELAY_TAG, batchDelayTicks());
                }
            }
        }

        int batches = data.getInt(ASHES_BATCHES_TAG);
        if (batches <= 0) {
            return;
        }
        if (!player.isAlive() || !OrbOfTheMagiItem.isEquipped(player)) {
            data.putInt(ASHES_BATCHES_TAG, 0); // died or took the orb off: the recovery stops
            return;
        }
        int delay = data.getInt(ASHES_DELAY_TAG) - 1;
        if (delay > 0) {
            data.putInt(ASHES_DELAY_TAG, delay);
            return;
        }
        // a batch: a fifth of the 20% health and of the 10% mana
        double fraction = 1.0D / OrbOfTheMagiItem.ASHES_BATCHES;
        player.heal((float) (player.getMaxHealth() * OrbOfTheMagiItem.ASHES_HEALTH_PERCENT / 100.0D * fraction));
        ManaEvents.addMana(player, ManaEvents.getMaxMana(player) * OrbOfTheMagiItem.ASHES_MANA_PERCENT / 100.0D * fraction);
        data.putInt(ASHES_BATCHES_TAG, batches - 1);
        data.putInt(ASHES_DELAY_TAG, batchDelayTicks());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        tickAshes(player, data);
        tickRespawnWindow(player, data);
        if (player.tickCount % 20 == 0) {
            tickBide(player, data);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        CompoundTag now = event.getEntity().getPersistentData();
        // the Bide progress is kept after dying; a recovery in progress is not
        now.putInt(BIDE_SECONDS_TAG, old.getInt(BIDE_SECONDS_TAG));
        now.putInt(ASHES_BATCHES_TAG, 0);
        now.putInt(ASHES_DELAY_TAG, 0);
        now.putInt(RESPAWN_WINDOW_TAG, 0);
        now.remove(LAST_LEVEL_TAG); // starts again from the current level, without counting as a level up
    }

    /** After dying: the Bide bonus is put back at once and the health starts full, counting the max health it gives. */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.isEndConquered() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        int seconds = data.getInt(BIDE_SECONDS_TAG);
        if (stacksFor(seconds) <= 0) {
            return;
        }
        if (OrbOfTheMagiItem.isEquipped(player)) {
            applyBideBonus(player, true, seconds);
        } // else: the slots may not be loaded yet; the window below puts the bonus when they are
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new BideStatePacket(stacksFor(seconds)));
        player.setHealth(player.getMaxHealth()); // a respawn is full health
        data.putFloat(RESPAWN_LAST_MAX_HEALTH_TAG, player.getMaxHealth());
        data.putDouble(RESPAWN_LAST_MAX_MANA_TAG, ManaEvents.getMaxMana(player));
        data.putInt(RESPAWN_WINDOW_TAG, RESPAWN_WINDOW_TICKS);
    }

    private OrbOfTheMagiEvents() {}
}
