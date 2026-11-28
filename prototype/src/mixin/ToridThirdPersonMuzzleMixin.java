package torid.prototype.mixin;

import com.tacz.guns.client.particle.ThirdPersonMuzzleParticleManager;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import torid.prototype.ToridBeamRenderer;

@Mixin(value = ThirdPersonMuzzleParticleManager.class, remap = false)
public abstract class ToridThirdPersonMuzzleMixin {
    @Inject(method = "onMuzzleRendered", at = @At("HEAD"))
    private static void toridCaptureThirdPersonMuzzle(LivingEntity shooter, Matrix4f pose, CallbackInfo ci) {
        ToridBeamRenderer.captureThirdPerson(shooter, pose);
    }
}
