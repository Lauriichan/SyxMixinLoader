package me.lauriichan.songsofsyx.mixin.builtin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.MixinEnvironment.Phase;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import me.lauriichan.songsofsyx.mixin.agent.MixinService;
import me.lauriichan.songsofsyx.mixin.api.ModManager;
import me.lauriichan.songsofsyx.mixin.modloader.ModManagerImpl;
import snake2d.CORE;
import snake2d.CORE_STATE.Constructor;
import snake2d.util.misc.ERROR_HANDLER;

@Mixin(value = CORE.class)
public abstract class COREMixin {

    @Inject(method = "init(Lsnake2d/util/misc/ERROR_HANDLER;)V", at = @At(value = "HEAD"))
    private static void onInitHead(ERROR_HANDLER error, CallbackInfo info) {
        ((ModManagerImpl) ModManager.get()).fullyLoad();
    }

    @Inject(method = "init(Lsnake2d/util/misc/ERROR_HANDLER;)V", at = @At(value = "TAIL"))
    private static void onInitTail(ERROR_HANDLER error, CallbackInfo info) {
        MixinService.gotoPhase(Phase.INIT);
    }

    @Inject(method = "start(Lsnake2d/CORE_STATE$Constructor;)V", at = @At(value = "HEAD"))
    private static void onInit(Constructor state, CallbackInfo info) {
        MixinService.gotoPhase(Phase.DEFAULT);
    }

}
