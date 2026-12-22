package com.valorcns.skill;

import com.valorcns.init.ModSounds;
import com.valorcns.ValorCnsMod;
import com.valorcns.init.ModParticles;
import com.valorcns.item.ThunderLordFistItem;
import com.valorcns.network.ModNetwork;
import com.valorcns.network.ThunderstepSyncPacket;
import com.valorcns.util.FistUtil;
import com.valorcns.util.PlayerShield;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Thunderstep (Thien Loi Bo) - active skill of Thunder Lord's Fist (ported from valor_weapons).
 *
 * Passive: every bolt that hits an enemy gives 1 mark (max 6, one per tick); with 6 marks the next cast is free
 * (no cooldown) and the marks are spent.
 *
 * - Dash 4 blocks horizontally in the direction of the movement keys (W/A/S/D, none = forward). Smooth: the server sets the player's velocity every tick
 *   for a fixed time and the client moves itself (so walls, steps and slopes behave normally).
 * - Hits every valid enemy along the way ONCE: flat damage (by level) + 30% of valor_cns:magic_damage, magic damage.
 * - Shield for 2 seconds: flat amount (by level) + 4% of max health, as a temporary modifier on valor_cns:shield
 *   (no vanilla absorption: without valor_cns there is no shield).
 * - When the dash ends the player's NEXT attack (within 5 s) is a Lightning Strike (see FistCombat).
 * - 9 to 7 second cooldown (by level). Levels 1..6 (start at 1), each upgrade costs 10 experience levels; upgrade screen opened with the upgrade key.
 */
@Mod.EventBusSubscriber(modid = ValorCnsMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ThunderstepSkill {
    /** Every player starts at level 1. */
    public static final int STARTING_LEVEL = 1;
    public static final int MAX_LEVEL = 6;
    /** Cooldown by level 1..6: 9, 8.6, 8.2, 7.8, 7.4 and 7 seconds. */
    private static final int[] COOLDOWNS = {180, 172, 164, 156, 148, 140};
    /** The longest of them (the cooldown of a world that is no longer there is cut to it). */
    public static final int COOLDOWN_TICKS = COOLDOWNS[0];
    public static final int UPGRADE_COST_LEVELS = 10;

    /** Flat part of the damage / shield for level 1..6. */
    private static final double[] DAMAGE = {2.5D, 3.0D, 3.5D, 4.0D, 4.5D, 5.0D};
    private static final double[] SHIELD = {1.25D, 2.0D, 2.75D, 3.5D, 4.25D, 5.0D};
    public static final double MAGIC_DAMAGE_SCALE = 0.30D;
    public static final double SHIELD_MAX_HEALTH_FRACTION = 0.04D;

    public static final double DASH_DISTANCE = 4.0D;
    private static final int DASH_TICKS = 5;
    /** Blocks per tick while dashing. */
    private static final double DASH_SPEED = DASH_DISTANCE / DASH_TICKS;
    public static final int SHIELD_TICKS = 2 * 20;

    public static final ResourceLocation SHIELD_ATTRIBUTE_ID = new ResourceLocation("valor_cns", "shield");

    private static final class Dash {
        final Vec3 dir;
        final int level;
        final Set<Integer> hit = new HashSet<>();
        int ticksLeft = DASH_TICKS;

        Dash(Vec3 dir, int level) {
            this.dir = dir;
            this.level = level;
        }
    }

    private static final class ShieldState {
        long expireTick;
        /** What is left of the shield (hits eat it: valor_cns takes it from the attribute). */
        double amount;

        ShieldState(long expireTick, double amount) {
            this.expireTick = expireTick;
            this.amount = amount;
        }
    }

    private static final class PassiveState {
        int stacks = 0;
        boolean hasFreeCast = false;
        long lastStackTick = -1000;
    }

    private static final Map<UUID, Dash> DASHES = new HashMap<>();
    private static final Map<UUID, Long> COOLDOWN_END = new HashMap<>();
    /** assets/valor_cns/player_animation/thunderstep_animation.json (PlayerAnimator), 9 ticks. */
    private static final net.minecraft.resources.ResourceLocation CAST_ANIMATION =
            new net.minecraft.resources.ResourceLocation(com.valorcns.ValorCnsMod.MODID, "thunderstep_animation");
    /** No basic attack while the animation plays (the stop tick of the animation). */
    public static final int ATTACK_LOCK_TICKS = 9;
    private static final Map<UUID, Long> ATTACK_LOCK_END = new HashMap<>();

    /** True while the cast animation of Thunderstep plays: no basic attack (the camera stays free). */
    public static boolean isAttackLocked(ServerPlayer player) {
        return ATTACK_LOCK_END.getOrDefault(player.getUUID(), 0L) > player.level().getGameTime();
    }
    private static final Map<UUID, ShieldState> SHIELDS = new HashMap<>();
    private static final Map<UUID, PassiveState> PASSIVES = new HashMap<>();

    public static final int MAX_PASSIVE_STACKS = 6;

    /** Thunder Blast: uses up the free cast (6 marks) if there is one. */
    static boolean consumeFreeCast(ServerPlayer player) {
        PassiveState p = passive(player);
        if (!p.hasFreeCast) return false;
        p.hasFreeCast = false;
        p.stacks = 0;
        return true;
    }

    /** Gathering Thunder: adds thunder marks directly (several per tick are fine); 6 marks = a free cast. */
    static void addStacks(ServerPlayer player, int count) {
        if (!player.isAlive()) return;
        PassiveState p = passive(player);
        if (p.hasFreeCast) return;
        p.stacks = Math.min(MAX_PASSIVE_STACKS, p.stacks + count);
        if (p.stacks >= MAX_PASSIVE_STACKS) {
            p.hasFreeCast = true;
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.THUNDER_CONDUCTOR.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        sync(player);
    }

    private static PassiveState passive(ServerPlayer player) {
        return PASSIVES.computeIfAbsent(player.getUUID(), id -> new PassiveState());
    }

    /** Called when an attack hits an enemy with the weapon. Grants 1 passive mark, up to 6 for a free cast. */
    public static void addStack(ServerPlayer player) {
        if (!holdingFist(player) || !player.isAlive()) {
            return;
        }
        long now = player.level().getGameTime();
        PassiveState p = passive(player);
        if (p.lastStackTick == now) {
            return; // 1 stack per attack action tick
        }
        p.lastStackTick = now;

        if (p.hasFreeCast) {
            return; // Already ready
        }

        p.stacks++;
        if (p.stacks >= MAX_PASSIVE_STACKS) {
            p.stacks = MAX_PASSIVE_STACKS;
            p.hasFreeCast = true;

            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.THUNDER_CONDUCTOR.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        sync(player);
    }

    private ThunderstepSkill() {}

    // ---------------------------------------------------------------- level

    /** Flat damage part at the given level (1..MAX_LEVEL). Used by the upgrade screen. */
    public static double damageAtLevel(int level) {
        return DAMAGE[Mth.clamp(level, 1, MAX_LEVEL) - 1];
    }

    public static int cooldownTicks(int level) {
        return COOLDOWNS[Mth.clamp(level, 1, MAX_LEVEL) - 1];
    }

    /** Flat shield part at the given level (1..MAX_LEVEL). Used by the upgrade screen. */
    public static double shieldAtLevel(int level) {
        return SHIELD[Mth.clamp(level, 1, MAX_LEVEL) - 1];
    }

    private static final String TAG_LEVEL = "ThunderstepSkillLevel";

    /** Level of the weapon: stored on the item, so every fist has its own (like the Demon's Brand). */
    public static int getLevel(ItemStack stack) {
        if (!stack.hasTag()) return STARTING_LEVEL;
        return Mth.clamp(stack.getTag().getInt(TAG_LEVEL), STARTING_LEVEL, MAX_LEVEL);
    }

    /** Level of the fist in the main hand (1 when no fist is held). */
    public static int getLevel(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        return stack.getItem() instanceof ThunderLordFistItem ? getLevel(stack) : STARTING_LEVEL;
    }

    public static boolean holdingFist(ServerPlayer player) {
        return player.getMainHandItem().getItem() instanceof ThunderLordFistItem;
    }

    /** Key press: spend experience levels to raise the skill level. */
    public static void tryUpgrade(ServerPlayer player) {
        tryUpgrade(player, player.getMainHandItem());
    }

    /** Upgrades the given fist (the one the player pointed at in the inventory). */
    public static void tryUpgrade(ServerPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof ThunderLordFistItem)) {
            return;
        }
        int level = getLevel(stack);
        if (level >= MAX_LEVEL) {
            player.displayClientMessage(Component.translatable("message.valor_cns.thunderstep.max"), true);
            return;
        }
        if (!player.isCreative() && player.experienceLevel < UPGRADE_COST_LEVELS) {
            player.displayClientMessage(Component.translatable("message.valor_cns.thunderstep.need_xp", UPGRADE_COST_LEVELS), true);
            return;
        }
        if (!player.isCreative()) {
            player.giveExperienceLevels(-UPGRADE_COST_LEVELS);
        }
        stack.getOrCreateTag().putInt(TAG_LEVEL, level + 1);
        player.displayClientMessage(Component.translatable("message.valor_cns.thunderstep.upgraded", level + 1), true);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
        sync(player);
    }

    // ---------------------------------------------------------------- cast

    /**
     * Key press: dash.
     *
     * @param forward movement keys at the time of the press: +1 = W, -1 = S
     * @param strafe  +1 = A (left), -1 = D (right). Both 0 -> dash forward.
     */
    public static void tryCast(ServerPlayer player, float forward, float strafe) {
        if (!holdingFist(player) || player.isSpectator() || player.isPassenger() || !player.isAlive()
                || com.valorcns.effect.AirborneEvents.isDisabled(player) || GatheringThunderSkill.isCasting(player)) {
            return;
        }
        if (DASHES.containsKey(player.getUUID())) {
            return;
        }
        int level = getLevel(player);
        long now = player.level().getGameTime();
        PassiveState p = passive(player);

        boolean isFree = p.hasFreeCast;
        if (!isFree) {
            if (COOLDOWN_END.getOrDefault(player.getUUID(), 0L) - now > COOLDOWN_TICKS) {
                COOLDOWN_END.remove(player.getUUID()); // left over from another world
            }
            if (COOLDOWN_END.getOrDefault(player.getUUID(), 0L) > now) {
                return;
            }
            COOLDOWN_END.put(player.getUUID(), now + com.valorcns.util.SkillCooldown.apply(player, cooldownTicks(level)));
        } else {
            p.hasFreeCast = false;
            p.stacks = 0;
        }

        com.valorcns.util.SkillCasts.cast(player, "thunderstep", false);
        double shield = SHIELD[level - 1] + player.getMaxHealth() * SHIELD_MAX_HEALTH_FRACTION;
        applyShield(player, shield, now);
        sync(player);

        Vec3 dir = dashDirection(player, forward, strafe);
        Dash dash = new Dash(dir, level);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.THUNDER_STEP.get(), SoundSource.PLAYERS, 1.0F, 1.0F);

        spawnTrail(player, dir);
        DASHES.put(player.getUUID(), dash); // the first dash tick runs at the end of this server tick
        ATTACK_LOCK_END.put(player.getUUID(), now + ATTACK_LOCK_TICKS);
        // The cast animation for everyone who can see the player
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new com.valorcns.network.PlayAnimationMessage(player.getId(), CAST_ANIMATION));
    }

    // ---------------------------------------------------------------- dash

    /** Horizontal unit vector: the movement keys, relative to where the player is facing (no keys = forward). */
    private static Vec3 dashDirection(ServerPlayer player, float forward, float strafe) {
        float f = Mth.clamp(forward, -1.0F, 1.0F);
        float s = Mth.clamp(strafe, -1.0F, 1.0F);
        if (Math.abs(f) < 1.0E-3F && Math.abs(s) < 1.0E-3F) {
            f = 1.0F;
            s = 0.0F;
        }
        double yaw = Math.toRadians(player.getYRot());
        double fx = -Math.sin(yaw); // facing
        double fz = Math.cos(yaw);
        double lx = fz;             // left of facing
        double lz = -fx;
        double x = fx * f + lx * s;
        double z = fz * f + lz * s;
        double length = Math.sqrt(x * x + z * z);
        return new Vec3(x / length, 0.0D, z / length);
    }

    /**
     * One dash tick: push the player along the dash direction and damage enemies touched.
     * The velocity is re-sent every tick (like knockback), so the client simulates the movement itself, which is
     * smooth and respects collisions. Gravity is cancelled while dashing.
     *
     * @return true when the dash is over
     */
    private static boolean step(ServerPlayer player, Dash dash) {
        player.setDeltaMovement(dash.dir.x * DASH_SPEED, 0.0D, dash.dir.z * DASH_SPEED);
        player.hurtMarked = true;
        player.fallDistance = 0.0F;

        damageAlongPath(player, dash, player.serverLevel());
        return --dash.ticksLeft <= 0;
    }

    private static void damageAlongPath(ServerPlayer player, Dash dash, ServerLevel level) {
        AABB area = player.getBoundingBox().inflate(1.0D, 0.3D, 1.0D).expandTowards(dash.dir.scale(DASH_SPEED * 2.0D));
        float damage = (float) (DAMAGE[dash.level - 1] + FistUtil.getMagicDamage(player) * MAGIC_DAMAGE_SCALE);
        DamageSource source = com.valorcns.util.SkillDamage.magic(player);

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> FistUtil.isValidTarget(player, e) && !dash.hit.contains(e.getId()))) {
            dash.hit.add(target.getId());
            target.invulnerableTime = 0;
            if (target.hurt(source, damage)) {
                
            }
        }
    }

    // Dash trail: 5 streaks (3 cyan + 2 dark blue) of the same particle as the Bolt Baron's dash, along the whole path
    private static final int TRAIL_CYAN_LINES = 3;
    private static final int TRAIL_BLUE_LINES = 2;
    private static final double TRAIL_SPREAD = 0.7D;
    /** The afterimage stands this far in front of the player's landing spot. */
    private static final double AFTERIMAGE_DISTANCE = 0.5D;

    private static void spawnTrail(ServerPlayer player, Vec3 dir) {
        ServerLevel level = player.serverLevel();
        int total = TRAIL_CYAN_LINES + TRAIL_BLUE_LINES;
        int blueMask = 0;
        while (Integer.bitCount(blueMask) < TRAIL_BLUE_LINES) {
            blueMask |= 1 << player.getRandom().nextInt(total);
        }
        double sideX = -dir.z, sideZ = dir.x;
        for (int i = 0; i < total; i++) {
            double t = DASH_DISTANCE * (i + player.getRandom().nextDouble()) / total;
            double lateral = (player.getRandom().nextDouble() * 2.0D - 1.0D) * TRAIL_SPREAD;
            double x = player.getX() + dir.x * t + sideX * lateral;
            double y = player.getY() + player.getBbHeight() * (0.1D + player.getRandom().nextDouble() * 0.8D);
            double z = player.getZ() + dir.z * t + sideZ * lateral;
            net.minecraft.core.particles.SimpleParticleType line = ((blueMask >> i) & 1) != 0
                    ? ModParticles.THUNDER_LINE_BLUE_PARTICLE.get() : ModParticles.THUNDER_LINE_CYAN_PARTICLE.get();
            // count = 0: the offsets are the particle's velocity = the direction of the streak
            level.sendParticles(line, x, y, z, 0, dir.x, dir.y, dir.z, 1.0D);
        }
    }

    /** Afterimage in front of the player (along the dash), kept out of walls: closer, or none if a wall is right there. */
    private static void spawnAfterimage(ServerPlayer player, Vec3 dir) {
        ServerLevel level = player.serverLevel();
        double dist = AFTERIMAGE_DISTANCE;
        Vec3 chest = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
        net.minecraft.world.phys.BlockHitResult hit = level.clip(new net.minecraft.world.level.ClipContext(chest,
                chest.add(dir.scale(dist + player.getBbWidth() * 0.5D)), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, player));
        if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
            dist = Math.min(dist, chest.distanceTo(hit.getLocation()) - (player.getBbWidth() * 0.5D + 0.1D));
        }
        if (dist < 0.3D) return;
        float yaw = player.getYRot(); // the afterimage faces where the player faces (not the dash direction)
        level.addFreshEntity(new com.valorcns.entity.PlayerAfterimageEntity(level, player.getUUID(),
                player.getX() + dir.x * dist, player.getY(), player.getZ() + dir.z * dist, yaw));
    }

    private static void finish(ServerPlayer player, Vec3 dir) {
        DASHES.remove(player.getUUID());
        spawnAfterimage(player, dir);
        player.setDeltaMovement(Vec3.ZERO);
        player.hurtMarked = true;
        FistCombat.grantLightningStrike(player); // next attack = Lightning Strike
        
    }

    // ---------------------------------------------------------------- shield

    private static void applyShield(ServerPlayer player, double amount, long now) {
        applyShield(player, amount, now, SHIELD_TICKS);
    }

    /**
     * Shield that lasts {@code ticks} (Gathering Thunder: 1 second). The shield is added to the BASE value of
     * valor_cns:shield, the only part of it that mod takes damage from. No vanilla absorption: without valor_cns
     * there is no shield.
     */
    static void applyShield(ServerPlayer player, double amount, long now, int ticks) {
        clearShield(player);
        if (!PlayerShield.available(player) || amount <= 0.0D) {
            return;
        }
        PlayerShield.add(player, (float) amount);
        SHIELDS.put(player.getUUID(), new ShieldState(now + ticks, amount));
    }

    /**
     * Adds {@code amount} to the shield the player already has from this skill (Gathering Thunder: every bolt adds one) and
     * renews the duration; without a shield it is the same as {@link #applyShield}.
     */
    static void addShield(ServerPlayer player, double amount, long now, int ticks) {
        ShieldState state = SHIELDS.get(player.getUUID());
        if (state == null || !PlayerShield.available(player) || amount <= 0.0D) {
            applyShield(player, amount, now, ticks);
            return;
        }
        PlayerShield.add(player, (float) amount);
        state.amount += amount;
        state.expireTick = now + ticks;
    }

    /** Hits eat the shield first (valor_cns takes it from the base value): what is left of ours follows it. */
    private static void tickShield(ServerPlayer player, ShieldState state) {
        float left = PlayerShield.get(player);
        if (left < state.amount) {
            state.amount = left;
            if (state.amount <= 0.0D) {
                SHIELDS.remove(player.getUUID());
            }
        }
    }

    /** The shield ends: what is left of it is taken away. */
    private static void clearShield(ServerPlayer player) {
        ShieldState state = SHIELDS.remove(player.getUUID());
        if (state == null) {
            return;
        }
        PlayerShield.set(player, PlayerShield.get(player) - (float) state.amount);
    }

    // ---------------------------------------------------------------- sync + events

    public static void sync(ServerPlayer player) {
        long now = player.level().getGameTime();
        PassiveState p = passive(player);
        // The stacks are also an attribute (valor_cns:thunder_conductor_stacks), which is synced to the client for other mods
        AttributeInstance stackAttribute = player.getAttribute(com.valorcns.init.ModAttributes.THUNDER_CONDUCTOR_STACKS.get());
        if (stackAttribute != null && stackAttribute.getBaseValue() != p.stacks) {
            stackAttribute.setBaseValue(p.stacks);
        }
        int remaining = (int) Math.min(com.valorcns.util.SkillCooldown.apply(player, cooldownTicks(getLevel(player))), Math.max(0L, COOLDOWN_END.getOrDefault(player.getUUID(), 0L) - now));
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new ThunderstepSyncPacket(getLevel(player), remaining, com.valorcns.util.SkillCooldown.apply(player, cooldownTicks(getLevel(player))), p.stacks, p.hasFreeCast,
                        ThunderBlastSkill.getLevel(player), ThunderBlastSkill.cooldownRemaining(player),
                        com.valorcns.util.SkillCooldown.apply(player, ThunderBlastSkill.cooldownTicks(ThunderBlastSkill.getLevel(player))),
                        GatheringThunderSkill.getLevel(player), GatheringThunderSkill.cooldownRemaining(player),
                        com.valorcns.util.SkillCooldown.apply(player, GatheringThunderSkill.cooldownTicks(GatheringThunderSkill.getLevel(player))),
                        GatheringThunderSkill.phase(player),
                        GatheringThunderSkill.formRemaining(player),
                        FistCombat.empoweredRemaining(player)));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        UUID id = player.getUUID();

        ShieldState shield = SHIELDS.get(id);
        if (shield != null) {
            if (player.level().getGameTime() >= shield.expireTick) {
                clearShield(player);
            } else {
                tickShield(player, shield);
            }
        }

        Dash dash = DASHES.get(id);
        if (dash != null) {
            if (!player.isAlive()) {
                DASHES.remove(id);
            } else if (step(player, dash)) {
                finish(player, dash.dir);
            }
        }
    }

    /** The maps hold game times of one world: forget them when the server stops (singleplayer keeps the JVM). */
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        DASHES.clear();
        COOLDOWN_END.clear();
        SHIELDS.clear();
        PASSIVES.clear();
        ATTACK_LOCK_END.clear();
        ThunderBlastSkill.clear();
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        // A shield copied over from the old body must not outlive its timer.
        SHIELDS.remove(player.getUUID());
        PlayerShield.set(player, 0.0F);
        DASHES.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clearShield(player);
            PASSIVES.remove(player.getUUID());
            COOLDOWN_END.remove(player.getUUID());
            ATTACK_LOCK_END.remove(player.getUUID());
            ThunderBlastSkill.forget(player);
        }
        DASHES.remove(event.getEntity().getUUID());
    }
}
