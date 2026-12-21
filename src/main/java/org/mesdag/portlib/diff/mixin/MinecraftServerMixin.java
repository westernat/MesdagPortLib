package org.mesdag.portlib.diff.mixin;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.WorldData;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.event.brewing.PortRegisterBrewingRecipesEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
    @Shadow
    @Final
    protected WorldData worldData;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void fireBrewingRecipes(CallbackInfo ci) {
        MinecraftServer self = (MinecraftServer) (Object) this;
        PortEventHandler.postEvent(new PortRegisterBrewingRecipesEvent(worldData.enabledFeatures(), self.registryAccess()));
    }
}
