package me.lauriichan.songsofsyx.mixin.modloader;

import me.lauriichan.songsofsyx.mixin.api.ModManager;

public class GameStarter {

    public static void main(String[] args) throws Throwable {
        ClassLoader classLoader = ((ModManagerImpl) ModManager.get()).gameLoader();
        Thread.currentThread().setContextClassLoader(classLoader);
        Class.forName("init.MainProcess", true, classLoader).getMethod("main", String[].class).invoke(null, (Object) args);
    }

}
