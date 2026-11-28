package torid.prototype.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tacz.guns.client.model.BedrockAmmoModel;
import com.tacz.guns.client.renderer.entity.EntityBulletRenderer;
import com.tacz.guns.client.resource.ClientAssetsManager;
import com.tacz.guns.client.resource.pojo.model.BedrockModelPOJO;
import com.tacz.guns.client.resource.pojo.model.BedrockVersion;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import torid.prototype.ToridBeamRenderer;

import java.util.Map;
import java.util.WeakHashMap;

@Mixin(value = EntityBulletRenderer.class, remap = false)
public abstract class ToridGrenadeMixin {
    @Unique private static final ResourceLocation TORID_GUN = new ResourceLocation("torid", "torid_incarnon");
    @Unique private static final ResourceLocation TORID_MODEL = new ResourceLocation("torid", "ammo_entity/torid_grenade");
    @Unique private static final ResourceLocation TORID_TEXTURE = new ResourceLocation("torid", "textures/ammo_entity/torid_grenade.png");
    @Unique private static final float TORID_MUZZLE_BLEND_TICKS = 3;
    @Unique private static final double BEDROCK_ROOT_Y = 24.0 / 16.0;
    @Unique private BedrockModelPOJO toridGeometry;
    @Unique private BedrockAmmoModel toridModel;
    @Unique private final Map<EntityKineticBullet, Vec3> toridLaunchOffsets = new WeakHashMap<>();

    @Inject(method = "render(Lcom/tacz/guns/entity/EntityKineticBullet;FFLcom/mojang/blaze3d/vertex/PoseStack;"
            + "Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("HEAD"), cancellable = true)
    private void toridRenderGrenade(EntityKineticBullet bullet, float yaw, float partialTick, PoseStack pose,
                                    MultiBufferSource buffers, int light, CallbackInfo callback) {
        if (!TORID_GUN.equals(bullet.getGunId())) {
            return;
        }
        BedrockModelPOJO geometry = ClientAssetsManager.INSTANCE.getBedrockModelPOJO(TORID_MODEL);
        if (geometry == null) {
            return;
        }
        if (geometry != toridGeometry) {
            toridModel = new BedrockAmmoModel(geometry, BedrockVersion.NEW);
            toridGeometry = geometry;
        }

        // Match TaCZ's yaw and pitch convention. The model nose points toward -Z.
        pose.m_85836_(); // pushPose
        try {
            float flightTicks = Math.max(0, bullet.f_19797_ - 1 + partialTick);
            Entity shooter = bullet.m_19749_(); // getOwner
            if (flightTicks < TORID_MUZZLE_BLEND_TICKS && shooter != null) {
                Vec3 launchOffset = toridLaunchOffsets.computeIfAbsent(bullet, shot -> {
                    Vec3 muzzle = ToridBeamRenderer.launchMuzzle(shooter.m_19879_(), pose);
                    return muzzle == null ? null : muzzle.m_82546_(shot.m_20318_(0));
                });
                if (launchOffset != null) {
                    Vec3 offset = launchOffset.m_82490_(1 - flightTicks / TORID_MUZZLE_BLEND_TICKS);
                    pose.m_85837_(offset.f_82479_, offset.f_82480_, offset.f_82481_);
                }
            }
            float heading = Mth.m_14179_(partialTick, bullet.f_19859_, bullet.m_146908_());
            float pitch = Mth.m_14179_(partialTick, bullet.f_19860_, bullet.m_146909_());
            pose.m_252781_(Axis.f_252436_.m_252977_(heading - 180));
            pose.m_252781_(Axis.f_252529_.m_252977_(pitch));
            pose.m_85841_(-1, -1, 1);
            // TaCZ adds 24 model units to the root at Bedrock Y=0.
            pose.m_85837_(0, -BEDROCK_ROOT_Y, 0);
            toridModel.render(pose, ItemDisplayContext.GROUND, RenderType.m_110470_(TORID_TEXTURE),
                    light, OverlayTexture.f_118083_, buffers);
        } finally {
            pose.m_85849_(); // popPose
        }
        callback.cancel();
    }
}
