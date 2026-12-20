package me.lauriichan.songsofsyx.mixin.api;

import me.lauriichan.songsofsyx.mixin.api.IModDescription.Version;

public interface IModGameInfo {
    
    String loadId();
    
    String description();
    
    String info();
    
    Version targetedGameVersion();
    
    int textureCacheSize();

}
