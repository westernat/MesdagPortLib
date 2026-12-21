package org.mesdag.portlib.diff.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.ChunkBufferBuilderPack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.renderer.chunk.RenderChunkRegion;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.mesdag.portlib.diff.IPortRebuildTask;
import org.mesdag.portlib.diff.IPortRenderRegionCache;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.event.client.PortAddSectionGeometryEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Set;

//@Mixin(ChunkRenderDispatcher.class)
public abstract class ChunkRenderDispatcherMixin {
    @Mixin(ChunkRenderDispatcher.RenderChunk.class)
    public abstract static class RenderChunkMixin {
        @Shadow
        @Final
        BlockPos.MutableBlockPos origin;

        @WrapOperation(method = "createCompileTask", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/RenderRegionCache;createRegion(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/client/renderer/chunk/RenderChunkRegion;"))
        private RenderChunkRegion gatherAdditionalRenderers(
                RenderRegionCache instance,
                Level level,
                BlockPos start,
                BlockPos end,
                int padding,
                Operation<RenderChunkRegion> original,
                @Share("additionalRenderers") LocalRef<List<PortAddSectionGeometryEvent.PortAdditionalSectionRenderer>> additionalRenderers
        ) {
            var event = new PortAddSectionGeometryEvent(origin, level);
            PortEventHandler.postEvent(event);
            var renderers = event.getAdditionalRenderers();
            IPortRenderRegionCache.of(instance).portlib$setNullForEmpty(renderers.isEmpty());
            additionalRenderers.set(renderers);
            return original.call(instance, level, start, end, padding);
        }

        @ModifyExpressionValue(method = "createCompileTask", at = @At(value = "NEW", target = "net/minecraft/client/renderer/chunk/ChunkRenderDispatcher$RenderChunk$RebuildTask"))
        private ChunkRenderDispatcher.RenderChunk.RebuildTask store(
                ChunkRenderDispatcher.RenderChunk.RebuildTask original,
                @Share("additionalRenderers") LocalRef<List<PortAddSectionGeometryEvent.PortAdditionalSectionRenderer>> additionalRenderers
        ) {
            IPortRebuildTask.of(original).portlib$setAdditionalRenderers(additionalRenderers.get());
            return original;
        }

        @Mixin(ChunkRenderDispatcher.RenderChunk.RebuildTask.class)
        public abstract static class RebuildTaskMixin implements IPortRebuildTask {
            @Unique
            private List<PortAddSectionGeometryEvent.PortAdditionalSectionRenderer> portlib$additionalRenderers = List.of();

            @Override
            public void portlib$setAdditionalRenderers(List<PortAddSectionGeometryEvent.PortAdditionalSectionRenderer> additionalRenderers) {
                this.portlib$additionalRenderers = additionalRenderers;
            }

            @Inject(method = "compile", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;translucent()Lnet/minecraft/client/renderer/RenderType;", ordinal = 0, shift = At.Shift.BEFORE))
            private void addAdditionalGeometry(
                    CallbackInfoReturnable<Object> cir,
                    @Local(argsOnly = true) ChunkBufferBuilderPack pack,
                    @Local PoseStack posestack,
                    @Local Set<RenderType> set,
                    @Local RenderChunkRegion renderchunkregion
            ) {
                if (portlib$additionalRenderers.isEmpty()) {
                    return;
                }
                var context = new PortAddSectionGeometryEvent.PortSectionRenderingContext(
                        type -> {
                            BufferBuilder builder = pack.builder(type);
                            if (set.add(type)) {
                                builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
                            }
                            return builder;
                        },
                        renderchunkregion,
                        posestack
                );
                for (var renderer : portlib$additionalRenderers) {
                    renderer.render(context);
                }
            }
        }
    }
}
