package torid.prototype.mixin;

import com.tacz.guns.api.item.gun.AbstractGunItem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import torid.prototype.BoarPrototype;
import torid.prototype.ToridPrototype;

@Mixin(value = AbstractGunItem.class, remap = false)
public abstract class ToridMagazineRefitMixin {
    @Inject(method = "dropAllAmmo", at = @At("HEAD"), cancellable = true)
    private void toridRefundBaseMagazine(Player player, ItemStack stack, CallbackInfo callback) {
        if (ToridPrototype.isIncarnon(stack)) {
            ToridPrototype.refundStoredMagazine(player, stack, (AbstractGunItem) (Object) this);
            callback.cancel();
        } else if (BoarPrototype.isIncarnon(stack)) {
            BoarPrototype.refundStoredMagazine(player, stack, (AbstractGunItem) (Object) this);
            callback.cancel();
        }
    }
}
