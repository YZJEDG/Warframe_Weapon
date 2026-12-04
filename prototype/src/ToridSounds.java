package torid.prototype;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

final class ToridSounds {
    static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ToridPrototype.MOD_ID);
    static final RegistryObject<SoundEvent> GRENADE_FIRE = register("grenade_fire");
    static final RegistryObject<SoundEvent> INCARNON_ENTER = register("incarnon_enter");
    static final RegistryObject<SoundEvent> INCARNON_EXIT = register("incarnon_exit");
    static final RegistryObject<SoundEvent> BEAM_START = register("beam_start");
    static final RegistryObject<SoundEvent> BEAM_LOOP = register("beam_loop");

    static final RegistryObject<SoundEvent> INCARNON_READY = register("incarnon_ready");
    static final RegistryObject<SoundEvent> BOAR_FIRE = register("boar_fire");
    static final RegistryObject<SoundEvent> BOAR_RELOAD = register("boar_reload");
    static final RegistryObject<SoundEvent> BOAR_BEAM_START = register("boar_beam_start");
    static final RegistryObject<SoundEvent> BOAR_BEAM_LOOP = register("boar_beam_loop");
    static final RegistryObject<SoundEvent> TRUMNA_PRIMARY_SHOT = register("trumna_primary_shot");
    static final RegistryObject<SoundEvent> TRUMNA_RELOAD = register("trumna_reload");
    static final RegistryObject<SoundEvent> TRUMNA_ALT_FIRE = register("trumna_alt_fire");
    static final RegistryObject<SoundEvent> TRUMNA_ALT_EXPLODE = register("trumna_alt_explode");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.m_262856_(
                new ResourceLocation(ToridPrototype.MOD_ID, name), 32.0F)); // createFixedRangeEvent
    }

    static void playAt(LivingEntity shooter, RegistryObject<SoundEvent> sound) {
        if (shooter.m_9236_() instanceof ServerLevel level) {
            var position = shooter.m_146892_(); // getEyePosition
            level.m_6263_(null, position.f_82479_, position.f_82480_, position.f_82481_,
                    sound.get(), SoundSource.PLAYERS, 1.0F, 1.0F); // playSound
        }
    }
}
