package me.lauriichan.songsofsyx.mixinloader.compat;

import java.util.List;

public final class CompatConstant {

    public static final String ID = "lauriichan.mixinloadercompat";

    public static final String MODSDK_ID = "4rg0n.mod_sdk_v0";

    public static final List<String> COMPAT_IDS = List.of(MODSDK_ID);

    private CompatConstant() {
        throw new UnsupportedOperationException();
    }

}
