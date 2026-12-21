package me.lauriichan.songsofsyx.mixin.modloader;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.instrument.Instrumentation;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import org.spongepowered.asm.logging.ILogger;
import org.spongepowered.asm.mixin.Mixins;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectLists;
import me.lauriichan.songsofsyx.mixin.agent.IMixinConfigRegistrar;
import me.lauriichan.songsofsyx.mixin.agent.MixinService;
import me.lauriichan.songsofsyx.mixin.agent.ModFinder;
import me.lauriichan.songsofsyx.mixin.api.IClassTransformer;
import me.lauriichan.songsofsyx.mixin.api.IMixinActivator;
import me.lauriichan.songsofsyx.mixin.api.IMixinAgentAccess;
import me.lauriichan.songsofsyx.mixin.api.IMod;
import me.lauriichan.songsofsyx.mixin.api.IModDescription;
import me.lauriichan.songsofsyx.mixin.api.IModLoader;
import me.lauriichan.songsofsyx.mixin.api.IModTransformer;
import me.lauriichan.songsofsyx.mixin.api.ModManager;
import me.lauriichan.songsofsyx.mixin.api.ModManifestAttributes;
import me.lauriichan.songsofsyx.mixin.api.IModDescription.Version;
import me.lauriichan.songsofsyx.mixin.modloader.util.DependencyGraph;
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
    private final IModDescription.Version gameVersion;

    private final AtomicBoolean fullyLoaded = new AtomicBoolean(false);

    public ModManagerImpl(List<ModFinder.ModResult> results, ModFinder.GameVersion gameVersion, MixinService service, Instrumentation instrumentation) {
        this.service = service;
        this.gameLoader = new GameClassLoader(this, ClassLoader.getSystemClassLoader());
        this.gameVersion = MixinMod.fromGameVersion(gameVersion);
        IMixinConfigRegistrar mixinConfigRegistrar = service.initModManger(this, gameLoader);
        this.logger = service.getLogger("ModManager");
        Mixins.addConfiguration("mixins.mixinagent.json", MixinAgentSource.SOURCE);
        service.accessWidener().visitClass("init/MainProcess", AccessType.ACCESSIBLE, false);
        ObjectArrayList<MixinMod> mods = new ObjectArrayList<>();
        ObjectArrayList<ModClassLoader> loaders = new ObjectArrayList<>();
        logger.info("Loading mods...");
        IMixinAgentAccess agentAccess = new MixinAgentAccess(service, instrumentation);
        AccessWidenerReader accessWidenerReader = new AccessWidenerReader(service.accessWidener());
        ObjectArrayList<IModTransformer> modTransformers = new ObjectArrayList<>();
        for (ModFinder.ModResult result : results) {
            if (result.mod() == null) {
                logger.error("Failed to discover mod", result.error());
                continue;
            }
            ModClassLoader modLoader = ModClassLoader.create(this, service, result.mod(), gameLoader);
            modLoader.jars().forEach((jar) -> {
                String modTransformerClassPath = jar.getAttribute(ModManifestAttributes.MIXIN_MOD_TRANSFORMER);
                if (!modTransformerClassPath.isEmpty()) {
                    try {
                        loadModTransformer(modLoader, modTransformerClassPath, modTransformers);
                        modLoader.logger().debug("Loaded mixin mod transformer '%s'".formatted(modTransformerClassPath));
                    } catch (Throwable thrw) {
                        modLoader.logger().error("Failed to run mixin mod transformer '%s'".formatted(modTransformerClassPath), thrw);
                    }
                }
            });
            mods.add(modLoader.mod());
            loaders.add(modLoader);
        }
        if (!modTransformers.isEmpty()) {
            for (int i = 0; i < mods.size(); i++) {
                MixinMod mod = mods.get(i);
                TransformableMod transformMod = null;
                for (IModTransformer transformer : modTransformers) {
                    if (!transformer.transforms(mod.getId())) {
                        continue;
                    }
                    if (transformMod == null) {
                        transformMod = new TransformableMod(mod);
                    }
                    transformer.transform(transformMod);
                }
                if (transformMod == null || !transformMod.isDirty()) {
                    continue;
                }
                mod.loader().logger().info("Mod description was modified");
                mod.updateDescription(transformMod.modId(), transformMod.dependencies());
            }
        }
        modTransformers.clear();
        DependencyGraph<MixinMod> graph = new DependencyGraph<>(mods);
        graph.printReport(logger);
        ObjectList<MixinMod> sortedMods = graph.sorted();
        mods.clear();
        if (sortedMods.size() != mods.size()) {
            loaders.removeIf(loader -> sortedMods.contains(loader.mod()));
            for (ModClassLoader loader : loaders) {
                try {
                    loader.close();
                } catch (IOException exp) {
                    logger.warn("Failed to close class loader for mod '%s'".formatted(loader.mod().description().name()), exp);
                }
            }
        }
        mods.addAll(sortedMods);
        loaders.clear();
        mods.forEach(mod -> loaders.add(mod.loader()));
        mods.trim();
        loaders.trim();
        this.mods = ObjectLists.unmodifiable(mods);
        this.loaders = ObjectLists.unmodifiable(loaders);
        for (MixinMod mod : mods) {
            ModClassLoader modLoader = mod.loader();
            AtomicInteger configCount = new AtomicInteger(0), transformerCount = new AtomicInteger(0),
                accessWidenerCount = new AtomicInteger(0), activatorCount = new AtomicInteger(0);
            modLoader.jars().forEach(jar -> {
                for (String config : jar.getAttributeList(ModManifestAttributes.MIXIN_CONFIGS)) {
                    try {
                        String path = "@mod/%s:%s".formatted(mod.getId(), config);
                        mixinConfigRegistrar.addConfig(path);
                        Mixins.addConfiguration(path, modLoader.mod());
                        configCount.incrementAndGet();
                        modLoader.logger().debug("Loaded mixin config '%s'".formatted(config));
                    } catch (Throwable thrw) {
                        modLoader.logger().error("Failed to initialize add mixin config '%s'".formatted(config), thrw);
                    }
                }
                for (String transformer : jar.getAttributeList(ModManifestAttributes.MIXIN_CLASS_TRANSFORMERS)) {
                    try {
                        loadTransformer(modLoader, "@mod/%s:%s".formatted(mod.getId(), transformer));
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
            modLoader.logger().info("Registered %s mixin config(s), %s class transformer(s), %s access widener(s) and %s mixin activator(s)"
                .formatted(configCount, transformerCount, accessWidenerCount, activatorCount));
        }
        mixinConfigRegistrar.end();
        logger.info("Loaded %s out of %s found mod(s)".formatted(mods.size(), results.size()));
    }

    /*
     * 
     */

    private void loadModTransformer(ModClassLoader loader, String classPath, ObjectArrayList<IModTransformer> transformers)
        throws Throwable {
        Class<?> clazz = loader.loadClass(classPath);
        if (!IModTransformer.class.isAssignableFrom(clazz)) {
            throw new IllegalStateException("Class '%s' is not of type IModTransformer".formatted(classPath));
        }
        transformers.add(IModTransformer.class.cast(clazz.getDeclaredConstructor().newInstance()));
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
    public GameClassLoader gameLoader() {
        return gameLoader;
    }
    
    @Override
    public Version gameVersion() {
        return gameVersion;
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
    
    public Optional<ModClassLoader> findLoader(String modId) {
        return loaders.stream().filter(loader -> loader.mod().getId().equals(modId)).findFirst();
    }

    final Class<?> loadClassByName(String name, boolean resolve, ModClassLoader caller) {
        for (final ModClassLoader loader : loaders) {
            if (loader == caller) {
                continue;
            }
            try {
                return loader.loadClass0(name, false, resolve, false, caller.mod().dependsOn(loader.mod()));
            } catch (final ClassNotFoundException _ignore) {
            }
        }
        return null;
    }

    final Class<?> loadClassByNameForGame(String name, boolean resolve) {
        if (this.loaders == null) {
            return null;
        }
        for (final ModClassLoader loader : loaders) {
            try {
                return loader.loadClass0(name, true, resolve, false, false);
            } catch (final ClassNotFoundException _ignore) {
            }
        }
        return null;
    }

}
