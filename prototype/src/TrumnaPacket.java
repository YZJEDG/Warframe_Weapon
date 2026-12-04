package torid.prototype;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

record TrumnaPacket(int slot) {
    static final int KIND_PRIMARY_BLAST = 0;
    static final int KIND_ALT_BLAST = 1;
    static final int KIND_ORB_STEP = 2;
    static final int KIND_READY_SOUND = 3;

    private static SimpleChannel net;

    record Effect(int kind, Vec3 a, Vec3 b, float radius) {
        void write(FriendlyByteBuf buf) {
            buf.writeByte(kind);
            buf.writeDouble(a.f_82479_);
            buf.writeDouble(a.f_82480_);
            buf.writeDouble(a.f_82481_);
            buf.writeDouble(b.f_82479_);
            buf.writeDouble(b.f_82480_);
            buf.writeDouble(b.f_82481_);
            buf.writeFloat(radius);
        }

        static Effect read(FriendlyByteBuf buf) {
            int kind = buf.readUnsignedByte();
            Vec3 a = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
            Vec3 b = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
            float radius = buf.readFloat();
            return new Effect(kind, a, b, radius);
        }
    }

    static void register(SimpleChannel channel) {
        net = channel;
        channel.messageBuilder(TrumnaPacket.class, 2, NetworkDirection.PLAY_TO_SERVER)
                .encoder((packet, buffer) -> buffer.writeByte(packet.slot()))
                .decoder(buffer -> new TrumnaPacket(buffer.readUnsignedByte()))
                .consumerMainThread((packet, context) -> TrumnaPrototype.fireAlt(context.get().getSender(), packet.slot()))
                .add();
        channel.messageBuilder(Effect.class, 3, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Effect::write)
                .decoder(Effect::read)
                .consumerMainThread((packet, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> handleClientEffect(packet)))
                .add();
    }

    static void sendEffect(ServerLevel level, int kind, Vec3 a, Vec3 b, float radius) {
        if (net == null) {
            return;
        }
        net.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                        a.f_82479_, a.f_82480_, a.f_82481_, 96, level.m_46472_())),
                new Effect(kind, a, b, radius));
    }

    static void sendReadySound(ServerPlayer player) {
        if (net == null || player == null) {
            return;
        }
        Vec3 pos = player.m_146892_();
        net.send(PacketDistributor.PLAYER.with(() -> player),
                new Effect(KIND_READY_SOUND, pos, pos, 1.0F));
    }

    private static void handleClientEffect(Effect packet) {
        if (packet.kind() == KIND_READY_SOUND) {
            Minecraft game = Minecraft.m_91087_();
            if (game.f_91074_ != null) {
                game.m_91106_().m_120367_(SimpleSoundInstance.m_119752_(
                        ToridSounds.INCARNON_READY.get(), 1.0F));
            }
            return;
        }
        TrumnaEffectRenderer.receive(packet);
    }
}
