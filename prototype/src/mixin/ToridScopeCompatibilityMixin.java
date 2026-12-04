package torid.prototype.mixin;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.util.AllowAttachmentTagMatcher;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import torid.prototype.BoarPrototype;

@Mixin(value = AllowAttachmentTagMatcher.class, remap = false)
public abstract class ToridScopeCompatibilityMixin {
    @Unique private static final ResourceLocation TORID_GUN = new ResourceLocation("torid", "torid_incarnon");
    @Unique private static final ResourceLocation TORID_VITAL_SENSE = new ResourceLocation("torid", "vital_sense");

    @Inject(method = "match", at = @At("HEAD"), cancellable = true)
    private static void toridAllowRegisteredScopes(ResourceLocation gunId, ResourceLocation attachmentId,
                                                   CallbackInfoReturnable<Boolean> result) {
        if (((TORID_GUN.equals(gunId) && TORID_VITAL_SENSE.equals(attachmentId))
                || (BoarPrototype.GUN_ID.equals(gunId) && BoarPrototype.RAVAGE.equals(attachmentId)))
                && TimelessAPI.getCommonAttachmentIndex(attachmentId)
                    .filter(index -> index.getType() == AttachmentType.SCOPE).isPresent()) {
            result.setReturnValue(true);
        }
    }
}
