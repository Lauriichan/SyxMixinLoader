package me.lauriichan.songsofsyx.mixin.modloader;

public class ModLoadException extends ModRuntimeException {

    private static final long serialVersionUID = -466602109949725614L;

    public ModLoadException(ModClassLoader loader, String message) {
        super(generate(loader.mod().getId(), loader.mod().mod().directory(), message));
    }

    public ModLoadException(ModClassLoader loader, String message, Throwable cause) {
        super(generate(loader.mod().getId(), loader.mod().mod().directory(), message), cause);
    }

}
