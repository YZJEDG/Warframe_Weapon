package torid.prototype.mixin;

import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.gameplay.ClientAmmoCount;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import torid.prototype.BoarPrototype;
import torid.prototype.ToridPrototype;

@Mixin(value = ClientAmmoCount.class, remap = false)
public abstract class ToridAmmoHudMixin {
    @Inject(method = {"get", "getCached"}, at = @At("HEAD"), cancellable = true)
    private static void toridIncarnonReserve(LocalPlayer player, ItemStack stack, IGun gun,
                                           CallbackInfoReturnable<Integer> result) {
        if (ToridPrototype.isIncarnon(stack) || BoarPrototype.isIncarnon(stack)) {
            result.setReturnValue(0);
        }
    }
}
