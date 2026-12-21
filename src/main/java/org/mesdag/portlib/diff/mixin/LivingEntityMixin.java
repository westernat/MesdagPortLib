package org.mesdag.portlib.diff.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.PotionColorCalculationEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.PortLib;
import org.mesdag.portlib.diff.IPortLivingEntity;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.event.entity.living.*;
import org.mesdag.portlib.event.entity.player.PortCanContinueSleepingEvent;
import org.mesdag.portlib.wrapper.PortSelfGetter;
import org.mesdag.portlib.wrapper.common.PortEffectCures;
import org.mesdag.portlib.wrapper.common.damagesource.PortDamageContainer;
import org.mesdag.portlib.wrapper.common.extensions.IPortLivingEntityExtension;
import org.mesdag.portlib.wrapper.common.extensions.IPortMobEffectInstanceExtension;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Map;
import java.util.Stack;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin implements IPortLivingEntity, PortSelfGetter<LivingEntity> {
    @Shadow
    protected float lastHurt;

    @Shadow
    public abstract float getAbsorptionAmount();

    @Shadow
    public abstract void setAbsorptionAmount(float absorptionAmount);

    @Shadow
    @Final
    private Map<MobEffect, MobEffectInstance> activeEffects;

    @Shadow
    public abstract double getAttributeValue(Holder<Attribute> attribute);

    @Shadow
    public abstract AttributeMap getAttributes();

    @Unique
    private Stack<PortDamageContainer> portlib$damageContainers = new Stack<>();
    @Unique
    private List<ParticleOptions> portlib$effectParticles = List.of();
    @Unique
    private boolean portlib$dirty = false;
    @Unique
    private boolean portlib$deathEffectsTriggered = false;

    @Override
    public void portlib$setDamageContainers(Stack<PortDamageContainer> damageContainers) {
        this.portlib$damageContainers = damageContainers;
    }

    @Override
    public Stack<PortDamageContainer> portlib$getDamageContainers() {
        return portlib$damageContainers;
    }

    @Override
    public void portlib$setEffectParticles(List<ParticleOptions> list) {
        this.portlib$effectParticles = list;
    }

    @Override
    public List<ParticleOptions> portlib$getEffectParticles() {
        return portlib$effectParticles;
    }

    @Override
    public void portlib$setDirty(boolean dirty) {
        this.portlib$dirty = dirty;
    }

    @Override
    public boolean portlib$isDirty() {
        return portlib$dirty;
    }

    @Override
    public boolean portlib$isDeathEffectsTriggered() {
        return portlib$deathEffectsTriggered;
    }

    @Override
    public void portlib$setDeathEffectsTriggered(boolean triggered) {
        this.portlib$deathEffectsTriggered = triggered;
    }

    // region hurt

    @Inject(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSleeping()Z"), cancellable = true)
    private void push(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        portlib$damageContainers.push(new PortDamageContainer(source, amount));
        if (PortEventHandler.postEventWithReturn(new PortLivingIncomingDamageEvent(portlib$self(), portlib$damageContainers.peek())).isCanceled()) {
            cir.setReturnValue(false);
        }
    }

    @ModifyVariable(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSleeping()Z", shift = At.Shift.AFTER), argsOnly = true)
    private float syncDamageAfterIncoming(float amount) {
        return portlib$damageContainers.peek().getNewDamage();
    }

    @ModifyVariable(method = "hurt", at = @At(value = "STORE"), name = "f")
    private float peekNewDamage(float f) {
        return portlib$damageContainers.peek().getNewDamage();
    }

    @ModifyExpressionValue(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isDamageSourceBlocked(Lnet/minecraft/world/damagesource/DamageSource;)Z"))
    private boolean onDamageBlock(boolean original, @Share("portlib$ev") LocalRef<PortLivingShieldBlockEvent> portlib$ev) {
        PortLivingShieldBlockEvent event = new PortLivingShieldBlockEvent(portlib$self(), portlib$damageContainers.peek(), original);
        portlib$ev.set(event);
        PortEventHandler.postEvent(event);
        return event.getBlocked();
    }

    @ModifyArg(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/common/ForgeHooks;onShieldBlock(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)Lnet/minecraftforge/event/entity/living/ShieldBlockEvent;", remap = false), index = 2)
    private float usePortBlockedDamageForForgeEvent(float blocked, @Share("portlib$ev") LocalRef<PortLivingShieldBlockEvent> portlib$ev) {
        return portlib$ev.get().getBlockedDamage();
    }

    @ModifyExpressionValue(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/common/ForgeHooks;onShieldBlock(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)Lnet/minecraftforge/event/entity/living/ShieldBlockEvent;", remap = false))
    private ShieldBlockEvent syncContainerAfterForgeShieldBlock(ShieldBlockEvent original, @Share("portlib$ev") LocalRef<PortLivingShieldBlockEvent> portlib$ev) {
        if (!original.isCanceled()) {
            float shieldDamage = original.shieldTakesDamage() ? portlib$ev.get().shieldDamage() : 0.0F;
            portlib$damageContainers.peek().setBlockedDamage(original.getBlockedDamage(), shieldDamage);
        }
        return original;
    }

    @ModifyExpressionValue(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/event/entity/living/ShieldBlockEvent;shieldTakesDamage()Z", remap = false))
    private boolean dealForgeEv(boolean original, @Share("portlib$ev") LocalRef<PortLivingShieldBlockEvent> portlib$ev) {
        return original && portlib$ev.get().shieldDamage() > 0;
    }

    @ModifyArg(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;hurtCurrentlyUsedShield(F)V"))
    private float modifyShieldDamage(float original, @Share("portlib$ev") LocalRef<PortLivingShieldBlockEvent> portlib$ev) {
        return portlib$ev.get().shieldDamage();
    }

    @ModifyVariable(method = "hurt", at = @At(value = "STORE", ordinal = 0), argsOnly = true)
    private float syncLocalAmountAfterShield(float amount) {
        return portlib$damageContainers.peek().getNewDamage();
    }

    @Inject(method = "hurt",at= @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/WalkAnimationState;setSpeed(F)V"))
    private void updateContainerWithLocalValue(CallbackInfoReturnable<Boolean> cir, @Local(argsOnly = true) float amount) {
        portlib$damageContainers.peek().setNewDamage(amount);
    }

    @ModifyArg(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/world/damagesource/DamageSource;F)V", ordinal = 0), index = 1)
    private float applyInvulnerabilityReduction(float damage) {
        PortDamageContainer container = portlib$damageContainers.peek();
        container.setReduction(PortDamageContainer.PortReduction.INVULNERABILITY, lastHurt);
        return container.getNewDamage();
    }

    @ModifyArg(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/world/damagesource/DamageSource;F)V", ordinal = 1), index = 1)
    private float useContainerDamage(float damage) {
        return portlib$damageContainers.peek().getNewDamage();
    }

    @Inject(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/world/damagesource/DamageSource;F)V", ordinal = 1))
    private void setInvulnerableTime(CallbackInfoReturnable<Boolean> cir) {
        portlib$self().invulnerableTime = portlib$damageContainers.peek().getPostAttackInvulnerabilityTicks();
    }

    @ModifyVariable(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSource;getEntity()Lnet/minecraft/world/entity/Entity;"), argsOnly = true)
    private float updateLocalWithContainerValue(float original) {
        return portlib$damageContainers.peek().getNewDamage();
    }

    // endregion hurt

    @ModifyVariable(method = "getDamageAfterMagicAbsorb", at = @At(value = "STORE", ordinal = 1), argsOnly = true)
    private float setEnchantmentsReduction(float original) {
        portlib$damageContainers.peek().setReduction(PortDamageContainer.PortReduction.ENCHANTMENTS, portlib$damageContainers.peek().getNewDamage() - original);
        return original;
    }

    // region actuallyHurt

    @Inject(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/common/ForgeHooks;onLivingHurt(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)F", remap = false))
    private void markCouldPost(CallbackInfo ci, @Share("couldPost") LocalBooleanRef couldPost) {
        couldPost.set(true);
    }

    @ModifyExpressionValue(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/common/ForgeHooks;onLivingHurt(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)F", remap = false))
    private float syncContainerAfterLivingHurt(float original) {
        portlib$damageContainers.peek().setNewDamage(original);
        return original;
    }

    /// ```java
    /// damageAmount = this.getDamageAfterArmorAbsorb(damageSource, damageAmount);
    ///```
    /// ↓
    /// ```java
    /// this.damageContainers.peek().setReduction(net.neoforged.neoforge.common.damagesource.DamageContainer.Reduction.ARMOR, this.damageContainers.peek().getNewDamage() - this.getDamageAfterArmorAbsorb(damageSrc, this.damageContainers.peek().getNewDamage()));
    /// this.getDamageAfterMagicAbsorb(damageSrc, this.damageContainers.peek().getNewDamage());
    ///```
    @WrapOperation(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
    private float setArmorReduction(LivingEntity instance, DamageSource damageSource, float damageAmount, Operation<Float> original) {
        PortDamageContainer container = portlib$damageContainers.peek();
        container.setNewDamage(damageAmount); // forge直到这个阶段才获取到最终伤害值
        container.setReduction(PortDamageContainer.PortReduction.ARMOR, container.getNewDamage() - original.call(instance, damageSource, container.getNewDamage()));
        return container.getNewDamage(); // 即onLivingDamagePre方法替换掉的getDamageAfterMagicAbsorb方法的第二个参数
    }

    /// ```java
    /// damageAmount = this.getDamageAfterMagicAbsorb(damageSource, damageAmount);
    ///```
    /// ↓
    /// ```java
    /// float damage = net.neoforged.neoforge.common.CommonHooks.onLivingDamagePre(this, this.damageContainers.peek());
    /// this.damageContainers.peek().setReduction(net.neoforged.neoforge.common.damagesource.DamageContainer.Reduction.ABSORPTION, Math.min(this.getAbsorptionAmount(), damage));
    /// float absorbed = Math.min(damage, this.damageContainers.peek().getReduction(net.neoforged.neoforge.common.damagesource.DamageContainer.Reduction.ABSORPTION));
    /// this.setAbsorptionAmount(Math.max(0, this.getAbsorptionAmount() - absorbed));
    ///```
    @ModifyExpressionValue(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
    private float onLivingDamagePre(float ignored, @Share("absorbed") LocalFloatRef absorbed) {
        PortDamageContainer container = portlib$damageContainers.peek();
        float damage = PortLivingDamageEvent.Pre.onLivingDamagePre(portlib$self(), container);
        container.setReduction(PortDamageContainer.PortReduction.ABSORPTION, Math.min(getAbsorptionAmount(), damage));
        absorbed.set(Math.min(damage, container.getReduction(PortDamageContainer.PortReduction.ABSORPTION)));
        setAbsorptionAmount(Math.max(0, getAbsorptionAmount() - absorbed.get()));
        return ignored;
    }

    /// ```java
    /// float f1 = Math.max(damageAmount - this.getAbsorptionAmount(), 0.0F);
    ///```
    /// ↓
    /// ```java
    /// float f1 = this.damageContainers.peek().getNewDamage();
    ///```
    @ModifyVariable(method = "actuallyHurt", at = @At(value = "STORE", ordinal = 0), name = "f1")
    private float modifyF1(float f1) {
        return portlib$damageContainers.peek().getNewDamage();
    }

    @WrapWithCondition(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setAbsorptionAmount(F)V"))
    private boolean deny(LivingEntity instance, float absorptionAmount) {
        return false;
    }

    /// ```java
    /// float f = damageAmount - f1;
    ///```
    /// ↓
    /// ```java
    /// float f = absorbed;
    ///```
    @ModifyVariable(method = "actuallyHurt", at = @At(value = "STORE", ordinal = 0), name = "f")
    private float modifyF(float f, @Share("absorbed") LocalFloatRef absorbed) {
        return absorbed.get();
    }

    @ModifyExpressionValue(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraftforge/common/ForgeHooks;onLivingDamage(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;F)F", remap = false))
    private float syncContainerAfterLivingDamage(float original) {
        portlib$damageContainers.peek().setNewDamage(original);
        return original;
    }

    @Inject(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;gameEvent(Lnet/minecraft/world/level/gameevent/GameEvent;)V", shift = At.Shift.AFTER))
    private void onDamageTaken(CallbackInfo ci) {
        IPortLivingEntityExtension.of(portlib$self()).onDamageTaken(portlib$damageContainers.peek());
    }

    @Inject(method = "actuallyHurt", at = @At("RETURN"))
    private void onLivingDamagePost(CallbackInfo ci, @Share("couldPost") LocalBooleanRef couldPost) {
        if (couldPost.get()) {
            PortLivingDamageEvent.Post.onLivingDamagePost(portlib$self(), portlib$damageContainers.peek());
        }
    }

    // endregion actuallyHurt

    @ModifyExpressionValue(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;canBeAffected(Lnet/minecraft/world/effect/MobEffectInstance;)Z"))
    private boolean canMobEffectBeApplied1(boolean original, @Local(argsOnly = true) MobEffectInstance instance, @Local(argsOnly = true) @Nullable Entity entity) {
        return PortMobEffectEvent.Applicable.canMobEffectBeApplied(portlib$self(), instance, entity, original);
    }

    @ModifyExpressionValue(method = "forceAddEffect", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;canBeAffected(Lnet/minecraft/world/effect/MobEffectInstance;)Z"))
    private boolean canMobEffectBeApplied2(boolean original, @Local(argsOnly = true) MobEffectInstance instance, @Local(argsOnly = true) @Nullable Entity entity) {
        return PortMobEffectEvent.Applicable.canMobEffectBeApplied(portlib$self(), instance, entity, original);
    }

    @WrapOperation(method = "checkTotemDeathProtection", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;removeAllEffects()Z"))
    private boolean replace(LivingEntity instance, Operation<Boolean> original) {
        return IPortLivingEntityExtension.of(instance).removeEffectsCuredBy(PortEffectCures.PROTECTED_BY_TOTEM);
    }

    @ModifyReturnValue(method = "checkBedExists", at = @At("RETURN"))
    private boolean canEntityContinueSleeping(boolean original) {
        return PortCanContinueSleepingEvent.canEntityContinueSleeping(portlib$self(), original ? null : Player.BedSleepingProblem.NOT_POSSIBLE_HERE);
    }

    // region particles

    @Inject(method = "updateInvisibilityStatus", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setInvisible(Z)V", ordinal = 0))
    private void updateSynchronizedMobEffectParticles(CallbackInfo ci) {
        this.portlib$effectParticles = List.of();
        this.portlib$dirty = true;
    }

    @Inject(method = "updateInvisibilityStatus", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/syncher/SynchedEntityData;set(Lnet/minecraft/network/syncher/EntityDataAccessor;Ljava/lang/Object;)V", ordinal = 0))
    private void updateSynchronizedMobEffectParticles(CallbackInfo ci, @Local(name = "event") PotionColorCalculationEvent event) { // serverside, LivingEntity.effectsDirty
        this.portlib$effectParticles = activeEffects.values().stream()
                .map(instance -> PortEventHandler.postEventWithReturn(new PortEffectParticleModificationEvent(portlib$self(), instance)))
                .filter(PortEffectParticleModificationEvent::isCustomParticle)
                .map(PortEffectParticleModificationEvent::getParticleOptions)
                .toList();
        if (activeEffects.size() == portlib$effectParticles.size()) {
            event.setColor(0);
            event.shouldHideParticles(false);
        }
        this.portlib$dirty = true;
    }

    @Inject(method = "tickEffects", at = @At("TAIL"))
    private void tickEffectParticles(CallbackInfo ci, @Local(name = "flag1") boolean flag1) { // clientside
        LivingEntity self = portlib$self();
        if (self.level().isClientSide && !portlib$effectParticles.isEmpty()) {
            int invisibleFactor = self.isInvisible() ? 15 : 4;
            int ambienceFactor = flag1 ? 5 : 1;
            if (self.getRandom().nextInt(invisibleFactor * ambienceFactor) == 0) {
                ParticleOptions particle = Util.getRandom(portlib$effectParticles, self.getRandom());
                self.level().addParticle(particle, self.getRandomX(0.5), self.getRandomY(), self.getRandomZ(0.5), 1.0, 1.0, 1.0);
            }
        }
    }

    // endregion particles

    // region attributes

    /// 把 1.21 的连续水中移动效率换算为 1.20 水中移动公式使用的三档系数。
    ///
    /// 这里修改刚写入的浮点局部变量，而不是把效率乘到整数附魔等级上。这样没有
    /// 深海探索者时效率仍会生效，0 到 1 的小数值也不会因整数截断而丢失。
    @ModifyVariable(method = "travel", at = @At(value = "STORE", ordinal = 0), name = "f6")
    private float applyWaterMovementEfficiency(float f6) {
        float efficiency = (float) getAttributeValue(PortLib.WATER_MOVEMENT_EFFICIENCY);
        return Math.min(3.0F, f6 + efficiency * 3.0F);
    }

    @ModifyReturnValue(method = "getBlockSpeedFactor", at = @At("RETURN"))
    private float applyMovementEfficiency(float original) {
        return Mth.lerp((float) getAttributeValue(PortLib.MOVEMENT_EFFICIENCY), original, 1.0F);
    }

    @ModifyVariable(method = "calculateFallDamage", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float applyFallDamageMultiplier(float damageMultiplier) {
        return (float) (damageMultiplier * getAttributeValue(PortLib.FALL_DAMAGE_MULTIPLIER));
    }

    @ModifyExpressionValue(method = "calculateFallDamage", at = @At(value = "CONSTANT", args = "floatValue=3.0"))
    private float applySafeFallDistance(float original) {
        return (float) getAttributeValue(PortLib.SAFE_FALL_DISTANCE);
    }

    @ModifyReturnValue(method = "decreaseAirSupply", at = @At("RETURN"))
    private int applyOxygenBonus(int original, @Local(argsOnly = true) int currentAir) {
        double bonus = getAttributeValue(PortLib.OXYGEN_BONUS);
        if (bonus > 0.0 && portlib$self().getRandom().nextDouble() >= 1.0 / (bonus + 1.0)) {
            return currentAir;
        }
        return original;
    }

    @ModifyVariable(method = "setAbsorptionAmount", at = @At("HEAD"), argsOnly = true)
    private float capAbsorption(float amount) {
        float max = (float) getAttributeValue(PortLib.MAX_ABSORPTION);
        return max > 0 ? Math.min(amount, max) : amount;
    }

    @ModifyReturnValue(method = "getScale", at = @At("RETURN"))
    private float applyScale(float original) {
        @Nullable AttributeMap attributes = getAttributes();
        if (attributes != null) { // maybe happens in super()
            return (float) (original * attributes.getValue(PortLib.SCALE.value()));
        }
        return original;
    }

    @ModifyExpressionValue(method = "getJumpPower", at = @At(value = "CONSTANT", args = "floatValue=0.42"))
    private float applyJumpStrength(float original) {
        return (float) getAttributeValue(PortLib.JUMP_STRENGTH_1211);
    }

    // endregion attributes

    // region onEffectStarted

    @ModifyReturnValue(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At(value = "RETURN", ordinal = 1))
    private boolean start1(boolean original, @Local(argsOnly = true) MobEffectInstance effectInstance) {
        IPortMobEffectInstanceExtension.of(effectInstance).onEffectAdded(portlib$self());
        IPortMobEffectInstanceExtension.of(effectInstance).onEffectStarted(portlib$self());
        return original;
    }

    @ModifyReturnValue(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At(value = "RETURN", ordinal = 2))
    private boolean start2(boolean original, @Local(argsOnly = true) MobEffectInstance effectInstance) {
        IPortMobEffectInstanceExtension.of(effectInstance).onEffectStarted(portlib$self());
        return original;
    }

    @ModifyReturnValue(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At(value = "RETURN", ordinal = 3))
    private boolean start3(boolean original, @Local(argsOnly = true) MobEffectInstance effectInstance) {
        IPortMobEffectInstanceExtension.of(effectInstance).onEffectStarted(portlib$self());
        return original;
    }

    // endregion

    @Inject(method = "remove", at = @At("HEAD"))
    private void callTriggerOnDeathMobEffects(Entity.RemovalReason reason, CallbackInfo ci) {
        if (reason == Entity.RemovalReason.KILLED || reason == Entity.RemovalReason.DISCARDED) {
            triggerOnDeathMobEffects(reason);
        }
    }
}
