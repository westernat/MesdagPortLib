package org.mesdag.portlib.diff.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagLoader;
import org.mesdag.portlib.PortLib;
import org.mesdag.portlib.diff.PortTagRedirector;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Mixin(TagLoader.class)
public abstract class TagLoaderMixin {
    @Shadow
    @Final
    private String directory;

    @ModifyReturnValue(method = "load", at = @At("RETURN"))
    private Map<ResourceLocation, List<TagLoader.EntryWithSource>> redirectCommonToForge(Map<ResourceLocation, List<TagLoader.EntryWithSource>> original) {
        if (!PortLib.SINYTRA_CONNECTOR_LOADED) {
            List<ResourceLocation> commons = original.keySet().stream().filter(rl -> "c".equals(rl.getNamespace())).toList();
            for (ResourceLocation common : commons) {
                ResourceLocation forge = ResourceLocation.fromNamespaceAndPath("forge", PortTagRedirector.getRedirect(directory, common.getPath()));
                original.computeIfAbsent(forge, rl -> new ArrayList<>()).add(new TagLoader.EntryWithSource(TagEntry.tag(common), "portlib"));
            }
        }
        return original;
    }
}
