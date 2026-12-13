package me.lauriichan.songsofsyx.mixin.builtin;

import java.io.PrintWriter;
import java.io.StringWriter;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.sugar.Local;

import it.unimi.dsi.fastutil.objects.ObjectArraySet;
import me.lauriichan.songsofsyx.mixin.api.IMod;
import me.lauriichan.songsofsyx.mixin.api.IModLoader;
import me.lauriichan.songsofsyx.mixin.api.ModManager;
import util.error.ErrorHandler;

@Mixin(ErrorHandler.class)
public abstract class ErrorHandlerMixin {

    @Inject(method = "error(Ljava/lang/Throwable;ILjava/lang/String;Ljava/lang/String;Ljava/lang/String;)V", at = @At(value = "INVOKE", target = "Lsnake2d/util/process/Proccesser;exec(Ljava/lang/Class;[Ljava/lang/String;[Ljava/lang/String;[Ljava/lang/String;)Ljava/lang/Process;", shift = Shift.BEFORE))
    private void changeArgs(CallbackInfo info, @Local(argsOnly = true) Throwable exception, @Local(name = "args") String[] args) {
        if (exception != null && exception.getCause() instanceof Error target) {
            args[1] = args[4];
            args[4] = "https://github.com/Lauriichan/SyxMixinLoader/issues";
            StringWriter message = new StringWriter();
            message.append("Looks like the mixinloader might have caused an oopsie!\n");
            if (!ModManager.get().isModNameActive("GameAccessWidener")) {
                message.append("Try to install GameAccessWidener, that should help with mod compatibility.\n");
            }
            ObjectArraySet<IMod> mods = possibleCausers(target);
            if (!mods.isEmpty()) {
                message.append("Mods contained within error:\n");
                for (IMod cause : mods) {
                    message.append("- ").append(cause.name()).append(" (").append(cause.version()).append(") by ").append(cause.author()).append('\n');
                }
            }
            message.append('\n');
            try (PrintWriter writer = new PrintWriter(message)) {
                target.printStackTrace(writer);
            }
            args[3] = message.toString();
        }
    }
    
    private static ObjectArraySet<IMod> possibleCausers(Throwable throwable) {
        var trace = throwable.getStackTrace();
        ObjectArraySet<IMod> mods = new ObjectArraySet<>();
        for (int i = 0; i < trace.length; i++) {
            try {
                Class<?> cls = Class.forName(trace[i].getClassName());
                if (cls.getClassLoader() instanceof IModLoader loader) {
                    mods.add(loader.mod());
                }
            } catch (ClassNotFoundException _ignore) {}
        }
        return mods;
    }

}
