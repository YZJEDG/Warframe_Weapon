package torid.prototype.mixin;

import com.tacz.guns.client.input.ShootKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ShootKey.class, remap = false)
public interface BoarShootKeyAccessor {
    @Accessor("controllerShootDown")
    static boolean boarControllerShootDown() {
        throw new AssertionError();
    }
}
