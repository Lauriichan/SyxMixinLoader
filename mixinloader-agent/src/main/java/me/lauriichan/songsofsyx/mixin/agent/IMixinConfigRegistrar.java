package me.lauriichan.songsofsyx.mixin.agent;

public interface IMixinConfigRegistrar {
    
    void addConfig(String configPath);
    
    void end();

}
