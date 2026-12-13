package me.lauriichan.songsofsyx.mixin.builtin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import me.lauriichan.songsofsyx.mixin.api.ModManager;
import me.lauriichan.songsofsyx.mixin.modloader.ModManagerImpl;
import snake2d.PreLoader;

@Mixin(value = PreLoader.class)
public class PreLoaderMixin {

    @Inject(method = "load(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V", at = @At("TAIL"))
    private static void onLoad(CallbackInfo info) {
        ((ModManagerImpl) ModManager.get()).fullyLoad();
    }

}
