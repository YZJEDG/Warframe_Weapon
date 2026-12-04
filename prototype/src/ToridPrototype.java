package torid.prototype;

import com.tacz.guns.api.GunProperties;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.event.common.GunFireSelectEvent;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.common.EntityKillByGunEvent;
import com.tacz.guns.api.event.server.AmmoHitBlockEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.config.util.HeadShotAABBConfigRead;
import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.item.ModernKineticGunScriptAPI;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.network.message.ClientMessagePlayerFireSelect;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.resource.pojo.data.attachment.Modifier;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

@Mod(ToridPrototype.MOD_ID)
@Mod.EventBusSubscriber(modid = ToridPrototype.MOD_ID)
public final class ToridPrototype {
    public static final String MOD_ID = "torid_prototype";
    private static final ResourceLocation GUN_ID = new ResourceLocation("torid", "torid_incarnon");
    private static final ResourceLocation SPLIT_CHAMBER = new ResourceLocation("torid", "split_chamber");
    private static final String CHARGE_TAG = "ToridCharge";
    private static final String CLOUD_TAG = "ToridPoisonCloud";
    private static final String STORED_AMMO = "ToridStoredAmmo";
    private static final String STORED_RESERVE = "ToridStoredReserve";
    private static final String DUMMY_AMMO = "DummyAmmo";
    private static final int MAX_CHARGE = 5;
    private static final int CLOUD_DURATION = 60;
    private static final float CLOUD_RADIUS = 2.4F;
    private static final int CLOUD_DAMAGE_INTERVAL = 20;
    private static final float CLOUD_DAMAGE = 3.0F;
    private static final ResourceKey<DamageType> CLOUD_DAMAGE_TYPE = ResourceKey.m_135785_(
            Registries.f_268580_, new ResourceLocation(MOD_ID, "poison_cloud"));
    private static final ResourceKey<DamageType> BEAM_DAMAGE_TYPE = ResourceKey.m_135785_(
            Registries.f_268580_, new ResourceLocation(MOD_ID, "incarnon_beam"));
    private static final ResourceKey<DamageType> PIERCING_DAMAGE_TYPE = ResourceKey.m_135785_(
            Registries.f_268580_, new ResourceLocation(MOD_ID, "armor_piercing"));
    private static final int ENERGY_PER_CHARGE = 34;
    private static final float BEAM_DAMAGE = 35.0F;
    private static final double BEAM_RANGE = 60.0;
    private static final float BEAM_HIT_MARGIN = 0.3F;
    private static final double IMPACT_RADIUS = 1.0;
    static final int MAX_CHAIN_TARGETS = 6;
    private static final double CHAIN_RADIUS = 7.0;
    private static final float CHAIN_DAMAGE_SCALE = 0.70F;

    // Only the logical server accesses these entries. One impact consumes each association.
    private static final Map<EntityKineticBullet, ItemStack> LIVE_SHOTS = new WeakHashMap<>();
    private static final Set<AreaEffectCloud> ACTIVE_CLOUDS = new HashSet<>();
    private static final Map<ItemStack, BeamTiming> BEAM_TIMING = new WeakHashMap<>();

    private record BeamTiming(long last, double ready) {}

    private record BeamShot(float damage, float headshot, int pierce, int rays) {}

    public ToridPrototype(FMLJavaModLoadingContext context) {
        ToridSounds.SOUNDS.register(context.getModEventBus());
        ToridBeamPacket.register();
        BoarBeamPacket.register();
        BoarBeamPacket.registerTrumna();
    }

    @SubscribeEvent
    public static void playGrenade(GunFirePostEvent event) {
        if (event.getLogicalSide() == LogicalSide.SERVER && isTorid(event.getGunItemStack())
                && !isIncarnon(event.getGunItemStack())) {
            ToridSounds.playAt(event.getShooter(), ToridSounds.GRENADE_FIRE);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void selectForm(GunFireSelectEvent event) {
        ItemStack stack = event.getGunItemStack();
        if (!isTorid(stack)) {
            return;
        }
        CompoundTag tag = stack.m_41784_();
        boolean active = tag.m_128425_(STORED_AMMO, 3);
        int charge = Math.min(MAX_CHARGE, tag.m_128451_(CHARGE_TAG));
        var shooter = event.getShooter();
        if ((!active && charge <= 0) || IGunOperator.fromLivingEntity(shooter).getSynReloadState().getStateType().isReloading()) {
            event.setCanceled(true);
            if (event.getLogicalSide() == LogicalSide.SERVER) {
                sync(shooter);
            }
            return;
        }
        if (event.getLogicalSide() != LogicalSide.SERVER) {
            event.setCanceled(true);
            NetworkHandler.CHANNEL.sendToServer(new ClientMessagePlayerFireSelect());
            return;
        }

        event.setCanceled(true);
        IGun gun = IGun.getIGunOrNull(stack);
        if (active) {
            endForm(shooter, stack, gun, tag);
        } else {
            tag.m_128405_(STORED_AMMO, gun.getCurrentAmmoCount(stack));
            if (gun.useDummyAmmo(stack)) {
                tag.m_128405_(STORED_RESERVE, gun.getDummyAmmoAmount(stack));
            }
            gun.setDummyAmmoAmount(stack, 0);
            gun.setCurrentAmmoCount(stack, charge * ENERGY_PER_CHARGE);
            gun.setFireMode(stack, FireMode.AUTO);
            AttachmentPropertyManager.postChangeEvent(shooter, stack);
            tag.m_128473_(CHARGE_TAG); // remove
            ToridSounds.playAt(shooter, ToridSounds.INCARNON_ENTER);
        }
        sync(shooter);
        if (shooter instanceof ServerPlayer player) {
            String key = active ? "torid.prototype.base_form" : "torid.prototype.incarnon_form";
            player.m_5661_(Component.m_237115_(key), true);
        }
    }

    @SubscribeEvent
    public static void validateReload(GunReloadEvent event) {
        ItemStack stack = event.getGunItemStack();
        if (isIncarnon(stack)) {
            event.setCanceled(true);
        }
    }

    public static void refundStoredMagazine(Player player, ItemStack stack, IGun gun) {
        CompoundTag tag = stack.m_41784_();
        ItemStack base = stack.m_41777_(); // copy
        CompoundTag baseTag = base.m_41784_();
        baseTag.m_128473_(STORED_AMMO);
        gun.setCurrentAmmoCount(base, tag.m_128451_(STORED_AMMO));
        boolean hasDummyAmmo = tag.m_128425_(STORED_RESERVE, 3);
        if (hasDummyAmmo) {
            gun.setDummyAmmoAmount(base, tag.m_128451_(STORED_RESERVE));
        } else {
            baseTag.m_128473_(DUMMY_AMMO);
        }
        gun.dropAllAmmo(player, base);
        tag.m_128405_(STORED_AMMO, gun.getCurrentAmmoCount(base));
        if (hasDummyAmmo) {
            tag.m_128405_(STORED_RESERVE, gun.getDummyAmmoAmount(base));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void shootBeam(GunShootEvent event) {
        ItemStack stack = event.getGunItemStack();
        LivingEntity shooter = event.getShooter();
        if (event.getLogicalSide() != LogicalSide.SERVER || !isTorid(stack)
                || !(shooter.m_9236_() instanceof ServerLevel level)) {
            return;
        }
        IGun gun = IGun.getIGunOrNull(stack);
        CompoundTag tag = stack.m_41784_();
        long now = level.m_46467_(); // getGameTime
        BeamTiming timing = BEAM_TIMING.get(stack);
        if (!tag.m_128425_(STORED_AMMO, 3)) {
            // Absorb auto-fire packets already in flight when the energy ran out.
            if ((timing != null && now - timing.last() < 5) || gun.getFireMode(stack) == FireMode.AUTO) {
                event.setCanceled(true);
            }
            return;
        }
        event.setCanceled(true);
        var index = TimelessAPI.getCommonGunIndex(GUN_ID).orElse(null);
        if (index == null || gun.getCurrentAmmoCount(stack) <= 0
                || (timing != null && (now == timing.last() || now < Math.floor(timing.ready())))) {
            return;
        }
        double ready = timing == null || now > Math.ceil(timing.ready()) ? now : timing.ready();
        double interval = index.getGunData().getShootInterval(shooter, FireMode.AUTO, stack) / 50.0;
        BEAM_TIMING.put(stack, new BeamTiming(now, ready + interval));
        int remaining = gun.getCurrentAmmoCount(stack) - 1;
        boolean split = SPLIT_CHAMBER.equals(gun.getAttachmentId(stack, AttachmentType.MUZZLE))
                && shooter.m_217043_().m_188503_(10) < 9;
        var shot = new BeamShot(beamProperty(gun, stack, GunProperties.DAMAGE.name(), BEAM_DAMAGE),
                beamProperty(gun, stack, GunProperties.HEADSHOT_MULTIPLIER.name(), 2),
                Math.max(1, (int) beamProperty(gun, stack, GunProperties.PIERCE.name(), 1)), split ? 2 : 1);
        castBeam(level, shooter, shot);
        if (remaining > 0) {
            gun.setCurrentAmmoCount(stack, remaining);
        } else {
            endForm(shooter, stack, gun, tag);
        }
        sync(shooter);
    }

    private static float beamProperty(IGun gun, ItemStack stack, String property, float base) {
        List<Modifier> modifiers = new ArrayList<>();
        for (AttachmentType slot : AttachmentType.values()) {
            TimelessAPI.getCommonAttachmentIndex(gun.getAttachmentId(stack, slot)).ifPresent(index -> {
                var entry = index.getData().getModifier().get(property);
                if (entry != null && entry.getValue() instanceof Modifier modifier) {
                    modifiers.add(modifier);
                }
            });
        }
        return (float) AttachmentPropertyManager.eval(modifiers, base);
    }

    private static void endForm(LivingEntity shooter, ItemStack stack, IGun gun, CompoundTag tag) {
        gun.setCurrentAmmoCount(stack, tag.m_128451_(STORED_AMMO));
        gun.setFireMode(stack, FireMode.SEMI);
        if (tag.m_128425_(STORED_RESERVE, 3)) {
            gun.setDummyAmmoAmount(stack, tag.m_128451_(STORED_RESERVE));
            tag.m_128473_(STORED_RESERVE);
        } else {
            tag.m_128473_(DUMMY_AMMO);
        }
        tag.m_128473_(STORED_AMMO);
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

    private static void castBeam(ServerLevel level, LivingEntity shooter, BeamShot shot) {
        Vec3 eyes = shooter.m_146892_(); // getEyePosition
        Vec3 aim = shooter.m_20154_(); // getLookAngle
        Vec3 right = aim.m_82537_(new Vec3(0, 1, 0)).m_82541_(); // cross, normalize
        double side = shooter.m_5737_() == HumanoidArm.LEFT ? -0.22 : 0.22;
        Vec3 muzzle = eyes.m_82549_(aim.m_82490_(1.05)).m_82549_(right.m_82490_(side))
                .m_82520_(0, -0.19, 0);
        var clearance = level.m_45547_(new ClipContext(eyes, muzzle, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, shooter));
        DamageSource damage = damageSource(level, BEAM_DAMAGE_TYPE, shooter, shooter);
        if (clearance.m_6662_() == HitResult.Type.BLOCK) {
            Vec3 impact = clearance.m_82450_();
            splash(level, shooter, damage, impact, shot, new HashSet<>());
            ToridBeamPacket.send(level, shooter, eyes, impact, shot.pierce(), shot.rays(), List.of());
            return;
        }
        BeamTrace trace = traceBeam(level, shooter, eyes, aim, shot.pierce());
        List<LivingEntity> seeds = new ArrayList<>();
        Set<LivingEntity> visited = new HashSet<>();
        for (BeamHit hit : trace.hits()) {
            LivingEntity target = hit.target();
            visited.add(target);
            if (canChainTo(shooter, target)) {
                seeds.add(target);
            }
            float amount = shot.damage() * (isHeadshot(target, hit.point()) ? shot.headshot() : 1);
            for (int ray = 0; ray < shot.rays() && target.m_6084_(); ray++) {
                hurtWithPenetration(level, target, damage, amount);
            }
        }
        if (trace.block()) {
            splash(level, shooter, damage, trace.end(), shot, visited);
        }
        var chains = chain(level, shooter, damage, seeds, visited, shot.damage() * CHAIN_DAMAGE_SCALE);
        ToridBeamPacket.send(level, shooter, muzzle, trace.end(), shot.pierce(), shot.rays(), chains);
    }

    record BeamHit(Vec3 point, LivingEntity target) {}

    record BeamTrace(Vec3 end, List<BeamHit> hits, boolean block) {}

    static BeamTrace traceBeam(Level level, LivingEntity shooter, Vec3 eyes, Vec3 aim, int pierce) {
        Vec3 aimEnd = eyes.m_82549_(aim.m_82490_(BEAM_RANGE));
        var block = level.m_45547_(new ClipContext(eyes, aimEnd, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, shooter));
        Vec3 blockEnd = block.m_82450_();
        AABB search = new AABB(eyes, blockEnd).m_82400_(0.5);
        List<BeamHit> hits = new ArrayList<>();
        Set<LivingEntity> seen = new HashSet<>();
        while (hits.size() < pierce) {
            var hit = ProjectileUtil.m_150175_(level, shooter, eyes, blockEnd, search,
                    entity -> entity instanceof LivingEntity living && living.m_6084_() && !seen.contains(living),
                    BEAM_HIT_MARGIN);
            if (hit == null) {
                return new BeamTrace(blockEnd, hits, block.m_6662_() == HitResult.Type.BLOCK);
            }
            LivingEntity target = (LivingEntity) hit.m_82443_();
            seen.add(target);
            // ProjectileUtil's level overload reports the entity origin.
            AABB hitbox = target.m_20191_();
            Vec3 point = hitbox.m_82371_(eyes, blockEnd)
                    .or(() -> hitbox.m_82400_(BEAM_HIT_MARGIN).m_82371_(eyes, blockEnd))
                    .orElse(blockEnd);
            hits.add(new BeamHit(point, target));
        }
        return new BeamTrace(hits.get(hits.size() - 1).point(), hits, false);
    }

    private static boolean isHeadshot(LivingEntity target, Vec3 point) {
        var type = ForgeRegistries.ENTITY_TYPES.getKey(target.m_6095_());
        AABB head = type == null ? null : HeadShotAABBConfigRead.getAABB(type);
        Vec3 local = point.m_82546_(target.m_20182_());
        if (head != null) {
            return head.m_82390_(local);
        }
        return Math.abs(local.f_82480_ - target.m_20192_()) < 0.25;
    }

    private static void splash(ServerLevel level, LivingEntity shooter, DamageSource damage, Vec3 impact,
                               BeamShot shot, Set<LivingEntity> visited) {
        AABB search = new AABB(impact, impact).m_82400_(IMPACT_RADIUS);
        // The impact radius uses the target hitbox and deliberately ignores occlusion.
        for (LivingEntity target : level.m_6443_(LivingEntity.class, search,
                entity -> canChainTo(shooter, entity) && !visited.contains(entity))) {
            AABB box = target.m_20191_();
            double x = Math.max(box.f_82288_, Math.min(box.f_82291_, impact.f_82479_));
            double y = Math.max(box.f_82289_, Math.min(box.f_82292_, impact.f_82480_));
            double z = Math.max(box.f_82290_, Math.min(box.f_82293_, impact.f_82481_));
            if (impact.m_82531_(x, y, z) <= IMPACT_RADIUS * IMPACT_RADIUS) {
                visited.add(target);
                for (int ray = 0; ray < shot.rays() && target.m_6084_(); ray++) {
                    hurtWithPenetration(level, target, damage, shot.damage());
                }
            }
        }
    }

    private static List<ToridBeamPacket.Segment> chain(ServerLevel level, LivingEntity shooter,
                                                       DamageSource damage, List<LivingEntity> seeds,
                                                       Set<LivingEntity> visited, float amount) {
        if (seeds.isEmpty()) {
            return List.of();
        }
        var endpoints = new ArrayDeque<>(seeds);
        List<ToridBeamPacket.Segment> segments = new ArrayList<>();
        while (!endpoints.isEmpty() && segments.size() < MAX_CHAIN_TARGETS) {
            LivingEntity from = endpoints.removeFirst();
            Vec3 center = from.m_20182_(); // position
            AABB search = new AABB(center, center).m_82400_(CHAIN_RADIUS);
            LivingEntity next = null;
            double nearest = CHAIN_RADIUS * CHAIN_RADIUS;
            for (LivingEntity candidate : level.m_6443_(LivingEntity.class, search,
                    entity -> canChainTo(shooter, entity) && !visited.contains(entity))) {
                double distance = candidate.m_20182_().m_82557_(center);
                if (distance <= nearest && (next == null || distance < nearest
                        || candidate.m_19879_() < next.m_19879_())) {
                    next = candidate;
                    nearest = distance;
                }
            }
            if (next == null) {
                continue;
            }
            visited.add(next);
            endpoints.addLast(next);
            segments.add(new ToridBeamPacket.Segment(from.m_20191_().m_82399_(), next.m_20191_().m_82399_()));
            hurtWithPenetration(level, next, damage, amount);
        }
        return segments;
    }

    static boolean canChainTo(LivingEntity shooter, LivingEntity target) {
        return target != shooter && target.m_6084_() && !target.m_5833_() && !shooter.m_7307_(target)
                && (!(target instanceof ServerPlayer other) || !(shooter instanceof ServerPlayer player)
                    || player.m_7099_(other));
    }

    static DamageSource damageSource(ServerLevel level, ResourceKey<DamageType> type, Entity direct, Entity owner) {
        var registry = level.m_9598_().m_175515_(Registries.f_268580_); // registryAccess, registryOrThrow
        return new DamageSource(registry.m_246971_(type), direct, owner);
    }

    private static void hurtWithPenetration(ServerLevel level, LivingEntity target, DamageSource source, float amount) {
        // Like TaCZ armor_ignore, only the non-piercing half applies armor reduction.
        target.m_6469_(source, amount * 0.5F);
        if (target.m_6084_()) {
            target.m_6469_(damageSource(level, PIERCING_DAMAGE_TYPE, source.m_7640_(), source.m_7639_()), amount * 0.5F);
        }
    }

    static void sync(LivingEntity shooter) {
        if (shooter instanceof ServerPlayer player) {
            player.f_36096_.m_38946_(); // containerMenu.broadcastChanges
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void bindShot(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel) || event.loadedFromDisk()
                || !(event.getEntity() instanceof EntityKineticBullet bullet)
                || !GUN_ID.equals(bullet.getGunId())
                || !(bullet.m_19749_() instanceof LivingEntity shooter)) { // getOwner
            return;
        }
        ItemStack stack = shooter.m_21205_(); // getMainHandItem
        if (isTorid(stack)) {
            LIVE_SHOTS.put(bullet, stack);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void trackCloud(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel && event.getEntity() instanceof AreaEffectCloud cloud
                && cloud.m_19880_().contains(CLOUD_TAG)) { // getTags
            ACTIVE_CLOUDS.add(cloud);
        }
    }

    @SubscribeEvent
    public static void untrackCloud(EntityLeaveLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel && event.getEntity() instanceof AreaEffectCloud cloud) {
            ACTIVE_CLOUDS.remove(cloud);
        }
    }

    @SubscribeEvent
    public static void tickClouds(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(event.level instanceof ServerLevel level)) {
            return;
        }
        for (AreaEffectCloud cloud : List.copyOf(ACTIVE_CLOUDS)) {
            // Run the pulse before vanilla removes the cloud on its final tick.
            int nextAge = cloud.f_19797_ + 1; // tickCount
            if (cloud.m_9236_() != level || nextAge > CLOUD_DURATION || nextAge % CLOUD_DAMAGE_INTERVAL != 0
                    || !level.m_201918_(cloud.m_20183_())) { // isPositionEntityTicking
                continue;
            }

            var source = damageSource(level, CLOUD_DAMAGE_TYPE, cloud, cloud.m_19749_());
            Vec3 center = cloud.m_20182_();
            float radius = cloud.m_19743_(); // getRadius
            for (LivingEntity target : level.m_6443_(LivingEntity.class, cloud.m_20191_(), LivingEntity::m_6084_)) {
                // Match the vanilla cloud's horizontal radius and vertical hitbox.
                Vec3 position = target.m_20182_();
                if (center.m_82531_(position.f_82479_, center.f_82480_, position.f_82481_) <= radius * radius) {
                    hurtWithPenetration(level, target, source, CLOUD_DAMAGE);
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void hitBlock(AmmoHitBlockEvent event) {
        if (event.getLevel() instanceof ServerLevel level && LIVE_SHOTS.remove(event.getAmmo()) != null
                && event.getAmmo().m_19749_() instanceof LivingEntity shooter) {
            spawnCloud(level, event.getHitResult().m_82450_(), shooter);
        }
    }

    @SubscribeEvent
    public static void hitTarget(EntityHurtByGunEvent.Post event) {
        if (event.getLogicalSide() == LogicalSide.SERVER && event.getHurtEntity() instanceof LivingEntity target) {
            hitLiving(event.getBullet(), target, event.getAttacker());
        }
    }

    @SubscribeEvent
    public static void killTarget(EntityKillByGunEvent event) {
        if (event.getLogicalSide() == LogicalSide.SERVER) {
            hitLiving(event.getBullet(), event.getKilledEntity(), event.getAttacker());
        }
    }

    private static void hitLiving(Entity projectile, LivingEntity target, LivingEntity shooter) {
        if (!(projectile instanceof EntityKineticBullet bullet) || shooter == null || target == shooter
                || !(bullet.m_9236_() instanceof ServerLevel level)) { // level
            return;
        }
        ItemStack source = LIVE_SHOTS.remove(bullet);
        if (source == null) {
            return;
        }
        spawnCloud(level, target.m_20182_(), shooter); // position
        if (isTorid(source) && !source.m_41784_().m_128425_(STORED_AMMO, 3)) {
            CompoundTag tag = source.m_41784_(); // getOrCreateTag
            int previous = Math.max(0, tag.m_128451_(CHARGE_TAG));
            int charge = Math.min(MAX_CHARGE, previous + 1);
            tag.m_128405_(CHARGE_TAG, charge);
            if (previous < MAX_CHARGE && charge == MAX_CHARGE) {
                ToridSounds.playAt(shooter, ToridSounds.INCARNON_READY);
            }
            if (shooter instanceof ServerPlayer player) {
                player.f_36096_.m_38946_(); // containerMenu.broadcastChanges
                player.m_5661_(Component.m_237110_("torid.prototype.charge", charge, MAX_CHARGE), true);
            }
        }
    }

    public static boolean isTorid(ItemStack stack) {
        IGun gun = IGun.getIGunOrNull(stack);
        return !stack.m_41619_() && gun != null && GUN_ID.equals(gun.getGunId(stack)); // isEmpty
    }

    public static boolean isIncarnon(ItemStack stack) {
        CompoundTag tag = stack.m_41783_(); // getTag
        return tag != null && tag.m_128425_(STORED_AMMO, 3);
    }

    private static void spawnCloud(ServerLevel level, Vec3 center, LivingEntity shooter) {
        AreaEffectCloud cloud = new AreaEffectCloud(level, center.f_82479_, center.f_82480_ + 0.025, center.f_82481_);
        cloud.m_19718_(shooter); // setOwner
        cloud.m_19712_(CLOUD_RADIUS); // setRadius
        cloud.m_19734_(CLOUD_DURATION); // setDuration
        cloud.m_19740_(0); // setWaitTime
        cloud.m_19716_(new MobEffectInstance(MobEffects.f_19614_, 45)); // addEffect, poison
        cloud.m_20049_(CLOUD_TAG); // addTag
        level.m_7967_(cloud); // addFreshEntity
    }
}
