package torid.prototype;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tacz.guns.client.input.ShootKey;
import com.tacz.guns.client.model.BedrockGunModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = ToridPrototype.MOD_ID, value = Dist.CLIENT)
public final class ToridBeamRenderer {
    private static final long VISIBLE_NANOS = 165_000_000L;
    private static final long LOCAL_BEAM_TIMEOUT_NANOS = 625_000_000L;
    private static final Map<Integer, Pulse> PULSES = new HashMap<>();
    private static final Map<Integer, Muzzle> MUZZLES = new HashMap<>();
    private static final Map<Integer, Muzzle> BOAR_MUZZLES = new HashMap<>();
    private static final BufferBuilder BUFFER = new BufferBuilder(1536);
    private static ClientLevel activeLevel;

    private record Pulse(ToridBeamPacket packet, long time) {}
    private record Muzzle(Vec3 point, float projection, long time) {}

    static void receive(ToridBeamPacket packet) {
        syncLevel(Minecraft.m_91087_().f_91073_);
        PULSES.put(packet.shooter(), new Pulse(packet, System.nanoTime()));
    }

    public static void capture(BedrockGunModel model, PoseStack pose, ItemStack stack, ItemDisplayContext context) {
        boolean boar = BoarPrototype.isBoar(stack);
        if (!boar && !ToridPrototype.isTorid(stack)) {
            return;
        }
        Minecraft game = Minecraft.m_91087_();
        if (context != ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                && context != ItemDisplayContext.FIRST_PERSON_LEFT_HAND) {
            return;
        }
        LivingEntity shooter = game.f_91074_;
        var path = model.getMuzzleFlashPosPath();
        if (shooter == null || path == null || path.isEmpty()) {
            return;
        }
        syncLevel(game.f_91073_);
        pose.m_85836_(); // pushPose
        try {
            path.forEach(part -> part.translateAndRotateAndScale(pose));
            Vector3f position = pose.m_85850_().m_252922_().getTranslation(new Vector3f());
            float projection = RenderSystem.getProjectionMatrix().m00();
            (boar ? BOAR_MUZZLES : MUZZLES).put(shooter.m_19879_(), new Muzzle(new Vec3(position), projection, System.nanoTime()));
        } finally {
            pose.m_85849_(); // popPose
        }
    }

    public static void captureThirdPerson(LivingEntity shooter, Matrix4f pose) {
        ItemStack stack = shooter.m_21205_();
        boolean boar = BoarPrototype.isBoar(stack);
        if (!boar && !ToridPrototype.isTorid(stack)) {
            return;
        }
        syncLevel(Minecraft.m_91087_().f_91073_);
        (boar ? BOAR_MUZZLES : MUZZLES).put(shooter.m_19879_(), new Muzzle(
                new Vec3(pose.m30(), pose.m31(), pose.m32()), 0, System.nanoTime()));
    }

    public static Vec3 launchMuzzle(int shooter, PoseStack worldPose) {
        return launchMuzzle(MUZZLES.get(shooter), worldPose);
    }

    static Vec3 boarMuzzle(int shooter, PoseStack worldPose) {
        return launchMuzzle(BOAR_MUZZLES.get(shooter), worldPose);
    }

    private static Vec3 launchMuzzle(Muzzle muzzle, PoseStack worldPose) {
        if (muzzle == null || System.nanoTime() - muzzle.time() >= VISIBLE_NANOS) {
            return null;
        }
        if (muzzle.projection() == 0) {
            return muzzle.point();
        }
        float worldProjection = RenderSystem.getProjectionMatrix().m00();
        if (worldProjection == 0) {
            return null;
        }
        float ratio = muzzle.projection() / worldProjection;
        Vector3f point = muzzle.point().m_252839_();
        point.x *= ratio;
        point.y *= ratio;
        // The hand model is drawn with its own projection. Keep the screen position at world muzzle depth.
        point.mul(1.05F / -point.z);
        // The entity pose adds a translation to the world view. Only invert its rotation here.
        new Matrix4f(worldPose.m_85850_().m_252922_()).invert().transformDirection(point);
        Vec3 camera = Minecraft.m_91087_().f_91063_.m_109153_().m_90583_();
        return camera.m_82549_(new Vec3(point));
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft game = Minecraft.m_91087_();
        syncLevel(game.f_91073_);
        var player = game.f_91074_;
        int localId = player == null ? Integer.MIN_VALUE : player.m_19879_();
        boolean localView = player != null && event.getCamera().m_90592_() == player
                && !event.getCamera().m_90594_();
        long time = System.nanoTime();
        PULSES.values().removeIf(pulse -> time - pulse.time() >= (localView && pulse.packet().shooter() == localId
                ? LOCAL_BEAM_TIMEOUT_NANOS : VISIBLE_NANOS));
        MUZZLES.values().removeIf(muzzle -> time - muzzle.time() >= VISIBLE_NANOS);
        BOAR_MUZZLES.values().removeIf(muzzle -> time - muzzle.time() >= VISIBLE_NANOS);
        if (PULSES.isEmpty()) {
            return;
        }
        Vec3 camera = event.getCamera().m_90583_();
        Matrix4f view = event.getPoseStack().m_85850_().m_252922_();
        Vec3 centerRay = localView ? new Vec3(new Matrix4f(view).invert()
                .transformDirection(new Vector3f(0, 0, -1))).m_82541_() : Vec3.f_82478_;
        float worldProjection = event.getProjectionMatrix().m00();
        var priorShader = RenderSystem.getShader();
        RenderSystem.setShader(GameRenderer::m_172811_); // position-color shader
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            BUFFER.m_166779_(VertexFormat.Mode.QUADS, DefaultVertexFormat.f_85815_); // POSITION_COLOR
            for (Pulse pulse : PULSES.values()) {
                ToridBeamPacket beam = pulse.packet();
                boolean ownBeam = localView && beam.shooter() == localId;
                if (ownBeam && (game.f_91080_ != null || !ShootKey.SHOOT_KEY.m_90857_()
                        || !ToridPrototype.isTorid(player.m_21205_())
                        || !ToridPrototype.isIncarnon(player.m_21205_()))) {
                    continue;
                }
                Vec3 impact = ownBeam ? ToridPrototype.traceBeam(game.f_91073_, player, camera, centerRay, beam.pierce()).end()
                        : beam.end();
                Vec3 start = toView(view, beam.start().m_82546_(camera));
                Vec3 end = toView(view, impact.m_82546_(camera));
                Muzzle muzzle = MUZZLES.get(beam.shooter());
                if (muzzle != null) {
                    if (muzzle.projection() == 0) {
                        start = toView(view, muzzle.point().m_82546_(camera));
                    } else if (worldProjection != 0) {
                        double ratio = muzzle.projection() / worldProjection;
                        Vec3 point = muzzle.point();
                        start = new Vec3(point.f_82479_ * ratio, point.f_82480_ * ratio, point.f_82481_);
                    }
                }
                drawBeam(start, end, 1.0);
                if (beam.rays() > 1) {
                    drawBeam(start.m_82520_(0.035, 0, 0), end, 0.75);
                }
                if (!ownBeam || impact.m_82557_(beam.end()) < 0.64) {
                    for (ToridBeamPacket.Segment chain : beam.chains()) {
                        drawBeam(toView(view, chain.start().m_82546_(camera)),
                                toView(view, chain.end().m_82546_(camera)), 0.65);
                    }
                }
            }
            var rendered = BUFFER.m_231168_(); // endOrDiscardIfEmpty
            if (rendered != null) {
                BufferUploader.m_231202_(rendered);
            }
        } finally {
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.setShader(() -> priorShader);
        }
    }


    private static void drawBeam(Vec3 start, Vec3 end, double width) {
        Vec3 direction = end.m_82546_(start).m_82541_();
        Vec3 side = direction.m_82537_(start).m_82541_();
        if (side.m_82557_(Vec3.f_82478_) < 0.1) {
            side = direction.m_82537_(new Vec3(0, 1, 0)).m_82541_();
        }
        Vec3 up = direction.m_82537_(side);
        ribbon(start, end, side.m_82490_(0.065 * width), 0.03F, 0.85F, 0.17F, 0.34F);
        ribbon(start, end, up.m_82490_(0.065 * width), 0.03F, 0.85F, 0.17F, 0.34F);
        ribbon(start, end, side.m_82490_(0.022 * width), 0.65F, 1.0F, 0.44F, 0.95F);
        ribbon(start, end, up.m_82490_(0.022 * width), 0.65F, 1.0F, 0.44F, 0.95F);
    }

    private static void ribbon(Vec3 start, Vec3 end, Vec3 width, float r, float g, float b, float a) {
        vertex(start.m_82546_(width), r, g, b, a);
        vertex(end.m_82546_(width), r, g, b, a);
        vertex(end.m_82549_(width), r, g, b, a);
        vertex(start.m_82549_(width), r, g, b, a);
    }

    private static void vertex(Vec3 v, float r, float g, float b, float a) {
        BUFFER.m_5483_(v.f_82479_, v.f_82480_, v.f_82481_).m_85950_(r, g, b, a).m_5752_();
    }

    private static Vec3 toView(Matrix4f view, Vec3 vector) {
        return new Vec3(view.transformPosition(vector.m_252839_()));
    }

    private static void syncLevel(ClientLevel level) {
        if (activeLevel != level) {
            PULSES.clear();
            MUZZLES.clear();
            BOAR_MUZZLES.clear();
            activeLevel = level;
        }
    }
}
