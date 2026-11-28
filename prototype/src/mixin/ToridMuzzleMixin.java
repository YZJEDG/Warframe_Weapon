package torid.prototype.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.model.BedrockGunModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import torid.prototype.ToridBeamRenderer;

@Mixin(value = BedrockGunModel.class, remap = false)
public abstract class ToridMuzzleMixin {
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/item/ItemStack;"
            + "Lnet/minecraft/world/item/ItemDisplayContext;Lnet/minecraft/client/renderer/RenderType;"
            + "IIFFFFLnet/minecraft/client/renderer/MultiBufferSource;)V", at = @At("HEAD"))
    private void toridCaptureMuzzle(PoseStack pose, ItemStack stack, ItemDisplayContext context, RenderType type,
                                   int light, int overlay, float r, float g, float b, float a,
                                   MultiBufferSource buffers, CallbackInfo ci) {
        ToridBeamRenderer.capture((BedrockGunModel) (Object) this, pose, stack, context);
    }

    @Inject(method = "renderAccelerated", at = @At("HEAD"))
    private void toridCaptureAcceleratedMuzzle(PoseStack pose, ItemStack stack, ItemDisplayContext context,
                                              RenderType type, int light, int overlay,
                                              MultiBufferSource buffers, CallbackInfo ci) {
        ToridBeamRenderer.capture((BedrockGunModel) (Object) this, pose, stack, context);
    }
}
