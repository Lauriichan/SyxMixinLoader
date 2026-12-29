package me.lauriichan.songsofsyx.mixin.api;

public final class ModManifestAttributes {

    private ModManifestAttributes() {
        throw new UnsupportedOperationException();
    }

    public static final String MIXIN_ACTIVATOR = "MixinActivator";
    public static final String MIXIN_MOD_TRANSFORMER = "MixinModTransformer";
    public static final String MIXIN_CONFIGS = "MixinConfigs";
    public static final String MIXIN_CLASS_TRANSFORMERS = "MixinClassTransformers";
    public static final String MIXIN_ACCESS_WIDENERS = "MixinAccessWideners";
    public static final String INITIALIZE_CLASSES_ON_LOAD = "InitializeClassesOnLoad";

}
