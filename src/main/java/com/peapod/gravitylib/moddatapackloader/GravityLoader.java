package com.peapod.gravitylib.moddatapackloader;

import com.google.gson.*;
import com.google.gson.internal.Streams;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;
import java.util.zip.ZipFile;

public final class GravityLoader {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Set<String> FIELDS = Set.of("dimension", "gravity", "zero_gravity_control");
    private record FileData(String namespace, String name, String source, String text) {}
    private GravityLoader() {}

    public static Path world(MinecraftServer server) { return server.getWorldPath(LevelResource.ROOT); }
    public static Path overrides(MinecraftServer server) { return world(server).resolve("serverconfig/g_lib"); }
    public static boolean isCommandFile(String name) {
        return name.matches("[a-z0-9_.-]+%3a(?:[a-z0-9_.-]|%2f)+\\.json");
    }
    private static void migrateCommands(MinecraftServer server) {
        Path legacy = world(server).resolve("serverconfig/gravitylib");
        if (!Files.isDirectory(legacy)) return;
        try (Stream<Path> entries = Files.list(legacy)) {
            Files.createDirectories(overrides(server));
            for (Path from : entries.filter(Files::isRegularFile).toList()) {
                String name = from.getFileName().toString();
                if (!isCommandFile(name)) continue;
                Path to = overrides(server).resolve(name);
                try {
                    if (Files.exists(to)) {
                        Path backup = Files.createTempFile(legacy, name + "-", ".bak");
                        Files.move(from, backup, StandardCopyOption.REPLACE_EXISTING);
                        LOG.warn("Keeping existing {}; old copy backed up to {}", to, backup);
                    } else {
                        Files.move(from, to);
                    }
                } catch (IOException error) {
                    LOG.error("Could not migrate {} to {}", from, to, error);
                }
            }
        } catch (IOException error) { LOG.error("Could not migrate {}", legacy, error); }
    }
    public static void reload(MinecraftServer server) {
        Map<ResourceLocation, DataStorage.Settings> data = new HashMap<>();
        List<FileData> files = new ArrayList<>();
        Set<ResourceLocation> dimensions = new HashSet<>();
        server.levelKeys().forEach(key -> dimensions.add(key.location()));
        // Raw file access is intentional: Minecraft's resource locations reject uppercase and non-ASCII names before validation.
        for (var mod : ModList.get().getModFiles()) {
            try { scanData(mod.getFile().findResource("data"), mod.getFile().getFileName(), files); }
            catch (Exception e) { LOG.error("Could not scan built-in gravity data", e); }
        }
        apply(files, data, dimensions);
        files.clear();
        Path packs = world(server).resolve("datapacks");
        if (Files.isDirectory(packs)) {
            try (Stream<Path> entries = Files.list(packs)) {
                for (Path pack : entries.sorted().toList()) {
                    if (Files.isDirectory(pack)) scanData(pack.resolve("data"), pack.toString(), files);
                    else if (pack.toString().toLowerCase(Locale.ROOT).endsWith(".zip")) scanZip(pack, files);
                }
            } catch (IOException e) { LOG.error("Could not scan world gravity packs", e); }
        }
        apply(files, data, dimensions);
        files.clear();
        migrateCommands(server);
        scanFolder(overrides(server), "serverconfig", "serverconfig/g_lib", files);
        List<FileData> commands = new ArrayList<>();
        files.removeIf(file -> {
            if (!isCommandFile(file.name)) return false;
            commands.add(file);
            return true;
        });
        apply(files, data, dimensions);
        apply(commands, data, dimensions);
        DataStorage.replaceServer(data);
        LOG.info("Gravity LIB loaded {} dimension configuration(s)", data.size());
    }
    private static void scanData(Path root, String source, List<FileData> files) {
        if (!Files.isDirectory(root)) return;
        try (Stream<Path> namespaces = Files.list(root)) {
            for (Path ns : namespaces.sorted().toList()) scanFolder(ns.resolve("g_lib"), ns.getFileName().toString(), source, files);
        } catch (IOException e) { LOG.error("Could not scan {}", source, e); }
    }
    private static void scanFolder(Path root, String namespace, String source, List<FileData> files) {
        if (!Files.isDirectory(root)) return;
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path path : walk.filter(Files::isRegularFile).sorted().toList()) {
                String name = root.relativize(path).toString().replace('\\', '/');
                if (!jsonName(name)) continue;
                if (!validName(namespace, name)) continue;
                try { files.add(new FileData(namespace, name, source, Files.readString(path))); }
                catch (IOException e) { LOG.error("Could not read {}", path, e); }
            }
        } catch (IOException e) { LOG.error("Could not scan {}", root, e); }
    }
    private static void scanZip(Path path, List<FileData> files) {
        try (ZipFile zip = new ZipFile(path.toFile())) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                var entry = entries.nextElement();
                String[] parts = entry.getName().split("/", 4);
                if (entry.isDirectory() || parts.length != 4 || !parts[0].equals("data") || !parts[2].equals("g_lib") || !jsonName(parts[3])) continue;
                if (!validName(parts[1], parts[3])) continue;
                try (InputStream in = zip.getInputStream(entry)) {
                    files.add(new FileData(parts[1], parts[3], path.toString(), new String(in.readAllBytes(), StandardCharsets.UTF_8)));
                }
            }
        } catch (IOException e) { LOG.error("Could not scan {}", path, e); }
    }
    private static boolean jsonName(String name) { return name.toLowerCase(Locale.ROOT).endsWith(".json"); }
    private static boolean validName(String namespace, String name) {
        if (name.chars().anyMatch(c -> c > 127)) {
            LOG.error("{}'s {} Error, Name Cannot Is Non-Ascii Characters", namespace, name);
            return false;
        }
        return true;
    }
    private static void apply(List<FileData> files, Map<ResourceLocation, DataStorage.Settings> result, Set<ResourceLocation> dimensions) {
        files.sort(Comparator.comparing((FileData f) -> f.name.substring(f.name.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT))
                .thenComparing(FileData::namespace).thenComparing(FileData::name).thenComparing(FileData::source));
        for (FileData file : files) {
            String prefix = file.namespace.toLowerCase(Locale.ROOT) + "'s " + file.name.toLowerCase(Locale.ROOT) + " Error, ";
            try (JsonReader reader = new JsonReader(new StringReader(file.text))) {
                reader.setLenient(false);
                if (reader.peek() != JsonToken.BEGIN_OBJECT) throw new JsonSyntaxException("Expected object");
                JsonObject obj = new JsonObject();
                reader.beginObject();
                while (reader.hasNext()) {
                    String key = reader.nextName().toLowerCase(Locale.ROOT);
                    if (obj.has(key)) throw new JsonSyntaxException("Duplicate field: " + key);
                    obj.add(key, Streams.parse(reader));
                }
                reader.endObject();
                if (reader.peek() != JsonToken.END_DOCUMENT) throw new JsonSyntaxException("Trailing content");
                Set<String> extra = new TreeSet<>(obj.keySet()); extra.removeAll(FIELDS);
                if (!extra.isEmpty()) {
                    LOG.warn("{}JSON Have Extra Fields, Extra Fields Is {} (strict mode: file skipped)", prefix, extra);
                }
                List<String> missing = new ArrayList<>();
                for (String key : List.of("dimension", "gravity")) if (!obj.has(key)) missing.add(key);
                if (!missing.isEmpty()) { LOG.error("{}Non-Required Fields:{}", prefix, missing); continue; }
                boolean valid = type(obj, "dimension", "String", prefix) & type(obj, "gravity", "Double", prefix);
                if (obj.has("zero_gravity_control")) valid &= type(obj, "zero_gravity_control", "Boolean", prefix);
                if (!valid || !extra.isEmpty()) continue;
                ResourceLocation id = ResourceLocation.tryParse(obj.get("dimension").getAsString().toLowerCase(Locale.ROOT));
                if (id == null || !dimensions.contains(id)) { LOG.error("{}Unknown dimension: {}", prefix, obj.get("dimension")); continue; }
                double g = obj.get("gravity").getAsDouble();
                if (!Double.isFinite(g) || g < 0) {
                    LOG.error("{}JSON Fields Not Compliant,Gravity Must Be Positive Number,But Got {}", prefix, g); continue;
                }
                result.put(id, new DataStorage.Settings(g, obj.has("zero_gravity_control") && obj.get("zero_gravity_control").getAsBoolean()));
            } catch (Exception e) { LOG.error("{}JSON Not Compliant: {}", prefix, e.getMessage()); }
        }
    }
    private static boolean type(JsonObject obj, String key, String expected, String prefix) {
        JsonElement value = obj.get(key);
        boolean ok = value.isJsonPrimitive() && switch (expected) {
            case "String" -> value.getAsJsonPrimitive().isString();
            case "Double" -> value.getAsJsonPrimitive().isNumber();
            case "Boolean" -> value.getAsJsonPrimitive().isBoolean();
            default -> false;
        };
        if (!ok) LOG.error("{}JSON Not Compliant,{} Must Be {},But Got {}", prefix, key, expected, value);
        return ok;
    }
    public static Path overrideFile(MinecraftServer server, ResourceLocation id) {
        // A reversible file name valid on Windows; % is forbidden in resource IDs.
        return overrides(server).resolve(id.toString().replace(":", "%3a").replace("/", "%2f") + ".json");
    }
    public static void save(MinecraftServer server, ResourceLocation id, DataStorage.Settings settings) throws IOException {
        Path path = overrideFile(server, id);
        Files.createDirectories(path.getParent());
        JsonObject json = new JsonObject();
        json.addProperty("dimension", id.toString()); json.addProperty("zero_gravity_control", settings.zeroGravityControl()); json.addProperty("gravity", settings.gravity());
        Path temp = Files.createTempFile(path.getParent(), "gravity-", ".tmp");
        try {
            Files.writeString(temp, GSON.toJson(json));
            try { Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(temp); }
    }
}
