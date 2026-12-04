package torid.prototype;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = ToridPrototype.MOD_ID, value = Dist.CLIENT)
public final class BoarBeamRenderer {
    private static final long VISIBLE_NANOS = 235_000_000L;
    private static final Map<Integer, Pulse> PULSES = new HashMap<>();
    private static final BufferBuilder BUFFER = new BufferBuilder(2048);
    private static ClientLevel level;

    private record Pulse(BoarBeamPacket packet, long time, int slot) {}

    static void receive(BoarBeamPacket packet) {
        Minecraft game = Minecraft.m_91087_();
        syncLevel(game.f_91073_);
        if (level == null || !(level.m_6815_(packet.shooter()) instanceof LivingEntity shooter)) {
            return;
        }
        int slot = shooter == game.f_91074_ ? game.f_91074_.m_150109_().f_35977_ : -1;
        if (shooter == game.f_91074_ && (game.f_91080_ != null || !BoarHud.triggerHeld())) {
            return;
        }
        PULSES.put(packet.shooter(), new Pulse(packet, System.nanoTime(), slot));
        BoarBeamAudio.receive(shooter, slot);
    }

    static boolean canShow(Minecraft game, LivingEntity shooter, int slot) {
        return shooter.m_6084_() && BoarPrototype.isIncarnon(shooter.m_21205_())
                && (shooter != game.f_91074_ || (game.f_91080_ == null && BoarHud.triggerHeld()
                        && slot == game.f_91074_.m_150109_().f_35977_));
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft game = Minecraft.m_91087_();
        syncLevel(game.f_91073_);
        if (level == null) {
            return;
        }
        long now = System.nanoTime();
        PULSES.values().removeIf(pulse -> now - pulse.time() >= VISIBLE_NANOS
                || !(level.m_6815_(pulse.packet().shooter()) instanceof LivingEntity shooter)
                || !canShow(game, shooter, pulse.slot()));
        if (PULSES.isEmpty()) {
            return;
        }

        Vec3 camera = event.getCamera().m_90583_();
        Matrix4f view = event.getPoseStack().m_85850_().m_252922_();
        var prior = RenderSystem.getShader();
        RenderSystem.setShader(GameRenderer::m_172811_);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            BUFFER.m_166779_(VertexFormat.Mode.QUADS, DefaultVertexFormat.f_85815_);
            for (Pulse pulse : PULSES.values()) {
                BoarBeamPacket packet = pulse.packet();
                Vec3 start = packet.start();
                if (!packet.blocked()) {
                    Vec3 muzzle = ToridBeamRenderer.boarMuzzle(packet.shooter(), event.getPoseStack());
                    if (muzzle != null) {
                        start = muzzle;
                    }
                }
                Vec3 from = toView(view, start.m_82546_(camera));
                List<Vec3> targets = packet.targets().isEmpty() ? List.of(packet.center()) : packet.targets();
                float fade = Math.min(1, 3 * (1 - (now - pulse.time()) / (float) VISIBLE_NANOS));
                for (Vec3 point : targets) {
                    draw(from, toView(view, point.m_82546_(camera)), fade);
                }
                for (ToridBeamPacket.Segment chain : packet.chains()) {
                    draw(toView(view, chain.start().m_82546_(camera)),
                            toView(view, chain.end().m_82546_(camera)), fade);
                }
            }
            var rendered = BUFFER.m_231168_();
            if (rendered != null) {
                BufferUploader.m_231202_(rendered);
            }
        } finally {
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.setShader(() -> prior);
        }
    }

    private static void draw(Vec3 start, Vec3 end, float fade) {
        Vec3 delta = end.m_82546_(start);
        if (delta.m_82557_(Vec3.f_82478_) < 0.0001) {
            return;
        }
        Vec3 direction = delta.m_82541_();
        Vec3 side = direction.m_82537_(new Vec3(0, 1, 0)).m_82541_();
        if (side.m_82557_(Vec3.f_82478_) < 0.1) {
            side = direction.m_82537_(new Vec3(1, 0, 0)).m_82541_();
        }
        Vec3 up = direction.m_82537_(side);
        double tipLength = Math.min(0.28, Math.sqrt(delta.m_82557_(Vec3.f_82478_)) * 0.45);
        Vec3 tip = end.m_82546_(direction.m_82490_(tipLength));
        for (Vec3 axis : List.of(side, up)) {
            ribbon(start, end, axis.m_82490_(0.075), 0.05F, 0.72F, 1, 0.42F * fade);
            ribbon(start, tip, axis.m_82490_(0.023), 0.94F, 1, 1, 0.98F * fade);
            ribbon(tip, end, axis.m_82490_(0.042), 1, 0.35F, 0.07F, 0.89F * fade);
        }
    }

    private static void ribbon(Vec3 start, Vec3 end, Vec3 width, float r, float g, float b, float a) {
        vertex(start.m_82546_(width), r, g, b, a);
        vertex(end.m_82546_(width), r, g, b, a);
        vertex(end.m_82549_(width), r, g, b, a);
        vertex(start.m_82549_(width), r, g, b, a);
    }

    private static void vertex(Vec3 point, float r, float g, float b, float a) {
        BUFFER.m_5483_(point.f_82479_, point.f_82480_, point.f_82481_).m_85950_(r, g, b, a).m_5752_();
    }

    private static Vec3 toView(Matrix4f view, Vec3 vector) {
        return new Vec3(view.transformPosition(vector.m_252839_()));
    }

    private static void syncLevel(ClientLevel current) {
        if (level != current) {
            level = current;
            PULSES.clear();
        }
    }
}
