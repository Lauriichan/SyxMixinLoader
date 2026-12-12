package me.lauriichan.songsofsyx.mixin.builtin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;

import util.error.ErrorHandler;

@Mixin(ErrorHandler.class)
public abstract class ErrorHandlerMixin {
    
    @Inject(method = "error(Ljava/lang/Throwable;ILjava/lang/String;Ljava/lang/String;Ljava/lang/String;)V", at = @At(
        value = "INVOKE",
        target = "Lsnake2d/util/process/Processor;exec(Ljava/lang/Class;[Ljava/lang/String;[Ljava/lang/String;[Ljava/lang/String;)Ljava/lang/Process;",
        shift = Shift.BEFORE
    ))
    private void changeArgs() {
        
    }

}
