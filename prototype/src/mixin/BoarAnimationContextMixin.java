package torid.prototype.mixin;

import com.tacz.guns.client.animation.statemachine.GunAnimationStateContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import torid.prototype.BoarPrototype;

@Mixin(value = GunAnimationStateContext.class, remap = false)
public abstract class BoarAnimationContextMixin {
    @Shadow private ItemStack currentGunItem;

    public boolean isBoarIncarnon() {
        return currentGunItem != null && BoarPrototype.isIncarnon(currentGunItem);
    }

    public int getTrumnaAltFireSeq() {
        return torid.prototype.TrumnaHud.altFireSeq();
    }
}
