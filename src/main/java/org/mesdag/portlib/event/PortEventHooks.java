package org.mesdag.portlib.event;

import com.google.common.collect.HashBasedTable;
import com.google.common.collect.Table;
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.IModBusEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.moddiscovery.ModAnnotation;
import net.minecraftforge.forgespi.language.ModFileScanData;
import net.minecraftforge.registries.NewRegistryEvent;
import org.mesdag.portlib.PortLib;
import org.mesdag.portlib.diff.Diff;
import org.mesdag.portlib.event.client.PortRegisterMenuScreensEvent;
import org.mesdag.portlib.event.client.extensions.common.PortRegisterClientExtensionsEvent;
import org.mesdag.portlib.event.level.PortChunkWatchEvent;
import org.mesdag.portlib.event.network.PortRegisterPayloadHandlersEvent;
import org.mesdag.portlib.event.other.PortBlockEntityTypeAddBlocksEvent;
import org.mesdag.portlib.event.registries.PortModifyRegistriesEvent;
import org.mesdag.portlib.event.registries.PortNewRegistryEvent;
import org.mesdag.portlib.wrapper.PortEnvironment;
import org.objectweb.asm.Type;

import java.lang.invoke.*;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class PortEventHooks {
    private static final Table<Class<? extends Event>, Class<? extends PortEvent<?>>, Function<? extends Event, ? extends PortEvent<?>>> wrappers = HashBasedTable.create();
    private static final Map<Class<? extends PortEvent<?>>, Class<? extends Event>> rawGetter = new Reference2ObjectOpenHashMap<>();
    private static final Table<Class<? extends Event>, Class<? extends PortEvent<?>>, Predicate<? extends Event>> predicates = HashBasedTable.create();
    private static final Type AUTO_SUBSCRIBER = Type.getType(PortEventBusSubscriber.class);
    private static final MethodHandles.Lookup LOOKUP = MethodHandles.lookup();
    private static final MethodType _EVENT_V = MethodType.methodType(void.class, Event.class);

    private static boolean setup;

    /// 在模组构造方法中调用，将会自动订阅被port的事件以及原生事件
    @SuppressWarnings("unchecked")
    public static void autoSubscribe(Object mod) {
        Mod modAnnotation = mod.getClass().getAnnotation(Mod.class);
        if (modAnnotation == null) return;
        ClassLoader loader = mod.getClass().getClassLoader();
        for (ModFileScanData.AnnotationData data : ModList.get().getModFileById(modAnnotation.value()).getFile().getScanResult().getAnnotations()) {
            if (!AUTO_SUBSCRIBER.equals(data.annotationType())) continue;
            List<ModAnnotation.EnumHolder> sidesValue = (List<ModAnnotation.EnumHolder>) data.annotationData().get("value");
            EnumSet<Dist> sides = sidesValue == null ? EnumSet.allOf(Dist.class) : sidesValue.stream().map(eh -> Dist.valueOf(eh.getValue())).collect(Collectors.toCollection(() -> EnumSet.noneOf(Dist.class)));
            String modId = (String) data.annotationData().getOrDefault("modid", modAnnotation.value());

            if (Objects.equals(modAnnotation.value(), modId) && sides.contains(FMLEnvironment.dist)) {
                try {
                    Class<?> clazz = Class.forName(data.clazz().getClassName(), true, loader);
                    for (Method method : clazz.getDeclaredMethods()) {
                        if (!Modifier.isStatic(method.getModifiers())) continue;
                        PortSubscribeEvent annotation = method.getAnnotation(PortSubscribeEvent.class);
                        if (annotation == null) continue;
                        Class<?>[] types = method.getParameterTypes();
                        if (types.length != 1 || !Event.class.isAssignableFrom(types[0])) continue;
                        method.setAccessible(true);
                        MethodHandle handle = LOOKUP.unreflect(method).asType(_EVENT_V);

                        PortEventHandler.addListener(annotation.priority(), annotation.receiveCanceled(), (Class<Event>) types[0], event -> {
                            try {
                                handle.invokeExact(event);
                            } catch (Throwable e) {
                                throw new RuntimeException(e);
                            }
                        });
                    }
                } catch (Throwable e) {
                    throw new RuntimeException(e);
                }
            }
        }
    }

    @Diff
    public static void init() {
        // 以下是在相似阶段发布forge没有的事件，不是没有对应上事件！！！
        PortEventHandler.wrapEvent(PortEventPriority.LOWEST, RegisterCapabilitiesEvent.class, e -> new PortModifyRegistriesEvent());
        PortEventHandler.wrapEvent(PortEventPriority.LOWEST, SpawnPlacementRegisterEvent.class, e -> new PortBlockEntityTypeAddBlocksEvent());
        PortEventHandler.addListener((RegisterClientReloadListenersEvent event) -> {
            PortEventHandler.postEvent(new PortRegisterClientExtensionsEvent());
            PortEventHandler.postEvent(new PortRegisterMenuScreensEvent());
        });
        PortEventHandler.wrapEvent(PortEventPriority.HIGHEST, NewRegistryEvent.class, PortNewRegistryEvent::new);
        PortEventHandler.addListener((FMLLoadCompleteEvent event) -> event.enqueueWork(() -> {
            if (setup) {
                throw new IllegalStateException("The network registry can only be setup once.");
            }
            // 为了能够正确获得PortEnvironment.getCallerModId()
            ModLoader.get().postEventWrapContainerInModOrder(new PortRegisterPayloadHandlersEvent());
            setup = true;
        }));
    }

    private static void validateIfAbstract(Class<? extends Event> clazz) {
        if (Modifier.isAbstract(clazz.getModifiers())) {
            throw new IllegalArgumentException("event class cannot be abstract: " + clazz.getName());
        }
    }

    private static void validateIfPortEvent(Class<? extends Event> clazz) {
        if (PortEvent.class.isAssignableFrom(clazz)) {
            throw new IllegalArgumentException("PortEvent cannot be wrapped");
        }
    }

    @Diff
    public static <F extends Event, T extends PortEvent<?>> void registerPredicated(Class<F> from, Class<T> to, Function<F, T> wrapper, Predicate<F> predicate) {
        register(from, to, wrapper);
        predicates.put(from, to, predicate);
    }

    @Diff
    public static <F extends Event, T extends PortEvent<?>> void register(Class<F> from, Class<T> to, Function<F, T> wrapper) {
        validateIfPortEvent(from);
        validateIfAbstract(from);
        validateIfAbstract(to);
        wrappers.put(from, to, wrapper);
        rawGetter.put(to, from);
    }

    @Diff
    public static <F extends Event, T extends PortEvent<?>> void register(Class<F> from, Class<T> to) {
        try {
            Constructor<T> ctorReflect = to.getDeclaredConstructor(from);
            ctorReflect.setAccessible(true);
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            MethodHandle ctor = lookup.unreflectConstructor(ctorReflect);
            CallSite site = LambdaMetafactory.metafactory(
                    lookup, "apply",
                    MethodType.methodType(Function.class),
                    MethodType.methodType(Object.class, Object.class),
                    ctor, ctor.type()
            );
            @SuppressWarnings("unchecked")
            Function<F, T> factory = (Function<F, T>) site.getTarget().invokeExact();
            register(from, to, factory);
        } catch (Throwable e) {
            if (PortEnvironment.isDeveloper()) {
                throw new IllegalStateException(e);
            }
            PortLib.LOGGER.error("Failed to register Event Wrapper for from={}, to={}", from, to, e);
        }
    }

    @Diff
    public static <F extends Event, T extends PortEvent<?>> void register(Class<T> to) {
        try {
            Constructor<?>[] ctors = to.getDeclaredConstructors();
            for (Constructor<?> ctor : ctors) {
                Class<?>[] params = ctor.getParameterTypes();
                if (params.length == 1 && Event.class.isAssignableFrom(params[0])) {
                    @SuppressWarnings("unchecked")
                    Class<F> from = (Class<F>) params[0];
                    register(from, to);
                    return;
                }
            }
            throw new IllegalArgumentException("No suitable constructor in " + to + " with single parameter of Event subtype");
        } catch (Throwable e) {
            if (PortEnvironment.isDeveloper()) {
                throw new IllegalStateException(e);
            }
            PortLib.LOGGER.error("Failed to register Event Wrapper for to={}", to, e);
        }
    }

    @Diff
    public static void register() {
        Class<?> caller = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).getCallerClass();
        if (caller == null) {
            throw new IllegalStateException("Unable to determine caller class");
        }
        if (!PortEvent.class.isAssignableFrom(caller)) {
            throw new IllegalArgumentException(String.format("Cannot register non-PortEvent class: %s register() must be called from a static block of a PortEvent subclass.", caller.getName()));
        }
        @SuppressWarnings("unchecked")
        Class<? extends PortEvent<?>> eventClass = (Class<? extends PortEvent<?>>) caller;
        register(eventClass);
    }

    @SuppressWarnings("unchecked")
    static <F extends Event, T extends PortEvent<?>> void wrapEvent(PortEventPriority priority, boolean receiveCancelled, Class<F> from, Consumer<F> consumer) {
        if (PortEvent.class.isAssignableFrom(from)) {
            Class<F> rawFrom = (Class<F>) rawGetter.get(from);
            if (rawFrom == null) {
                try {
                    Class.forName(from.getName(), true, from.getClassLoader()); // cinit
                    rawFrom = (Class<F>) rawGetter.get(from);
                } catch (Exception ignored) {}
            }
            if (rawFrom == null) {
                PortLib.LOGGER.warn("Failed to find wrapped class for {}", from);
            } else {
                Function<F, T> wrapper = (Function<F, T>) wrappers.get(rawFrom, from);
                if (wrapper == null) {
                    PortLib.LOGGER.warn("Failed to find wrapper function for {}", rawFrom);
                } else {
                    PortBus bus = IModBusEvent.class.isAssignableFrom(rawFrom) ? PortBus.MOD : PortBus.GAME;
                    Predicate<F> predicate = (Predicate<F>) predicates.get(rawFrom, from);
                    bus.unwrap(PortEnvironment.getCallerModId()).addListener(priority.unwrap(), receiveCancelled, rawFrom, raw -> {
                        if (predicate == null || predicate.test(raw)) {
                            consumer.accept((F) wrapper.apply(raw));
                        }
                    });
                }
            }
        } else {
            PortBus bus = IModBusEvent.class.isAssignableFrom(from) ? PortBus.MOD : PortBus.GAME;
            bus.unwrap(PortEnvironment.getCallerModId()).addListener(priority.unwrap(), receiveCancelled, from, consumer);
        }
    }

    @Diff
    public static void fireChunkSent(ServerPlayer entity, LevelChunk chunk, ServerLevel level) {
        PortEventHandler.postEvent(new PortChunkWatchEvent.Sent(entity, chunk, level));
    }
}
