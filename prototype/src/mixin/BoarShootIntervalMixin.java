package torid.prototype.mixin;

import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import torid.prototype.BoarPrototype;

@Mixin(value = GunData.class, remap = false)
public abstract class BoarShootIntervalMixin {
    @Inject(method = "getShootInterval", at = @At("HEAD"), cancellable = true)
    private void boarBeamInterval(LivingEntity shooter, FireMode mode, ItemStack stack,
                                  CallbackInfoReturnable<Long> callback) {
        if (BoarPrototype.isIncarnon(stack)) {
            callback.setReturnValue(BoarPrototype.beamInterval(stack));
        }
    }
}
