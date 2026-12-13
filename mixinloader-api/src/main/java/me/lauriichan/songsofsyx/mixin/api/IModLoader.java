package me.lauriichan.songsofsyx.mixin.api;

import java.util.stream.Stream;

import org.spongepowered.asm.logging.ILogger;

import it.unimi.dsi.fastutil.objects.ObjectList;

public interface IModLoader {

    /**
     * Returns the logger for this mod
     * 
     * @return the mod logger
     */
    ILogger logger();
    
    /**
     * Returns the mod this mod loader belongs to
     * 
     * @return the mod
     */
    IMod mod();

    /**
     * Returns the library loader for this mod
     * 
     * @return the library loader
     */
    ILibraryLoader libraryLoader();

    /**
     * Does the same as {@link #discover(Class)} but only for the specified jar file
     * of this loader.
     * 
     * @apiNote          YOU SHOULD NEVER CALL THIS, THIS IS HERE BECAUSE THE GAME
     *                       NEEDS IT. CALL {@link #discover(Class)} INSTEAD!
     * 
     * @param   fileName the jar file name without file extension
     * @param   type     the type of class to discover
     * 
     * @return           a list of classes which do implement the provided type
     */
    @Deprecated
    <T> ObjectList<Class<? extends T>> discover(String fileName, Class<T> type);

    /**
     * Goes through all loaded classes and collects the classes that are a subtype
     * of the provided type.
     * 
     * @param  type the type of class to discover
     * 
     * @return      a list of classes which do implement the provided type
     */
    <T> ObjectList<Class<? extends T>> discover(Class<T> type);

    /**
     * Gets all mod jars associated to this mod loader
     * 
     * @return the jars associated with this mod loader
     */
    Stream<? extends IModJar> jars();

}
