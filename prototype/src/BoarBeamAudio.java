package torid.prototype;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = ToridPrototype.MOD_ID, value = Dist.CLIENT)
public final class BoarBeamAudio {
    private static final long START_NANOS = 55_000_000L;
    private static final long PULSE_TIMEOUT_NANOS = 350_000_000L;
    private static final Map<Integer, Burst> ACTIVE = new HashMap<>();
    private static ClientLevel level;

    static void receive(LivingEntity shooter, int slot) {
        Minecraft game = Minecraft.m_91087_();
        syncLevel(game);
        long now = System.nanoTime();
        Burst burst = ACTIVE.get(shooter.m_19879_());
        if (burst == null || burst.start.shooter != shooter || burst.slot != slot
                || now - burst.lastPulse >= PULSE_TIMEOUT_NANOS) {
            if (burst != null) {
                burst.stop(game.m_91106_());
            }
            Voice voice = new Voice(ToridSounds.BOAR_BEAM_START.get(), shooter, shooter == game.f_91074_, false);
            game.m_91106_().m_120367_(voice);
            burst = new Burst(voice, slot, now);
            ACTIVE.put(shooter.m_19879_(), burst);
        }
        burst.lastPulse = now;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft game = Minecraft.m_91087_();
        syncLevel(game);
        SoundManager manager = game.m_91106_();
        long now = System.nanoTime();
        ACTIVE.values().removeIf(burst -> {
            LivingEntity shooter = burst.start.shooter;
            if (level == null || level.m_6815_(shooter.m_19879_()) != shooter
                    || now - burst.lastPulse >= PULSE_TIMEOUT_NANOS
                    || !BoarBeamRenderer.canShow(game, shooter, burst.slot)) {
                burst.stop(manager);
                return true;
            }
            if (burst.loop == null && now - burst.startedAt >= START_NANOS) {
                burst.loop = new Voice(ToridSounds.BOAR_BEAM_LOOP.get(), shooter, shooter == game.f_91074_, true);
                manager.m_120367_(burst.loop);
            }
            return false;
        });
    }

    private static void syncLevel(Minecraft game) {
        if (level != game.f_91073_) {
            ACTIVE.values().forEach(burst -> burst.stop(game.m_91106_()));
            ACTIVE.clear();
            level = game.f_91073_;
        }
    }

    private static final class Burst {
        private final Voice start;
        private final int slot;
        private final long startedAt;
        private long lastPulse;
        private Voice loop;

        private Burst(Voice start, int slot, long now) {
            this.start = start;
            this.slot = slot;
            startedAt = now;
        }

        private void stop(SoundManager manager) {
            start.stop(manager);
            if (loop != null) {
                loop.stop(manager);
            }
        }
    }

    private static final class Voice extends AbstractTickableSoundInstance {
        private final LivingEntity shooter;

        private Voice(SoundEvent sound, LivingEntity shooter, boolean local, boolean loop) {
            super(sound, SoundSource.PLAYERS, SoundInstance.m_235150_());
            this.shooter = shooter;
            f_119573_ = 1;
            f_119578_ = loop;
            f_119582_ = local;
            f_119580_ = local ? Attenuation.NONE : Attenuation.LINEAR;
            m_7788_();
        }

        @Override
        public void m_7788_() {
            if (!f_119582_) {
                var position = shooter.m_146892_();
                f_119575_ = position.f_82479_;
                f_119576_ = position.f_82480_;
                f_119577_ = position.f_82481_;
            }
        }

        private void stop(SoundManager manager) {
            m_119609_();
            manager.m_120399_(this);
        }
    }
}
