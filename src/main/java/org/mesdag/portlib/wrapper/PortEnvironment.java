package org.mesdag.portlib.wrapper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ClientRegistryLayer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.RegistryLayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.LoadingModList;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.mesdag.portlib.PortLib;

public enum PortEnvironment {
    CLIENT,
    DEDICATED_SERVER;

    public boolean isDedicatedServer() {
        return this == DEDICATED_SERVER;
    }

    public boolean isClient() {
        return this == CLIENT;
    }

    public Dist unwrap() {
        return this == CLIENT ? Dist.CLIENT : Dist.DEDICATED_SERVER;
    }

    public static PortEnvironment wrap(Dist dist) {
        return dist == Dist.CLIENT ? CLIENT : DEDICATED_SERVER;
    }

    public static boolean isPhysicalClient() {
        return FMLEnvironment.dist.isClient();
    }

    /// @return 单人模式中为false；客户端连接服务端时，客户端为true，服务端为false
    /// @apiNote 你应该在逻辑服务端启动后调用这个方法，且仅适用于在逻辑服务端调用
    public static boolean isLogicalClient() {
        return isPhysicalClient() && ServerLifecycleHooks.getCurrentServer() == null;
    }

    public static boolean isPhysicalServer() {
        return FMLEnvironment.dist.isDedicatedServer();
    }

    /// @return 逻辑客户端为false, 逻辑服务端为true
    /// @apiNote 你应该在逻辑服务端启动后调用这个方法
    public static boolean isLogicalServer() {
        if (isPhysicalServer()) return true;
        return ServerLifecycleHooks.getCurrentServer() != null && ServerLifecycleHooks.getCurrentServer().isSameThread();
    }

    public static boolean isDeveloper() {
        return !FMLEnvironment.production;
    }

    public static RegistryAccess registryAccess() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null && isPhysicalClient()) {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            return connection == null ? ClientRegistryLayer.STATIC_ACCESS : connection.registryAccess();
        }
        return server == null ? RegistryLayer.STATIC_ACCESS : server.registryAccess();
    }

    /// 可于游戏加载早期阶段判断
    public static boolean isModLoaded(String modid) {
        return LoadingModList.get().getModFileById(modid) != null;
    }

    @SuppressWarnings("removal")
    public static String getCallerModId() {
        try {
            return ModLoadingContext.get().getContainer().getModId();
        } catch (Exception e) {
            return PortLib.MODID;
        }
    }
}
