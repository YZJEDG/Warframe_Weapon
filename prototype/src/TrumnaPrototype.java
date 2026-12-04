package torid.prototype;

import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.common.EntityKillByGunEvent;
import com.tacz.guns.api.event.server.AmmoHitBlockEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = ToridPrototype.MOD_ID)
public final class TrumnaPrototype {
    private static final ResourceLocation GUN_ID = new ResourceLocation("torid", "trumna_prime");
    private static final ResourceLocation SPLIT_CHAMBER = new ResourceLocation("torid", "split_chamber");
    static final int MAX_CHARGE = 5;
    private static final String CHARGE_TAG = "TrumnaCharge";
    private static final int TOTAL_BOUNCES = 5;
    private static final int MAX_SPLIT_BOMBS = 5;
    private static final int BOMB_LIFETIME = 160;
    private static final ResourceKey<DamageType> HEAT = ResourceKey.m_135785_(
            Registries.f_268580_, new ResourceLocation(ToridPrototype.MOD_ID, "trumna_heat"));

    private static final Map<EntityKineticBullet, ItemStack> LIVE_SHOTS = new WeakHashMap<>();
    private static final Map<ServerLevel, List<Bomb>> BOMBS = new HashMap<>();

    private static final class Bomb {
        final ServerPlayer shooter;
        Vec3 position;
        Vec3 velocity;
        int bounces;
        boolean splitDone;
        int ignoreEntityTicks;
        int age;

        Bomb(ServerPlayer shooter, Vec3 position, Vec3 velocity, int bounces, boolean splitDone, int ignoreEntityTicks) {
            this.shooter = shooter;
            this.position = position;
            this.velocity = velocity;
            this.bounces = bounces;
            this.splitDone = splitDone;
            this.ignoreEntityTicks = ignoreEntityTicks;
        }
    }

    static boolean isTrumna(ItemStack stack) {
        IGun gun = IGun.getIGunOrNull(stack);
        return !stack.m_41619_() && gun != null && GUN_ID.equals(gun.getGunId(stack));
    }

    static int charge(ItemStack stack) {
        var tag = stack.m_41783_();
        return tag == null ? 0 : Math.max(0, Math.min(MAX_CHARGE, tag.m_128451_(CHARGE_TAG)));
    }

    private static int altFireMultishotCount(ServerPlayer player, ItemStack stack) {
        IGun gun = IGun.getIGunOrNull(stack);
        if (gun == null) {
            return 1;
        }
        ResourceLocation muzzle = gun.getAttachmentId(stack, AttachmentType.MUZZLE);
        if (!SPLIT_CHAMBER.equals(muzzle)) {
            return 1;
        }
        // Matches torid_multishot.lua (+90% multishot -> 1 guaranteed + 90% chance of a 2nd orb)
        return 1 + (player.m_217043_().m_188503_(10) < 9 ? 1 : 0);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void bindShot(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel && !event.loadedFromDisk()
                && event.getEntity() instanceof EntityKineticBullet bullet && GUN_ID.equals(bullet.getGunId())
                && bullet.m_19749_() instanceof LivingEntity shooter && isTrumna(shooter.m_21205_())) {
            LIVE_SHOTS.put(bullet, shooter.m_21205_());
        }
    }

    @SubscribeEvent
    public static void hitBlock(AmmoHitBlockEvent event) {
        if (event.getLevel() instanceof ServerLevel level && GUN_ID.equals(event.getAmmo().getGunId())
                && event.getAmmo().m_19749_() instanceof LivingEntity shooter) {
            blast(level, shooter, event.getHitResult().m_82450_(), LIVE_SHOTS.get(event.getAmmo()), false, null);
        }
    }

    @SubscribeEvent
    public static void hitTarget(EntityHurtByGunEvent.Post event) {
        if (event.getLogicalSide() == LogicalSide.SERVER) {
            hitEntity(event.getBullet(), event.getHurtEntity(), event.getAttacker(), false);
        }
    }

    @SubscribeEvent
    public static void killTarget(EntityKillByGunEvent event) {
        if (event.getLogicalSide() == LogicalSide.SERVER) {
            hitEntity(event.getBullet(), event.getKilledEntity(), event.getAttacker(), true);
        }
    }

    private static void hitEntity(Entity projectile, Entity target, LivingEntity shooter, boolean killed) {
        if (!(projectile instanceof EntityKineticBullet bullet) || !GUN_ID.equals(bullet.getGunId())
                || shooter == null || !(bullet.m_9236_() instanceof ServerLevel level)) {
            return;
        }
        ItemStack stack = LIVE_SHOTS.get(bullet);
        if (killed && target != shooter) {
            credit(shooter, stack);
        }
        Vec3 start = bullet.m_20182_();
        AABB box = target.m_20191_();
        Vec3 point = box.m_82371_(start, start.m_82549_(bullet.m_20184_())).orElseGet(box::m_82399_);
        blast(level, shooter, point, stack, false, null);
    }

    private static void credit(LivingEntity shooter, ItemStack stack) {
        if (stack == null || !isTrumna(stack) || charge(stack) >= MAX_CHARGE) {
            return;
        }
        int next = charge(stack) + 1;
        stack.m_41784_().m_128405_(CHARGE_TAG, next);
        ToridPrototype.sync(shooter);
    }

    static void fireAlt(ServerPlayer player, int slot) {
        if (player == null || !player.m_6084_() || player.m_5833_()
                || slot != player.m_150109_().f_35977_ || !(player.m_9236_() instanceof ServerLevel level)) {
            return;
        }
        ItemStack stack = player.m_21205_();
        if (!isTrumna(stack) || charge(stack) < MAX_CHARGE) {
            return;
        }
        stack.m_41784_().m_128405_(CHARGE_TAG, 0);
        ToridPrototype.sync(player);
        ToridSounds.playAt(player, ToridSounds.TRUMNA_ALT_FIRE);

        int count = altFireMultishotCount(player, stack);
        Vec3 eye = player.m_146892_();
        Vec3 look = player.m_20154_().m_82541_();
        Vec3 right = look.m_82537_(new Vec3(0, 1, 0));
        if (right.m_82557_(Vec3.f_82478_) < 0.01) {
            right = new Vec3(1, 0, 0);
        } else {
            right = right.m_82541_();
        }
        List<Bomb> list = BOMBS.computeIfAbsent(level, key -> new ArrayList<>());
        for (int i = 0; i < count; i++) {
            double spread = count == 1 ? 0.0 : (i == 0 ? -0.045 : 0.045);
            Vec3 dir = look.m_82549_(right.m_82490_(spread)).m_82541_();
            list.add(new Bomb(player, eye.m_82549_(dir.m_82490_(0.35)), dir.m_82490_(1.35), 0, false, 0));
        }
    }

    @SubscribeEvent
    public static void tickBombs(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) {
            return;
        }
        List<Bomb> bombs = BOMBS.get(level);
        if (bombs != null) {
            List<Bomb> spawned = new ArrayList<>();
            Set<Entity> killedThisTick = new HashSet<>();
            bombs.removeIf(bomb -> !tickBomb(level, bomb, spawned, killedThisTick));
            if (!spawned.isEmpty()) {
                bombs.addAll(spawned);
            }
            if (bombs.isEmpty()) {
                BOMBS.remove(level);
            }
        }
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            BOMBS.remove(level);
        }
    }

    private static boolean tickBomb(ServerLevel level, Bomb bomb, List<Bomb> spawned, Set<Entity> killedThisTick) {
        if (++bomb.age > BOMB_LIFETIME) {
            return false;
        }
        Vec3 start = bomb.position;
        // Stronger gravity for tight parabolic bounces instead of flying away
        bomb.velocity = bomb.velocity.m_82520_(0, bomb.splitDone ? -0.095 : -0.055, 0);
        Vec3 end = start.m_82549_(bomb.velocity);
        if (!level.m_46805_(BlockPos.m_274446_(start)) || !level.m_46805_(BlockPos.m_274446_(end))) {
            return false;
        }

        var block = level.m_45547_(new ClipContext(start, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, bomb.shooter));
        Vec3 point = block.m_82450_();
        Vec3 normal = block.m_6662_() == HitResult.Type.BLOCK
                ? Vec3.m_82512_(block.m_82434_().m_122436_()) : null;
        boolean hitEntity = false;

        if (bomb.ignoreEntityTicks > 0) {
            bomb.ignoreEntityTicks--;
        } else {
            AABB search = new AABB(start, point).m_82400_(0.22);
            for (LivingEntity target : level.m_6443_(LivingEntity.class, search,
                    entity -> entity != bomb.shooter && entity.m_6084_() && !entity.m_5833_())) {
                AABB box = target.m_20191_().m_82400_(0.12);
                Vec3 hit = box.m_82371_(start, point).orElse(null);
                if (hit != null) {
                    point = hit;
                    normal = hitNormal(box, hit);
                    hitEntity = true;
                }
            }
        }

        if (normal == null) {
            bomb.position = end;
            TrumnaPacket.sendEffect(level, TrumnaPacket.KIND_ORB_STEP, start, end, 0.35F);
            return true;
        }

        TrumnaPacket.sendEffect(level, TrumnaPacket.KIND_ORB_STEP, start, point, 0.35F);
        int hitEnemies = blast(level, bomb.shooter, point, null, true, killedThisTick);
        int nextBounce = bomb.bounces + 1;
        if (nextBounce >= TOTAL_BOUNCES) {
            return false;
        }

        Vec3 baseReflected = reflectBounce(level, bomb.velocity, normal);
        Vec3 safeOrigin = point.m_82549_(normal.m_82490_(0.20)).m_82520_(0, 0.12, 0);

        if (!bomb.splitDone) {
            // First impact: default 1 split bounce + 1 extra per enemy hit, capped at 5 (only on first impact)
            int splitCount = Math.min(MAX_SPLIT_BOMBS, 1 + hitEnemies);
            // Only treat as vertical wall if it actually struck a vertical block face (NOT a mob hitbox!)
            boolean verticalBlockWall = !hitEntity && block.m_6662_() == HitResult.Type.BLOCK
                    && Math.abs(normal.f_82480_) < 0.5;
            double wallYaw = Math.atan2(normal.f_82481_, normal.f_82479_);
            double randomPhase = level.m_213780_().m_188500_() * Math.PI * 2.0;

            for (int i = 0; i < splitCount; i++) {
                double angle;
                if (splitCount == 1) {
                    // Even on empty-ground hit, bounce in a wide random direction (away from wall if vertical)
                    angle = verticalBlockWall
                            ? wallYaw + (level.m_213780_().m_188500_() - 0.5) * Math.toRadians(140.0)
                            : randomPhase;
                } else if (verticalBlockWall) {
                    // Spread across a 150-degree fan away from the vertical wall
                    double frac = (i / (double) (splitCount - 1)) - 0.5;
                    angle = wallYaw + frac * Math.toRadians(150.0);
                } else {
                    // Radiate evenly 360 degrees around the impact point with random phase
                    angle = randomPhase + (2.0 * Math.PI * i) / splitCount
                            + (level.m_213780_().m_188500_() - 0.5) * 0.22;
                }
                double hSpeed = 0.28 + level.m_213780_().m_188500_() * 0.18;
                double vSpeed = 0.54 + level.m_213780_().m_188500_() * 0.14;
                Vec3 vel = new Vec3(Math.cos(angle) * hSpeed, vSpeed, Math.sin(angle) * hSpeed);
                spawned.add(new Bomb(bomb.shooter, safeOrigin, vel, nextBounce, true, 3));
            }
            return false;
        }

        bomb.position = safeOrigin;
        bomb.velocity = baseReflected;
        bomb.bounces = nextBounce;
        bomb.ignoreEntityTicks = 2;
        return true;
    }

    private static Vec3 reflectBounce(ServerLevel level, Vec3 vel, Vec3 normal) {
        Vec3 reflected = vel.m_82546_(normal.m_82490_(2.0 * vel.m_82526_(normal)));
        double hSpeed = Math.max(0.24, Math.min(0.42, Math.hypot(reflected.f_82479_, reflected.f_82481_) * 0.88));
        double yaw;
        if (Math.abs(normal.f_82480_) < 0.5) {
            // Vertical wall bounce: keep away from wall with random spread
            yaw = Math.atan2(normal.f_82481_, normal.f_82479_)
                    + (level.m_213780_().m_188500_() - 0.5) * Math.toRadians(110.0);
        } else {
            // Floor/ceiling bounce: scatter in a random horizontal direction each bounce
            yaw = level.m_213780_().m_188500_() * Math.PI * 2.0;
        }
        double vy = normal.f_82480_ > 0.4
                ? Math.max(0.48, Math.min(0.62, Math.abs(vel.f_82480_) * 0.90))
                : Math.max(0.32, Math.min(0.55, reflected.f_82480_ + 0.18));
        return new Vec3(Math.cos(yaw) * hSpeed, vy, Math.sin(yaw) * hSpeed);
    }

    private static Vec3 hitNormal(AABB box, Vec3 hit) {
        double x = Math.min(hit.f_82479_ - box.f_82288_, box.f_82291_ - hit.f_82479_);
        double y = Math.min(hit.f_82480_ - box.f_82289_, box.f_82292_ - hit.f_82480_);
        double z = Math.min(hit.f_82481_ - box.f_82290_, box.f_82293_ - hit.f_82481_);
        Vec3 offset = hit.m_82546_(box.m_82399_());
        if (x <= y && x <= z) {
            return new Vec3(Math.copySign(1, offset.f_82479_), 0, 0);
        }
        if (y <= z) {
            return new Vec3(0, Math.copySign(1, offset.f_82480_), 0);
        }
        return new Vec3(0, 0, Math.copySign(1, offset.f_82481_));
    }

    private static int blast(ServerLevel level, LivingEntity shooter, Vec3 point, ItemStack stack,
            boolean alt, Set<Entity> killedThisTick) {
        double radius = alt ? 5.5 : 1.8;
        AABB search = new AABB(point, point).m_82400_(radius);
        var damage = ToridPrototype.damageSource(level, HEAT, shooter, shooter);
        int hits = 0;
        for (LivingEntity target : level.m_6443_(LivingEntity.class, search,
                entity -> entity != shooter && (entity.m_6084_()
                        || (killedThisTick != null && killedThisTick.contains(entity))))) {
            AABB box = target.m_20191_();
            double x = Math.max(box.f_82288_, Math.min(box.f_82291_, point.f_82479_));
            double y = Math.max(box.f_82289_, Math.min(box.f_82292_, point.f_82480_));
            double z = Math.max(box.f_82290_, Math.min(box.f_82293_, point.f_82481_));
            if (point.m_82531_(x, y, z) <= radius * radius) {
                hits++;
                if (target.m_6084_()) {
                    if (target.m_6469_(damage, alt ? 36.0F : 3.5F) && !target.m_6084_()) {
                        if (!alt) {
                            credit(shooter, stack);
                        } else if (killedThisTick != null) {
                            killedThisTick.add(target);
                        }
                    }
                }
            }
        }
        TrumnaPacket.sendEffect(level, alt ? TrumnaPacket.KIND_ALT_BLAST : TrumnaPacket.KIND_PRIMARY_BLAST,
                point, point, (float) radius);
        if (alt) {
            level.m_6263_(null, point.f_82479_, point.f_82480_, point.f_82481_,
                    ToridSounds.TRUMNA_ALT_EXPLODE.get(), SoundSource.PLAYERS, 1.15F,
                    0.9F + level.m_213780_().m_188501_() * 0.2F);
        }
        return hits;
    }
}
