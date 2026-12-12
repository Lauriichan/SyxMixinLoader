package me.lauriichan.songsofsyx.mixin.modloader;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.instrument.Instrumentation;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.spongepowered.asm.logging.ILogger;
import org.spongepowered.asm.mixin.Mixins;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectLists;
import me.lauriichan.songsofsyx.mixin.agent.MixinService;
import me.lauriichan.songsofsyx.mixin.agent.ModFinder;
import me.lauriichan.songsofsyx.mixin.api.IClassTransformer;
import me.lauriichan.songsofsyx.mixin.api.IMixinActivator;
import me.lauriichan.songsofsyx.mixin.api.IModLoader;
import me.lauriichan.songsofsyx.mixin.api.ModManager;
import me.lauriichan.songsofsyx.mixin.api.ModManifestAttributes;
import me.lauriichan.songsofsyx.mixin.modloader.ModClassLoader.JarRecord;
import net.fabricmc.accesswidener.AccessWidenerReader;

public final class ModManagerImpl extends ModManager {

    @FunctionalInterface
    public static interface IScriptInfoConsumer {

        void accept(String fileName, IModLoader loader);

    }

    private final ILogger logger;
    private final MixinService service;

    private final ObjectList<MixinMod> mods;
    private final ObjectList<ModClassLoader> loaders;

    public ModManagerImpl(List<ModFinder.ModResult> results, MixinService service, Instrumentation instrumentation) {
        this.service = service;
        service.initModManger(this);
        this.logger = service.getLogger("ModManager");
        Mixins.addConfiguration("mixins.mixinagent.json", new MixinAgentSource());
        ClassLoader loader = ClassLoader.getSystemClassLoader();
        ObjectArrayList<MixinMod> mods = new ObjectArrayList<>();
        ObjectArrayList<ModClassLoader> loaders = new ObjectArrayList<>();
        logger.info("Loading mods...");
        AccessWidenerReader accessWidenerReader = new AccessWidenerReader(service.accessWidener());
        for (ModFinder.ModResult result : results) {
            if (result.mod() == null) {
                logger.error("Failed to discover mod", result.error());
                continue;
            }
            ModClassLoader modLoader = ModClassLoader.create(this, service, result.mod(), loader);
            modLoader.jars().forEach((jar) -> {
                for (String config : jar.getAttributeList(ModManifestAttributes.MIXIN_CONFIGS)) {
                    try {
                        Mixins.addConfiguration(config, modLoader.mod());
                    } catch (Throwable thrw) {
                        modLoader.logger().error("Failed to initialize add mixin config '%s'".formatted(config), thrw);
                    }
                }
                for (String transformer : jar.getAttributeList(ModManifestAttributes.MIXIN_CLASS_TRANSFORMERS)) {
                    try {
                        loadTransformer(modLoader, transformer, jar);
                    } catch (Throwable thrw) {
                        modLoader.logger().error("Failed to initialize class transformer '%s'".formatted(transformer), thrw);
                    }
                }
                for (String accessWidener : jar.getAttributeList(ModManifestAttributes.MOD_ACCESS_WIDENERS)) {
                    try (InputStream stream = modLoader.getResourceAsStream(accessWidener)) {
                        if (stream == null) {
                            modLoader.logger().error("Failed to add access widener '%s' as it doesn't exist in the jars".formatted(accessWidener));
                            continue;
                        }
                        accessWidenerReader.read(new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)));
                    } catch (Throwable thrw) {
                        modLoader.logger().error("Failed to add access widener '%s'".formatted(accessWidener), thrw);
                    }
                }
                String activatorClassPath = jar.getAttribute(ModManifestAttributes.MIXIN_ACTIVATOR);
                if (!activatorClassPath.isEmpty()) {
                    try {
                        loadActivator(modLoader, activatorClassPath, jar);
                    } catch (Throwable thrw) {
                        modLoader.logger().error("Failed to run mixin activator '%s'".formatted(activatorClassPath), thrw);
                    }
                }
            });
            mods.add(modLoader.mod());
            loaders.add(modLoader);
        }
        logger.info("Loaded %s out of %s mod(s)".formatted(mods.size(), results.size()));
        mods.trim();
        loaders.trim();
        this.mods = ObjectLists.unmodifiable(mods);
        this.loaders = ObjectLists.unmodifiable(loaders);
    }

    private void loadActivator(ModClassLoader loader, String classPath, JarRecord jar) throws Throwable {
        Class<?> clazz = loader.loadClass(classPath);
        if (!IMixinActivator.class.isAssignableFrom(clazz)) {
            throw new IllegalStateException("Class '%s' is not of type IMixinActivator".formatted(classPath));
        }
        IMixinActivator.class.cast(clazz.getDeclaredConstructor().newInstance()).load(loader.mod(), jar, loader.libraryLoader());
    }

    private void loadTransformer(ModClassLoader loader, String classPath, JarRecord jar) throws Throwable {
        Class<?> clazz = loader.loadClass(classPath);
        if (!IClassTransformer.class.isAssignableFrom(clazz)) {
            throw new IllegalStateException("Class '%s' is not of type IClassTransformer".formatted(classPath));
        }
        service.registerTransformer(IClassTransformer.class.cast(clazz.getDeclaredConstructor().newInstance()));
    }

    public ILogger logger() {
        return logger;
    }

    @Override
    public ILogger getLogger(String name) {
        return service.getLogger(name);
    }

    @Override
    public Stream<MixinMod> mods() {
        return mods.stream();
    }

    /*
     * Internals
     */

    public void provideModInfoForScripts(IScriptInfoConsumer consumer) {
        loaders.stream().flatMap(loader -> loader.jars().map(jar -> Map.entry(loader, jar)))
            .forEach(entry -> consumer.accept(entry.getValue().cleanFileName(), entry.getKey()));
    }

    public InputStream findResource(String name) {
        InputStream stream;
        for (final ModClassLoader loader : loaders) {
            stream = loader.getResourceAsStream(name);
            if (stream != null) {
                return stream;
            }
        }
        return null;
    }

    final Class<?> loadClassByName(String name, boolean resolve, ModClassLoader caller) {
        for (final ModClassLoader loader : loaders) {
            if (loader == caller) {
                continue;
            }
            try {
                return loader.loadClass0(name, resolve, false,
                    true /* TODO: Needs a depends on check otherwise libraries are not isolated */);
            } catch (final ClassNotFoundException _ignore) {
            }
        }
        return null;
    }

}
