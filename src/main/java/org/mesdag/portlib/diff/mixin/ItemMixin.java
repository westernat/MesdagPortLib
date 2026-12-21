package org.mesdag.portlib.diff.mixin;

import com.google.common.collect.Multimap;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.component.PortDataComponentMap;
import org.mesdag.portlib.component.PortDataComponentType;
import org.mesdag.portlib.diff.IPortFoodProperties;
import org.mesdag.portlib.diff.IPortItem;
import org.mesdag.portlib.wrapper.common.extensions.IPortItemPropertiesExtension;
import org.mesdag.portlib.wrapper.common.extensions.IPortItemStackExtension;
import org.mesdag.portlib.wrapper.world.item.component.PortItemAttributeModifiers;
import org.mesdag.portlib.wrapper.world.item.component.PortTool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.Set;

@Mixin(value = Item.class, priority = 1100)
public abstract class ItemMixin implements IPortItem {
    @Shadow(remap = false)
    private Object renderProperties;
    @Unique
    private Map<PortDataComponentType<?>, Object> portlib$prototype = Map.of();
    @Unique
    private PortItemAttributeModifiers portlib$defaultAttributeModifiers = PortItemAttributeModifiers.EMPTY;
    @Unique
    private @Nullable CompoundTag portlib$defaultTag;

    @Override
    public Map<PortDataComponentType<?>, Object> portlib$getComponents() {
        return portlib$prototype;
    }

    @Override
    public void portlib$setComponents(Map<PortDataComponentType<?>, Object> map) {
        this.portlib$prototype = map;
    }

    @Override
    public void portlib$setRenderPropertiesInternal(Object properties) {
        this.renderProperties = properties;
    }

    @Override
    public @Nullable CompoundTag portlib$defaultTag() {
        return portlib$defaultTag;
    }

    @Override
    public PortItemAttributeModifiers portlib$defaultAttributeModifiers() {
        return portlib$defaultAttributeModifiers;
    }

    @SuppressWarnings("unchecked")
    @Override
    public <T> T portlib$get(PortDataComponentType<T> type) {
        return (T) portlib$prototype.get(type);
    }

    @Override
    public Set<PortDataComponentType<?>> portlib$keySet() {
        return portlib$prototype.keySet();
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void setup(Item.Properties properties, CallbackInfo ci) {
        Builder builder = IPortProperties.of(properties).portlib$getBuilder();
        if (builder != null) {
            this.portlib$prototype = builder.getMap();
            this.portlib$defaultAttributeModifiers = builder.getModifiers();
            this.portlib$defaultTag = builder.getDefaultTag();
        }
    }

    @WrapOperation(method = "getUseDuration", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getFoodProperties(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/food/FoodProperties;", remap = false))
    private FoodProperties eatDurationTicks(ItemStack instance, LivingEntity living, Operation<FoodProperties> original, @Cancellable CallbackInfoReturnable<Integer> cir) {
        FoodProperties food = original.call(instance, living);
        float eatSeconds = IPortFoodProperties.of(food).portlib$getEatSeconds();
        if (eatSeconds > 0) {
            cir.setReturnValue((int) (eatSeconds * 20));
        }
        return food;
    }

    @ModifyReturnValue(method = "getDefaultAttributeModifiers", at = @At("RETURN"))
    private Multimap<Attribute, AttributeModifier> modify(Multimap<Attribute, AttributeModifier> original, @Local(argsOnly = true) EquipmentSlot slot) {
        PortItemAttributeModifiers modifiers = portlib$defaultAttributeModifiers();
        if (!modifiers.isEmpty()) {
            return modifiers.getAttributeModifiers(slot);
        }
        return original;
    }

    @ModifyReturnValue(method = "getDestroySpeed", at = @At("RETURN"))
    private float useToolMiningSpeed(float original, ItemStack stack, BlockState state) {
        PortTool tool = IPortItemStackExtension.of(stack).getTool();
        if (tool != null) {
            return tool.getMiningSpeed(state);
        }
        return original;
    }

    @ModifyReturnValue(method = "mineBlock", at = @At("RETURN"))
    private boolean useToolDurability(
            boolean original,
            ItemStack stack,
            Level level,
            BlockState state,
            BlockPos pos,
            LivingEntity miningEntity
    ) {
        PortTool tool = IPortItemStackExtension.of(stack).getTool();
        if (tool != null && !level.isClientSide && state.getDestroySpeed(level, pos) != 0.0F && tool.damagePerBlock() > 0) {
            IPortItemStackExtension.of(stack).hurtAndBreak(tool.damagePerBlock(), miningEntity, EquipmentSlot.MAINHAND);
            return true;
        }
        return original;
    }

    @Mixin(Item.Properties.class)
    public static abstract class PropertiesMixin implements IPortProperties, IPortItemPropertiesExtension {
        @Shadow
        int maxStackSize;
        @Unique
        private @Nullable PortDataComponentMap.Builder portlib$builder;

        @Override
        public void portlib$set(Builder builder) {
            this.portlib$builder = builder;
        }

        @Override
        public @Nullable PortDataComponentMap.Builder portlib$getBuilder() {
            return portlib$builder;
        }

        @WrapMethod(method = "stacksTo")
        private Item.Properties safe(int maxStackSize, Operation<Item.Properties> original) {
            if (maxStackSize == 1) {
                this.maxStackSize = 1;
                return (Item.Properties) (Object) this;
            }
            return original.call(maxStackSize);
        }
    }
}
