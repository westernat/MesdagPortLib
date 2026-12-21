package org.mesdag.portlib.event.client;

import PortLib.extensions.net.minecraftforge.client.gui.overlay.IGuiOverlay.PortIGuiOverlayExtension;
import com.google.common.base.Preconditions;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.client.PortGuiLayer;
import org.mesdag.portlib.diff.Diff;
import org.mesdag.portlib.diff.mixin.RegisterGuiOverlaysEventAccessor;
import org.mesdag.portlib.event.IPortModBusEvent;
import org.mesdag.portlib.event.PortEvent;
import org.mesdag.portlib.event.PortEventHooks;

import java.util.Objects;
import java.util.function.UnaryOperator;

public class PortRegisterGuiLayersEvent extends PortEvent<RegisterGuiOverlaysEvent> implements IPortModBusEvent {
    @Diff
    public PortRegisterGuiLayersEvent(RegisterGuiOverlaysEvent e) {
        super(e);
    }

    public void registerBelowAll(ResourceLocation id, PortGuiLayer layer) {
        register(Ordering.BEFORE, null, id, layer);
    }

    public void registerBelow(ResourceLocation other, ResourceLocation id, PortGuiLayer layer) {
        register(Ordering.BEFORE, other, id, layer);
    }

    public void registerAbove(ResourceLocation other, ResourceLocation id, PortGuiLayer layer) {
        register(Ordering.AFTER, other, id, layer);
    }

    public void registerAboveAll(ResourceLocation id, PortGuiLayer layer) {
        register(Ordering.AFTER, null, id, layer);
    }

    public void replaceLayer(ResourceLocation id, PortGuiLayer replacement) {
        wrapLayer(id, layer -> replacement);
    }

    public void wrapLayer(ResourceLocation id, UnaryOperator<PortGuiLayer> wrapper) {
        Objects.requireNonNull(id);
        Objects.requireNonNull(wrapper);

        RegisterGuiOverlaysEventAccessor accessor = (RegisterGuiOverlaysEventAccessor) e;
        int i = accessor.getOrderedOverlays().indexOf(id);
        if (i >= 0) {
            IGuiOverlay overlay = accessor.getOverlays().get(id);
            if (overlay != null) {
                var wrapped = wrapper.apply(PortIGuiOverlayExtension.wrap(overlay));
                Objects.requireNonNull(wrapped, "wrapping layer must not be null");
                accessor.getOverlays().put(id, wrapped.unwrap());
                return;
            }
        }

        throw new IllegalArgumentException("Attempted to wrap layer with id '" + id + "', which does not exist!");
    }

    private void register(Ordering ordering, @Nullable ResourceLocation other, ResourceLocation id, PortGuiLayer layer) {
        Objects.requireNonNull(id);
        RegisterGuiOverlaysEventAccessor accessor = (RegisterGuiOverlaysEventAccessor) e;
        Preconditions.checkArgument(!accessor.getOverlays().containsKey(id), "Layer already registered: " + id);

        int insertPosition;
        if (other == null) {
            insertPosition = ordering == Ordering.BEFORE ? 0 : accessor.getOrderedOverlays().size();
        } else {
            int otherIndex = accessor.getOrderedOverlays().indexOf(other);
            Preconditions.checkState(otherIndex >= 0, "Attempted to order against an unregistered layer " + other + ". Only order against vanilla's and your own.");
            insertPosition = otherIndex + (ordering == Ordering.BEFORE ? 0 : 1);
        }

        accessor.getOverlays().put(id, layer.unwrap());
        accessor.getOrderedOverlays().add(insertPosition, id);
    }

    private enum Ordering {
        BEFORE, AFTER
    }

    static {
        PortEventHooks.register();
    }
}
