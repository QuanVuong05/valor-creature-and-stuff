package com.valorcns.skill;

import com.valorcns.init.ModEffects;
import com.valorcns.init.ModParticles;
import com.valorcns.init.ModSounds;
import com.valorcns.item.DemonsCleaveItem;
import com.valorcns.network.ModNetwork;
import com.valorcns.network.UltimateCooldownPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Doomfall (Luyen Nguc), the ultimate of the Demon's Brand and of Maloch: the player leaps to the spot he looks at, a
 * domain opens there (knocks the enemies up, 15 to 30 bonus armor and magic armor while it lasts, hurts / slows /
 * heals once per enemy that touches it), and shortly after landing a 360 degree slash hits everything around.
 * Levels 1 to 3 (saved in the item), cooldown 50s / 45s / 40s, an upgrade costs 10 levels of experience.
 */
public final class DoomfallSkill {
    public static final int MAX_LEVEL = 3;
    public static final int UPGRADE_COST_LEVELS = 10;
    public static final double CLEAVE_RATIO = 2.5D; // + 250% attack
    public static final double DOMAIN_RATIO = 0.6D; // + 60% attack

    public static final double MAX_DISTANCE = 20.0D; // the farthest spot of the leap (radius around the player)
    public static final double DOMAIN_RADIUS = 12.0D; // blocks (the Maloch domain is 16)
    public static final double SLASH_RADIUS = 14.5D;
    private static final double SLASH_PARTICLE_RADIUS = 14.0D;
    private static final double ULT_PARTICLE_ARC_RATIO = 57.76D / 64.0D;
    private static final double SLASH_HEIGHT = 1.0D;
    // The same timing as the ultimate of Maloch (ticks from the start of the cast):
    // 0.6s wind-up, the target spot is locked and the warning ring starts; 0.5s flight to above the spot (rising);
    // it hangs there for a moment; then straight down; the domain opens at the landing (1.75s); the slash comes 0.45s later.
    private static final double HANG_HEIGHT = 14.0D; // blocks over the spot where the rise ends (+ EXTRA_RISE = 16 at the top)
    private static final double EXTRA_RISE = 2.0D; // blocks it still rises before the dive
    private static final int POST_LAND_DELAY = 1; // the tick after the landing the player floats up
    private static final int POST_LAND_RISE_TICKS = 2;
    private static final int POST_LAND_HOVER_TICKS = 4; // 0.2s in the air, then it drops back
    private static final double POST_LAND_HEIGHT = 1.0D; // blocks
    public static final int WINDUP_TICKS = 12;
    private static final int RISE_TICKS = 10; // 12 -> 22
    private static final int HANG_TICKS = 5; // 22 -> 27
    private static final int DIVE_TICKS = 8; // 27 -> 35
    public static final int LAND_TICKS = WINDUP_TICKS + RISE_TICKS + HANG_TICKS + DIVE_TICKS; // 35
    public static final int SLASH_DELAY_TICKS = 9; // after landing (0.45s)
    /** Ticks of the cast (wind-up, flight, wait): the camera and the movement of the player are locked. */
    /** The cast lasts as long as the player animation (doomfall_animation.json: 53 ticks). */
    public static final int CAST_TICKS = 53;
    /** assets/valor_cns/player_animation/doomfall_animation.json */
    private static final net.minecraft.resources.ResourceLocation CAST_ANIMATION =
            new net.minecraft.resources.ResourceLocation(com.valorcns.ValorCnsMod.MODID, "doomfall_animation");
    public static final int DOMAIN_TICKS = 120; // 6s
    public static final double HEIGHT_BELOW = 5.0D;
    public static final double HEIGHT_ABOVE = 5.0D;
    private static final int AIRBORNE_TICKS = 26;
    private static final int SLOW_TICKS = 40; // 2s
    private static final int SLOW_AMPLIFIER = 2; // Slowness III = 45%
    private static final int MAX_HEAL_TARGETS = 5;
    private static final float HEAL_PERCENT = 0.08F;

    private static final String TAG_LEVEL = "DoomfallSkillLevel";
    private static final String TAG_COOLDOWN_END = "valor_cns_doomfall_cooldown_end";
    private static final ResourceLocation MAGIC_ARMOR_ID = new ResourceLocation("valor_cns", "magic_armor");
    private static final UUID ARMOR_UUID = UUID.fromString("c3d1a4e2-5b7f-4d8a-9e60-1a2b3c4d5e6f");
    private static final UUID MAGIC_ARMOR_UUID = UUID.fromString("d4e2b5f3-6c80-4e9b-8f71-2b3c4d5e6f70");

    private DoomfallSkill() {
    }

    // ------------------------------------------------------------------ levels
    public static int getLevel(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) return 1;
        return Mth.clamp(stack.getTag().getInt(TAG_LEVEL), 1, MAX_LEVEL);
    }

    private static int idx(int level) {
        return Mth.clamp(level, 1, MAX_LEVEL) - 1;
    }

    /** Doomfall's Cleave: 6.5 / 9.75 / 13 (+250% attack) */
    public static double cleaveDamage(int level) {
        return new double[]{6.5D, 9.75D, 13.0D}[idx(level)];
    }

    /** Doomfall's Domain: 1.5 / 2.25 / 3 (+60% attack) */
    public static double domainDamage(int level) {
        return new double[]{1.5D, 2.25D, 3.0D}[idx(level)];
    }

    /** Bonus dual armor (armor and magic armor): 15 / 22.5 / 30 */
    public static double bonusArmor(int level) {
        return new double[]{15.0D, 22.5D, 30.0D}[idx(level)];
    }

    /** Cooldown: 50s / 45s / 40s */
    public static int cooldownTicks(int level) {
        return new int[]{1000, 900, 800}[idx(level)];
    }

    // ------------------------------------------------------------------ state
    private static final class Cast {
        int ticks;
        Vec3 start; // where the flight starts (taken at the end of the wind-up)
        Vec3 landPos; // where the player stands after the landing
        final Vec3 dest;
        final int level;

        Cast(Vec3 start, Vec3 dest, int level) {
            this.start = start;
            this.dest = dest;
            this.level = level;
        }
    }

    private static final class Domain {
        final Vec3 center;
        int ticksLeft = DOMAIN_TICKS;
        final Set<UUID> touched = new HashSet<>();
        int healed;
        final int level;

        Domain(Vec3 center, int level) {
            this.center = center;
            this.level = level;
        }
    }

    private static final Map<UUID, Cast> CASTS = new HashMap<>();
    private static final Map<UUID, Domain> DOMAINS = new HashMap<>();

    public static boolean isCasting(ServerPlayer player) {
        return CASTS.containsKey(player.getUUID());
    }

    /** Immune to all damage and effects from the moment the skill is used until the landing. */
    public static boolean isImmune(net.minecraft.world.entity.LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) return false;
        Cast cast = CASTS.get(player.getUUID());
        return cast != null && cast.ticks <= LAND_TICKS;
    }

    // ------------------------------------------------------------------ cooldown (kept apart from the item cooldown of the other skill)
    public static int cooldownLeft(ServerPlayer player) {
        long end = player.getPersistentData().getLong(TAG_COOLDOWN_END);
        long left = end - player.level().getGameTime();
        // The end time is a game time of one world: from another world it can be far in the future. No cooldown is that long.
        if (left > 1000) {
            player.getPersistentData().remove(TAG_COOLDOWN_END);
            return 0;
        }
        return (int) Math.max(0L, left);
    }

    /** Tells the client how much cooldown is left (HUD). */
    public static void syncCooldown(ServerPlayer player, int total) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new UltimateCooldownPacket(cooldownLeft(player), total));
    }

    // ------------------------------------------------------------------ use
    public static void use(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof DemonsCleaveItem) || !player.isAlive() || player.isSpectator()) return;
        if (com.valorcns.effect.AirborneEvents.isDisabled(player)) return;
        if (isCasting(player) || DemonsCleaveSkill.isCasting(player) || SouleaterSkill.isCasting(player) || cooldownLeft(player) > 0) return;
        int level = getLevel(stack);
        ServerLevel serverLevel = player.serverLevel();
        if (!hasRoom(serverLevel, player, player.position())) {
            player.displayClientMessage(notEnoughSpace(), true);
            return;
        }
        Vec3 dest = consumeTarget(serverLevel, player);
        if (dest == null) dest = computeDestination(serverLevel, player);
        // Nowhere to stand over there: no cast, no cooldown
        if (!canCastTo(serverLevel, player, dest)) return;
        final Vec3 destFinal = dest;
        int cooldown = com.valorcns.util.SkillCooldown.apply(player, cooldownTicks(level));
        player.getPersistentData().putLong(TAG_COOLDOWN_END, player.level().getGameTime() + cooldown);
        syncCooldown(player, cooldown);
        CASTS.put(player.getUUID(), new Cast(player.position(), dest, level));
        com.valorcns.util.SkillCasts.cast(player, "doomfall", true);
        // The warning on the ground (base + growing ring) shows up for everybody near as soon as the skill is cast
        ModNetwork.CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(destFinal.x, destFinal.y, destFinal.z,
                160.0D, serverLevel.dimension())), new com.valorcns.network.DoomfallWarningPacket(
                destFinal.x, destFinal.y, destFinal.z, (float) DOMAIN_RADIUS, LAND_TICKS));
        // Whatever bad effect is on the player is gone before the immunity starts
        for (net.minecraft.world.effect.MobEffectInstance effect : new java.util.ArrayList<>(player.getActiveEffects())) {
            if (effect.getEffect().getCategory() != net.minecraft.world.effect.MobEffectCategory.BENEFICIAL) {
                player.removeEffect(effect.getEffect());
            }
        }
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MALOCH_ULTIMATE.get(),
                SoundSource.PLAYERS, 4.0F, 1.0F);
        player.swing(InteractionHand.MAIN_HAND, true);
        // The cast animation (PlayerAnimator) for everyone who can see the player
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new com.valorcns.network.PlayAnimationMessage(player.getId(), CAST_ANIMATION));
    }

    // ------------------------------------------------------------------ chosen target (top-down view)
    private static final Map<UUID, Vec3> TARGETS = new HashMap<>();
    private static final Map<UUID, Long> TARGET_TIMES = new HashMap<>();

    /** The spot picked with the mouse on the client (sent right before the cast). */
    public static void setTarget(ServerPlayer player, Vec3 spot) {
        TARGETS.put(player.getUUID(), spot);
        TARGET_TIMES.put(player.getUUID(), player.level().getGameTime());
    }

    /** The picked spot (not older than 2s), kept inside the range around the player and put on the ground; null if none. */
    private static Vec3 consumeTarget(ServerLevel level, ServerPlayer player) {
        Vec3 spot = TARGETS.remove(player.getUUID());
        Long time = TARGET_TIMES.remove(player.getUUID());
        if (spot == null || time == null || level.getGameTime() - time > 40L) return null;
        if (!Double.isFinite(spot.x) || !Double.isFinite(spot.y) || !Double.isFinite(spot.z)) return null;
        double dx = spot.x - player.getX();
        double dz = spot.z - player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        double x = spot.x;
        double z = spot.z;
        double startY = Math.min(Math.max(spot.y, player.getY() - 32.0D), player.getY() + 32.0D) + 0.5D;
        if (dist > MAX_DISTANCE) {
            x = player.getX() + dx / dist * MAX_DISTANCE;
            z = player.getZ() + dz / dist * MAX_DISTANCE;
            startY = player.getY() + 10.0D;
        }
        return groundAt(level, player, x, z, startY);
    }

    public static final double MAX_UP = 10.0D; // blocks over the player
    public static final double MAX_DOWN = 10.0D; // blocks under the player

    public static final double CLEARANCE = 20.0D; // free space over the player (and over the landing spot) for the leap

    /** Nothing solid over the spot for CLEARANCE blocks (the leap goes up that high). */
    public static boolean hasRoom(net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity entity, Vec3 pos) {
        Vec3 from = new Vec3(pos.x, pos.y + entity.getBbHeight(), pos.z);
        Vec3 to = new Vec3(pos.x, pos.y + CLEARANCE, pos.z);
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity))
                .getType() == HitResult.Type.MISS;
    }

    public static net.minecraft.network.chat.Component notEnoughSpace() {
        return net.minecraft.network.chat.Component.translatable("message.valor_cns.not_enough_space")
                .withStyle(net.minecraft.network.chat.Style.EMPTY.withColor(0xFC5454));
    }

    /** Where the leap may land: in the range, not too high or too deep, with room for the player to stand. */
    public static boolean canCastTo(net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity entity, Vec3 spot) {
        double dx = spot.x - entity.getX();
        double dz = spot.z - entity.getZ();
        double dy = spot.y - entity.getY();
        if (dx * dx + dz * dz > (MAX_DISTANCE + 0.5D) * (MAX_DISTANCE + 0.5D)) return false;
        if (dy > MAX_UP || dy < -MAX_DOWN) return false;
        if (!hasRoom(level, entity, spot)) return false;
        return canStandAt(level, entity, spot);
    }

    /** The spot must have room for the player (no block overlapping its box) and a floor under the feet. */
    public static boolean canStandAt(net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity entity, Vec3 spot) {
        net.minecraft.world.phys.AABB box = entity.getType().getDimensions().makeBoundingBox(spot.x, spot.y + 0.01D, spot.z);
        if (!level.noCollision(entity, box)) return false;
        return !level.noCollision(entity, box.move(0.0D, -0.2D, 0.0D));
    }

    /** The ground under (x, z), looking down from startY. */
    public static Vec3 groundAt(net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity entity,
                                double x, double z, double startY) {
        BlockHitResult ground = level.clip(new ClipContext(new Vec3(x, startY, z), new Vec3(x, startY - 64.0D, z),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        double y = ground.getType() == HitResult.Type.MISS ? entity.getY() : ground.getLocation().y;
        return new Vec3(x, y, z);
    }

    /** The spot the player looks at (at most MAX_DISTANCE away), put on the ground. */
    private static Vec3 computeDestination(ServerLevel level, ServerPlayer player) {
        return computeDestination(level, player, player.getEyePosition(), player.getLookAngle());
    }

    /** Same on both sides: the client uses it for the indicator, with the view of the frame. */
    public static Vec3 computeDestination(net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity player,
                                          Vec3 eye, Vec3 look) {
        Vec3 end = eye.add(look.scale(MAX_DISTANCE));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 spot = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation();
        double startY = Math.max(player.getY(), spot.y) + 0.5D;
        BlockHitResult ground = level.clip(new ClipContext(new Vec3(spot.x, startY, spot.z), new Vec3(spot.x, startY - 64.0D, spot.z),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double y = ground.getType() == HitResult.Type.MISS ? player.getY() : ground.getLocation().y;
        return new Vec3(spot.x, y, spot.z);
    }

    // ------------------------------------------------------------------ tick
    public static void tick(ServerPlayer player) {
        Cast cast = CASTS.get(player.getUUID());
        if (cast != null) {
            tickCast(player, cast);
        }
        Domain domain = DOMAINS.get(player.getUUID());
        if (domain != null) {
            tickDomain(player, domain);
        }
    }

    private static void tickCast(ServerPlayer player, Cast cast) {
        ServerLevel level = player.serverLevel();
        if (!player.isAlive()) {
            CASTS.remove(player.getUUID());
            player.noPhysics = false;
            return;
        }
        cast.ticks++;
        if (cast.ticks == WINDUP_TICKS) {
            // The flight starts from where the player is now
            cast.start = player.position();
        }
        if (cast.ticks > WINDUP_TICKS && cast.ticks <= LAND_TICKS) {
            int t = cast.ticks - WINDUP_TICKS;
            Vec3 pos;
            if (t <= RISE_TICKS) { // flies over the spot, rising
                double p = (double) t / RISE_TICKS;
                pos = cast.start.lerp(cast.dest, p).add(0.0D, HANG_HEIGHT * Math.sin(p * Math.PI / 2.0D), 0.0D);
            } else if (t <= RISE_TICKS + HANG_TICKS) { // keeps rising 2 more blocks, slowing down, to gather power
                double p = (double) (t - RISE_TICKS) / HANG_TICKS;
                pos = cast.dest.add(0.0D, HANG_HEIGHT + EXTRA_RISE * Math.sin(p * Math.PI / 2.0D), 0.0D);
            } else { // the dive of the Maloch ultimate: easeInBack (a short pull up, then it slams down hard)
                double k = (double) (t - RISE_TICKS - HANG_TICKS) / DIVE_TICKS;
                double ease = 2.70158D * k * k * k - 1.70158D * k * k;
                pos = cast.dest.add(0.0D, (HANG_HEIGHT + EXTRA_RISE) * (1.0D - ease), 0.0D);
            }
            player.noPhysics = true; // flies through whatever is in the way
            player.connection.teleport(pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0.0F;
        }
        if (cast.ticks == LAND_TICKS) {
            player.noPhysics = false;
            for (int i = 0; i < 12 && !level.noCollision(player); i++) {
                player.connection.teleport(player.getX(), player.getY() + 1.0D, player.getZ(), player.getYRot(), player.getXRot());
            }
            player.fallDistance = 0.0F;
            cast.landPos = player.position();
            createDomain(player, cast.level);
        }
        int hoverStart = LAND_TICKS + POST_LAND_DELAY;
        if (cast.landPos != null && cast.ticks >= hoverStart && cast.ticks < hoverStart + POST_LAND_HOVER_TICKS) {
            // right after the landing the player floats up 1 block for 0.2s
            double p = Math.min(1.0D, (double) (cast.ticks - hoverStart + 1) / POST_LAND_RISE_TICKS);
            double lift = POST_LAND_HEIGHT * Math.sin(p * Math.PI / 2.0D);
            player.noPhysics = true;
            player.connection.teleport(cast.landPos.x, cast.landPos.y + lift, cast.landPos.z, player.getYRot(), player.getXRot());
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0.0F;
        } else if (cast.landPos != null && cast.ticks == hoverStart + POST_LAND_HOVER_TICKS) {
            player.noPhysics = false; // drops the 1 block
            player.fallDistance = 0.0F;
        }
        if (cast.ticks == LAND_TICKS + SLASH_DELAY_TICKS) {
            slash(player, cast.level);
        }
        if (cast.ticks >= CAST_TICKS) { // the animation is over: the lock ends, the player drops the 1 block
            player.noPhysics = false;
            player.fallDistance = 0.0F;
            CASTS.remove(player.getUUID());
        }
    }

    // ------------------------------------------------------------------ domain
    private static void createDomain(ServerPlayer player, int level) {
        ServerLevel serverLevel = player.serverLevel();
        Domain domain = new Domain(player.position(), level);
        DOMAINS.put(player.getUUID(), domain);
        setArmor(player, level, true);
        for (ServerPlayer viewer : serverLevel.players()) {
            if (viewer.distanceToSqr(player) <= 128.0D * 128.0D) {
                serverLevel.sendParticles(viewer, ModParticles.MALOCH_ULTIMATE_AREA_PARTICLE.get(), true,
                        domain.center.x, domain.center.y, domain.center.z, 0, player.getYRot(), DOMAIN_TICKS, DOMAIN_RADIUS, 1.0D);
            }
        }
        for (LivingEntity enemy : domainEnemies(player, domain, false)) {
            touch(player, domain, enemy);
            if (enemy.isAlive()) {
                enemy.addEffect(new MobEffectInstance(ModEffects.AIRBORNE.get(), AIRBORNE_TICKS, 0, false, false, true));
            }
        }
    }

    private static void tickDomain(ServerPlayer player, Domain domain) {
        if (!player.isAlive() || --domain.ticksLeft <= 0) {
            endDomain(player);
            return;
        }
        for (LivingEntity enemy : domainEnemies(player, domain, true)) {
            touch(player, domain, enemy);
        }
    }

    private static void endDomain(ServerPlayer player) {
        DOMAINS.remove(player.getUUID());
        setArmor(player, 1, false);
    }

    private static List<LivingEntity> domainEnemies(ServerPlayer player, Domain domain, boolean onlyNew) {
        double r = DOMAIN_RADIUS;
        Vec3 c = domain.center;
        AABB area = new AABB(c.x - r, c.y - HEIGHT_BELOW, c.z - r, c.x + r, c.y + HEIGHT_ABOVE, c.z + r);
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, area, e -> {
            if (!DemonsCleaveSkill.isValidTarget(player, e)) return false;
            if (onlyNew && domain.touched.contains(e.getUUID())) return false;
            double dx = e.getX() - c.x;
            double dz = e.getZ() - c.z;
            return dx * dx + dz * dz <= r * r;
        });
    }

    /** First touch of the domain: damage (true damage in the Demon State), Slowness III 2s, heals 8% (max 5 targets). */
    private static void touch(ServerPlayer player, Domain domain, LivingEntity enemy) {
        if (!domain.touched.add(enemy.getUUID())) return;
        DamageSource source = DemonState.isActive(player) ? com.valorcns.util.SkillDamage.trueDamage(player) : com.valorcns.util.SkillDamage.physical(player);
        float damage = (float) (domainDamage(domain.level) + player.getAttributeValue(Attributes.ATTACK_DAMAGE) * DOMAIN_RATIO);
        enemy.invulnerableTime = 0;
        boolean damaged = enemy.hurt(source, damage);
        enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, SLOW_AMPLIFIER, false, false, true));
        if (damaged && domain.healed < MAX_HEAL_TARGETS) {
            domain.healed++;
            player.heal(player.getMaxHealth() * HEAL_PERCENT);
        }
    }

    /** Bonus armor and magic armor (valor_cns:magic_armor) while the domain is open. */
    private static void setArmor(Player player, int level, boolean on) {
        setBonus(player, Attributes.ARMOR, ARMOR_UUID, "Doomfall armor", bonusArmor(level), on);
        Attribute magic = ForgeRegistries.ATTRIBUTES.getValue(MAGIC_ARMOR_ID);
        if (magic != null) {
            setBonus(player, magic, MAGIC_ARMOR_UUID, "Doomfall magic armor", bonusArmor(level), on);
        }
    }

    private static void setBonus(Player player, Attribute attribute, UUID id, String name, double value, boolean on) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        if (on) {
            instance.addTransientModifier(new AttributeModifier(id, name, value, AttributeModifier.Operation.ADDITION));
        }
    }

    // ------------------------------------------------------------------ the slash
    /** 360 degree slash around the player: the Demon State starts if it hits, heals 8% per target (max 5) when already in it. */
    private static void slash(ServerPlayer player, int skillLevel) {
        ServerLevel level = player.serverLevel();
        AABB area = new AABB(player.getX() - SLASH_RADIUS, player.getY() - HEIGHT_BELOW, player.getZ() - SLASH_RADIUS,
                player.getX() + SLASH_RADIUS, player.getY() + HEIGHT_ABOVE, player.getZ() + SLASH_RADIUS);
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, area, e -> {
            if (!DemonsCleaveSkill.isValidTarget(player, e)) return false;
            double dx = e.getX() - player.getX();
            double dz = e.getZ() - player.getZ();
            return dx * dx + dz * dz <= SLASH_RADIUS * SLASH_RADIUS;
        });
        boolean wasInDemonState = DemonState.isActive(player);
        DamageSource source = wasInDemonState ? com.valorcns.util.SkillDamage.trueDamage(player) : com.valorcns.util.SkillDamage.physical(player);
        float damage = (float) (cleaveDamage(skillLevel) + player.getAttributeValue(Attributes.ATTACK_DAMAGE) * CLEAVE_RATIO);
        int healed = 0;
        boolean hit = false;
        for (LivingEntity victim : victims) {
            victim.invulnerableTime = 0;
            if (victim.hurt(source, damage)) {
                hit = true;
                if (wasInDemonState && healed < MAX_HEAL_TARGETS) {
                    healed++;
                    player.heal(player.getMaxHealth() * DemonState.SKILL_HEAL_PERCENT);
                }
            }
        }
        if (hit) {
            DemonState.start(player);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.MALOCH_DEMONS_CLEAVE_HIT.get(),
                    SoundSource.PLAYERS, 2.0F, 1.0F);
        }
        player.swing(InteractionHand.MAIN_HAND, true);
        double halfSize = SLASH_PARTICLE_RADIUS / ULT_PARTICLE_ARC_RATIO;
        for (ServerPlayer viewer : level.players()) {
            if (viewer.distanceToSqr(player) <= 128.0D * 128.0D) {
                level.sendParticles(viewer, ModParticles.ULT_DEMONS_CLEAVE_PARTICLE.get(), true,
                        player.getX(), player.getY() + SLASH_HEIGHT, player.getZ(), 0, halfSize, player.getYRot(), 0.0D, 1.0D);
            }
        }
    }

    /** The cast, the domain and its armor end with the death or the logout of the player. */
    public static void cancel(ServerPlayer player) {
        if (CASTS.remove(player.getUUID()) != null) {
            player.noPhysics = false;
        }
        if (DOMAINS.containsKey(player.getUUID())) {
            endDomain(player);
        }
    }

    // ------------------------------------------------------------------ upgrade
    public static void upgrade(ServerPlayer player) {
        upgrade(player, player.getMainHandItem());
    }

    /** Upgrades the given stack (the weapon the player pointed at in the inventory). */
    public static void upgrade(ServerPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof DemonsCleaveItem)) return;
        int level = getLevel(stack);
        if (level >= MAX_LEVEL) return;
        boolean free = player.getAbilities().instabuild;
        if (!free && player.experienceLevel < UPGRADE_COST_LEVELS) {
            player.displayClientMessage(Component.literal("You need " + UPGRADE_COST_LEVELS + " experience levels"), true);
            return;
        }
        if (!free) {
            player.giveExperienceLevels(-UPGRADE_COST_LEVELS);
        }
        stack.getOrCreateTag().putInt(TAG_LEVEL, level + 1);
    }
}
