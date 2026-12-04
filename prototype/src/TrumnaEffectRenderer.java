package torid.prototype;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = ToridPrototype.MOD_ID, value = Dist.CLIENT)
public final class TrumnaEffectRenderer {
    private static final long PRIMARY_NANOS = 240_000_000L;
    private static final long ALT_NANOS = 480_000_000L;
    private static final long ORB_NANOS = 140_000_000L;
    private static final BufferBuilder BUFFER = new BufferBuilder(16384);
    private static final List<Vfx> EFFECTS = new ArrayList<>();
    private static ClientLevel level;

    private record Vfx(int kind, Vec3 a, Vec3 b, float radius, long born, long life, int seed) {}

    static void receive(TrumnaPacket.Effect packet) {
        Minecraft game = Minecraft.m_91087_();
        syncLevel(game.f_91073_);
        if (level == null) {
            return;
        }
        long now = System.nanoTime();
        long life = switch (packet.kind()) {
            case TrumnaPacket.KIND_ALT_BLAST -> ALT_NANOS;
            case TrumnaPacket.KIND_ORB_STEP -> ORB_NANOS;
            default -> PRIMARY_NANOS;
        };
        if (EFFECTS.size() > 220) {
            EFFECTS.remove(0);
        }
        int seed = (int) (now ^ Float.floatToIntBits(packet.radius()));
        EFFECTS.add(new Vfx(packet.kind(), packet.a(), packet.b(), packet.radius(), now, life, seed));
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
        EFFECTS.removeIf(v -> now - v.born() >= v.life());
        if (EFFECTS.isEmpty()) {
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
            for (Vfx vfx : EFFECTS) {
                float t = Math.min(1.0F, (now - vfx.born()) / (float) vfx.life());
                float fade = 1.0F - t;
                if (vfx.kind() == TrumnaPacket.KIND_PRIMARY_BLAST) {
                    renderPrimaryBlast(view, camera, vfx.a(), vfx.radius(), t, fade, vfx.seed());
                } else if (vfx.kind() == TrumnaPacket.KIND_ALT_BLAST) {
                    renderAltBlast(view, camera, vfx.a(), vfx.radius(), t, fade, vfx.seed());
                } else if (vfx.kind() == TrumnaPacket.KIND_ORB_STEP) {
                    renderOrbStep(view, camera, vfx.a(), vfx.b(), fade);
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

    private static void renderPrimaryBlast(Matrix4f view, Vec3 cam, Vec3 center, float maxR, float t, float fade, int seed) {
        float ease = 1.0F - (1.0F - t) * (1.0F - t);
        float rOuter = maxR * (0.28F + 0.72F * ease);
        float rInner = rOuter * 0.52F;
        // Match alt-fire cyan-blue plasma energy palette
        drawSphere(view, cam, center, rOuter, 12, 8, 0.16F, 0.78F, 1.0F, 0.32F * fade);
        drawSphere(view, cam, center, rInner, 10, 6, 0.88F, 0.98F, 1.0F, 0.72F * fade * fade);
        drawRing(view, cam, center, rOuter * 1.12F, rOuter * 0.16F, 18, 0.28F, 0.88F, 1.0F, 0.56F * fade, 0.0F);
        drawArcs(view, cam, center, rOuter * 0.95F, 5, seed, 0.52F, 0.95F, 1.0F, 0.82F * fade);
    }

    private static void renderAltBlast(Matrix4f view, Vec3 cam, Vec3 center, float maxR, float t, float fade, int seed) {
        float ease = 1.0F - (1.0F - t) * (1.0F - t) * (1.0F - t);
        float rShell = maxR * (0.22F + 0.78F * ease);
        float rCore = rShell * (0.45F * (1.0F - 0.35F * t));
        // Translucent cyan-blue plasma energy dome matching reference VFX
        drawSphere(view, cam, center, rShell, 18, 12, 0.16F, 0.78F, 1.0F, 0.30F * fade);
        drawSphere(view, cam, center, rShell * 0.82F, 14, 10, 0.38F, 0.90F, 1.0F, 0.24F * fade);
        drawSphere(view, cam, center, rCore, 12, 8, 0.90F, 0.98F, 1.0F, 0.78F * fade * fade);
        // Dual intersecting shockwave rings
        drawRing(view, cam, center, rShell * 1.08F, rShell * 0.12F, 24, 0.26F, 0.88F, 1.0F, 0.62F * fade, 0.0F);
        drawRing(view, cam, center, rShell * 0.96F, rShell * 0.10F, 24, 0.55F, 0.95F, 1.0F, 0.48F * fade, 1.1F);
        // Jagged cyan-blue lightning arcs radiating inside & across the dome
        drawArcs(view, cam, center, rShell * 1.05F, 10, seed, 0.50F, 0.95F, 1.0F, 0.92F * fade);
    }

    private static void renderOrbStep(Matrix4f view, Vec3 cam, Vec3 from, Vec3 to, float fade) {
        drawSphere(view, cam, to, 0.34F, 10, 7, 0.18F, 0.82F, 1.0F, 0.55F * fade);
        drawSphere(view, cam, to, 0.17F, 8, 5, 0.95F, 0.99F, 1.0F, 0.95F * fade);
        Vec3 a = toView(view, from.m_82546_(cam));
        Vec3 b = toView(view, to.m_82546_(cam));
        drawBeamSegment(a, b, 0.11F, 0.20F, 0.82F, 1.0F, 0.55F * fade);
        drawBeamSegment(a, b, 0.045F, 0.92F, 0.98F, 1.0F, 0.92F * fade);
    }

    private static void drawSphere(Matrix4f view, Vec3 cam, Vec3 center, float r, int segLon, int segLat,
                                   float cr, float cg, float cb, float ca) {
        if (r <= 0.01F || ca <= 0.005F) {
            return;
        }
        for (int lat = 0; lat < segLat; lat++) {
            double theta0 = Math.PI * lat / segLat;
            double theta1 = Math.PI * (lat + 1) / segLat;
            double y0 = Math.cos(theta0) * r;
            double y1 = Math.cos(theta1) * r;
            double sr0 = Math.sin(theta0) * r;
            double sr1 = Math.sin(theta1) * r;
            for (int lon = 0; lon < segLon; lon++) {
                double phi0 = 2.0 * Math.PI * lon / segLon;
                double phi1 = 2.0 * Math.PI * (lon + 1) / segLon;
                Vec3 p00 = toView(view, center.m_82520_(Math.cos(phi0) * sr0, y0, Math.sin(phi0) * sr0).m_82546_(cam));
                Vec3 p10 = toView(view, center.m_82520_(Math.cos(phi1) * sr0, y0, Math.sin(phi1) * sr0).m_82546_(cam));
                Vec3 p11 = toView(view, center.m_82520_(Math.cos(phi1) * sr1, y1, Math.sin(phi1) * sr1).m_82546_(cam));
                Vec3 p01 = toView(view, center.m_82520_(Math.cos(phi0) * sr1, y1, Math.sin(phi0) * sr1).m_82546_(cam));
                vertex(p00, cr, cg, cb, ca);
                vertex(p10, cr, cg, cb, ca);
                vertex(p11, cr, cg, cb, ca);
                vertex(p01, cr, cg, cb, ca);
            }
        }
    }

    private static void drawRing(Matrix4f view, Vec3 cam, Vec3 center, float r, float thickness, int segs,
                                 float cr, float cg, float cb, float ca, float tilt) {
        float inner = Math.max(0.02F, r - thickness);
        double ct = Math.cos(tilt);
        double st = Math.sin(tilt);
        for (int i = 0; i < segs; i++) {
            double a0 = 2.0 * Math.PI * i / segs;
            double a1 = 2.0 * Math.PI * (i + 1) / segs;
            Vec3 o0 = ringPoint(center, r, a0, ct, st);
            Vec3 o1 = ringPoint(center, r, a1, ct, st);
            Vec3 i1 = ringPoint(center, inner, a1, ct, st);
            Vec3 i0 = ringPoint(center, inner, a0, ct, st);
            vertex(toView(view, o0.m_82546_(cam)), cr, cg, cb, ca);
            vertex(toView(view, o1.m_82546_(cam)), cr, cg, cb, ca);
            vertex(toView(view, i1.m_82546_(cam)), cr, cg, cb, ca * 0.25F);
            vertex(toView(view, i0.m_82546_(cam)), cr, cg, cb, ca * 0.25F);
        }
    }

    private static Vec3 ringPoint(Vec3 center, float r, double angle, double ct, double st) {
        double x = Math.cos(angle) * r;
        double z = Math.sin(angle) * r;
        double y = z * st;
        double zr = z * ct;
        return center.m_82520_(x, y, zr);
    }

    private static void drawArcs(Matrix4f view, Vec3 cam, Vec3 center, float r, int count, int seed,
                                 float cr, float cg, float cb, float ca) {
        for (int i = 0; i < count; i++) {
            int h = seed ^ (i * 0x9E3779B9);
            double phi = ((h & 0xFFFF) / 65535.0) * Math.PI * 2.0;
            double cosT = (((h >>> 16) & 0xFFFF) / 65535.0) * 2.0 - 1.0;
            double sinT = Math.sqrt(Math.max(0.0, 1.0 - cosT * cosT));
            Vec3 dir = new Vec3(Math.cos(phi) * sinT, cosT, Math.sin(phi) * sinT);
            Vec3 prev = center;
            int steps = 4;
            for (int s = 1; s <= steps; s++) {
                double frac = s / (double) steps;
                int jh = h * 31 + s * 17;
                double jx = (((jh & 255) / 255.0) - 0.5) * r * 0.22;
                double jy = ((((jh >>> 8) & 255) / 255.0) - 0.5) * r * 0.22;
                double jz = ((((jh >>> 16) & 255) / 255.0) - 0.5) * r * 0.22;
                Vec3 next = center.m_82549_(dir.m_82490_(r * frac)).m_82520_(jx, jy, jz);
                drawBeamSegment(toView(view, prev.m_82546_(cam)), toView(view, next.m_82546_(cam)),
                        0.055F, cr, cg, cb, ca);
                prev = next;
            }
        }
    }

    private static void drawBeamSegment(Vec3 start, Vec3 end, float width, float r, float g, float b, float a) {
        Vec3 delta = end.m_82546_(start);
        if (delta.m_82557_(Vec3.f_82478_) < 0.0001) {
            return;
        }
        Vec3 dir = delta.m_82541_();
        Vec3 side = dir.m_82537_(new Vec3(0, 1, 0)).m_82541_();
        if (side.m_82557_(Vec3.f_82478_) < 0.1) {
            side = dir.m_82537_(new Vec3(1, 0, 0)).m_82541_();
        }
        Vec3 up = dir.m_82537_(side);
        for (Vec3 axis : List.of(side, up)) {
            Vec3 w = axis.m_82490_(width);
            vertex(start.m_82546_(w), r, g, b, a);
            vertex(end.m_82546_(w), r, g, b, a);
            vertex(end.m_82549_(w), r, g, b, a);
            vertex(start.m_82549_(w), r, g, b, a);
        }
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
            EFFECTS.clear();
        }
    }
}
