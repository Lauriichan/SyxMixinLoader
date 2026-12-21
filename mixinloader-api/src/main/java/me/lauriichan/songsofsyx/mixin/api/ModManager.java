package me.lauriichan.songsofsyx.mixin.api;

import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.spongepowered.asm.logging.ILogger;

import me.lauriichan.songsofsyx.mixin.api.annotation.Mod.SearchMode;

public abstract class ModManager {
    
    private static final BiPredicate<String, IMod> SEARCH_ID = (id, mod) -> mod.description().id().equals(id);
    private static final BiPredicate<String, IMod> SEARCH_LOAD_ID = (id, mod) -> mod.gameInfo().loadId().equals(id);
    private static final BiPredicate<String, IMod> SEARCH_NAME = (id, mod) -> mod.description().name().equals(id);
    private static final BiPredicate<String, IMod> SEARCH_ANY = SEARCH_ID.or(SEARCH_LOAD_ID).or(SEARCH_NAME);
    
    @SuppressWarnings("unchecked")
    private static final BiPredicate<String, IMod>[] SEARCH_MODES = new BiPredicate[] {
        SEARCH_ANY,
        SEARCH_ID,
        SEARCH_LOAD_ID,
        SEARCH_NAME
    };
    
    private static record ModPredicate(String id, BiPredicate<String, IMod> predicate) implements Predicate<IMod> {
        
        @Override
        public boolean test(IMod mod) {
            return predicate.test(id, mod);
        }
        
    }
    
    private static Predicate<IMod> searchPredicate(String id, SearchMode mode) {
        if (mode == null) {
            return searchPredicate(id, SearchMode.ID);
        }
        return new ModPredicate(id, SEARCH_MODES[mode.ordinal()]);
    }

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
    
    public abstract ClassLoader gameLoader();
    
    public abstract IModDescription.Version gameVersion();

    public boolean isModActive(String modId) {
        return isModActive(modId, SearchMode.ID);
    }

    public boolean isModActive(String modId, SearchMode searchMode) {
        return mods().anyMatch(searchPredicate(modId, searchMode));
    }
    
    public Optional<? extends IMod> findMod(String modId) {
        return findMod(modId, SearchMode.ID);
    }
    
    public Optional<? extends IMod> findMod(String modId, SearchMode searchMode) {
        return mods().filter(searchPredicate(modId, searchMode)).findFirst();
    }

    /**
     * Gets all mods
     * 
     * @return a stream of mods
     */
    public abstract Stream<? extends IMod> mods();

}
