package me.lauriichan.songsofsyx.mixin.modloader;

import java.nio.file.Path;

import org.spongepowered.asm.mixin.extensibility.IMixinConfigSource;

import me.lauriichan.songsofsyx.mixin.agent.ModFinder;
import me.lauriichan.songsofsyx.mixin.api.IMod;

final class MixinMod implements IMixinConfigSource, IMod {

    private final ModFinder.Mod mod;
    private final ModClassLoader loader;

    public MixinMod(ModFinder.Mod info, ModClassLoader loader) {
        this.mod = info;
        this.loader = loader;
    }

    ModFinder.Mod mod() {
        return mod;
    }

    @Override
    public String getId() {
        return mod.id();
    }

    @Override
    public String getDescription() {
        return mod.info().description();
    }

    @Override
    public String id() {
        return mod.id();
    }

    @Override
    public String name() {
        return mod.info().name();
    }

    @Override
    public String description() {
        return mod.info().description();
    }

    @Override
    public String version() {
        return mod.info().version();
    }

    @Override
    public String author() {
        return mod.info().author();
    }

    @Override
    public String info() {
        return mod.info().info();
    }

    @Override
    public int targetedGameVersion() {
        return mod.info().targetedGameVersion();
    }

    @Override
    public int textureCacheSize() {
        return mod.info().textureCacheSize();
    }

    @Override
    public Path directory() {
        return mod.directory();
    }

    @Override
    public Path versionDirectory() {
        return mod.versionDirectory();
    }

    @Override
    public ModClassLoader loader() {
        return loader;
    }

}
