package me.lauriichan.songsofsyx.mixin.modloader;

import java.util.Optional;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectLists;
import me.lauriichan.songsofsyx.mixin.api.IModDescription.Dependency;
import me.lauriichan.songsofsyx.mixin.api.IModTransformer.ITransformableMod;
import me.lauriichan.songsofsyx.mixin.modloader.util.DependencyParser;

final class TransformableMod implements ITransformableMod {

    private final MixinMod mod;
    private final ObjectList<Dependency> unmodifiableDependencies, dependencies;

    private String modId;

    public TransformableMod(MixinMod mod) {
        this.mod = mod;
        this.modId = mod.description().id();
        this.dependencies = new ObjectArrayList<>(mod.description().dependencies());
        this.unmodifiableDependencies = ObjectLists.unmodifiable(dependencies);
    }
    
    boolean isDirty() {
        return isModIdDirty() || isModDependenciesDirty();
    }

    private boolean isModIdDirty() {
        return !modId.equals(mod.description().id());
    }

    private boolean isModDependenciesDirty() {
        if (mod.description().dependencies().size() != dependencies.size()) {
            return false;
        }
        return mod.description().dependencies().stream().sorted().toList().equals(dependencies.stream().sorted().toList());
    }

    @Override
    public String modId() {
        return modId;
    }

    @Override
    public void modId(String modId) {
        if (modId == null || modId.isBlank()) {
            throw new IllegalArgumentException("Mod id can not be null or empty");
        }
        if (!DependencyParser.ID_PATTERN.test(modId = modId.toLowerCase())) {
            throw new IllegalArgumentException("Mod id '%s' is invalid, it has to comply with the pattern [a-z0-9_.]+".formatted(modId));
        }
        this.modId = modId;
    }

    @Override
    public ObjectList<Dependency> dependencies() {
        return unmodifiableDependencies;
    }

    @Override
    public Optional<Dependency> findDependency(String dependencyId) {
        String depId = fixId(dependencyId);
        if (depId == null) {
            return Optional.empty();
        }
        return dependencies.stream().filter(dep -> dep.id().equals(dependencyId)).findFirst();
    }

    @Override
    public void addDependency(String dependencyId, String version, boolean required) {
        Dependency dependency = DependencyParser.parseDependency(dependencyId, version, required);
        if (dependencies.stream().anyMatch(dep -> dep.id().equals(dependency.id()))) {
            throw new IllegalArgumentException("Duplicated dependency '%s'".formatted(dependency.id()));
        }
        dependencies.add(dependency);
    }

    @Override
    public void removeDependency(String dependencyId) {
        String depId = fixId(dependencyId);
        if (depId == null) {
            return;
        }
        dependencies.removeIf(dep -> dep.id().equals(depId));
    }

    private String fixId(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        id = id.toLowerCase();
        if (DependencyParser.ID_PATTERN.test(id)) {
            return id;
        }
        return null;
    }

}
