package me.lauriichan.songsofsyx.mixin.modloader;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.instrument.Instrumentation;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.spongepowered.asm.logging.ILogger;
import org.spongepowered.asm.mixin.Mixins;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectLists;
import me.lauriichan.songsofsyx.mixin.agent.JsonEditor;
import me.lauriichan.songsofsyx.mixin.agent.MixinService;
import me.lauriichan.songsofsyx.mixin.agent.ModFinder;
import me.lauriichan.songsofsyx.mixin.api.IClassTransformer;
import me.lauriichan.songsofsyx.mixin.api.IMixinActivator;
import me.lauriichan.songsofsyx.mixin.api.IMixinAgentAccess;
import me.lauriichan.songsofsyx.mixin.api.IMod;
import me.lauriichan.songsofsyx.mixin.api.IModLoader;
import me.lauriichan.songsofsyx.mixin.api.ModManager;
import me.lauriichan.songsofsyx.mixin.api.ModManifestAttributes;
import net.fabricmc.accesswidener.AccessWidenerReader;
import net.fabricmc.accesswidener.AccessWidenerReader.AccessType;

public final class ModManagerImpl extends ModManager {

    @FunctionalInterface
    public static interface IScriptInfoConsumer {

        void accept(String fileName, IModLoader loader);

    }

    private final ILogger logger;
    private final MixinService service;

    private final ObjectList<MixinMod> mods;
    private final ObjectList<ModClassLoader> loaders;

    private final GameClassLoader gameLoader;

    private final AtomicBoolean fullyLoaded = new AtomicBoolean(false);

    public ModManagerImpl(List<ModFinder.ModResult> results, MixinService service, Instrumentation instrumentation) {
        this.service = service;
        this.gameLoader = new GameClassLoader(this, ClassLoader.getSystemClassLoader());
        Consumer<String> mixinConfigRegistrar = service.initModManger(this, gameLoader);
        this.logger = service.getLogger("ModManager");
        Mixins.addConfiguration("mixins.mixinagent.json", MixinAgentSource.SOURCE);
        service.accessWidener().visitClass("init/MainProcess", AccessType.ACCESSIBLE, false);
        ObjectArrayList<MixinMod> mods = new ObjectArrayList<>();
        ObjectArrayList<ModClassLoader> loaders = new ObjectArrayList<>();
        logger.info("Loading mods...");
        IMixinAgentAccess agentAccess = new MixinAgentAccess(service, instrumentation);
        AccessWidenerReader accessWidenerReader = new AccessWidenerReader(service.accessWidener());
        for (ModFinder.ModResult result : results) {
            if (result.mod() == null) {
                logger.error("Failed to discover mod", result.error());
                continue;
            }
            ModClassLoader modLoader = ModClassLoader.create(this, service, result.mod(), gameLoader);
            AtomicInteger configCount = new AtomicInteger(0), transformerCount = new AtomicInteger(0),
                accessWidenerCount = new AtomicInteger(0), activatorCount = new AtomicInteger(0);
            modLoader.jars().forEach((jar) -> {
                for (String config : jar.getAttributeList(ModManifestAttributes.MIXIN_CONFIGS)) {
                    try {
                        Mixins.addConfiguration(config, modLoader.mod());
                        mixinConfigRegistrar.accept(config);
                        configCount.incrementAndGet();
                        modLoader.logger().debug("Loaded mixin config '%s'".formatted(config));
                    } catch (Throwable thrw) {
                        modLoader.logger().error("Failed to initialize add mixin config '%s'".formatted(config), thrw);
                    }
                }
                for (String transformer : jar.getAttributeList(ModManifestAttributes.MIXIN_CLASS_TRANSFORMERS)) {
                    try {
                        loadTransformer(modLoader, transformer);
                        transformerCount.incrementAndGet();
                        modLoader.logger().debug("Loaded transformer '%s'".formatted(transformer));
                    } catch (Throwable thrw) {
                        modLoader.logger().error("Failed to initialize class transformer '%s'".formatted(transformer), thrw);
                    }
                }
                for (String accessWidener : jar.getAttributeList(ModManifestAttributes.MIXIN_ACCESS_WIDENERS)) {
                    try (InputStream stream = modLoader.getResourceAsStream(accessWidener)) {
                        if (stream == null) {
                            modLoader.logger()
                                .error("Failed to add access widener '%s' as it doesn't exist in the jars".formatted(accessWidener));
                            continue;
                        }
                        accessWidenerReader.read(new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)));
                        accessWidenerCount.incrementAndGet();
                        modLoader.logger().debug("Loaded access widener '%s'".formatted(accessWidener));
                    } catch (Throwable thrw) {
                        modLoader.logger().error("Failed to add access widener '%s'".formatted(accessWidener), thrw);
                    }
                }
                String activatorClassPath = jar.getAttribute(ModManifestAttributes.MIXIN_ACTIVATOR);
                if (!activatorClassPath.isEmpty()) {
                    try {
                        loadActivator(modLoader, activatorClassPath, agentAccess);
                        activatorCount.incrementAndGet();
                        modLoader.logger().debug("Loaded mixin activator '%s'".formatted(activatorClassPath));
                    } catch (Throwable thrw) {
                        modLoader.logger().error("Failed to run mixin activator '%s'".formatted(activatorClassPath), thrw);
                    }
                }
            });
            JsonEditor editor = modLoader.mod().mod().info().editor();
            editor.getList("MIXIN_CONFIGS").ifPresent(configs -> {
                for (String config : configs) {
                    try {
                        Mixins.addConfiguration(config, modLoader.mod());
                        mixinConfigRegistrar.accept(config);
                        configCount.incrementAndGet();
                        modLoader.logger().debug("Loaded mixin config '%s'".formatted(config));
                    } catch (Throwable thrw) {
                        modLoader.logger().error("Failed to initialize add mixin config '%s'".formatted(config), thrw);
                    }
                }
            });
            editor.getList("MIXIN_CLASS_TRANSFORMERS").ifPresent(transformers -> {
                for (String transformer : transformers) {
                    try {
                        loadTransformer(modLoader, transformer);
                        transformerCount.incrementAndGet();
                        modLoader.logger().debug("Loaded transformer '%s'".formatted(transformer));
                    } catch (Throwable thrw) {
                        modLoader.logger().error("Failed to initialize class transformer '%s'".formatted(transformer), thrw);
                    }
                }
            });
            editor.getList("MIXIN_ACCESS_WIDENERS").ifPresent(accessWideners -> {
                for (String accessWidener : accessWideners) {
                    try (InputStream stream = modLoader.getResourceAsStream(accessWidener)) {
                        if (stream == null) {
                            modLoader.logger()
                                .error("Failed to add access widener '%s' as it doesn't exist in the jars".formatted(accessWidener));
                            continue;
                        }
                        accessWidenerReader.read(new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)));
                        accessWidenerCount.incrementAndGet();
                        modLoader.logger().debug("Loaded access widener '%s'".formatted(accessWidener));
                    } catch (Throwable thrw) {
                        modLoader.logger().error("Failed to add access widener '%s'".formatted(accessWidener), thrw);
                    }
                }
            });
            editor.getString("MIXIN_ACTIVATOR").ifPresent(classPath -> {
                if (!classPath.isEmpty()) {
                    try {
                        loadActivator(modLoader, classPath, agentAccess);
                        activatorCount.incrementAndGet();
                        modLoader.logger().debug("Loaded mixin activator '%s'".formatted(classPath));
                    } catch (Throwable thrw) {
                        modLoader.logger().error("Failed to run mixin activator '%s'".formatted(classPath), thrw);
                    }
                }
            });
            modLoader.logger().info("Registered %s mixin config(s), %s class transformer(s), %s access widener(s) and %s mixin activator(s)"
                .formatted(configCount, transformerCount, accessWidenerCount, activatorCount));
            mods.add(modLoader.mod());
            loaders.add(modLoader);
        }
        logger.info("Loaded %s out of %s mod(s)".formatted(mods.size(), results.size()));
        mods.trim();
        loaders.trim();
        this.mods = ObjectLists.unmodifiable(mods);
        this.loaders = ObjectLists.unmodifiable(loaders);
    }

    private void loadActivator(ModClassLoader loader, String classPath, IMixinAgentAccess agentAccess) throws Throwable {
        Class<?> clazz = loader.loadClass(classPath);
        if (!IMixinActivator.class.isAssignableFrom(clazz)) {
            throw new IllegalStateException("Class '%s' is not of type IMixinActivator".formatted(classPath));
        }
        IMixinActivator.class.cast(clazz.getDeclaredConstructor().newInstance()).load(loader.mod(), loader.libraryLoader(), agentAccess);
    }

    private void loadTransformer(ModClassLoader loader, String classPath) throws Throwable {
        Class<?> clazz = loader.loadClass(classPath);
        if (!IClassTransformer.class.isAssignableFrom(clazz)) {
            throw new IllegalStateException("Class '%s' is not of type IClassTransformer".formatted(classPath));
        }
        service.registerTransformer(IClassTransformer.class.cast(clazz.getDeclaredConstructor().newInstance()));
    }

    public GameClassLoader gameLoader() {
        return gameLoader;
    }

    public void fullyLoad() {
        if (!fullyLoaded.compareAndSet(false, true)) {
            return;
        }
        for (ModClassLoader loader : loaders) {
            loader.fullyLoad();
        }
    }

    public boolean isFullyLoaded() {
        return fullyLoaded.get();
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

    public static record ModResource(IMod mod, InputStream stream) {}

    public void provideModInfoForScripts(IScriptInfoConsumer consumer) {
        loaders.stream().flatMap(loader -> loader.jars().map(jar -> Map.entry(loader, jar)))
            .forEach(entry -> consumer.accept(entry.getValue().cleanFileName(), entry.getKey()));
    }

    public InputStream findResource(String name) {
        if (loaders == null) {
            return null;
        }
        InputStream stream;
        for (final ModClassLoader loader : loaders) {
            stream = loader.getResourceAsStream(name);
            if (stream != null) {
                return stream;
            }
        }
        return null;
    }

    public ModResource findModResource(String name) {
        if (loaders == null) {
            return null;
        }
        InputStream stream;
        for (final ModClassLoader loader : loaders) {
            stream = loader.getResourceAsStream(name);
            if (stream != null) {
                return new ModResource(loader.mod(), stream);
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
                return loader.loadClass0(name, false, resolve, false,
                    true /* TODO: Needs a depends on check otherwise libraries are not isolated */);
            } catch (final ClassNotFoundException _ignore) {
            }
        }
        return null;
    }

    final Class<?> loadClassByNameForGame(String name, boolean resolve) {
        for (final ModClassLoader loader : loaders) {
            try {
                return loader.loadClass0(name, true, resolve, false,
                    true /* TODO: Needs a depends on check otherwise libraries are not isolated */);
            } catch (final ClassNotFoundException _ignore) {
            }
        }
        return null;
    }

}
