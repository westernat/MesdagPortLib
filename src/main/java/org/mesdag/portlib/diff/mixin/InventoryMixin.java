package org.mesdag.portlib.diff.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.core.NonNullList;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.mesdag.portlib.diff.action.ItemStack$hurtAndBreakAction;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.event.entity.living.PortArmorHurtEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.EnumMap;
import java.util.function.Consumer;

@Mixin(Inventory.class)
public abstract class InventoryMixin {
    @Shadow
    @Final
    public Player player;

    @Shadow
    @Final
    public NonNullList<ItemStack> armor;

    @WrapOperation(method = "hurtArmor", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/NonNullList;get(I)Ljava/lang/Object;"))
    private <E> E preCollect(
            NonNullList<E> instance,
            int index,
            Operation<E> original,
            @Share("localI") LocalIntRef i,
            @Share("actions") LocalRef<ItemStack$hurtAndBreakAction[]> actions
    ) {
        i.set(index);
        ItemStack$hurtAndBreakAction[] arr = actions.get();
        if (arr == null) {
            actions.set(arr = new ItemStack$hurtAndBreakAction[armor.size()]);
        }
        arr[index] = new ItemStack$hurtAndBreakAction();
        return original.call(instance, index);
    }

    @WrapOperation(method = "hurtArmor", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Consumer;)V"))
    private <T extends LivingEntity> void postCollect(
            ItemStack instance,
            int amount,
            T entity,
            Consumer<T> onBroken,
            Operation<Void> original,
            @Share("localI") LocalIntRef i,
            @Share("actions") LocalRef<ItemStack$hurtAndBreakAction[]> actions
    ) {
        if (instance.isEmpty()) return;
        ItemStack$hurtAndBreakAction[] arr = actions.get();
        if (arr == null) return;
        arr[i.get()].prepare(instance, amount, entity, onBroken, original);
    }

    @Inject(method = "hurtArmor", at = @At("TAIL"))
    private void onArmorHurt(
            CallbackInfo ci,
            @Local(argsOnly = true) DamageSource source,
            @Local(argsOnly = true) int[] slots,
            @Share("actions") LocalRef<ItemStack$hurtAndBreakAction[]> actions
    ) {
        ItemStack$hurtAndBreakAction[] arr = actions.get();
        EnumMap<EquipmentSlot, PortArmorHurtEvent.ArmorEntry> armorMap = new EnumMap<>(EquipmentSlot.class);
        for (int i : slots) {
            ItemStack stack = armor.get(i);
            if (stack.isEmpty()) continue;
            EquipmentSlot slot = EquipmentSlot.byTypeAndIndex(EquipmentSlot.Type.ARMOR, i);
            ItemStack$hurtAndBreakAction action = arr != null && i >= 0 && i < arr.length ? arr[i] : null;
            if (action != null && !action.notPrepared()) {
                armorMap.put(slot, action.toEntry());
            } else {
                armorMap.put(slot, new PortArmorHurtEvent.ArmorEntry(stack, 0.0F));
            }
        }

        PortArmorHurtEvent event = PortEventHandler.postEventWithReturn(new PortArmorHurtEvent(armorMap, player, source));
        if (event.isCanceled()) return;
        event.getArmorMap().forEach((slot, entry) -> {
            int damage = (int) entry.newDamage;
            if (damage <= 0) return;
            int index = slot.getIndex();
            ItemStack$hurtAndBreakAction action = arr != null && index >= 0 && index < arr.length ? arr[index] : null;
            if (action != null) {
                action.call(entry.armorItemStack, damage);
            } else {
                entry.armorItemStack.hurtAndBreak(damage, player, p -> p.broadcastBreakEvent(slot));
            }
        });
    }
}
