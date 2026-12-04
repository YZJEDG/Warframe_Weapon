package torid.prototype;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;

record BoarBeamPacket(int shooter, Vec3 start, Vec3 center, List<Vec3> targets,
                      List<ToridBeamPacket.Segment> chains, boolean blocked) {
    private static final String PROTOCOL = "3";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ToridPrototype.MOD_ID, "boar"), () -> PROTOCOL,
            PROTOCOL::equals, PROTOCOL::equals);

    private record Select(int slot, boolean expected) {}

    static void register() {
        CHANNEL.messageBuilder(BoarBeamPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BoarBeamPacket::write)
                .decoder(BoarBeamPacket::read)
                .consumerMainThread((packet, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> BoarBeamRenderer.receive(packet)))
                .add();
        CHANNEL.messageBuilder(Select.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder((message, buffer) -> buffer.writeByte(message.slot()).writeBoolean(message.expected()))
                .decoder(buffer -> new Select(buffer.readUnsignedByte(), buffer.readBoolean()))
                .consumerMainThread((message, context) ->
                        BoarPrototype.select(context.get().getSender(), message.slot(), message.expected()))
                .add();
    }

    static void registerTrumna() {
        TrumnaPacket.register(CHANNEL);
    }

    static void fireTrumna(int slot) {
        CHANNEL.sendToServer(new TrumnaPacket(slot));
    }

    static void select(int slot, boolean expected) {
        CHANNEL.sendToServer(new Select(slot, expected));
    }

    static void send(ServerLevel level, LivingEntity shooter, Vec3 start, Vec3 center,
                     List<Vec3> targets, List<ToridBeamPacket.Segment> chains, boolean blocked) {
        CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                        start.f_82479_, start.f_82480_, start.f_82481_, 96, level.m_46472_())),
                new BoarBeamPacket(shooter.m_19879_(), start, center, targets, chains, blocked));
    }

    private void write(FriendlyByteBuf buffer) {
        buffer.m_130130_(shooter);
        writePoint(buffer, start);
        writePoint(buffer, center);
        buffer.writeBoolean(blocked);
        buffer.writeByte(targets.size());
        targets.forEach(point -> writePoint(buffer, point));
        buffer.writeByte(chains.size());
        for (ToridBeamPacket.Segment chain : chains) {
            writePoint(buffer, chain.start());
            writePoint(buffer, chain.end());
        }
    }

    private static BoarBeamPacket read(FriendlyByteBuf buffer) {
        int shooter = buffer.m_130242_();
        Vec3 start = readPoint(buffer);
        Vec3 center = readPoint(buffer);
        boolean blocked = buffer.readBoolean();
        int size = buffer.readUnsignedByte();
        if (size > BoarPrototype.MAX_TARGETS || (blocked && size != 0)) {
            throw new IllegalArgumentException("Invalid Boar beam target count: " + size);
        }
        List<Vec3> targets = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            targets.add(readPoint(buffer));
        }
        int count = buffer.readUnsignedByte();
        if (count > size * BoarPrototype.MAX_CHAIN_JUMPS) {
            throw new IllegalArgumentException("Invalid Boar beam chain count: " + count);
        }
        List<ToridBeamPacket.Segment> chains = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            chains.add(new ToridBeamPacket.Segment(readPoint(buffer), readPoint(buffer)));
        }
        return new BoarBeamPacket(shooter, start, center, List.copyOf(targets), List.copyOf(chains), blocked);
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
