package me.lauriichan.songsofsyx.mixin.api;

import java.lang.instrument.Instrumentation;
import java.util.jar.JarFile;

public interface IMixinInstrumentation extends Instrumentation {
    
    @Override
    default void appendToBootstrapClassLoaderSearch(JarFile jarfile) {
        throw new UnsupportedOperationException("MixinLoader restriction");
    }
    
    @Override
    default void appendToSystemClassLoaderSearch(JarFile jarfile) {
        throw new UnsupportedOperationException("MixinLoader restriction");
    }

}
