package me.lauriichan.songsofsyx.mixin.builtin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import snake2d.util.process.Proccesser;

@Mixin(Proccesser.class)
public abstract class ProccesserMixin {

    @Redirect(method = "exec(Ljava/lang/Class;[Ljava/lang/String;[Ljava/lang/String;[Ljava/lang/String;Lsnake2d/util/sets/KeyMap;)Ljava/lang/Process;", at = @At(value = "INVOKE", target = "Ljava/lang/System;getProperty(Ljava/lang/String;)Ljava/lang/String;"))
    private static String getPropertyProxy(String property) {
        if (property.equals("java.class.path")) {
            property = "mixinloader.game.classpath";
        }
        return System.getProperty(property);
    }

}
