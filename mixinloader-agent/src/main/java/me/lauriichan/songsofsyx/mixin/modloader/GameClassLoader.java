package me.lauriichan.songsofsyx.mixin.modloader;

import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

final class GameClassLoader extends URLClassLoader {

    private static URL[] loadGameURLs() {
        ObjectArrayList<URL> urls = new ObjectArrayList<>();
        String[] paths = System.getProperty("mixinloader.game.classpath", "").split(System.getProperty("path.separator"));
        for (String path : paths) {
            if (path.isBlank()) {
                continue;
            }
            try {
                urls.add(Path.of(path).toUri().toURL());
            } catch (MalformedURLException e) {
                throw new IllegalStateException("Failed to get game classpath", e);
            }
        }
        return urls.toArray(URL[]::new);
    }
    
    private final ModManagerImpl modManager;

    public GameClassLoader(ModManagerImpl modManager, ClassLoader parent) {
        super(loadGameURLs(), parent);
        this.modManager = modManager;
    }
    
    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        try {
            return super.findClass(name);
        } catch(ClassNotFoundException exception) {}
        return modManager.loadClassByNameForGame(name, false);
    }

}
