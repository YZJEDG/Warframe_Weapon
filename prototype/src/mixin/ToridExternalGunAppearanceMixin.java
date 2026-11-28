package torid.prototype.mixin;

import com.tacz.guns.client.renderer.external.ExternalGunAppearance;
import com.tacz.guns.client.resource.GunDisplayInstance;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import torid.prototype.ToridExternalDisplay;

import java.util.Optional;

@Mixin(value = ExternalGunAppearance.class, remap = false)
public abstract class ToridExternalGunAppearanceMixin {
    @Redirect(method = "resolve(Lnet/minecraft/world/item/ItemStack;Z)"
            + "Lcom/tacz/guns/client/renderer/external/ExternalGunAppearance$Resolution;",
            at = @At(value = "INVOKE", target = ToridExternalDisplay.GET_GUN_DISPLAY))
    private static Optional<GunDisplayInstance> toridResolveExternalDisplay(ItemStack stack) {
        return ToridExternalDisplay.resolve(stack);
    }
}
