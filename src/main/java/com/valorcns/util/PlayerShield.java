package com.valorcns.util;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The shield of a player is the BASE value of valor_cns:shield: that mod takes damage from the base value only
 * (modifiers are never touched), for players only, and not for true damage. Every shield of this mod adds to and takes
 * from that base value. Without valor_cns there is no shield (no vanilla absorption).
 */
public final class PlayerShield {
    public static final ResourceLocation SHIELD_ID = new ResourceLocation("valor_cns", "shield");

    private PlayerShield() {
    }

    private static AttributeInstance instance(ServerPlayer player) {
        Attribute attribute = ForgeRegistries.ATTRIBUTES.containsKey(SHIELD_ID) ? ForgeRegistries.ATTRIBUTES.getValue(SHIELD_ID) : null;
        return attribute == null ? null : player.getAttribute(attribute);
    }

    /** Whether the player has the shield attribute at all. */
    public static boolean available(ServerPlayer player) {
        return instance(player) != null;
    }

    /** What is left of the shield (hits eat it: valor_cns). */
    public static float get(ServerPlayer player) {
        AttributeInstance i = instance(player);
        return i == null ? 0.0F : (float) i.getBaseValue();
    }

    public static void set(ServerPlayer player, float value) {
        AttributeInstance i = instance(player);
        if (i != null) {
            i.setBaseValue(Math.max(0.0F, value));
        }
    }

    public static void add(ServerPlayer player, float amount) {
        set(player, get(player) + amount);
    }
}
