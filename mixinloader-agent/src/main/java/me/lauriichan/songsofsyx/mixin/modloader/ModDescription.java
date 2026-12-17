package me.lauriichan.songsofsyx.mixin.modloader;

import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.ibm.icu.text.Transliterator;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectLists;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import it.unimi.dsi.fastutil.objects.ObjectSets;
import me.lauriichan.songsofsyx.mixin.agent.ModFinder;
import me.lauriichan.songsofsyx.mixin.api.IModDescription;
import me.lauriichan.songsofsyx.mixin.modloader.util.DependencyParser;

final class ModDescription implements IModDescription {

    public static class ModDescriptionException extends ModRuntimeException {

        private static final long serialVersionUID = 4693745933534202618L;

        public ModDescriptionException(final ModFinder.Mod mod, final String message) {
            super(generate(mod.info().name(), mod.directory(), message));
        }

        public ModDescriptionException(final ModFinder.Mod mod, final String message, final Throwable cause) {
            super(generate(mod.info().name(), mod.directory(), message), cause);
        }

    }

    private static final Transliterator TRANSLITERATOR = Transliterator.getInstance("Any-Latin; Latin-ASCII");

    private final String id, name, author;

    private final Version version;
    private ObjectSet<String> dependencyIds;
    private ObjectList<Dependency> dependencies;

    ModDescription(ModFinder.Mod info) {
        this.name = info.info().name();
        this.author = info.info().author();
        this.id = formatNameToId(author + '.' + name);
        this.version = parseVersion(info, info.info().version());
        this.dependencies = ObjectLists.emptyList();
        this.dependencyIds = ObjectSets.emptySet();
    }

    ModDescription(ModFinder.Mod info, JsonObject object) {
        this.name = info.info().name();
        this.author = stringOfSupplied("author", object, () -> info.info().author());
        this.id = expectNonEmpty(info, stringOfSupplied("id", object, () -> formatNameToId(author + '.' + name)), "Mod id can not be null or empty")
            .toLowerCase();
        if (!DependencyParser.ID_PATTERN.test(id)) {
            throw new ModDescriptionException(info, "Mod id '%s' is invalid, it has to comply with the pattern [a-z0-9_.]+".formatted(id));
        }
        this.version = parseVersion(info,
            expectNonEmpty(info, stringOfSupplied("version", object, () -> info.info().version()), "Mod version can not be null or empty"));

        ObjectList<Dependency> dependencies = ObjectLists.emptyList();
        JsonArray dependencyElements = object.getAsJsonArray("dependencies");
        if (dependencyElements != null && dependencyElements.size() != 0) {
            dependencies = new ObjectArrayList<>(dependencyElements.size());
            for (JsonElement dependencyElem : dependencyElements) {
                if (!dependencyElem.isJsonObject()) {
                    continue;
                }
                JsonObject dependencyJson = dependencyElem.getAsJsonObject();
                String dependencyId = expectNonEmpty(info, stringOf("id", dependencyJson, null), "Dependency id can not be null or empty")
                    .toLowerCase();
                String version = stringOf("version", dependencyJson, "*");
                boolean required = boolOf("required", dependencyJson, true);
                try {
                    Dependency dependency = DependencyParser.parseDependency(dependencyId, version, required);
                    if (dependencies.stream().anyMatch(dep -> dep.id().equals(dependency.id()))) {
                        throw new ModDescriptionException(info, "Duplicated dependency '%s'".formatted(dependency.id()));
                    }
                    dependencies.add(dependency);
                } catch (IllegalArgumentException iae) {
                    throw new ModDescriptionException(info, "Invalid dependency version", iae);
                }
            }
            if (dependencies.isEmpty()) {
                dependencies = ObjectLists.emptyList();
            } else {
                ((ObjectArrayList<Dependency>) dependencies).trim();
                dependencies = ObjectLists.unmodifiable(dependencies);
            }
        }
        this.dependencies = dependencies;
        this.dependencyIds = dependencies.isEmpty() ? ObjectSets.emptySet()
            : ObjectSets.unmodifiable(
                dependencies.stream().map(Dependency::id).collect(ObjectOpenHashSet.toSetWithExpectedSize(dependencies.size())));
    }

    private ModDescription(ModDescription original, String modId, ObjectList<Dependency> dependencies) {
        this.id = modId;
        this.name = original.name;
        this.author = original.author;
        this.dependencies = ObjectLists.unmodifiable(new ObjectArrayList<>(dependencies));
        this.dependencyIds = ObjectSets
            .unmodifiable(dependencies.stream().map(Dependency::id).collect(ObjectOpenHashSet.toSetWithExpectedSize(dependencies.size())));
        this.version = original.version;
    }

    ModDescription modified(String modId, ObjectList<Dependency> dependencies) {
        return new ModDescription(this, modId, dependencies);
    }

    private String expectNonEmpty(ModFinder.Mod mod, String value, String message) {
        if (value == null || value.isBlank() || value.equals("???")) {
            throw new ModDescriptionException(mod, message);
        }
        return value;
    }

    private boolean boolOf(String key, JsonObject object, boolean fallback) {
        if (!object.has(key)) {
            return fallback;
        }
        JsonElement element = object.get(key);
        if (element.isJsonPrimitive()) {
            return element.getAsBoolean();
        }
        return fallback;
    }

    private String stringOf(String key, JsonObject object, String fallback) {
        if (!object.has(key)) {
            return fallback;
        }
        JsonElement element = object.get(key);
        if (element.isJsonNull() || element.isJsonObject()) {
            return fallback;
        }
        if (element.isJsonPrimitive()) {
            return element.getAsString();
        }
        String value;
        if (element.isJsonPrimitive()) {
            value = element.getAsString();
        } else {
            value = StreamSupport.stream(element.getAsJsonArray().spliterator(), false).filter(JsonElement::isJsonPrimitive)
                .map(JsonElement::getAsString).collect(Collectors.joining(", "));
        }
        if (value.equals("???") || value.isBlank()) {
            return fallback;
        }
        return value;
    }

    private String stringOfSupplied(String key, JsonObject object, Supplier<String> fallback) {
        String value = stringOf(key, object, null);
        if (value == null) {
            return fallback.get();
        }
        return value;
    }

    public String id() {
        return id;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public String author() {
        return author;
    }

    @Override
    public Version version() {
        return version;
    }

    @Override
    public ObjectList<Dependency> dependencies() {
        return dependencies;
    }

    @Override
    public Optional<Dependency> dependency(String id) {
        return dependencies.stream().filter(dep -> dep.id().equals(id)).findFirst();
    }

    @Override
    public boolean dependsOn(String dependencyId) {
        return dependencyIds.contains(dependencyId);
    }

    private static String formatNameToId(String name) {
        StringBuilder builder = new StringBuilder();
        name = TRANSLITERATOR.transliterate(name);
        char ch;
        for (int i = 0; i < name.length(); i++) {
            ch = name.charAt(i);
            if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9') || ch == '_' || ch == '.') {
                builder.append(ch);
                continue;
            }
            if (ch >= 'A' && ch <= 'Z') {
                builder.append(Character.toLowerCase(ch));
                continue;
            }
            if (ch == ',') {
                builder.append("_and_");
                if (i + 1 < name.length() && name.charAt(i + 1) == ' ') {
                    i++;
                }
                continue;
            }
            if (ch == '&') {
                builder.append("_and_");
                if (i + 1 < name.length() && name.charAt(i + 1) == '&') {
                    i++;
                }
                continue;
            }
            if (Character.isWhitespace(ch)) {
                builder.append('_');
                if (ch == ' ' && i + 3 < name.length() && name.charAt(i + 1) == '&' && name.charAt(i + 2) == '&' && name.charAt(i + 3) == ' ') {
                    builder.append("and_");
                    i += 3;
                } else if (ch == ' ' && i + 2 < name.length() && name.charAt(i + 1) == '&' && name.charAt(i + 3) == ' ') {
                    builder.append("and_");
                    i += 2;
                }
                continue;
            }
        }
        if (builder.charAt(0) == '.') {
            return builder.substring(1);
        }
        return builder.toString();
    }

    private static Version parseVersion(ModFinder.Mod mod, String version) {
        final String[] parts = version.split("\\.");
        int major = parseVersionComponent(mod, "major", parts[0]), minor = -1, patch = -1;
        if (parts.length >= 2) {
            minor = parseVersionComponent(mod, "minor", parts[1]);
            if (parts.length >= 3) {
                patch = parseVersionComponent(mod, "patch", parts[2]);
            }
        }
        return new Version(major, minor, patch);
    }

    private static int parseVersionComponent(ModFinder.Mod mod, String name, String component) {
        try {
            final int value = Integer.parseInt(fixComponent(component));
            if (value < 0) {
                throw new ModDescriptionException(mod, "Invalid " + name + " version component '" + value + "', must be zero or positive.");
            }
            return value;
        } catch (final NumberFormatException nfe) {
            throw new ModDescriptionException(mod, "Failed to parse " + name + " version component: '" + component + "'", nfe);
        }
    }

    private static String fixComponent(String component) {
        int start, i;
        for (i = 0; i < component.length(); i++) {
            if (!Character.isAlphabetic(component.charAt(i))) {
                break;
            }
        }
        start = i;
        for (i = start; i < component.length(); i++) {
            if (!Character.isDigit(component.charAt(i))) {
                break;
            }
        }
        if (i == component.length()) {
            if (start == 0) {
                return component;
            }
            return component.substring(start);
        }
        return component.substring(start, i);
    }

}
