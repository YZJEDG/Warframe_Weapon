package torid.prototype.mixin;

import com.tacz.guns.item.ModernKineticGunScriptAPI;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import torid.prototype.BoarPrototype;

@Mixin(value = ModernKineticGunScriptAPI.class, remap = false)
public abstract class BoarShotGroupMixin {
    @Unique private BoarPrototype.Shot boar$shot;
    @Unique private int boar$basePellets;

    @ModifyVariable(method = "lambda$shootOnce$2", at = @At("HEAD"), argsOnly = true, index = 3)
    private int boarIncreasePelletCount(int count) {
        var api = (ModernKineticGunScriptAPI) (Object) this;
        boar$basePellets = count;
        return BoarPrototype.pelletCount(api.getShooter(), api.getItemStack(), count);
    }

    @ModifyArg(method = "lambda$shootOnce$2", at = @At(value = "INVOKE",
            target = "Lcom/tacz/guns/entity/EntityKineticBullet;applyShotgunDamageSpread(I)V"))
    private int boarPreservePerPelletDamage(int count) {
        return boar$basePellets;
    }

    @ModifyArg(method = "lambda$shootOnce$2", at = @At(value = "INVOKE",
            target = "Lcom/tacz/guns/api/item/gun/AbstractGunItem;doBulletSpread(Lcom/tacz/guns/entity/shooter/ShooterDataHolder;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/projectile/Projectile;IFFFF)V"),
            index = 6)
    private float boarIncreasePelletVelocity(float velocity) {
        var api = (ModernKineticGunScriptAPI) (Object) this;
        return BoarPrototype.pelletVelocity(api.getItemStack(), velocity);
    }

    @Inject(method = "lambda$shootOnce$2", at = @At("HEAD"))
    private void boarBeginShot(CallbackInfoReturnable<Boolean> callback) {
        var api = (ModernKineticGunScriptAPI) (Object) this;
        boar$shot = BoarPrototype.beginShot(api.getShooter(), api.getItemStack());
    }

    @Redirect(method = "lambda$shootOnce$2", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;m_7967_(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean boarBindPellet(Level level, Entity entity) {
        boolean added = level.m_7967_(entity);
        if (added) {
            BoarPrototype.bindPellet(boar$shot, entity);
        }
        return added;
    }

    @Inject(method = "lambda$shootOnce$2", at = @At("RETURN"))
    private void boarEndShot(CallbackInfoReturnable<Boolean> callback) {
        boar$shot = null;
    }
}
