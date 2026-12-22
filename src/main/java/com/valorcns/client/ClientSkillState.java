package com.valorcns.client;

import net.minecraft.client.Minecraft;

/** Client copy of the cooldown of the ultimate (Doomfall), set by UltimateCooldownPacket. */
public final class ClientSkillState {
    private static long ultimateEnd; // game time
    private static int ultimateTotal = 1;

    private static long souleaterEnd;
    private static int souleaterTotal = 1;

    private static final java.util.Map<Integer, Integer> SOUL_STACKS = new java.util.HashMap<>();
    private static final java.util.Set<Integer> DEMON_STATE = new java.util.HashSet<>();
    /** entity id -> game time at which its Demon State ends (for the HUD timer). */
    private static final java.util.Map<Integer, Long> DEMON_STATE_END = new java.util.HashMap<>();

    private ClientSkillState() {
    }

    /** Forget everything of the last world (the game times of two worlds have nothing to do with each other). */
    public static void reset() {
        ultimateEnd = 0L;
        souleaterEnd = 0L;
        SOUL_STACKS.clear();
        DEMON_STATE.clear();
        DEMON_STATE_END.clear();
    }

    public static void setUltimateCooldown(int left, int total) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        ultimateEnd = mc.level.getGameTime() + Math.min(left, Math.max(1, total));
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
        souleaterEnd = mc.level.getGameTime() + Math.min(left, Math.max(1, total));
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
    public static void setDemonState(int entityId, boolean active, int ticksLeft) {
        if (active) {
            DEMON_STATE.add(entityId);
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) DEMON_STATE_END.put(entityId, mc.level.getGameTime() + Math.max(0, ticksLeft));
        } else {
            DEMON_STATE.remove(entityId);
            DEMON_STATE_END.remove(entityId);
        }
    }

    /** Ticks left of the Demon State of that player (with the partial tick), 0 if he is not in it. */
    public static float demonStateLeftTicks(int entityId, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        Long end = DEMON_STATE_END.get(entityId);
        if (mc.level == null || end == null) return 0.0F;
        return Math.max(0.0F, end - (mc.level.getGameTime() + partialTick));
    }

    public static boolean isDemonState(int entityId) {
        return DEMON_STATE.contains(entityId);
    }

    public static boolean ultimateOnCooldown() {
        return ultimateLeftTicks(0.0F) > 0.0F;
    }
}
