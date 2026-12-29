package me.lauriichan.songsofsyx.mixin.builtin;

import java.lang.reflect.Modifier;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.gen.Invoker;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import me.lauriichan.songsofsyx.mixin.api.ModManager;
import me.lauriichan.songsofsyx.mixin.modloader.ModLoadException;
import me.lauriichan.songsofsyx.mixin.modloader.ModManagerImpl;
import script.SCRIPT;
import script.ScriptLoad;
import snake2d.util.sets.ArrayList;
import snake2d.util.sets.KeyMap;
import snake2d.util.sets.LIST;

@Mixin(value = ScriptLoad.class)
public abstract class ScriptLoadMixin {

    private static final KeyMap<ArrayList<ScriptLoad>> cache = new KeyMap<>();
    private static LIST<ScriptLoad> loaded;

    @Invoker
    private static ScriptLoad newScriptLoad(SCRIPT script, String className, String fileName) {
        throw new UnsupportedOperationException();
    }

    @Overwrite
    public static LIST<ScriptLoad> get(String script) {
        if (loaded == null) {
            getAll();
        }
        return cache.get(script);
    }

    @Overwrite
    public static LIST<ScriptLoad> getAll() {
        if (loaded == null) {
            ModManagerImpl impl = (ModManagerImpl) ModManager.get();
            if (!impl.isFullyLoaded()) {
                // TODO: THIS INITIALIZATION STEP HAS TO GO
                //       IT IS SUPER UNNECESSARY
                impl.fullyLoad();
            }
            ObjectArrayList<ScriptLoad> allLoadedScripts = new ObjectArrayList<>();
            impl.provideModInfoForScripts((fileName, loader) -> {
                ObjectArrayList<ScriptLoad> loadedScripts = new ObjectArrayList<>();
                @SuppressWarnings("deprecation")
                List<Class<? extends SCRIPT>> classes = loader.discover(fileName, SCRIPT.class);
                for (Class<? extends SCRIPT> clazz : classes) {
                    if (Modifier.isAbstract(clazz.getModifiers())) {
                        continue;
                    }
                    try {
                        ScriptLoad script = newScriptLoad(clazz.getDeclaredConstructor().newInstance(), clazz.getName(), fileName);
                        loadedScripts.add(script);
                        allLoadedScripts.add(script);
                    } catch (IllegalAccessException e) {
                        throw new ModLoadException(loader, clazz.getName()
                            + " could not be created. The probable cause would be a non-public constructor, or constructor parameters");
                    } catch (Exception e) {
                        throw new ModLoadException(loader, "to qoute 'some weirdness with loading scripts.'", e);
                    }
                }
                loader.logger()
                    .info("Loaded %s script(s) from jar '%s' of mod '%s'".formatted(loadedScripts.size(), fileName, loader.mod().description().name()));
                cache.put(fileName, new ArrayList<>(loadedScripts.toArray(ScriptLoad[]::new)));
            });
            impl.logger().info("Loaded a total of %s script(s) from %s mod jar(s)".formatted(allLoadedScripts.size(), cache.size()));
            loaded = new ArrayList<>(allLoadedScripts.toArray(ScriptLoad[]::new));
        }
        return loaded;
    }

}
