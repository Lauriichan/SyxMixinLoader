package me.lauriichan.songsofsyx.mixin.api;

import java.util.stream.Stream;

import org.spongepowered.asm.logging.ILogger;

public abstract class ModManager {

    private static ModManager modManager;

    public static ModManager get() {
        return modManager;
    }

    public ModManager() {
        if (modManager != null) {
            throw new UnsupportedOperationException();
        }
        modManager = this;
    }

    /**
     * Gets a logger by name
     * 
     * @param  name the name of the logger
     * 
     * @return      the logger
     */
    public abstract ILogger getLogger(String name);

    public boolean isModIdActive(String modId) {
        return mods().anyMatch(mod -> mod.name().equals(modId));
    }

    public boolean isModNameActive(String modName) {
        return mods().anyMatch(mod -> mod.name().equals(modName));
    }

    public boolean isAnyModActive(String modIdOrName) {
        return mods().anyMatch(mod -> mod.id().equals(modIdOrName) || mod.name().equals(modIdOrName));
    }

    public IMod findModById(String modId) {
        return mods().filter(mod -> mod.id().equals(modId)).findFirst().orElse(null);
    }

    public IMod findModByName(String modName) {
        return mods().filter(mod -> mod.name().equals(modName)).findFirst().orElse(null);
    }

    public IMod findModByAny(String modIdOrName) {
        return mods().filter(mod -> mod.id().equals(modIdOrName) || mod.name().equals(modIdOrName)).findFirst().orElse(null);
    }

    /**
     * Gets all mods
     * 
     * @return a stream of mods
     */
    public abstract Stream<? extends IMod> mods();

}
