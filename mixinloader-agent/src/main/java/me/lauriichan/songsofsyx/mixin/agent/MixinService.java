package me.lauriichan.songsofsyx.mixin.agent;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.launch.platform.container.ContainerHandleURI;
import org.spongepowered.asm.launch.platform.container.ContainerHandleVirtual;
import org.spongepowered.asm.launch.platform.container.IContainerHandle;
import org.spongepowered.asm.logging.ILogger;
import org.spongepowered.asm.logging.LoggerAdapterJava;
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
import org.spongepowered.asm.util.IConsumer;

import com.google.common.collect.ImmutableSet;
import com.google.common.io.Closeables;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import me.lauriichan.songsofsyx.mixin.api.IClassTransformer;
import me.lauriichan.songsofsyx.mixin.modloader.ModManagerImpl;
import net.fabricmc.accesswidener.AccessWidener;

public final class MixinService extends MixinServiceAbstract implements IClassProvider, IClassBytecodeProvider, ITransformerProvider {

    public static void gotoPhase(Phase phase) {
        MixinService service = (MixinService) org.spongepowered.asm.service.MixinService.getService();
        ILogger logger = service.getLogger(service.getName());
        logger.debug("Moving to phase " + phase);
        service.moveToPhase(phase);
    }

    private static final URL[] EMPTY = new URL[0];

    private final ClassLoader systemLoader = ClassLoader.getSystemClassLoader();
    private final ClassTracker tracker = new ClassTracker();
    private final AccessWidener accessWidener = new AccessWidener();

    private final ThreadLocal<ClassLoader> currentLoader = ThreadLocal.withInitial(() -> systemLoader);

    private final CopyOnWriteArrayList<IClassTransformer> transformers = new CopyOnWriteArrayList<>();
    private final Set<String> excludedTransformers = ConcurrentHashMap.newKeySet();

    private ModManagerImpl modManager;

    private IMixinTransformer transformer;
    private IConsumer<Phase> phaseConsumer;

    public MixinService() {
        tracker.exclude("java.");
        tracker.exclude("javax.");
        tracker.exclude("jdk.");
        tracker.exclude("sun.");
        tracker.exclude("com.sun.");
        tracker.exclude("org.spongepowered.");
        tracker.exclude("com.llamalad7.mixinextras.");
        tracker.exclude("org.objectweb.asm.");
        tracker.exclude("org.w3c.");
        tracker.exclude("org.xml.");
        tracker.exclude("com.google.");
        tracker.exclude("org.apache.logging.");
        tracker.exclude("me.lauriichan.songsofsyx.mixin.modloader.");
        tracker.exclude("me.lauriichan.songsofsyx.mixin.agent.");
        tracker.exclude("me.lauriichan.songsofsyx.mixin.api.");
        tracker.exclude("it.unimi.dsi.fastutil.");
        tracker.exclude("org.lwjgl.");
    }

    final void setCurrentLoader(ClassLoader classLoader) {
        currentLoader.set(classLoader);
    }

    final IMixinTransformer getTransformer() {
        return transformer;
    }

    @Override
    protected ILogger createLogger(String name) {
        return new LoggerAdapterJava(name);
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
        URI uri = null;
        try {
            uri = this.getClass().getProtectionDomain().getCodeSource().getLocation().toURI();
            if (uri != null) {
                return new ContainerHandleURI(uri);
            }
        } catch (URISyntaxException _ignore) {
        }
        return new ContainerHandleVirtual(this.getName());
    }

    @Override
    public InputStream getResourceAsStream(String name) {
        InputStream in;
        if (modManager != null && name.endsWith(".class") && (in = modManager.findResource(name)) != null) {
            return in;
        }
        ClassLoader loader = currentLoader.get();
        in = loader.getResourceAsStream(name);
        if (in != null || loader == systemLoader) {
            return in;
        }
        return systemLoader.getResourceAsStream(name);
    }

    /**
     * Only for use in {@link MixinClassFileTransformer}
     */
    InputStream getClassStream(String name) {
        if (modManager != null) {
            return modManager.findResource(name + ".class");
        }
        return null;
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
        try {
            return Class.forName(name, initialize, systemLoader);
        } catch (ClassNotFoundException exp) {
            ClassLoader loader = currentLoader.get();
            if (loader == systemLoader) {
                throw exp;
            }
            return Class.forName(name, initialize, loader);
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
            phaseConsumer.accept(phase);
        }
    }

    @Override
    public void addTransformerExclusion(String name) {
        excludedTransformers.add(name);
    }

    public void initModManger(ModManagerImpl modManager) {
        this.modManager = modManager;
    }

    public boolean registerTransformer(IClassTransformer transformer) {
        if (transformers.contains(transformer) || transformers.stream().anyMatch(known -> known.getName().equals(transformer.getName()))) {
            return false;
        }
        return transformers.add(transformer);
    }

}
