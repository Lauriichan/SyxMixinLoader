package me.lauriichan.songsofsyx.mixin.api;

import java.io.File;
import java.net.URL;
import java.util.jar.Manifest;

/**
 * Represents a jar file related to a mod
 */
public interface IModJar {
    
    File file();
    
    URL url();
    
    Manifest manifest();
    
    String cleanFileName();

}
