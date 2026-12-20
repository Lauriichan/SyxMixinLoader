package me.lauriichan.songsofsyx.mixin.modloader;

import java.nio.file.Path;

import org.spongepowered.asm.mixin.extensibility.IMixinConfigSource;

import it.unimi.dsi.fastutil.objects.ObjectList;
import me.lauriichan.songsofsyx.mixin.agent.ModFinder;
import me.lauriichan.songsofsyx.mixin.agent.ModFinder.GameVersion;
import me.lauriichan.songsofsyx.mixin.api.IMod;
import me.lauriichan.songsofsyx.mixin.api.IModDescription.Version;
import me.lauriichan.songsofsyx.mixin.api.IModDescription.Dependency;
import me.lauriichan.songsofsyx.mixin.api.IModGameInfo;

final class MixinMod implements IMixinConfigSource, IMod {
    
    static record GameInfo(ModFinder.Mod mod, Version targetedGameVersion) implements IModGameInfo {

        private static Version fromGameVersion(GameVersion version) {
            return new Version(version.major(), version.minor(), version.patch());
        }
        
        public GameInfo(ModFinder.Mod mod) {
            this(mod, fromGameVersion(mod.info().targetedGameVersion()));
        }
        
        @Override
        public String loadId() {
            return mod.id();
        }

        @Override
        public String description() {
            return mod.info().description();
        }

        @Override
        public String info() {
            return mod.info().info();
        }

        @Override
        public int textureCacheSize() {
            return mod.info().textureCacheSize();
        }
        
    }

    private final ModClassLoader loader;
    
    private final GameInfo gameInfo;
    private ModDescription description;

    MixinMod(ModFinder.Mod info, ModClassLoader loader, ModDescription description) {
        this.loader = loader;
        this.gameInfo = new GameInfo(info);
        this.description = description;
    }

    ModFinder.Mod mod() {
        return gameInfo.mod();
    }

    @Override
    public String getId() {
        return description.id();
    }

    @Override
    public String getDescription() {
        return gameInfo.description();
    }

    @Override
    public GameInfo gameInfo() {
        return gameInfo;
    }

    @Override
    public ModDescription description() {
        return description;
    }

    @Override
    public Path directory() {
        return gameInfo.mod().directory();
    }

    @Override
    public Path versionDirectory() {
        return gameInfo.mod().versionDirectory();
    }

    @Override
    public ModClassLoader loader() {
        return loader;
    }

    final void updateDescription(String modId, ObjectList<Dependency> dependencies) {
        description = description.modified(modId, dependencies);
    }

}
