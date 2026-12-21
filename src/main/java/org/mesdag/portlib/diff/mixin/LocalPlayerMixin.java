package org.mesdag.portlib.diff.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.LocalPlayer;
import org.mesdag.portlib.PortLib;
import org.mesdag.portlib.wrapper.PortSelfGetter;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin implements PortSelfGetter<LocalPlayer> {
    @ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getSneakingSpeedBonus(Lnet/minecraft/world/entity/LivingEntity;)F"))
    private float withAttribute(float original) {
        return original - 0.3F + (float) portlib$self().getAttributeValue(PortLib.SNEAKING_SPEED);
    }

    @ModifyExpressionValue(method = "aiStep", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Abilities;mayfly:Z", opcode = Opcodes.GETFIELD))
    private boolean allowCreativeFlight(boolean original) {
        return original || portlib$self().getAttributeValue(PortLib.CREATIVE_FLIGHT) > 0;
    }

    @ModifyExpressionValue(method = "hasEnoughFoodToStartSprinting", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Abilities;mayfly:Z", opcode = Opcodes.GETFIELD))
    private boolean allowCreativeFlightSprinting(boolean original) {
        return original || portlib$self().getAttributeValue(PortLib.CREATIVE_FLIGHT) > 0;
    }
}
