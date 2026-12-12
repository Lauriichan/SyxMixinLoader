package me.lauriichan.songsofsyx.mixin.builtin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.sugar.Local;

import me.lauriichan.songsofsyx.mixin.api.ModManager;
import util.error.ErrorHandler;

@Mixin(ErrorHandler.class)
public abstract class ErrorHandlerMixin {
    
    @Inject(method = "error(Ljava/lang/Throwable;ILjava/lang/String;Ljava/lang/String;Ljava/lang/String;)V", at = @At(
        value = "INVOKE",
        target = "Lsnake2d/util/process/Processor;exec(Ljava/lang/Class;[Ljava/lang/String;[Ljava/lang/String;[Ljava/lang/String;)Ljava/lang/Process;",
        shift = Shift.BEFORE
    ))
    private void changeArgs(CallbackInfo info, @Local(argsOnly = true) Throwable exception, @Local(name = "args") String[] args) {
        System.err.println(exception.getClass().getName());
        if (exception instanceof ReflectiveOperationException) {
            args[1] = "lauriichan@playuniverse.org";
            if (ModManager.get().isModNameActive("GameAccessWidener")) {
                args[3] = "Looks like the mixinloader might have caused an oopsie!\nTry to install GameAccessWidener, that should help with mod compatibility.";
            } else {
                args[3] = "Looks like the mixinloader might have caused an oopsie!\n" + exception.getMessage();
            }
        }
    }

}
