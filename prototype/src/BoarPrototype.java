package torid.prototype;

import com.tacz.guns.api.GunProperties;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.resource.modifier.custom.RpmModifier;
import com.tacz.guns.resource.pojo.data.attachment.Modifier;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.common.EntityKillByGunEvent;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.item.ModernKineticGunScriptAPI;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = ToridPrototype.MOD_ID)
public final class BoarPrototype {
    public static final ResourceLocation GUN_ID = new ResourceLocation("torid", "boar_incarnon");
    public static final ResourceLocation RAVAGE = new ResourceLocation("torid", "boar_ravage");
    private static final ResourceLocation HELLS_CHAMBER = new ResourceLocation("torid", "boar_hells_chamber");
    private static final ResourceLocation FATAL_ACCELERATION = new ResourceLocation("torid", "boar_fatal_acceleration");
    private static final String CHARGE = "BoarCharge";
    private static final String MAGAZINE = "BoarStoredAmmo";
    private static final String RESERVE = "BoarStoredReserve";
    private static final String DUMMY = "DummyAmmo";
    static final int MAX_CHARGE = 50;
    static final int MAX_ENERGY = 150;
    static final int MAX_TARGETS = 3;
    static final int MAX_CHAIN_JUMPS = 2;
    private static final int BEAM_RPM = 360;
    private static final float DAMAGE = 8;
    private static final double RANGE = 24;
    private static final double ACQUIRE_COS = Math.cos(Math.toRadians(10));
    private static final double RETAIN_COS = Math.cos(Math.toRadians(55));
    private static final double CHAIN_RANGE = 9;
    private static final ResourceKey<DamageType> HEAT = ResourceKey.m_135785_(Registries.f_268580_,
            new ResourceLocation(ToridPrototype.MOD_ID, "boar_heat_beam"));

    private static final Map<EntityKineticBullet, Shot> PELLETS = new WeakHashMap<>();
    private static final Map<LivingEntity, Timing> TIMINGS = new WeakHashMap<>();

    public static final class Shot {
        private final LivingEntity shooter;
        private final ItemStack stack;

        private Shot(LivingEntity shooter, ItemStack stack) {
            this.shooter = shooter;
            this.stack = stack;
        }
    }

    private record Timing(ItemStack stack, ServerLevel level, long last, double ready, boolean exiting, Set<LivingEntity> locks) {}
    private record Target(LivingEntity entity, Vec3 point, double cosine, double distance) {}

    public static boolean isBoar(ItemStack stack) {
        IGun gun = IGun.getIGunOrNull(stack);
        return gun != null && !stack.m_41619_() && GUN_ID.equals(gun.getGunId(stack));
    }

    public static boolean isIncarnon(ItemStack stack) {
        CompoundTag tag = stack.m_41783_();
        return isBoar(stack) && tag != null && tag.m_128425_(MAGAZINE, 3);
    }

    static int charge(ItemStack stack) {
        CompoundTag tag = stack.m_41783_();
        return tag == null ? 0 : Math.max(0, Math.min(MAX_CHARGE, tag.m_128451_(CHARGE)));
    }

    private static boolean hasAttachment(ItemStack stack, ResourceLocation id) {
        IGun gun = IGun.getIGunOrNull(stack);
        for (AttachmentType slot : AttachmentType.values()) {
            if (id.equals(gun.getAttachmentId(stack, slot))) {
                return true;
            }
        }
        return false;
    }

    public static int pelletCount(LivingEntity shooter, ItemStack stack, int base) {
        if (!isBoar(stack) || isIncarnon(stack) || !hasAttachment(stack, HELLS_CHAMBER)) {
            return base;
        }
        // 8 * 11 / 5 gives 17 pellets, with a 3-in-5 chance of one more.
        int scaled = base * 11;
        return scaled / 5 + (shooter.m_217043_().m_188503_(5) < scaled % 5 ? 1 : 0);
    }

    public static float pelletVelocity(ItemStack stack, float velocity) {
        return isBoar(stack) && !isIncarnon(stack) && hasAttachment(stack, FATAL_ACCELERATION)
                ? velocity * 1.4F : velocity;
    }

    public static Shot beginShot(LivingEntity shooter, ItemStack stack) {
        return shooter.m_9236_() instanceof ServerLevel && isBoar(stack) && !isIncarnon(stack)
                ? new Shot(shooter, stack) : null;
    }

    public static void bindPellet(Shot shot, Entity entity) {
        if (shot != null && entity instanceof EntityKineticBullet bullet && GUN_ID.equals(bullet.getGunId())) {
            PELLETS.put(bullet, shot);
        }
    }

    @SubscribeEvent
    public static void leaveLevel(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel)) {
            return;
        }
        if (event.getEntity() instanceof EntityKineticBullet bullet) {
            PELLETS.remove(bullet);
        } else if (event.getEntity() instanceof LivingEntity shooter) {
            TIMINGS.remove(shooter);
            PELLETS.values().removeIf(shot -> shot.shooter == shooter);
        }
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            Timing timing = TIMINGS.get(player);
            if (timing != null && (!player.m_6084_() || timing.stack() != player.m_21205_()
                    || (timing.exiting() && timing.level().m_46467_() >= timing.ready()))) {
                TIMINGS.remove(player);
            }
        }
    }

    @SubscribeEvent
    public static void hit(EntityHurtByGunEvent.Post event) {
        if (event.getLogicalSide() == LogicalSide.SERVER && event.getHurtEntity() instanceof LivingEntity target) {
            credit(event.getBullet(), target, event.getAttacker(), event.isHeadShot());
        }
    }

    @SubscribeEvent
    public static void kill(EntityKillByGunEvent event) {
        if (event.getLogicalSide() == LogicalSide.SERVER) {
            credit(event.getBullet(), event.getKilledEntity(), event.getAttacker(), event.isHeadShot());
        }
    }

    private static void credit(Entity bullet, LivingEntity target, LivingEntity shooter, boolean headshot) {
        if (target == shooter || !(bullet instanceof EntityKineticBullet pellet)) {
            return;
        }
        Shot shot = PELLETS.remove(pellet);
        if (shot == null || shooter != shot.shooter
                || isIncarnon(shot.stack) || !ownsStack(shooter, shot.stack)) {
            return;
        }
        int previous = charge(shot.stack);
        int next = Math.min(MAX_CHARGE, previous + (headshot ? 2 : 1));
        if (next == previous) {
            return;
        }
        shot.stack.m_41784_().m_128405_(CHARGE, next);
        if (next == MAX_CHARGE) {
            ToridSounds.playAt(shooter, ToridSounds.INCARNON_READY);
        }
        ToridPrototype.sync(shooter);
    }

    private static boolean ownsStack(LivingEntity shooter, ItemStack stack) {
        if (!shooter.m_6084_() || !isBoar(stack)) {
            return false;
        }
        if (shooter.m_21205_() == stack || shooter.m_21206_() == stack) {
            return true;
        }
        if (shooter instanceof Player player) {
            var inventory = player.m_150109_();
            for (int slot = 0; slot < inventory.m_6643_(); slot++) {
                if (inventory.m_8020_(slot) == stack) {
                    return true;
                }
            }
        }
        return false;
    }

    static void select(ServerPlayer player, int slot, boolean expected) {
        if (player == null || !player.m_6084_() || player.m_5833_() || slot != player.m_150109_().f_35977_
                || IGunOperator.fromLivingEntity(player).getSynReloadState().getStateType().isReloading()) {
            return;
        }
        ItemStack stack = player.m_21205_();
        if (!isBoar(stack) || expected != isIncarnon(stack) || (!expected && charge(stack) == 0)) {
            return;
        }
        IGun gun = IGun.getIGunOrNull(stack);
        CompoundTag tag = stack.m_41784_();
        if (expected) {
            endForm(player, stack, gun);
        } else {
            PELLETS.values().removeIf(shot -> shot.stack == stack);
            TIMINGS.remove(player);
            tag.m_128405_(MAGAZINE, gun.getCurrentAmmoCount(stack));
            if (gun.useDummyAmmo(stack)) {
                tag.m_128405_(RESERVE, gun.getDummyAmmoAmount(stack));
            }
            gun.setDummyAmmoAmount(stack, 0);
            gun.setCurrentAmmoCount(stack, Math.min(MAX_ENERGY, charge(stack) * 3));
            gun.setFireMode(stack, FireMode.AUTO);
            tag.m_128473_(CHARGE);
            AttachmentPropertyManager.postChangeEvent(player, stack);
            ToridSounds.playAt(player, ToridSounds.INCARNON_ENTER);
        }
        ToridPrototype.sync(player);
    }

    private static void restoreAmmo(ItemStack stack, IGun gun) {
        CompoundTag tag = stack.m_41784_();
        gun.setCurrentAmmoCount(stack, tag.m_128451_(MAGAZINE));
        if (tag.m_128425_(RESERVE, 3)) {
            gun.setDummyAmmoAmount(stack, tag.m_128451_(RESERVE));
        } else {
            tag.m_128473_(DUMMY);
        }
        tag.m_128473_(MAGAZINE);
        tag.m_128473_(RESERVE);
    }

    public static void refundStoredMagazine(Player player, ItemStack stack, IGun gun) {
        ItemStack base = stack.m_41777_();
        restoreAmmo(base, gun);
        gun.dropAllAmmo(player, base);
        CompoundTag tag = stack.m_41784_();
        tag.m_128405_(MAGAZINE, gun.getCurrentAmmoCount(base));
        if (tag.m_128425_(RESERVE, 3)) {
            tag.m_128405_(RESERVE, gun.getDummyAmmoAmount(base));
        }
    }

    private static void endForm(LivingEntity shooter, ItemStack stack, IGun gun) {
        ServerLevel level = (ServerLevel) shooter.m_9236_();
        long now = level.m_46467_();
        TIMINGS.put(shooter, new Timing(stack, level, now, now + 6, true, Set.of()));
        restoreAmmo(stack, gun);
        AttachmentPropertyManager.postChangeEvent(shooter, stack);
        ModernKineticGunScriptAPI ammo = new ModernKineticGunScriptAPI();
        ammo.setShooter(shooter);
        ammo.setItemStack(stack);
        ammo.setDataHolder(IGunOperator.fromLivingEntity(shooter).getDataHolder());
        int needed = ammo.getNeededAmmoAmount();
        if (needed > 0) {
            ammo.putAmmoInMagazine(ammo.isReloadingNeedConsumeAmmo() ? ammo.consumeAmmoFromPlayer(needed) : needed);
        }
        ToridSounds.playAt(shooter, ToridSounds.INCARNON_EXIT);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void reload(GunReloadEvent event) {
        ItemStack stack = event.getGunItemStack();
        if (isIncarnon(stack)) {
            event.setCanceled(true);
        }
    }

    public static long beamInterval(ItemStack stack) {
        IGun gun = IGun.getIGunOrNull(stack);
        return 60000L / Math.max(1, Math.min(1200, (int) beamModifier(gun, stack,
                RpmModifier.ID, BEAM_RPM, "boar_shotgun_barrage")));
    }

    private static float beamModifier(IGun gun, ItemStack stack, String property, float base, String... allowed) {
        List<Modifier> modifiers = new ArrayList<>();
        for (AttachmentType slot : AttachmentType.values()) {
            ResourceLocation id = gun.getAttachmentId(stack, slot);
            if (id == null || !id.m_135827_().equals("torid")
                    || !List.of(allowed).contains(id.m_135815_())) {
                continue;
            }
            TimelessAPI.getCommonAttachmentIndex(id).ifPresent(index -> {
                var entry = index.getData().getModifier().get(property);
                if (entry != null && entry.getValue() instanceof Modifier modifier) {
                    modifiers.add(modifier);
                }
            });
        }
        return (float) AttachmentPropertyManager.eval(modifiers, base);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void shoot(GunShootEvent event) {
        ItemStack stack = event.getGunItemStack();
        LivingEntity shooter = event.getShooter();
        if (event.getLogicalSide() != LogicalSide.SERVER || !isBoar(stack)
                || !(shooter.m_9236_() instanceof ServerLevel level)) {
            return;
        }
        long now = level.m_46467_();
        Timing timing = TIMINGS.get(shooter);
        if (timing != null && (timing.stack() != stack || timing.level() != level)) {
            timing = null;
        }
        if (!isIncarnon(stack)) {
            if (timing != null && timing.exiting() && now < timing.ready()) {
                event.setCanceled(true);
            }
            return;
        }
        event.setCanceled(true);
        if (timing != null && (now == timing.last() || now < Math.floor(timing.ready()))) {
            return;
        }
        IGun gun = IGun.getIGunOrNull(stack);
        int remaining = gun.getCurrentAmmoCount(stack);
        if (remaining > 0) {
            double ready = timing == null || now > Math.ceil(timing.ready()) ? now : timing.ready();
            gun.setCurrentAmmoCount(stack, --remaining);
            float damage = beamModifier(gun, stack, GunProperties.DAMAGE.name(), DAMAGE, "boar_point_blank");
            if (hasAttachment(stack, HELLS_CHAMBER)) {
                damage *= 2.2F;
            }
            double range = hasAttachment(stack, FATAL_ACCELERATION) ? RANGE * 1.4 : RANGE;
            Set<LivingEntity> locks = cast(level, shooter, damage, range, timing == null ? Set.of() : timing.locks());
            TIMINGS.put(shooter, new Timing(stack, level, now, ready + beamInterval(stack) / 50.0, false, locks));
        }
        if (remaining <= 0) {
            endForm(shooter, stack, gun);
        }
        ToridPrototype.sync(shooter);
    }

    private static Set<LivingEntity> cast(ServerLevel level, LivingEntity shooter, float damage,
                                          double range, Set<LivingEntity> previousLocks) {
        Vec3 eyes = shooter.m_146892_();
        Vec3 aim = shooter.m_20154_();
        Vec3 right = aim.m_82537_(new Vec3(0, 1, 0)).m_82541_();
        double side = shooter.m_5737_() == HumanoidArm.LEFT ? -0.22 : 0.22;
        Vec3 muzzle = eyes.m_82549_(aim.m_82490_(1.05)).m_82549_(right.m_82490_(side)).m_82520_(0, -0.19, 0);
        var clearance = clip(level, shooter, eyes, muzzle);
        if (clearance.m_6662_() == HitResult.Type.BLOCK) {
            BoarBeamPacket.send(level, shooter, eyes, clearance.m_82450_(), List.of(), List.of(), true);
            return Set.of();
        }
        Vec3 center = clip(level, shooter, muzzle, eyes.m_82549_(aim.m_82490_(range))).m_82450_();
        List<Target> candidates = new ArrayList<>();
        var bounds = new AABB(eyes, eyes).m_82400_(range);
        for (LivingEntity entity : level.m_6443_(LivingEntity.class, bounds,
                target -> ToridPrototype.canChainTo(shooter, target) && target.m_6097_() && target.m_6087_())) {
            Vec3 point = entity.m_20191_().m_82399_();
            Vec3 delta = point.m_82546_(eyes);
            double distance = point.m_82557_(eyes);
            double cosine = delta.m_82541_().m_82526_(aim);
            if (distance <= range * range && cosine >= (previousLocks.contains(entity) ? RETAIN_COS : ACQUIRE_COS)
                    && clip(level, shooter, muzzle, point).m_6662_() == HitResult.Type.MISS) {
                candidates.add(new Target(entity, point, cosine, distance));
            }
        }
        candidates.sort(Comparator.<Target, Boolean>comparing(target -> !previousLocks.contains(target.entity()))
                .thenComparing(Comparator.comparingDouble(Target::cosine).reversed())
                .thenComparingDouble(Target::distance).thenComparingInt(target -> target.entity().m_19879_()));
        List<Target> primary = candidates.subList(0, Math.min(candidates.size(), MAX_TARGETS));
        Set<LivingEntity> locks = new HashSet<>();
        List<Vec3> endpoints = new ArrayList<>(primary.size());
        List<ToridBeamPacket.Segment> chains = new ArrayList<>();
        Map<LivingEntity, Float> damageByTarget = new LinkedHashMap<>();
        for (Target target : primary) {
            locks.add(target.entity());
            endpoints.add(target.point());
            damageByTarget.merge(target.entity(), damage, Float::sum);
            chain(level, shooter, target, damage, chains, damageByTarget);
        }
        var source = ToridPrototype.damageSource(level, HEAT, shooter, shooter);
        damageByTarget.forEach((target, amount) -> heat(target, source, amount));
        BoarBeamPacket.send(level, shooter, muzzle, center, endpoints, chains, false);
        return locks;
    }

    private static void chain(ServerLevel level, LivingEntity shooter, Target primary, float damage,
                              List<ToridBeamPacket.Segment> chains, Map<LivingEntity, Float> damageByTarget) {
        Set<LivingEntity> visited = new HashSet<>();
        visited.add(primary.entity());
        Vec3 from = primary.point();
        for (int jump = 0; jump < MAX_CHAIN_JUMPS; jump++) {
            var bounds = new AABB(from, from).m_82400_(CHAIN_RANGE);
            Target next = null;
            for (LivingEntity entity : level.m_6443_(LivingEntity.class, bounds,
                    target -> ToridPrototype.canChainTo(shooter, target) && target.m_6097_()
                            && target.m_6087_() && !visited.contains(target))) {
                Vec3 point = entity.m_20191_().m_82399_();
                double distance = point.m_82557_(from);
                if (distance > CHAIN_RANGE * CHAIN_RANGE
                        || (next != null && (distance > next.distance()
                            || (distance == next.distance() && entity.m_19879_() >= next.entity().m_19879_())))
                        || clip(level, shooter, from, point).m_6662_() != HitResult.Type.MISS) {
                    continue;
                }
                next = new Target(entity, point, 0, distance);
            }
            if (next == null) {
                break;
            }
            damage *= 0.8F;
            damageByTarget.merge(next.entity(), damage, Float::sum);
            chains.add(new ToridBeamPacket.Segment(from, next.point()));
            visited.add(next.entity());
            from = next.point();
        }
    }

    private static void heat(LivingEntity target, DamageSource source, float damage) {
        if (damage > 0 && target.m_6469_(source, damage) && target.m_6084_() && !target.m_5825_()) {
            target.m_7311_(Math.max(target.m_20094_(), 40));
        }
    }

    private static HitResult clip(ServerLevel level, LivingEntity shooter, Vec3 start, Vec3 end) {
        return level.m_45547_(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
    }
}
