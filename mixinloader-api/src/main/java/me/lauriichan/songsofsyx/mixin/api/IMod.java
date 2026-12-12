package me.lauriichan.songsofsyx.mixin.api;

import java.nio.file.Path;
import java.util.stream.Stream;

/**
 * Represents a loaded mod
 */
public interface IMod {

    String id();

    String name();

    String description();

    String version();

    String author();

    String info();

    int targetedGameVersion();

    int textureCacheSize();

    Path directory();

    Path versionDirectory();

    IModLoader loader();
    
    default Stream<? extends IModJar> jars() {
        return loader().jars();
    }

}
