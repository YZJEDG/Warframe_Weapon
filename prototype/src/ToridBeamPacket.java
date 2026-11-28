package torid.prototype;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;

record ToridBeamPacket(int shooter, Vec3 start, Vec3 end, int pierce, int rays, List<Segment> chains) {
    record Segment(Vec3 start, Vec3 end) {}

    private static final String PROTOCOL = "4";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ToridPrototype.MOD_ID, "beam"), () -> PROTOCOL,
            PROTOCOL::equals, PROTOCOL::equals);

    static void register() {
        CHANNEL.messageBuilder(ToridBeamPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ToridBeamPacket::write)
                .decoder(ToridBeamPacket::read)
                .consumerMainThread((packet, context) -> {
                    ToridBeamRenderer.receive(packet);
                    ToridBeamAudio.receive(packet.shooter());
                })
                .add();
    }

    static void send(ServerLevel level, LivingEntity shooter, Vec3 start, Vec3 end,
                     int pierce, int rays, List<Segment> chains) {
        CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                start.f_82479_, start.f_82480_, start.f_82481_, 96, level.m_46472_())),
                new ToridBeamPacket(shooter.m_19879_(), start, end, pierce, rays, chains));
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.m_130130_(shooter);
        writePoint(buffer, start);
        writePoint(buffer, end);
        buffer.m_130130_(pierce);
        buffer.m_130130_(rays);
        buffer.m_130130_(chains.size());
        for (Segment chain : chains) {
            writePoint(buffer, chain.start());
            writePoint(buffer, chain.end());
        }
    }

    private static ToridBeamPacket read(FriendlyByteBuf buffer) {
        int shooter = buffer.m_130242_();
        Vec3 start = readPoint(buffer);
        Vec3 end = readPoint(buffer);
        int pierce = buffer.m_130242_();
        int rays = buffer.m_130242_();
        int count = buffer.m_130242_();
        if (count < 0 || count > ToridPrototype.MAX_CHAIN_TARGETS) {
            throw new IllegalArgumentException("Invalid Torid chain count: " + count);
        }
        List<Segment> chains = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            chains.add(new Segment(readPoint(buffer), readPoint(buffer)));
        }
        return new ToridBeamPacket(shooter, start, end, pierce, rays, chains);
    }

    private static void writePoint(FriendlyByteBuf buffer, Vec3 point) {
        buffer.writeDouble(point.f_82479_);
        buffer.writeDouble(point.f_82480_);
        buffer.writeDouble(point.f_82481_);
    }

    private static Vec3 readPoint(FriendlyByteBuf buffer) {
        return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }
}
