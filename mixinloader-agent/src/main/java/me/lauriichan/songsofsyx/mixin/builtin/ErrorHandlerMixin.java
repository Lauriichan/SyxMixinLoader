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
        if (exception == null) {
            return;
        }
        // There is usually always a cause
        if (exception.getCause() != null) {
            exception = exception.getCause();
        }
        args[1] = args[4];
        args[4] = "https://github.com/Lauriichan/SyxMixinLoader/issues";
        StringWriter message = new StringWriter();
        if (exception instanceof Error) {
            message.append("MixinLoader is installed! This could be related but doesn't have to be.\n");
        } else {
            message.append("Looks like the MixinLoader might have caused an oopsie for another mod!\n");
        }
        if (!ModManager.get().isModActive("lauriichan.gameaccesswidener")) {
            message.append("Try to install GameAccessWidener, that should help with mod compatibility.\n");
        }
        ObjectArraySet<IMod> mods = possibleCausers(exception);
        if (!mods.isEmpty()) {
            message.append("Mods contained within error:\n");
            for (IMod cause : mods) {
                message.append("- ").append(cause.description().name()).append(" (").append(cause.description().version().toString())
                    .append(") by ").append(cause.description().author()).append('\n');
            }
        }
        message.append('\n');
        try (PrintWriter writer = new PrintWriter(message)) {
            exception.printStackTrace(writer);
        }
        args[3] = message.toString();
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
            } catch (ClassNotFoundException _ignore) {
            }
        }
        return mods;
    }

}
