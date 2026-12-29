package me.lauriichan.songsofsyx.mixin.modloader;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.security.CodeSigner;
import java.security.CodeSource;
import java.security.SecureClassLoader;
import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import java.util.stream.Stream;

import org.spongepowered.asm.logging.ILogger;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMaps;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectLists;
import it.unimi.dsi.fastutil.objects.ObjectSet;
import me.lauriichan.songsofsyx.mixin.agent.ClassTracker;
import me.lauriichan.songsofsyx.mixin.agent.ClassTracker.ExclusionType;
import me.lauriichan.songsofsyx.mixin.agent.MixinService;
import me.lauriichan.songsofsyx.mixin.agent.ModFinder;
import me.lauriichan.songsofsyx.mixin.api.IModJar;
import me.lauriichan.songsofsyx.mixin.api.IModLoader;
import me.lauriichan.songsofsyx.mixin.api.ModManifestAttributes;

public final class ModClassLoader extends SecureClassLoader implements Closeable, IModLoader {

    static {
        registerAsParallelCapable();
    }

    static ModClassLoader create(final ModManagerImpl modManager, final MixinService service, final ModFinder.Mod info,
        final ClassLoader parent) {
        ObjectArrayList<URL> urls = new ObjectArrayList<>(info.jars().size());
        ObjectArrayList<File> files = new ObjectArrayList<>(info.jars().size());
        info.jars().stream().map(file -> {
            try {
                return Map.entry(file, file.toURI().toURL());
            } catch (MalformedURLException _ignore) {
                return null;
            }
        }).forEach(entry -> {
            if (entry == null) {
                return;
            }
            files.add(entry.getKey());
            urls.add(entry.getValue());
        });
        return new ModClassLoader(modManager, service, info, parent, urls.toArray(URL[]::new), files.toArray(File[]::new));
    }

    public static record JarRecord(File file, URL url, String jarUrl, JarFile jar, Manifest manifest, boolean manifestLoaded,
        String cleanFileName, ObjectSet<String> initializeOnLoad) implements IModJar {

        private JarRecord(File file, URL url, JarFile jar, Manifest manifest, boolean manifestLoaded, String cleanFileName) {
            this(file, url, "jar:" + url.toExternalForm() + "!/", jar, manifest, manifestLoaded, cleanFileName,
                ObjectSet.of(attributeListOf(manifest, ModManifestAttributes.INITIALIZE_CLASSES_ON_LOAD)));
        }

        private static final String[] EMPTY = new String[0];

        public String[] getAttributeList(String key) {
            return attributeListOf(manifest, key);
        }

        public String getAttribute(String key) {
            return getAttribute(key, "");
        }

        public String getAttribute(String key, String fallback) {
            String str = manifest.getMainAttributes().getValue(key);
            if (str == null || str.isBlank()) {
                return fallback;
            }
            return str;
        }

        
        private static String[] attributeListOf(Manifest manifest, String key) {
            String str = manifest.getMainAttributes().getValue(key);
            if (str == null || str.isBlank()) {
                return EMPTY;
            }
            return str.split(",");
        }
    }

    private final Object2ObjectMap<String, Class<?>> classes = Object2ObjectMaps.synchronize(new Object2ObjectOpenHashMap<>());
    private final AtomicBoolean fullyLoaded = new AtomicBoolean(false);

    private final JarRecord[] jars;

    private final LibraryLoader libraryLoader;

    private final ILogger logger;
    private final ClassTracker tracker;
    private final ModManagerImpl modManager;
    
    private final MixinMod mod;

    private ModClassLoader(final ModManagerImpl modManager, final MixinService service, final ModFinder.Mod info, final ClassLoader parent,
        final URL[] urls, final File[] files) {
        super("Mod/" + info.info().name(), parent);

        this.libraryLoader = new LibraryLoader(this);
        this.modManager = modManager;
        this.logger = modManager.getLogger(getName());
        this.tracker = (ClassTracker) service.getClassTracker();
        this.jars = new JarRecord[files.length];
        for (int i = 0; i < files.length; i++) {
            try {
                String fileName = files[i].getName();
                JarFile jar = new JarFile(files[i]);
                Manifest manifest = jar.getManifest();
                boolean loaded = true;
                if (manifest == null) {
                    manifest = new Manifest();
                    loaded = false;
                }
                this.jars[i] = new JarRecord(files[i], urls[i], jar, manifest, loaded, fileName.substring(0, fileName.length() - 4));
            } catch (RuntimeException | IOException e) {
                logger.error("Failed to access mod jar file '%s', ignoring.".formatted(files[i].getAbsolutePath()), e);
            }
        }
        ModDescription description = null;
        try (InputStream inputStream = getResourceAsStream("META-INF/mixinmod.json")) {
            if (inputStream != null) {
                try (InputStreamReader reader = new InputStreamReader(inputStream)) {
                    JsonElement element = JsonParser.parseReader(reader);
                    if (element.isJsonObject()) {
                        description = new ModDescription(info, element.getAsJsonObject());
                    }
                }
            }
        } catch (IOException _ignore) {}
        this.mod = new MixinMod(info, this, description == null ? new ModDescription(info) : description);
    }

    @Override
    public ILogger logger() {
        return logger;
    }

    public MixinMod mod() {
        return mod;
    }

    @Override
    public LibraryLoader libraryLoader() {
        return libraryLoader;
    }

    private JarRecord findFile(String fileName) {
        for (JarRecord jar : jars) {
            if (jar.cleanFileName().equals(fileName)) {
                return jar;
            }
        }
        return null;
    }

    public void fullyLoad() {
        if (!fullyLoaded.compareAndSet(false, true)) {
            return;
        }
        String className;
        for (JarRecord jar : jars) {
            Iterator<JarEntry> iter = jar.jar().stream().iterator();
            JarEntry entry;
            while (iter.hasNext()) {
                entry = iter.next();
                if (entry.isDirectory() || entry.getName().contains("META-INF") || !entry.getName().endsWith(".class")) {
                    continue;
                }
                className = entry.getName().substring(0, entry.getName().length() - 6).replace('/', '.');
                try {
                    Class.forName(className, jar.initializeOnLoad.contains(className), this);
                } catch (ClassNotFoundException _ignore) {
                }
            }
        }
    }

    @Override
    @Deprecated
    public <T> ObjectList<Class<? extends T>> discover(String fileName, Class<T> type) {
        JarRecord jar = findFile(fileName);
        if (jar == null) {
            return ObjectLists.emptyList();
        }
        JarFile file = jar.jar();
        Iterator<JarEntry> iter = file.stream().iterator();
        JarEntry entry;
        ObjectArrayList<Class<? extends T>> list = new ObjectArrayList<>();
        while (iter.hasNext()) {
            entry = iter.next();
            if (entry.isDirectory() || entry.getName().contains("META-INF") || !entry.getName().endsWith(".class")) {
                continue;
            }
            Class<?> clazz = classes.get(entry.getName().substring(0, entry.getName().length() - 6).replace('/', '.'));
            if (clazz != null && type.isAssignableFrom(clazz)) {
                list.add(clazz.asSubclass(type));
            }
        }
        return list.isEmpty() ? ObjectLists.emptyList() : ObjectLists.unmodifiable(list);
    }

    @Override
    public <T> ObjectList<Class<? extends T>> discover(Class<T> type) {
        ObjectArrayList<Class<? extends T>> list = new ObjectArrayList<>();
        ObjectIterator<Class<?>> iter = classes.values().iterator();
        Class<?> clazz;
        while (iter.hasNext()) {
            if (type.isAssignableFrom(clazz = iter.next())) {
                list.add(clazz.asSubclass(type));
            }
        }
        return list.isEmpty() ? ObjectLists.emptyList() : ObjectLists.unmodifiable(list);
    }

    @Override
    public Stream<JarRecord> jars() {
        return Arrays.stream(jars);
    }

    /*
     * Implementation
     */

    @Override
    public URL getResource(String name) {
        return findResource(name);
    }

    @Override
    public Enumeration<URL> getResources(String name) throws IOException {
        return findResources(name);
    }

    @Override
    protected URL findResource(String name) {
        for (JarRecord jar : jars) {
            JarEntry entry = jar.jar().getJarEntry(name);
            if (entry == null) {
                continue;
            }
            try {
                return URI.create(jar.jarUrl + entry.getName()).toURL();
            } catch (MalformedURLException _ignore) {
            }
        }
        return libraryLoader.findLibraryResource(name);
    }

    @Override
    protected Enumeration<URL> findResources(String name) throws IOException {
        ObjectArrayList<URL> list = new ObjectArrayList<>();
        for (JarRecord jar : jars) {
            JarEntry entry = jar.jar().getJarEntry(name);
            if (entry == null) {
                continue;
            }
            list.add(URI.create(jar.jarUrl + entry.getName()).toURL());
        }
        Enumeration<URL> enumeration = libraryLoader.findLibraryResources(name);
        while (enumeration.hasMoreElements()) {
            list.add(enumeration.nextElement());
        }
        return Collections.enumeration(list.isEmpty() ? Collections.emptyList() : list);
    }

    @Override
    protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        return loadClass0(name, false, resolve, true, true);
    }

    Class<?> loadClass0(final String name, final boolean withoutSystem, final boolean resolve, final boolean checkGlobal,
        final boolean checkLibraries) throws ClassNotFoundException {
        try {
            final Class<?> result;
            if (withoutSystem) {
                synchronized (getClassLoadingLock(name)) {
                    Class<?> tmp = findLoadedClass(name);
                    if (tmp == null) {
                        tmp = findClass(name);
                    }
                    if (resolve) {
                        resolveClass(tmp);
                    }
                    result = tmp;
                }
            } else {
                result = super.loadClass(name, resolve);
            }
            if (checkGlobal || result.getClassLoader() == this) {
                return result;
            }
        } catch (final ClassNotFoundException _ignore) {
        }
        if (checkLibraries && libraryLoader != null) {
            try {
                return libraryLoader.loadInternal(name, withoutSystem, resolve);
            } catch (final ClassNotFoundException _ignore) {
            }
        }
        if (checkGlobal && fullyLoaded.get()) {
            return modManager.loadClassByName(name, resolve, this);
        }
        throw new ClassNotFoundException(name);
    }

    @Override
    protected Class<?> findClass(String name) throws ClassNotFoundException {
        if (tracker.getClassRestrictions(name).contains(ExclusionType.CLASSLOADER.restriction())) {
            throw new ClassNotFoundException(name);
        }
        Class<?> result = classes.get(name);
        if (result != null) {
            return result;
        }
        final String pkgPath = name.replace('.', '/'), path = pkgPath.concat(".class");
        JarRecord jar = null;
        JarEntry entry = null;
        for (int i = 0; i < jars.length; i++) {
            entry = jars[i].jar().getJarEntry(path);
            if (entry != null) {
                jar = jars[i];
                break;
            }
        }
        if (jar != null && entry != null) {
            byte[] bytes;
            try (InputStream in = jar.jar.getInputStream(entry)) {
                bytes = in.readAllBytes();
            } catch (IOException exp) {
                throw new ClassNotFoundException(name, exp);
            }
            final int lastDot = name.lastIndexOf('.');
            if (lastDot != -1) {
                final String pkgName = name.substring(0, lastDot);
                if (getDefinedPackage(pkgName) == null) {
                    try {
                        if (jar.manifestLoaded) {
                            definePackage(pkgName, pkgPath.substring(0, lastDot + 1), jar.manifest, jar.url);
                        } else {
                            definePackage(pkgName, null, null, null, null, null, null, null);
                        }
                    } catch (final IllegalArgumentException ex) {
                        if (getDefinedPackage(pkgName) == null) {
                            throw new IllegalStateException("Cannot find package " + pkgName);
                        }
                    }
                }
            }
            final CodeSigner[] signers = entry.getCodeSigners();
            final CodeSource source = new CodeSource(jar.url, signers);
            result = defineClass(name, bytes, 0, bytes.length, source);
        } else {
            result = super.findClass(name);
        }
        classes.put(name, result);
        return result;
    }

    @Override
    public void close() throws IOException {
        for (JarRecord jar : jars) {
            jar.jar().close();
        }
    }

    /*
     * Helper
     */

    private void definePackage(String name, String path, Manifest manifest, URL url) {
        Attributes pkgAttr = manifest.getAttributes(path);
        Attributes mainAttr = manifest.getMainAttributes();
        definePackage(name, attr(pkgAttr, mainAttr, Attributes.Name.SPECIFICATION_TITLE),
            attr(pkgAttr, mainAttr, Attributes.Name.SPECIFICATION_VERSION), attr(pkgAttr, mainAttr, Attributes.Name.SPECIFICATION_VENDOR),
            attr(pkgAttr, mainAttr, Attributes.Name.IMPLEMENTATION_TITLE), attr(pkgAttr, mainAttr, Attributes.Name.IMPLEMENTATION_VERSION),
            attr(pkgAttr, mainAttr, Attributes.Name.IMPLEMENTATION_VENDOR),
            "true".equalsIgnoreCase(attr(pkgAttr, mainAttr, Attributes.Name.SEALED)) ? url : null);
    }

    private String attr(Attributes first, Attributes second, Attributes.Name name) {
        if (first != null) {
            String value = first.getValue(name);
            if (value != null) {
                return value;
            }
        }
        return second.getValue(name);
    }

}
