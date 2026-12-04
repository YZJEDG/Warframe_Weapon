package torid.prototype;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.client.resource.ClientIndexManager;
import com.tacz.guns.client.resource.GunDisplayInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

public final class ToridExternalDisplay {
    public static final String GET_GUN_DISPLAY =
            "Lcom/tacz/guns/api/TimelessAPI;getGunDisplay(Lnet/minecraft/world/item/ItemStack;)Ljava/util/Optional;";
    private static final ResourceLocation BASE_DISPLAY = new ResourceLocation("torid", "torid_base_external");

    private static final ResourceLocation BOAR_BASE_DISPLAY = new ResourceLocation("torid", "boar_base_external");

    private ToridExternalDisplay() {}

    public static Optional<GunDisplayInstance> resolve(ItemStack stack) {
        if (ToridPrototype.isTorid(stack) && !ToridPrototype.isIncarnon(stack)) {
            GunDisplayInstance base = ClientIndexManager.getOrCreateGunDisplay(BASE_DISPLAY);
            if (base != null) {
                return Optional.of(base);
            }
        }
        if (BoarPrototype.isBoar(stack) && !BoarPrototype.isIncarnon(stack)) {
            GunDisplayInstance base = ClientIndexManager.getOrCreateGunDisplay(BOAR_BASE_DISPLAY);
            if (base != null) {
                return Optional.of(base);
            }
        }
        return TimelessAPI.getGunDisplay(stack);
    }
}
