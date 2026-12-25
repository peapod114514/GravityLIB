package com.peapod.gravitylib.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** A single command argument containing one or more comma-separated dimension IDs. */
public final class DimensionListArgument implements ArgumentType<List<ResourceLocation>> {
    private static final SimpleCommandExceptionType INVALID = new SimpleCommandExceptionType(
        Component.literal("Expected dimension IDs separated by commas without spaces"));

    @Override public List<ResourceLocation> parse(StringReader reader) throws CommandSyntaxException {
        List<ResourceLocation> result = new ArrayList<>();
        do {
            int start = reader.getCursor();
            while (reader.canRead() && reader.peek() != ' ' && reader.peek() != ',') reader.skip();
            String token = reader.getString().substring(start, reader.getCursor());
            ResourceLocation id = token.isEmpty() ? null : ResourceLocation.tryParse(token.toLowerCase(Locale.ROOT));
            if (id == null) {
                reader.setCursor(start);
                throw INVALID.createWithContext(reader);
            }
            result.add(id);
            if (!reader.canRead() || reader.peek() != ',') return List.copyOf(result);
            reader.skip();
        } while (true);
    }

    @Override public Collection<String> getExamples() {
        return List.of("minecraft:overworld", "minecraft:overworld,minecraft:the_nether");
    }

    public static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggest(
        com.mojang.brigadier.context.CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        String remaining = builder.getRemaining();
        if (remaining.indexOf(' ') >= 0) return builder.buildFuture();
        var ids = context.getSource().getServer().levelKeys().stream().map(key -> key.location());
        return SharedSuggestionProvider.suggestResource(ids, builder.createOffset(builder.getStart() + remaining.lastIndexOf(',') + 1));
    }
}
