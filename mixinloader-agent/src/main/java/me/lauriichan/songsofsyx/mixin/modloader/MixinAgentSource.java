package me.lauriichan.songsofsyx.mixin.modloader;

import org.spongepowered.asm.mixin.extensibility.IMixinConfigSource;

final class MixinAgentSource implements IMixinConfigSource {

    @Override
    public String getId() {
        return "MixinAgent";
    }

    @Override
    public String getDescription() {
        return "Mixins for the mixin environment to work";
    }

}
