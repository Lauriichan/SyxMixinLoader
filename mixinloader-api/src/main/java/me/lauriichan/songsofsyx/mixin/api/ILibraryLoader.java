package me.lauriichan.songsofsyx.mixin.api;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.spongepowered.asm.logging.ILogger;

import it.unimi.dsi.fastutil.objects.ObjectArraySet;
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet;

/**
 * Allows for loading of other jars as mod libraries
 */
public interface ILibraryLoader {

    /**
     * Gets the mod loader associated with this library loader
     * 
     * @return the mod loader
     */
    IModLoader modLoader();

    /**
     * Adds a url to the classpath
     * 
     * @apiNote     Adding a jar file url will allow you to load classes from said
     *                  jar
     * 
     * @param   url the url to load
     */
    void addToClasspath(URL url);

    /**
     * Adds all jars it finds at the provided path
     * 
     * @param  rootPath the path to check for jars
     * 
     * @return          the amount of jars which were found and added to the
     *                      classpath
     */
    default int addJarsToClasspath(Path rootPath) {
        ObjectLinkedOpenHashSet<Path> toResolve = new ObjectLinkedOpenHashSet<>();
        ObjectArraySet<Path> resolved = new ObjectArraySet<>();
        toResolve.add(rootPath);
        int countAdded = 0;
        Path current;
        ILogger logger = modLoader().logger();
        while (!toResolve.isEmpty()) {
            current = toResolve.removeFirst();
            if (Files.isDirectory(current)) {
                if (resolved.contains(current)) {
                    continue;
                }
                try (Stream<Path> paths = Files.list(current)) {
                    paths.forEach(toResolve::add);
                } catch (IOException exp) {
                    logger.warn("Failed to list all files of directory '%s' while adding jars to classpath".formatted(current), exp);
                }
                continue;
            }
            if (!current.getFileName().toString().endsWith(".jar")) {
                continue;
            }
            try {
                addToClasspath(current.toUri().toURL());
                countAdded++;
            } catch (MalformedURLException exp) {
                logger.warn("Failed to get url of jar file '%s'".formatted(current), exp);
                continue;
            }
        }
        return countAdded;
    }

}
