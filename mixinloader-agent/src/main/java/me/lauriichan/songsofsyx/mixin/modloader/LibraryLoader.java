package me.lauriichan.songsofsyx.mixin.modloader;

import java.net.URL;
import java.net.URLClassLoader;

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

    final Class<?> loadInternal(String name, boolean resolve) throws ClassNotFoundException {
        return super.loadClass(name, resolve);
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        try {
            return super.loadClass(name, resolve);
        } catch (ClassNotFoundException _ignore) {}
        return loader.loadClass0(name, resolve, true, false);
    }

}
