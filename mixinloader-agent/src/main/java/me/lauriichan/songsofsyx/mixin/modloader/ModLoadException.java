package me.lauriichan.songsofsyx.mixin.modloader;

import me.lauriichan.songsofsyx.mixin.api.IModLoader;

public class ModLoadException extends ModRuntimeException {

    private static final long serialVersionUID = -466602109949725614L;

    public ModLoadException(IModLoader loader, String message) {
        super(generate(loader.mod().description().name(), loader.mod().directory(), message));
    }

    public ModLoadException(IModLoader loader, String message, Throwable cause) {
        super(generate(loader.mod().description().name(), loader.mod().directory(), message), cause);
    }

}
