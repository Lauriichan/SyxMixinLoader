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
     * @param libraryLoader the library loader of the mod
     * @param agentAccess   the access to the mixin agent
     */
    void load(IMod mod, ILibraryLoader libraryLoader, IMixinAgentAccess agentAccess);

}
