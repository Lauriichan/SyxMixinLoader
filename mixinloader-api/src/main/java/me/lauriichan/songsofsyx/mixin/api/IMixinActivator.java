package me.lauriichan.songsofsyx.mixin.api;

/**
 * Allows a mod to run code before the game runs
 * 
 * @apiNote There can only be one activator per jar
 */
public interface IMixinActivator {

    /**
     * Called while mod loading
     * 
     * @param mod           the mod owning the activator
     * @param jar           the mod jar the activator is in
     * @param libraryLoader the library loader of the mod
     */
    void load(IMod mod, IModJar jar, ILibraryLoader libraryLoader);

}
