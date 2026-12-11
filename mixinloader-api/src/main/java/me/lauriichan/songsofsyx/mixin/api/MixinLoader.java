package me.lauriichan.songsofsyx.mixin.api;

public abstract class MixinLoader {

    private static MixinLoader loader;

    public static MixinLoader get() {
        return loader;
    }

    public MixinLoader() {
        if (loader != null) {
            throw new UnsupportedOperationException();
        }
        loader = this;
    }

    public abstract boolean isMixinModActive(String name);

    public abstract boolean isModActive(String name);

}
