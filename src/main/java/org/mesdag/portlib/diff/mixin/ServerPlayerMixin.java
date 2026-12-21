package org.mesdag.portlib.diff.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.mojang.datafixers.util.Either;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.phys.Vec3;
import org.mesdag.portlib.diff.IPortPlayer;
import org.mesdag.portlib.diff.IPortServerPlayer;
import org.mesdag.portlib.diff.attachment.PortAttachmentSync;
import org.mesdag.portlib.event.entity.player.PortCanPlayerSleepEvent;
import org.mesdag.portlib.wrapper.common.extensions.IPortPlayerExtension;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin implements IPortServerPlayer {
    @Unique
    private Vec3 portlib$lastKnownClientMovement = Vec3.ZERO;

    @Override
    public Vec3 portlib$getKnownMovement() {
        return portlib$lastKnownClientMovement;
    }

    @Override
    public void portlib$setKnownMovement(Vec3 knownMovement) {
        this.portlib$lastKnownClientMovement = knownMovement;
    }

    @Inject(method = "changeDimension", at = @At(value = "FIELD", target = "Lnet/minecraft/server/level/ServerPlayer;lastSentFood:I", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void syncInitialPlayerAttachments(CallbackInfoReturnable<Entity> cir) {
        PortAttachmentSync.syncInitialPlayerAttachments(portlib$self());
    }

    @Inject(method = "startSleepInBed", at = @At("HEAD"), cancellable = true)
    private void checkBedFacing(BlockPos at, CallbackInfoReturnable<Either<Player.BedSleepingProblem, Unit>> cir) {
        if (!portlib$self().level().getBlockState(at).hasProperty(HorizontalDirectionalBlock.FACING)) {
            cir.setReturnValue(PortCanPlayerSleepEvent.canPlayerStartSleeping(portlib$self(), at, Either.right(Unit.INSTANCE)));
        }
    }

    @WrapOperation(method = "startSleepInBed", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;startSleepInBed(Lnet/minecraft/core/BlockPos;)Lcom/mojang/datafixers/util/Either;"))
    private Either<Player.BedSleepingProblem, Unit> canPlayerStartSleepingBeforeSuper(
            ServerPlayer instance,
            BlockPos bedPos,
            Operation<Either<Player.BedSleepingProblem, Unit>> original,
            @Share("eventHandled") LocalBooleanRef handled,
            @Share("eventDenied") LocalBooleanRef denied
    ) {
        handled.set(true);
        Either<Player.BedSleepingProblem, Unit> result = PortCanPlayerSleepEvent.canPlayerStartSleeping(portlib$self(), bedPos, Either.right(Unit.INSTANCE));
        denied.set(result.left().isPresent());
        if (result.left().isPresent()) {
            return result;
        }
        return original.call(instance, bedPos);
    }

    @WrapWithCondition(method = "startSleepInBed", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;displayClientMessage(Lnet/minecraft/network/chat/Component;Z)V"))
    private boolean skipSleepMessage(ServerPlayer instance, Component message, boolean actionBar, @Share("eventDenied") LocalBooleanRef denied) {
        return !denied.get();
    }

    @WrapWithCondition(method = "startSleepInBed", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;updateSleepingPlayerList()V"))
    private boolean skipUpdateSleepingPlayers(ServerLevel instance, @Share("eventDenied") LocalBooleanRef denied) {
        return !denied.get();
    }

    @ModifyReturnValue(method = "startSleepInBed", at = @At("RETURN"))
    private Either<Player.BedSleepingProblem, Unit> canPlayerStartSleepingAtReturn(
            Either<Player.BedSleepingProblem, Unit> original,
            @Local(argsOnly = true) BlockPos at,
            @Share("eventHandled") LocalBooleanRef handled
    ) {
        if (handled.get()) {
            return original;
        }
        Either<Player.BedSleepingProblem, Unit> result = PortCanPlayerSleepEvent.canPlayerStartSleeping(portlib$self(), at, original);
        if (original.left().isPresent() && result.right().isPresent()) {
            portlib$self().startSleeping(at);
            IPortPlayer.of(portlib$self()).portlib$resetSleepCounter();
            portlib$self().awardStat(Stats.SLEEP_IN_BED);
            CriteriaTriggers.SLEPT_IN_BED.trigger(portlib$self());
            portlib$self().serverLevel().updateSleepingPlayerList();
        }
        return result;
    }

    @Inject(method = "startRiding", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;positionRider(Lnet/minecraft/world/entity/Entity;)V"))
    private void resetKnownMovement(CallbackInfoReturnable<Boolean> cir) {
        portlib$setKnownMovement(Vec3.ZERO);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void stopFlightWithoutCreativeFlight(CallbackInfo ci) {
        if (portlib$self().getAbilities().flying && !IPortPlayerExtension.of(portlib$self()).mayFly()) {
            portlib$self().getAbilities().flying = false;
            portlib$self().onUpdateAbilities();
        }
    }
}
