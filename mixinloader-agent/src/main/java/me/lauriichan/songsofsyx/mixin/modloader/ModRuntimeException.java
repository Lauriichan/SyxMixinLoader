package me.lauriichan.songsofsyx.mixin.modloader;

import java.nio.file.Path;

public class ModRuntimeException extends RuntimeException {

    private static final long serialVersionUID = -3605882556962076090L;
    
    protected static String generate(String modId, Path directory, String message) {
        return "Failed to load mod '%s' at '%s': %s".formatted(modId, directory, message);
    }

    public ModRuntimeException(String message) {
        super(message);
    }

    public ModRuntimeException(String message, Throwable cause) {
        super(message, cause);
    }

}
