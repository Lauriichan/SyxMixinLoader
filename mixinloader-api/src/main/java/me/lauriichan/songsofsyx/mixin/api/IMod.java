package me.lauriichan.songsofsyx.mixin.api;

import java.nio.file.Path;
import java.util.stream.Stream;

/**
 * Represents a loaded mod
 */
public interface IMod {
    
    IModGameInfo gameInfo();
    
    IModDescription description();

    Path directory();

    Path versionDirectory();

    IModLoader loader();
    
    default boolean dependsOn(String id) {
        return description().dependsOn(id);
    }
    
    default boolean dependsOn(IMod mod) {
        return description().dependsOn(mod);
    }
    
    default Stream<? extends IModJar> jars() {
        return loader().jars();
    }

}
