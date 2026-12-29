package me.lauriichan.songsofsyx.mixin.mod;

import me.lauriichan.songsofsyx.mixin.api.ModManager;
import me.lauriichan.songsofsyx.mixin.api.annotation.InitializeOnLoad;

@InitializeOnLoad
final class MixinModBootstrap {

    static {
        try {
            ModManager.get();
            System.out.println("[MixinLoader] Agent found, checking for updates...");
            MixinModAgentLoader.updateAgent();
        } catch (NoClassDefFoundError _ignore) {
            System.out.println("[MixinLoader] Agent did not load, installing agent...");
            MixinModAgentLoader.installAgent();
        }

    }

    private MixinModBootstrap() {
        throw new UnsupportedOperationException();
    }

}
