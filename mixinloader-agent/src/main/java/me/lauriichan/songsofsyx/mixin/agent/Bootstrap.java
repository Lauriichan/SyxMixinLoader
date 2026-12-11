package me.lauriichan.songsofsyx.mixin.agent;

import org.spongepowered.asm.service.IMixinServiceBootstrap;

public final class Bootstrap implements IMixinServiceBootstrap {

    @Override
    public String getName() {
        return "Bootstrap";
    }

    @Override
    public String getServiceClassName() {
        return Bootstrap.class.getName();
    }

    @Override
    public void bootstrap() {}

}
