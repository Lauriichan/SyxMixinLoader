package me.lauriichan.songsofsyx.mixin.modloader;

import java.nio.file.Path;

public class ModDiscoveryException extends ModRuntimeException {

    private static final long serialVersionUID = -466602109949725614L;

    public ModDiscoveryException(String modId, Path directory, String message) {
        super(generate(modId, directory, message));
    }

    public ModDiscoveryException(String modId, Path directory, String message, Throwable cause) {
        super(generate(modId, directory, message), cause);
    }
    
}
