package com.peapod.gravitylib.moddatapackloader;

import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class DataStorage {
    public record Settings(double gravity, boolean zeroGravityControl) {
        public static final Settings DEFAULT = new Settings(1, false);
    }
    private static volatile Map<ResourceLocation, Settings> server = Map.of(), client = Map.of();
    private DataStorage() {}
    public static Settings get(Level level) {
        return (level.isClientSide ? client : server).getOrDefault(level.dimension().location(), Settings.DEFAULT);
    }
    public static Map<ResourceLocation, Settings> server() { return server; }
    public static void replaceServer(Map<ResourceLocation, Settings> data) { server = Map.copyOf(data); }
    public static void replaceClient(Map<ResourceLocation, Settings> data) { client = Map.copyOf(data); }
}
