package torid.prototype.mixin;

import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.client.event.CameraSetupEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import torid.prototype.BoarPrototype;
import torid.prototype.ToridPrototype;

@Mixin(value = CameraSetupEvent.class, remap = false)
public abstract class ToridBeamRecoilMixin {
    @Inject(method = "initialCameraRecoil", at = @At("HEAD"), cancellable = true)
    private static void toridSkipBeamRecoil(GunFireEvent event, CallbackInfo callback) {
        ItemStack stack = event.getGunItemStack();
        if (event.getShooter() == Minecraft.m_91087_().f_91074_
                && (BoarPrototype.isIncarnon(stack)
                    || (ToridPrototype.isTorid(stack) && ToridPrototype.isIncarnon(stack)))) {
            CameraSetupEvent.resetTimestamp();
            callback.cancel();
        }
    }
}
