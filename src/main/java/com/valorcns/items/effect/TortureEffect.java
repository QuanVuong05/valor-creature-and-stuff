package com.valorcns.items.effect;

import com.valorcns.items.item.BerithsAgonyItem;
import com.valorcns.items.event.BlitzBladeEvents;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;

/**
 * Torture (Thong Kho), the effect of the Berith's Agony: once a second the target takes magic damage equal to a percent
 * of its CURRENT health (3%, it does not scale with anything). The magic damage is credited to the player that applied
 * it (his id is kept in the data of the target), so magic armor / magic penetration / magic lifesteal count.
 * The effect has no levels. See TortureEvents.
 */
public class TortureEffect extends MobEffect {
    /** Id of the player that applied the effect (kept on the target). */
    public static final String OWNER_TAG = "ValorTortureOwner";

    /** The effect lasts one tick more than the seconds, so the three damages come at 1s, 2s and 3s after it starts. */
    public static final int EXTRA_TICKS = 1;

    public TortureEffect() {
        super(MobEffectCategory.HARMFUL, 0x8E2DE2);
    }

    /** Once a second (the first tick of the effect, when it is applied, does not count). */
    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % 20 == EXTRA_TICKS && duration < totalTicks();
    }

    private static int totalTicks() {
        return (int) Math.round(BerithsAgonyItem.TORTURE_SECONDS * 20.0D) + EXTRA_TICKS;
    }

    @Override
    public void applyEffectTick(LivingEntity target, int amplifier) {
        if (target.level().isClientSide() || !target.isAlive()) {
            return;
        }
        float damage = (float) (target.getHealth() * BerithsAgonyItem.TORTURE_PERCENT / 100.0D);
        CompoundTag data = target.getPersistentData();
        if (data.hasUUID(OWNER_TAG)) {
            UUID ownerId = data.getUUID(OWNER_TAG);
            ServerPlayer owner = target.getServer() == null ? null : target.getServer().getPlayerList().getPlayer(ownerId);
            if (owner != null) {
                BlitzBladeEvents.dealMagicDamage(target, owner, damage, true);
            } // the player that applied it is not online: no damage
        } else {
            target.hurt(target.damageSources().magic(), damage); // given by a command: no owner
        }
    }

    @Override
    public void removeAttributeModifiers(LivingEntity target, AttributeMap attributes, int amplifier) {
        super.removeAttributeModifiers(target, attributes, amplifier);
        target.getPersistentData().remove(OWNER_TAG);
    }
}
