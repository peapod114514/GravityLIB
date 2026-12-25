package com.peapod.gravitylib.command;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.peapod.gravitylib.moddatapackloader.DataStorage;
import com.peapod.gravitylib.moddatapackloader.GravityLoader;
import com.peapod.gravitylib.network.GravityNetwork;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.ArgumentTypeInfos;
import net.minecraft.commands.synchronization.SingletonArgumentInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BaseCommandBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.io.IOException;
import java.nio.file.Files;
import java.util.*;

public final class GravityCommands {
    private static final DeferredRegister<ArgumentTypeInfo<?, ?>> ARGUMENTS =
        DeferredRegister.create(Registries.COMMAND_ARGUMENT_TYPE, "g_lib");
    static {
        ARGUMENTS.register("dimension_list", () -> ArgumentTypeInfos.registerByClass(
            DimensionListArgument.class, SingletonArgumentInfo.contextFree(DimensionListArgument::new)));
    }
    public static void registerArgumentTypes(IEventBus bus) { ARGUMENTS.register(bus); }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("g_lib")
            .requires(s -> s.hasPermission(3) || s.hasPermission(2) && s.source instanceof BaseCommandBlock)
            .then(Commands.literal("set").then(Commands.argument("dimensions", new DimensionListArgument())
                .suggests(DimensionListArgument::suggest)
                .then(Commands.literal("gravity").then(Commands.argument("value", DoubleArgumentType.doubleArg(0))
                    .executes(ctx -> set(ctx, true, DoubleArgumentType.getDouble(ctx, "value"), false))))
                .then(Commands.literal("zero_gravity_control").then(Commands.argument("enabled", BoolArgumentType.bool())
                    .executes(ctx -> set(ctx, false, 0, BoolArgumentType.getBool(ctx, "enabled")))))))
            .then(Commands.literal("reset").then(Commands.argument("dimensions", new DimensionListArgument())
                .suggests(DimensionListArgument::suggest).executes(GravityCommands::reset)))
            .then(Commands.literal("allreset").executes(GravityCommands::allReset))
            .then(Commands.literal("reload").executes(ctx -> { reload(ctx.getSource()); return 1; })));
    }
    private static CommandSyntaxException error(String msg) { return new SimpleCommandExceptionType(Component.literal(msg)).create(); }
    private static Set<ResourceLocation> dimensions(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Set<ResourceLocation> ids = new LinkedHashSet<>();
        var keys = ctx.getSource().getServer().levelKeys();
        for (Object value : ctx.getArgument("dimensions", List.class)) {
            ResourceLocation id = (ResourceLocation) value;
            if (keys.stream().noneMatch(k -> k.location().equals(id))) throw error("Unknown dimension: " + id);
            ids.add(id);
        }
        return ids;
    }
    private static int set(CommandContext<CommandSourceStack> ctx, boolean gravity, double g, boolean zero) throws CommandSyntaxException {
        var source = ctx.getSource(); var server = source.getServer();
        if (gravity && !Double.isFinite(g)) throw error("Gravity must be a finite non-negative number");
        var ids = dimensions(ctx);
        try {
            for (ResourceLocation id : ids) {
                var old = DataStorage.server().getOrDefault(id, DataStorage.Settings.DEFAULT);
                GravityLoader.save(server, id, new DataStorage.Settings(gravity ? g : old.gravity(), gravity ? old.zeroGravityControl() : zero));
            }
        } catch (IOException ex) { reload(source); throw error("Could not save gravity settings: " + ex.getMessage()); }
        reload(source);
        for (ResourceLocation id : ids) {
            var settings = DataStorage.server().getOrDefault(id, DataStorage.Settings.DEFAULT);
            source.sendSuccess(() -> gravity ? Component.translatable("g.lib.command.set.gravity", id.toString(), settings.gravity()) :
                Component.translatable("g.lib.command.set.zero", id.toString(), Component.translatable(settings.zeroGravityControl() ? "g.lib.command.enabled" : "g.lib.command.disabled")), false);
        }
        return ids.size();
    }
    private static int reset(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        var source = ctx.getSource(); var server = source.getServer();
        var ids = dimensions(ctx);
        try { for (var id : ids) Files.deleteIfExists(GravityLoader.overrideFile(server, id)); }
        catch (IOException e) { reload(source); throw error("Could not reset gravity: " + e.getMessage()); }
        reload(source);
        for (var id : ids) source.sendSuccess(() -> Component.translatable("g.lib.command.reset", id.toString()), false);
        return ids.size();
    }
    private static int allReset(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        var source = ctx.getSource(); var folder = GravityLoader.overrides(source.getServer());
        try {
            if (Files.isDirectory(folder)) try (var files = Files.list(folder)) {
                for (var path : files.filter(Files::isRegularFile).filter(p -> GravityLoader.isCommandFile(p.getFileName().toString())).toList()) Files.deleteIfExists(path);
            }
        } catch (IOException e) { reload(source); throw error("Could not reset gravity: " + e.getMessage()); }
        reload(source);
        source.sendSuccess(() -> Component.translatable("g.lib.command.all.reset"), false);
        return 1;
    }
    private static void reload(CommandSourceStack source) {
        source.sendSuccess(() -> Component.translatable("g.lib.command.reload"), false);
        GravityLoader.reload(source.getServer()); GravityNetwork.syncAll(source.getServer());
        source.sendSuccess(() -> Component.translatable("g.lib.command.done"), false);
    }
}
