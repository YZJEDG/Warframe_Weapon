package torid.prototype.mixin;

import com.tacz.guns.client.renderer.item.GunItemRendererWrapper;
import com.tacz.guns.client.resource.GunDisplayInstance;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import torid.prototype.ToridExternalDisplay;

import java.util.Optional;

@Mixin(value = GunItemRendererWrapper.class, remap = false)
public abstract class ToridGunItemDisplayMixin {
    @Redirect(method = "m_108829_",
            at = @At(value = "INVOKE", target = ToridExternalDisplay.GET_GUN_DISPLAY))
    private Optional<GunDisplayInstance> toridResolveItemDisplay(ItemStack stack) {
        return ToridExternalDisplay.resolve(stack);
    }
}
