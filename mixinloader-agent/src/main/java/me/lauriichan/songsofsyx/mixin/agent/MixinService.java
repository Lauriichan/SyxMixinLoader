package me.lauriichan.songsofsyx.mixin.agent;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CopyOnWriteArraySet;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.launch.platform.container.ContainerHandleVirtual;
import org.spongepowered.asm.launch.platform.container.IContainerHandle;
import org.spongepowered.asm.logging.ILogger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.MixinEnvironment.CompatibilityLevel;
import org.spongepowered.asm.mixin.MixinEnvironment.Phase;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.mixin.transformer.IMixinTransformerFactory;
import org.spongepowered.asm.service.IClassBytecodeProvider;
import org.spongepowered.asm.service.IClassProvider;
import org.spongepowered.asm.service.IClassTracker;
import org.spongepowered.asm.service.IMixinAuditTrail;
import org.spongepowered.asm.service.IMixinInternal;
import org.spongepowered.asm.service.ITransformer;
import org.spongepowered.asm.service.ITransformerProvider;
import org.spongepowered.asm.service.MixinServiceAbstract;
import org.spongepowered.asm.transformers.MixinClassReader;
import org.spongepowered.asm.util.Annotations;
import org.spongepowered.asm.util.IConsumer;

import com.google.common.collect.ImmutableSet;
import com.google.common.io.Closeables;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import it.unimi.dsi.fastutil.io.FastByteArrayInputStream;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayFIFOQueue;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArraySet;
import me.lauriichan.songsofsyx.mixin.agent.ClassTracker.ExclusionType;
import me.lauriichan.songsofsyx.mixin.api.IClassTransformer;
import me.lauriichan.songsofsyx.mixin.modloader.ModClassLoader;
import me.lauriichan.songsofsyx.mixin.modloader.ModManagerImpl;
import net.fabricmc.accesswidener.AccessWidener;

public final class MixinService extends MixinServiceAbstract implements IClassProvider, IClassBytecodeProvider, ITransformerProvider {

    public static void gotoPhase(Phase phase) {
        ((MixinService) org.spongepowered.asm.service.MixinService.getService()).moveToPhase(phase);
    }

    private static final URL[] EMPTY = new URL[0];
    private static final String MIXIN_PLUGIN_PATH = MixinLoaderPlugin.class.getName();

    private final ClassLoader systemLoader = ClassLoader.getSystemClassLoader();
    private final ClassTracker tracker = new ClassTracker();
    private final AccessWidener accessWidener = new AccessWidener();

    private final ThreadLocal<ClassLoader> currentLoader = ThreadLocal.withInitial(() -> systemLoader);

    private final CopyOnWriteArrayList<IClassTransformer> transformers = new CopyOnWriteArrayList<>();
    private final Set<String> excludedTransformers = new CopyOnWriteArraySet<>();

    private Object2ObjectArrayMap<String, ObjectArrayFIFOQueue<String>> mixinConfigMap = new Object2ObjectArrayMap<>();
    private ObjectArraySet<String> mixinConfigs = new ObjectArraySet<>();

    private final ILogger logger;

    private ModManagerImpl modManager;
    private ClassLoader gameLoader = systemLoader;

    private IMixinTransformer transformer;
    private IConsumer<Phase> phaseConsumer;

    public MixinService() {
        this.logger = getLogger(getName());

        tracker.excludeAll("java.");
        tracker.excludeAll("javax.");
        tracker.excludeAll("jdk.");
        tracker.excludeAll("sun.");
        tracker.excludeAll("com.sun.");
        tracker.excludeAll("org.spongepowered.");
        tracker.excludeAll("com.llamalad7.mixinextras.");
        tracker.excludeAll("org.objectweb.asm.");
        tracker.excludeAll("org.w3c.");
        tracker.excludeAll("org.xml.");
        tracker.excludeAll("com.google.");
        tracker.excludeAll("org.apache.logging.");
        tracker.excludeAll("me.lauriichan.songsofsyx.mixin.modloader.");
        tracker.excludeAll("me.lauriichan.songsofsyx.mixin.agent.");
        tracker.excludeAll("me.lauriichan.songsofsyx.mixin.api.");
        tracker.excludeAll("it.unimi.dsi.fastutil.");
        tracker.excludeAll("org.lwjgl.");

        // Exclude polyphon from being transformed
        tracker.exclude("vizardalpha.polyphon.", ExclusionType.TRANSFORMER);
    }

    final String originalPlugin(String mixinPackage) {
        if (mixinConfigMap == null) {
            return null;
        }
        ObjectArrayFIFOQueue<String> queue = mixinConfigMap.get(mixinPackage);
        if (queue == null) {
            return null;
        }
        try {
            return queue.dequeue();
        } finally {
            if (queue.isEmpty()) {
                mixinConfigMap.remove(mixinPackage);
                if (mixinConfigMap.isEmpty()) { 
                    mixinConfigMap = null;
                }
            }
        }
    }

    final void setCurrentLoader(ClassLoader classLoader) {
        currentLoader.set(classLoader);
    }

    final IMixinTransformer getTransformer() {
        return transformer;
    }

    @Override
    protected ILogger createLogger(String name) {
        return new MixinLogAdapter(name);
    }

    @Override
    public void offer(IMixinInternal internal) {
        if (internal instanceof IMixinTransformerFactory factory) {
            transformer = factory.createTransformer();
        }
        super.offer(internal);
    }

    @Override
    public CompatibilityLevel getMaxCompatibilityLevel() {
        return CompatibilityLevel.JAVA_21;
    }

    @Override
    public CompatibilityLevel getMinCompatibilityLevel() {
        return CompatibilityLevel.JAVA_16;
    }

    @Override
    public String getName() {
        return "MixinService";
    }

    @Override
    public boolean isValid() {
        return true;
    }

    @Override
    public IClassProvider getClassProvider() {
        return this;
    }

    @Override
    public IClassBytecodeProvider getBytecodeProvider() {
        return this;
    }

    @Override
    public ITransformerProvider getTransformerProvider() {
        return this;
    }

    @Override
    public IClassTracker getClassTracker() {
        return tracker;
    }

    public AccessWidener accessWidener() {
        return accessWidener;
    }

    @Override
    public IMixinAuditTrail getAuditTrail() {
        return null;
    }

    @Override
    public Collection<String> getPlatformAgents() {
        return ImmutableSet.of();
    }

    @Override
    public IContainerHandle getPrimaryContainer() {
        return new ContainerHandleVirtual(this.getName());
    }

    @Override
    public InputStream getResourceAsStream(String name) {
        if (name.startsWith("@mod/")) {
            if (modManager == null) {
                return null;
            }
            name = name.substring(5);
            int separator = name.indexOf(':');
            ModClassLoader loader = modManager.findLoader(name.substring(0, separator)).orElse(null);
            if (loader != null) {
                InputStream inputStream = loader.getResourceAsStream(name.substring(separator + 1));
                if (inputStream == null) {
                    return null;
                }
                if (mixinConfigs != null && mixinConfigs.remove("@mod/" + name)) {
                    try (InputStreamReader resourceJson = new InputStreamReader(inputStream)) {
                        JsonObject json = JsonParser.parseReader(resourceJson).getAsJsonObject();
                        if (json.has("plugin") && json.has("package")) {
                            String plugin = json.get("plugin").getAsString();
                            if (MIXIN_PLUGIN_PATH.equals(plugin)) {
                                return inputStream;
                            }
                            String pkg = json.get("package").getAsString();
                            ObjectArrayFIFOQueue<String> queue = mixinConfigMap.get(pkg);
                            if (queue == null) {
                                mixinConfigMap.put(pkg, queue = new ObjectArrayFIFOQueue<>());
                            }
                            queue.enqueue(plugin);
                            json.addProperty("plugin", MIXIN_PLUGIN_PATH);
                        } else if (!json.has("parent")) {
                            json.addProperty("plugin", MIXIN_PLUGIN_PATH);
                        }
                        logger.debug("Config: {}", json);
                        return new FastByteArrayInputStream(json.toString().getBytes(StandardCharsets.UTF_8));
                    } catch (Exception exp) {
                        logger.debug("Failed to modify mixin config", exp);
                    }
                }
                return inputStream;
            }
            return null;
        }
        InputStream in = resourceStreamFromLoader(name);
        if (in != null) {
            return in;
        }
        if (modManager != null && name.endsWith(".class")) {
            in = modManager.findResource(name);
        }
        return in;
    }

    private InputStream resourceStreamFromLoader(String name) {
        ClassLoader loader = currentLoader.get();
        InputStream in = loader.getResourceAsStream(name);
        if (in != null || loader == gameLoader) {
            return in;
        }
        return gameLoader.getResourceAsStream(name);
    }

    @Override
    public URL[] getClassPath() {
        return EMPTY;
    }

    @Override
    public Class<?> findClass(String name) throws ClassNotFoundException {
        return Class.forName(name);
    }

    @Override
    public Class<?> findClass(String name, boolean initialize) throws ClassNotFoundException {
        ClassLoader loader = currentLoader.get();
        try {
            return Class.forName(name, initialize, loader);
        } catch (ClassNotFoundException exp) {
            if (loader == gameLoader || loader == systemLoader) {
                throw exp;
            }
            return Class.forName(name, initialize, gameLoader);
        }
    }

    @Override
    public Class<?> findAgentClass(String name, boolean initialize) throws ClassNotFoundException {
        return Class.forName(name, initialize, systemLoader);
    }

    @Override
    public ClassNode getClassNode(String name) throws ClassNotFoundException, IOException {
        return getClassNode(name, true, ClassReader.EXPAND_FRAMES);
    }

    @Override
    public ClassNode getClassNode(String name, boolean runTransformers) throws ClassNotFoundException, IOException {
        return getClassNode(name, runTransformers, ClassReader.EXPAND_FRAMES);
    }

    @Override
    public ClassNode getClassNode(String name, boolean runTransformers, int readerFlags) throws ClassNotFoundException, IOException {
        InputStream in = null;
        try {
            if ((in = getResourceAsStream(name.replace('.', '/') + ".class")) == null) {
                throw new ClassNotFoundException(name);
            }
            ClassNode node = new ClassNode();
            new MixinClassReader(in.readAllBytes(), name).accept(node, readerFlags);
            if (Annotations.getInvisible(node, Mixin.class) != null) {
                node.methods.removeIf(childNode -> AnnotationScanner.shouldBeExcluded(childNode.invisibleAnnotations));
                node.fields.removeIf(childNode -> AnnotationScanner.shouldBeExcluded(childNode.invisibleAnnotations));
            }
            return node;
        } finally {
            Closeables.closeQuietly(in);
        }
    }

    ObjectArrayList<IClassTransformer> applicableTransformers(String className) {
        if (transformers.isEmpty()) {
            return null;
        }
        ObjectArrayList<IClassTransformer> list = null;
        for (IClassTransformer transformer : transformers) {
            if (!excludedTransformers.contains(transformer.getName()) && transformer.isApplicable(className)) {
                if (list == null) {
                    list = new ObjectArrayList<>(transformers.size());
                }
                list.add(transformer);
            }
        }
        return list;
    }

    public boolean hasTransformers() {
        return !transformers.isEmpty();
    }

    @Override
    public Collection<ITransformer> getTransformers() {
        return Collections.unmodifiableList(transformers);
    }

    @Override
    public Collection<ITransformer> getDelegatedTransformers() {
        return ImmutableSet.of();
    }

    @Override
    public void wire(Phase phase, IConsumer<Phase> phaseConsumer) {
        if (this.phaseConsumer == null) {
            this.phaseConsumer = phaseConsumer;
        }
    }

    @Override
    public void unwire() {
        this.phaseConsumer = null;
    }

    public void moveToPhase(Phase phase) {
        if (phaseConsumer != null) {
            logger.debug("Moving to phase %s".formatted(phase));
            phaseConsumer.accept(phase);
        }
    }

    @Override
    public void addTransformerExclusion(String name) {
        excludedTransformers.add(name);
    }

    /**
     * Sets the mod manager and game class loader and then returns a way for the mod
     * manager to inform the service about mixin configs
     * 
     * @param  modManager
     * @param  gameLoader
     * 
     * @return mixin config consumer
     */
    public IMixinConfigRegistrar initModManger(ModManagerImpl modManager, ClassLoader gameLoader) {
        if (this.modManager != null) {
            return null;
        }
        this.modManager = modManager;
        this.gameLoader = gameLoader;
        return new IMixinConfigRegistrar() {
            
            @Override
            public void end() {
                if (mixinConfigs != null && mixinConfigs.isEmpty()) {
                    mixinConfigs = null;
                }
            }
            
            @Override
            public void addConfig(String configPath) {
                if (mixinConfigs == null) {
                    return;
                }
                mixinConfigs.add(configPath);
            }
        };
    }

    public boolean registerTransformer(IClassTransformer transformer) {
        if (transformers.contains(transformer) || transformers.stream().anyMatch(known -> known.getName().equals(transformer.getName()))) {
            return false;
        }
        return transformers.add(transformer);
    }

}
