package org.mesdag.portlib.diff.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.mesdag.portlib.PortLib;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.event.level.PortExplosionKnockbackEvent;
import org.mesdag.portlib.wrapper.PortSelfGetter;
import org.mesdag.portlib.wrapper.common.extensions.IPortEntityExtension;
import org.mesdag.portlib.wrapper.common.extensions.IPortExplosionExtension;
import org.mesdag.portlib.wrapper.world.level.PortExplosionDamageCalculator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Explosion.class)
public abstract class ExplosionMixin implements PortSelfGetter<Explosion>, IPortExplosionExtension {
    @Shadow
    @Final
    private Level level;

    @Shadow
    @Final
    private ExplosionDamageCalculator damageCalculator;

    @Shadow
    @Final
    private Entity source;

    @WrapOperation(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean wrapHurt(Entity instance, DamageSource source, float amount, Operation<Boolean> original) {
        if (damageCalculator instanceof PortExplosionDamageCalculator port) {
            if (!port.shouldDamageEntity(portlib$self(), instance)) {
                return false;
            }
            float damage = port.getEntityDamage(portlib$self(), instance);
            if (damage < 0) {
                damage = amount;
            }
            return original.call(instance, source, port.modifyEntityDamage(portlib$self(), instance, damage));
        }
        return original.call(instance, source, amount);
    }

    @ModifyVariable(method = "explode", at = @At(value = "STORE", ordinal = 1), name = "d11")
    private double applyKnockbackMultiplier2(double original, @Local(name = "entity") Entity entity) {
        if (damageCalculator instanceof PortExplosionDamageCalculator port) {
            return original * port.getKnockbackMultiplier(entity);
        }
        return original;
    }

    @Inject(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V", shift = At.Shift.AFTER))
    private void notifyExplosionHit(CallbackInfo ci, @Local(name = "entity") Entity entity) {
        IPortEntityExtension.of(entity).onExplosionHit(source);
    }

    @ModifyVariable(method = "explode", at = @At(value = "STORE"), name = "vec31")
    private Vec3 getExplosionKnockback(Vec3 vec31, @Local(name = "entity") Entity entity) {
        Vec3 input = vec31;
        if (entity instanceof LivingEntity living) {
            double resistance = living.getAttributeValue(PortLib.EXPLOSION_KNOCKBACK_RESISTANCE);
            if (resistance > 0) {
                input = input.scale(1.0 - resistance);
            }
        }
        PortExplosionKnockbackEvent event = new PortExplosionKnockbackEvent(level, portlib$self(), entity, input);
        PortEventHandler.postEvent(event);
        return event.getKnockbackVelocity();
    }
}
