package me.lauriichan.songsofsyx.mixin.agent;

import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.instrument.Instrumentation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import org.spongepowered.asm.mixin.Mixins;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigSource;

import com.google.gson.Gson;

import me.lauriichan.songsofsyx.mixin.api.IClassTransformer;
import me.lauriichan.songsofsyx.mixin.api.MixinLoader;

final class MixinLoaderImpl extends MixinLoader {

    public static record MixinMod(String name, String description, String version, List<MixinModJar> jars) implements IMixinConfigSource {
        @Override
        public String getId() {
            return name;
        }

        @Override
        public String getDescription() {
            return description;
        }
    }

    public static record MixinModJar(File file, ModConfig config) {}

    public static record ModConfig(List<String> mixins, List<String> transformers) {

        public ModConfig(List<String> mixins, List<String> transformers) {
            this.mixins = mixins == null ? Collections.emptyList() : Collections.unmodifiableList(mixins);
            this.transformers = transformers == null ? Collections.emptyList() : Collections.unmodifiableList(transformers);
        }

    }

    private final List<String> activeMods;
    private final List<MixinMod> loadedMods;

    public MixinLoaderImpl(List<String> activeMods, List<ModFinder.Mod> foundMods, MixinService service, Instrumentation instrumentation) {
        Mixins.addConfiguration("mixins.mixinagent.json", new MixinAgentSource());
        this.activeMods = activeMods;
        ArrayList<MixinMod> loadedMods = new ArrayList<>();
        Gson gson = new Gson();
        for (ModFinder.Mod mod : foundMods) {
            ArrayList<MixinModJar> jars = new ArrayList<>();
            for (File file : mod.jars()) {
                try (JarFile jarFile = new JarFile(file)) {
                    JarEntry entry = jarFile.getJarEntry("mixin.json");
                    if (entry == null) {
                        continue;
                    }
                    ModConfig config;
                    try (InputStreamReader reader = new InputStreamReader(jarFile.getInputStream(entry))) {
                        config = gson.fromJson(reader, ModConfig.class);
                    }
                    jars.add(new MixinModJar(file, config));
                } catch (IOException _ignore) {
                    // Skip mod, we don't really care
                    continue;
                }
            }
            if (jars.isEmpty()) {
                continue;
            }
            MixinMod mixinMod = new MixinMod(mod.name(), mod.description(), mod.version(), Collections.unmodifiableList(jars));
            for (int i = 0; i < jars.size(); i++) {
                MixinModJar jar = jars.get(i);
                try {
                    instrumentation.appendToSystemClassLoaderSearch(new JarFile(jar.file()));
                } catch (IOException _ignore) {
                    jars.remove(i--);
                    continue;
                }
                for (String config : jar.config().mixins()) {
                    Mixins.addConfiguration(config, mixinMod);
                }
                for (String transformerName : jar.config().transformers()) {
                    try {
                        IClassTransformer transformer = (IClassTransformer) Class.forName(transformerName).getDeclaredConstructor()
                            .newInstance();
                        if (transformer == null) {
                            continue;
                        }
                        service.registerTransformer(transformer);
                    } catch (ReflectiveOperationException | RuntimeException _ignore) {
                    }
                }
            }
            if (jars.isEmpty()) {
                continue;
            }
            loadedMods.add(mixinMod);
        }
        this.loadedMods = Collections.unmodifiableList(loadedMods);
    }

    @Override
    public boolean isMixinModActive(String name) {
        return loadedMods.stream().anyMatch(mod -> mod.name().equals(name));
    }

    @Override
    public boolean isModActive(String name) {
        return activeMods.contains(name);
    }

}
