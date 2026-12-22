package com.valorcns.client;

/** Client-side copy of the Thunderstep state, for the HUD. Contains no Minecraft client classes. */
public final class ClientThunderstepState {
    /** Counts client ticks; the cooldown is measured against it. */
    public static long clientTicks = 0;

    public static int level = 1;
    public static int stacks = 0;
    public static boolean hasFreeCast = false;
    private static long cooldownEndTick = 0;
    private static int cooldownTotal = 1;
    public static int blastLevel = 1;
    private static long blastCooldownEndTick = 0;
    private static int blastCooldownTotal = 1;
    public static int ultLevel = 1;
    private static long ultCooldownEndTick = 0;
    private static int ultCooldownTotal = 1;
    /** Gathering Thunder sequence: 0 none, 1 rising, 2 hovering, 3 slamming (the client moves the player vertically). */
    public static int ultPhase = 0;
    /** End (in clientTicks) of the transformation after Gathering Thunder; 0 or in the past when there is none. */
    private static long formEndTick = 0;
    /** End (in clientTicks) of the time to use the empowered attack (Thunder Conductor); in the past when there is none. */
    private static long empoweredEndTick = 0;

    private ClientThunderstepState() {}

    /** Forget the state of the last world (logout): the next login sends the real one. */
    public static void reset() {
        level = 1;
        stacks = 0;
        hasFreeCast = false;
        cooldownEndTick = 0;
        cooldownTotal = 1;
        blastLevel = 1;
        blastCooldownEndTick = 0;
        blastCooldownTotal = 1;
        ultLevel = 1;
        ultCooldownEndTick = 0;
        ultCooldownTotal = 1;
        ultPhase = 0;
        formEndTick = 0;
        empoweredEndTick = 0;
    }

    public static void update(int newLevel, int cooldownRemaining, int newCooldownTotal, int newStacks, boolean freeCast,
                              int newBlastLevel, int blastRemaining, int newBlastTotal,
                              int newUltLevel, int ultRemaining, int newUltTotal, int newUltPhase, int formRemaining, int empoweredRemaining) {
        formEndTick = clientTicks + Math.max(0, formRemaining);
        empoweredEndTick = clientTicks + Math.max(0, empoweredRemaining);
        ultLevel = newUltLevel;
        ultCooldownTotal = Math.max(1, newUltTotal);
        ultCooldownEndTick = clientTicks + Math.min(ultRemaining, ultCooldownTotal);
        ultPhase = newUltPhase;
        blastLevel = newBlastLevel;
        blastCooldownTotal = Math.max(1, newBlastTotal);
        blastCooldownEndTick = clientTicks + Math.min(blastRemaining, blastCooldownTotal);
        level = newLevel;
        stacks = newStacks;
        hasFreeCast = freeCast;
        cooldownTotal = Math.max(1, newCooldownTotal);
        cooldownEndTick = clientTicks + Math.min(cooldownRemaining, cooldownTotal);
    }

    /** Ticks left to use the empowered attack (with the partial tick), 0 when there is none. */
    public static float empoweredRemainingTicks(float partialTick) {
        return Math.max(0.0F, empoweredEndTick - (clientTicks + partialTick));
    }

    /** Ticks left of the transformation of Gathering Thunder (with the partial tick), 0 when there is none. */
    public static float formRemainingTicks(float partialTick) {
        return Math.max(0.0F, formEndTick - (clientTicks + partialTick));
    }

    /** Remaining cooldown in ticks (fractional with partialTick), 0 when ready. */
    public static float remainingTicks(float partialTick) {
        return Math.max(0.0F, cooldownEndTick - (clientTicks + partialTick));
    }

    public static float blastRemainingTicks(float partialTick) {
        return Math.max(0.0F, blastCooldownEndTick - (clientTicks + partialTick));
    }

    public static float ultRemainingTicks(float partialTick) {
        return Math.max(0.0F, ultCooldownEndTick - (clientTicks + partialTick));
    }

    public static float ultRemainingFraction(float partialTick) {
        return Math.min(1.0F, ultRemainingTicks(partialTick) / ultCooldownTotal);
    }

    public static float blastRemainingFraction(float partialTick) {
        return Math.min(1.0F, blastRemainingTicks(partialTick) / blastCooldownTotal);
    }

    public static float remainingFraction(float partialTick) {
        return Math.min(1.0F, remainingTicks(partialTick) / cooldownTotal);
    }
}
