package com.valorcns.skill;

import com.valorcns.init.ModSounds;
import com.valorcns.ValorCnsMod;
import com.valorcns.network.ModNetwork;
import com.valorcns.entity.LightningProjectileEntity;
import com.valorcns.entity.LightningStrikeEntity;
import com.valorcns.util.FistUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import com.valorcns.item.ThunderLordFistItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Basic attack of Thunder Lord's Fist: every swing shoots the lightning projectile of the Bolt Baron in the look direction.
 * The client says every tick that the attack key is held with the fist (FistSwingPacket); the server only accepts a swing once
 * the attack cooldown (20 / attack speed ticks) has passed, and shoots after the wind-up of the punch.
 */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class FistCombat {
    /** The punch lands after this part of the cooldown (the upswing of the Better Combat animation). */
    private static final double SWING_DELAY_FRACTION = 0.5D;

    /** Lightning Strike (after Thunderstep): 3 strikes in a straight line, 4, 8 and 12 blocks in front of the player. */
    private static final int STRIKE_COUNT = 3;
    private static final double FIRST_STRIKE_DISTANCE = 4.0D;
    private static final double STRIKE_SPACING = 4.0D;
    /** Reach of the empowered attack (the farthest strike): also the range of Thunder Blast. */
    public static final double EMPOWERED_RANGE = FIRST_STRIKE_DISTANCE + (STRIKE_COUNT - 1) * STRIKE_SPACING;
    private static final int FIRST_STRIKE_DELAY = 2;
    private static final int STRIKE_INTERVAL = 4;
    /** After Thunderstep / Thunder Blast, the next attack within this many ticks (8 seconds) is a Lightning Strike. */
    public static final int EMPOWER_TICKS = 8 * 20;

    /** The animation of the empowered attack (PlayerAnimator): a copy of Better Combat's thunderlord_projectile_2. */
    private static final net.minecraft.resources.ResourceLocation EMPOWERED_ANIMATION =
            new net.minecraft.resources.ResourceLocation(ValorCnsMod.MODID, "thunderlord_projectile_2_skill");
    /** endTick of that animation: it is sped up so that it takes as long as the attack cooldown, like Better Combat does. */
    private static final float EMPOWERED_ANIMATION_TICKS = 30.0F;

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static final class State {
        long lastStart = -1000;
        long pendingTick = -1;
        int wait;
        long lastBlockClick = -1000;
        long empoweredUntil = -1;
    }

    private FistCombat() {
    }

    private static double cooldownTicks(ServerPlayer player) {
        return 20.0D / Math.max(0.1D, player.getAttributeValue(Attributes.ATTACK_SPEED));
    }

    public static void requestShot(ServerPlayer player) {
        if (!(player.getMainHandItem().getItem() instanceof ThunderLordFistItem) || player.isSpectator()
                || com.valorcns.effect.AirborneEvents.isDisabled(player) || ThunderstepSkill.isAttackLocked(player)
                || GatheringThunderSkill.isCasting(player)) return;
        State s = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        long now = player.level().getGameTime();
        if (s.pendingTick >= 0 || now == s.lastBlockClick) return;
        if (now - s.lastStart < cooldownTicks(player) - 1.0D) return; // the cooldown is the attack speed: no faster fire
        s.pendingTick = now;
        if (s.empoweredUntil > now) {
            // The empowered attack plays thunderlord_projectile_2 for everyone who can see the player
            ModNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                    new com.valorcns.network.PlayAnimationMessage(player.getId(), EMPOWERED_ANIMATION,
                            (float) (EMPOWERED_ANIMATION_TICKS / cooldownTicks(player))));
        }
        s.wait = Mth.clamp((int) Math.round(cooldownTicks(player) * SWING_DELAY_FRACTION), 1, 20);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        State s = STATES.get(player.getUUID());
        if (s == null || s.pendingTick < 0) return;
        if (GatheringThunderSkill.isCasting(player)) {
            s.pendingTick = -1; // Gathering Thunder started: the swing is cancelled
            return;
        }
        long now = player.level().getGameTime();
        if (now - s.pendingTick < s.wait) return;
        long start = s.pendingTick;
        s.pendingTick = -1;
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof ThunderLordFistItem)) return;
        s.lastStart = start;
        if (s.empoweredUntil > player.level().getGameTime()) {
            s.empoweredUntil = -1;
            ThunderstepSkill.sync(player); // the HUD timer of the empowered attack ends
            castLightning(player); // the swing after Thunderstep is the Lightning Strike instead of a bolt
        } else {
            fire(player);
        }
        stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
    }

    /** Thunderstep ended: the next attack becomes a Lightning Strike. */
    public static void grantLightningStrike(ServerPlayer player) {
        STATES.computeIfAbsent(player.getUUID(), id -> new State()).empoweredUntil =
                player.level().getGameTime() + EMPOWER_TICKS;
        ThunderstepSkill.sync(player); // the HUD shows the time left of the empowered attack
    }

    /** Ticks left to use the empowered attack (0 when there is none), for the HUD. */
    public static int empoweredRemaining(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        return s == null ? 0 : (int) Math.max(0L, s.empoweredUntil - player.level().getGameTime());
    }

    /** 3 lightning strikes in a straight line along the (horizontal) look direction, one after another. */
    public static void castLightning(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 dir = Vec3.directionFromRotation(0.0F, player.getYRot());
        float damage = FistUtil.strikeDamage(player);
        float heal = FistUtil.strikeHeal(player);
        if (damage <= 0.0F) return;
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.LIGHTNING_STRIKE.get(),
                SoundSource.PLAYERS, 1.0F, 1.0F); // once per empowered attack
        LightningStrikeEntity.HealToken healToken = new LightningStrikeEntity.HealToken(); // one heal per volley
        for (int i = 0; i < STRIKE_COUNT; i++) {
            double distance = FIRST_STRIKE_DISTANCE + i * STRIKE_SPACING;
            int delay = FIRST_STRIKE_DELAY + i * STRIKE_INTERVAL;
            // Gathering Thunder: 1, 2 and 3 bolts side by side in the waves (otherwise 1 each)
            for (double side : GatheringThunderSkill.waveOffsets(player, i)) {
                double x = player.getX() + dir.x * distance - dir.z * side;
                double z = player.getZ() + dir.z * distance + dir.x * side;
                double y = groundY(level, x, player.getY(), z);
                level.addFreshEntity(new LightningStrikeEntity(level, player, x, y, z, dir.x, dir.z, damage, heal, delay, healToken));
            }
        }
    }

    /** Top of the first solid block found, searching down from 2 blocks above the player's height (up to 14 blocks). */
    private static double groundY(ServerLevel level, double x, double playerY, double z) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(x, playerY + 2.0D, z).mutable();
        for (int i = 0; i < 14; i++) {
            BlockState state = level.getBlockState(pos);
            if (!state.getCollisionShape(level, pos).isEmpty()) return pos.getY() + 1.0D;
            pos.move(Direction.DOWN);
        }
        return playerY;
    }

    private static void fire(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 origin = player.getEyePosition().add(look.scale(0.7D)).subtract(0.0D, 0.2D, 0.0D);
        if (GatheringThunderSkill.isTransformed(player)) {
            // Transformed: instant chain lightning like the Bolt Baron's awaken attack instead of a projectile
            GatheringThunderSkill.fireBolt(player, origin, look, ThunderLordFistItem.projectileDamage(player));
            // the same sound as the basic attack out of the transformation
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.LIGHTNING_PROJECTILE.get(),
                    SoundSource.PLAYERS, 1.0F, 1.0F);
            return;
        }
        level.addFreshEntity(new LightningProjectileEntity(level, player, origin, look,
                ThunderLordFistItem.projectileDamage(player)));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.LIGHTNING_PROJECTILE.get(),
                SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    /** Clicking a block (mining) is not a shot. */
    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Blocks that break at once (grass, flowers) are not mining: the fist keeps shooting
            if (player.level().getBlockState(event.getPos()).getDestroySpeed(player.level(), event.getPos()) == 0.0F) {
                return;
            }
            State s = STATES.computeIfAbsent(player.getUUID(), id -> new State());
            s.pendingTick = -1;
            s.lastBlockClick = player.level().getGameTime();
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }
}
