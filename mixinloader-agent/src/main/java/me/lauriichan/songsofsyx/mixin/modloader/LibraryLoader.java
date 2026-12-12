package me.lauriichan.songsofsyx.mixin.modloader;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Enumeration;
import java.util.Objects;

import me.lauriichan.songsofsyx.mixin.api.ILibraryLoader;

final class LibraryLoader extends URLClassLoader implements ILibraryLoader {

    private final ModClassLoader loader;

    LibraryLoader(ModClassLoader modLoader) {
        super(new URL[0], modLoader.getParent());
        this.loader = modLoader;
    }

    @Override
    public ModClassLoader modLoader() {
        return loader;
    }

    @Override
    public final void addToClasspath(URL url) {
        addURL(url);
    }

    final Class<?> loadInternal(String name, boolean withoutSystem, boolean resolve) throws ClassNotFoundException {
        if (withoutSystem) {
            synchronized (getClassLoadingLock(name)) {
                Class<?> tmp = findLoadedClass(name);
                if (tmp == null) {
                    tmp = findClass(name);
                }
                if (resolve) {
                    resolveClass(tmp);
                }
                return tmp;
            }
        }
        return super.loadClass(name, resolve);
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        try {
            return super.loadClass(name, resolve);
        } catch (ClassNotFoundException _ignore) {}
        return loader.loadClass0(name, false, resolve, true, false);
    }
    
    @Override
    public URL getResource(String name) {
        return findResource(name);
    }
    
    @Override
    public Enumeration<URL> getResources(String name) throws IOException {
        return findResources(name);
    }
    
    @Override
    public URL findResource(String name) {
        Objects.requireNonNull(name);
        if (name.endsWith(".class")) {
            return super.findResource(name);
        }
        return loader.getResource(name);
    }
    
    @Override
    public Enumeration<URL> findResources(String name) throws IOException {
        Objects.requireNonNull(name);
        if (name.endsWith(".class")) {
            return super.findResources(name);
        }
        return loader.getResources(name);
    }
    
    URL findLibraryResource(String name) {
        return super.findResource(name);
    }
    
    Enumeration<URL> findLibraryResources(String name) throws IOException {
        return super.findResources(name);
    }

}
