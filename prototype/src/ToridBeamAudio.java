package torid.prototype;

import com.tacz.guns.client.input.ShootKey;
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
public final class ToridBeamAudio {
    private static final long START_TO_LOOP_NANOS = 585_000_000L;
    // The gun can briefly use TaCZ's 120 RPM cadence when drawn already transformed.
    private static final long PULSE_TIMEOUT_NANOS = 625_000_000L;
    private static final Map<Integer, Burst> ACTIVE = new HashMap<>();
    private static ClientLevel level;

    static void receive(int shooterId) {
        Minecraft game = Minecraft.m_91087_();
        syncLevel(game);
        if (level == null || !(level.m_6815_(shooterId) instanceof LivingEntity shooter)) {
            return;
        }
        long now = System.nanoTime();
        boolean local = shooter == game.f_91074_;
        boolean pressing = local && ShootKey.SHOOT_KEY.m_90857_();
        int slot = local ? game.f_91074_.m_150109_().f_35977_ : -1;
        Burst burst = ACTIVE.get(shooterId);
        if (burst == null || burst.slot != slot || (burst.released && pressing)
                || now - burst.lastPulse >= PULSE_TIMEOUT_NANOS) {
            if (burst != null) {
                burst.stop(game.m_91106_());
            }
            var start = new Voice(ToridSounds.BEAM_START.get(), shooter, local, false);
            game.m_91106_().m_120367_(start); // play
            burst = new Burst(start, slot, now);
            ACTIVE.put(shooterId, burst);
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
            Voice start = burst.start;
            boolean local = start.shooter == game.f_91074_;
            if (!start.shooter.m_6084_() || !ToridPrototype.isTorid(start.shooter.m_21205_())
                    || (local && (burst.slot != game.f_91074_.m_150109_().f_35977_
                        || !ToridPrototype.isIncarnon(start.shooter.m_21205_())))) {
                burst.stop(manager);
                return true;
            }
            if (now - burst.lastPulse >= PULSE_TIMEOUT_NANOS) {
                // Let a short tap's one-shot opening sound ring out.
                burst.stopLoop(manager);
                return now - burst.startedAt >= START_TO_LOOP_NANOS || !manager.m_120403_(start);
            }
            if (local && (game.f_91080_ != null || !ShootKey.SHOOT_KEY.m_90857_())) {
                burst.released = true;
                burst.stopLoop(manager);
            }
            if (!burst.released && burst.loop == null && now - burst.startedAt >= START_TO_LOOP_NANOS) {
                burst.loop = new Voice(ToridSounds.BEAM_LOOP.get(), start.shooter, local, true);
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
        private boolean released;

        private Burst(Voice start, int slot, long startedAt) {
            this.start = start;
            this.slot = slot;
            this.startedAt = startedAt;
        }

        private void stopLoop(SoundManager manager) {
            if (loop != null) {
                loop.stop(manager);
                loop = null;
            }
        }

        private void stop(SoundManager manager) {
            stopLoop(manager);
            start.stop(manager);
        }
    }

    private static final class Voice extends AbstractTickableSoundInstance {
        private final LivingEntity shooter;

        private Voice(SoundEvent sound, LivingEntity shooter, boolean local, boolean loop) {
            super(sound, SoundSource.PLAYERS, SoundInstance.m_235150_()); // createUnseededRandom
            this.shooter = shooter;
            f_119573_ = 1.0F; // volume
            f_119578_ = loop; // looping
            f_119582_ = local; // relative
            f_119580_ = local ? Attenuation.NONE : Attenuation.LINEAR;
            m_7788_();
        }

        @Override
        public void m_7788_() { // tick
            if (!f_119582_) {
                var position = shooter.m_146892_();
                f_119575_ = position.f_82479_;
                f_119576_ = position.f_82480_;
                f_119577_ = position.f_82481_;
            }
        }

        private void stop(SoundManager manager) {
            m_119609_(); // stop tickable sound
            manager.m_120399_(this); // stop active channel immediately
        }
    }
}
