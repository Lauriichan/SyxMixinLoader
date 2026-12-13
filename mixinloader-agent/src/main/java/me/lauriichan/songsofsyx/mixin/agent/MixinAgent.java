package me.lauriichan.songsofsyx.mixin.agent;

import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.instrument.Instrumentation;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.jar.JarFile;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

import org.spongepowered.asm.launch.MixinBootstrap;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.MixinEnvironment.Option;
import org.spongepowered.asm.mixin.MixinEnvironment.Phase;

import com.llamalad7.mixinextras.MixinExtrasBootstrap;

import me.lauriichan.songsofsyx.mixin.modloader.ModManagerImpl;

public final class MixinAgent {

    private static final String AGENT_PREFIX = "-javaagent:";

    private static Path agentJar, userDataDir;
    private static JsonEditor settings;
    private static List<String> activeMods = List.of();

    private MixinAgent() {
        throw new UnsupportedOperationException();
    }

    public static void premain(String arguments, Instrumentation instrumentation) {
        try {
            premain0(arguments, instrumentation);
        } catch (Throwable throwable) {
            throwable.printStackTrace(System.err);
        }
    }

    private static void redirectSystem() {
        Path logDir = userDataDir.resolve("logs/mixinloader");
        try {
            Files.createDirectories(logDir);
        } catch (IOException _ignore) {
        }
        try {
            System.setOut(new PrintStream(
                new RedirectStream(System.out, new PrintStream(new FileOutputStream(logDir.resolve("latest.log").toFile()), true)), true));
        } catch (FileNotFoundException _ignore) {
        }
        try {
            System.setErr(new PrintStream(
                new RedirectStream(System.err, new PrintStream(new FileOutputStream(logDir.resolve("latest_error.log").toFile()), true)),
                true));
        } catch (FileNotFoundException _ignore) {
        }
    }

    public static void premain0(String arguments, Instrumentation instrumentation) {
        if (!prepare()) {
            return;
        }
        redirectSystem();
        if (Stream.concat(settings.getNumber("DEBUG").stream(), settings.getNumber("DEVELOPER").stream()).mapToInt(Number::intValue)
            .sum() >= 1) {
            setLogLevel(Level.FINE);
        }
        ArrayList<ModFinder.ModResult> results = new ArrayList<>();
        ModFinder modFinder = new ModFinder(steamDir(), userDataDir.resolve("mods"));
        for (String activeMod : activeMods) {
            ModFinder.ModResult result = modFinder.findMod(activeMod);
            if (result == null) {
                continue;
            }
            results.add(result);
        }
        ModFinder.ModResult loaderResult = results.stream()
            .filter(result -> result.mod() != null && result.mod().info().name().equals("MixinLoader")).findFirst().orElse(null);
        if (loaderResult == null) {
            uninstallAgent();
            return;
        }

        // Check java arguments and use own mod loading system
        if (isModAvailable()) {
            AgentGameHelper.restartWithoutClasspath(modFinder.gameVersion());
            return;
        }

        // Load libraries (we still have to do it sadly)
        try (Stream<Path> libraryStream = Files.list(loaderResult.mod().directory().resolve("libraries"))) {
            Iterator<Path> iter = libraryStream.iterator();
            while (iter.hasNext()) {
                instrumentation.appendToSystemClassLoaderSearch(new JarFile(iter.next().toFile()));
            }
        } catch (IOException _ignore) {
            uninstallAgent();
            return;
        }

        for (Handler handler : Logger.getLogger("").getHandlers()) {
            handler.setFormatter(LogFormatter.INSTANCE);
        }

        System.setProperty("mixin.env.disableRefMap", "true");

        MixinBootstrap.init();
        MixinExtrasBootstrap.init();

        MixinService service = (MixinService) org.spongepowered.asm.service.MixinService.getService();

        ModManagerImpl modManager = new ModManagerImpl(results, service, new MixinAgentAccess(service, instrumentation));
        instrumentation.addTransformer(new MixinClassFileTransformer(modManager, service));

        service.moveToPhase(Phase.PREINIT);

        MixinEnvironment.getEnvironment(Phase.PREINIT).setOption(Option.DISABLE_REFMAP, false);
    }

    public static void setLogLevel(Level level) {
        Logger root = Logger.getLogger("");
        root.setLevel(level);
        for (Handler handler : root.getHandlers()) {
            handler.setLevel(level);
        }
    }

    private static Path steamDir() {
        Path directory = Paths.get("").toAbsolutePath(), name;
        while (directory != null) {
            name = directory.getFileName();
            if (name == null || !name.toString().toLowerCase().equals("steamapps")) {
                directory = directory.getParent();
                continue;
            }
            Path workshop = directory.resolve("workshop/content/1162750");
            if (Files.isDirectory(workshop)) {
                return workshop;
            }
            // No need to go further, we are at the correct location already
            break;
        }
        return null;
    }

    private static boolean prepare() {
        try {
            agentJar = Path.of(MixinAgent.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (URISyntaxException _ignore) {
            return false;
        }
        userDataDir = agentJar.getParent().getParent();
        settings = new JsonEditor(userDataDir.resolve("settings/LauncherSettings.txt"));
        try {
            settings.read();
        } catch (IOException _ignore) {
            return false;
        }
        settings.getList("MODS").ifPresent(mods -> activeMods = mods);
        return true;
    }

    private static void uninstallAgent() {
        System.out.println("[MixinLoader] Uninstalling agent because mod was not available or libraries failed to load.");
        settings.getList("JVM_ARGS3").ifPresent(args -> {
            String agent;
            for (int i = 0; i < args.size(); i++) {
                agent = args.get(i);
                if (!agent.startsWith(AGENT_PREFIX) || !agent.endsWith("MixinAgent.jar")) {
                    continue;
                }
                args.remove(i--);
            }
            settings.setList("JVM_ARGS3", args);
            try {
                settings.write();
            } catch (IOException _ignore) {
                _ignore.printStackTrace(System.err);
            }
        });
    }

    private static boolean isModAvailable() {
        try {
            Class.forName("me.lauriichan.songsofsyx.mixin.mod.ScriptInstanceDummy");
            return true;
        } catch (ClassNotFoundException nfe) {
            return false;
        }
    }

}
