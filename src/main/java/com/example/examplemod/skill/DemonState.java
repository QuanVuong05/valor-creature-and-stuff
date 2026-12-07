package com.example.examplemod.skill;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/**
 * Demon State of a player: the state Maloch gets when its demon cleave hits, for 8s. It is not a mob effect, only a
 * timer saved in the player's data. While it lasts (see DemonStateEvents) every hit the player lands is true damage,
 * every basic attack heals 1% max health, and a Demon's Cleave cast in the state heals 8% max health per target hit
 * (max 5 targets).
 */
public final class DemonState {
    public static final int DURATION_TICKS = 160; // 8s
    public static final float BASIC_HEAL_PERCENT = 0.01F;
    public static final float SKILL_HEAL_PERCENT = 0.08F;
    public static final int SKILL_HEAL_MAX_TARGETS = 5;
    public static final ResourceLocation TRUE_DAMAGE_ID = new ResourceLocation("valor_items", "true_damage");
    private static final String TAG = "examplemod_demon_state_ticks";

    private DemonState() {
    }

    public static int getTicks(Player player) {
        return player.getPersistentData().getInt(TAG);
    }

    public static boolean isActive(Player player) {
        return getTicks(player) > 0;
    }

    /** (Re)starts the 8s. */
    public static void start(Player player) {
        player.getPersistentData().putInt(TAG, DURATION_TICKS);
    }

    public static void stop(Player player) {
        CompoundTag data = player.getPersistentData();
        if (data.contains(TAG)) data.remove(TAG);
        sync(player);
    }

    /** Every tick of the player on the server. */
    public static void tick(Player player) {
        int ticks = getTicks(player);
        if (ticks > 0) {
            player.getPersistentData().putInt(TAG, ticks - 1);
        }
        sync(player);
    }

    private static final String TAG_SYNCED = "examplemod_demon_state_synced";

    /** Tells everyone who sees the player when the Demon State starts or ends (the icon over his head), and once every 2s for new viewers. */
    private static void sync(Player player) {
        if (!(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)) return;
        boolean active = isActive(player);
        boolean synced = player.getPersistentData().getBoolean(TAG_SYNCED);
        if (active != synced || (active && player.tickCount % 40 == 0)) {
            player.getPersistentData().putBoolean(TAG_SYNCED, active);
            com.example.examplemod.network.ModNetwork.CHANNEL.send(
                    net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> serverPlayer),
                    new com.example.examplemod.network.DemonStatePacket(player.getId(), active));
        }
    }

    /** Passive: 35% armor penetration (valor_items:armor_penetration_percent) while holding the weapon, out of the Demon State. */
    public static final ResourceLocation PENETRATION_ID = new ResourceLocation("valor_items", "armor_penetration_percent");
    /** Value added to the attribute: 0.35 = 35% (the attribute is a fraction, not percent points). */
    public static final double PENETRATION_VALUE = 0.35;
    private static final java.util.UUID PENETRATION_UUID = java.util.UUID.fromString("5d0e6b3a-7c1f-4f0a-9a52-3c1d0f6b8e21");

    public static void updatePenetration(Player player) {
        net.minecraft.world.entity.ai.attributes.Attribute attribute =
                net.minecraftforge.registries.ForgeRegistries.ATTRIBUTES.getValue(PENETRATION_ID);
        if (attribute == null) return; // valor_items is not loaded
        net.minecraft.world.entity.ai.attributes.AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return; // the player does not have this attribute
        boolean wanted = !isActive(player) && DemonsCleaveSkill.isHolding(player);
        boolean has = instance.getModifier(PENETRATION_UUID) != null;
        if (wanted && !has) {
            instance.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(PENETRATION_UUID,
                    "Demon's Brand passive", PENETRATION_VALUE, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION));
        } else if (!wanted && has) {
            instance.removeModifier(PENETRATION_UUID);
        }
    }

    public static boolean isTrueDamage(DamageSource source) {
        return source.typeHolder().unwrapKey().map(key -> key.location().equals(TRUE_DAMAGE_ID)).orElse(false);
    }

    /** A valor_items:true_damage source dealt by the player, or null when that damage type does not exist. */
    public static DamageSource trueDamage(Player player) {
        Registry<DamageType> registry = player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        Optional<Holder.Reference<DamageType>> type =
                registry.getHolder(ResourceKey.create(Registries.DAMAGE_TYPE, TRUE_DAMAGE_ID));
        return type.map(holder -> new DamageSource(holder, player, player)).orElse(null);
    }
}
