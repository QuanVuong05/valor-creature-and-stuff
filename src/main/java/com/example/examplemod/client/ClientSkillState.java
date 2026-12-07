package com.example.examplemod.client;

import net.minecraft.client.Minecraft;

/** Client copy of the cooldown of the ultimate (Doomfall), set by UltimateCooldownPacket. */
public final class ClientSkillState {
    private static long ultimateEnd; // game time
    private static int ultimateTotal = 1;

    private static long souleaterEnd;
    private static int souleaterTotal = 1;

    private static final java.util.Map<Integer, Integer> SOUL_STACKS = new java.util.HashMap<>();
    private static final java.util.Set<Integer> DEMON_STATE = new java.util.HashSet<>();

    private ClientSkillState() {
    }

    public static void setUltimateCooldown(int left, int total) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        ultimateEnd = mc.level.getGameTime() + left;
        ultimateTotal = Math.max(1, total);
    }

    /** Ticks left, with the partial tick. */
    public static float ultimateLeftTicks(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return 0.0F;
        return Math.max(0.0F, ultimateEnd - (mc.level.getGameTime() + partialTick));
    }

    /** 1 -> 0 while the cooldown runs. */
    public static float ultimatePercent(float partialTick) {
        return Math.min(1.0F, ultimateLeftTicks(partialTick) / ultimateTotal);
    }

    public static void setSouleaterCooldown(int left, int total) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        souleaterEnd = mc.level.getGameTime() + left;
        souleaterTotal = Math.max(1, total);
    }

    public static float souleaterLeftTicks(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return 0.0F;
        return Math.max(0.0F, souleaterEnd - (mc.level.getGameTime() + partialTick));
    }

    public static float souleaterPercent(float partialTick) {
        return Math.min(1.0F, souleaterLeftTicks(partialTick) / souleaterTotal);
    }

    public static boolean souleaterOnCooldown() {
        return souleaterLeftTicks(0.0F) > 0.0F;
    }

    /** Stacks of the soul shield of a player (set by SoulShieldPacket). */
    public static void setSoulStacks(int entityId, int stacks) {
        if (stacks <= 0) SOUL_STACKS.remove(entityId);
        else SOUL_STACKS.put(entityId, stacks);
    }

    public static int soulStacks(int entityId) {
        return SOUL_STACKS.getOrDefault(entityId, 0);
    }

    /** Demon State of a player (set by DemonStatePacket). */
    public static void setDemonState(int entityId, boolean active) {
        if (active) DEMON_STATE.add(entityId);
        else DEMON_STATE.remove(entityId);
    }

    public static boolean isDemonState(int entityId) {
        return DEMON_STATE.contains(entityId);
    }

    public static boolean ultimateOnCooldown() {
        return ultimateLeftTicks(0.0F) > 0.0F;
    }
}
