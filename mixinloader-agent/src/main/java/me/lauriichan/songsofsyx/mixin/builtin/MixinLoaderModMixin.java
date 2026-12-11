package me.lauriichan.songsofsyx.mixin.builtin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(targets = "me.lauriichan.songsofsyx.mixin.mod.MixinLoaderMod")
public abstract class MixinLoaderModMixin {

    @Overwrite
    public static boolean isAgentInstalled() {
        return true;
    }

}
