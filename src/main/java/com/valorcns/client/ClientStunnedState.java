package com.valorcns.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/** Which entities are stunned, as the server told this client (see StunnedSyncPacket). */
public final class ClientStunnedState {
    private static final Map<Integer, Long> END_TICK = new HashMap<>();

    private ClientStunnedState() {
    }

    public static void set(int entityId, int durationTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        if (durationTicks <= 0) {
            END_TICK.remove(entityId);
        } else {
            END_TICK.put(entityId, mc.level.getGameTime() + durationTicks);
        }
    }

    public static boolean isStunned(LivingEntity entity) {
        if (com.valorcns.effect.AirborneEvents.isStunned(entity)) return true; // the own player knows its effects
        Long end = END_TICK.get(entity.getId());
        if (end == null) return false;
        if (entity.level().getGameTime() >= end) {
            END_TICK.remove(entity.getId());
            return false;
        }
        return true;
    }

    public static void clear() {
        END_TICK.clear();
    }
}
