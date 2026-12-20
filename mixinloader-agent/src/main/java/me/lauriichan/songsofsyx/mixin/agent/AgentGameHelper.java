package me.lauriichan.songsofsyx.mixin.agent;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Collectors;

import launcher.LSettings;
import me.lauriichan.songsofsyx.mixin.modloader.GameStarter;

final class AgentGameHelper {

    private AgentGameHelper() {
        throw new UnsupportedOperationException();
    }

    public static enum OS {

        WINDOWS("exe"),
        MAC,
        LINUX,
        UNKNOWN;

        public static final OS CURRENT = detect();

        private static OS detect() {
            String os = System.getProperty("os.name").toLowerCase();
            if (os.contains("win")) {
                return OS.WINDOWS;
            }
            if (os.contains("mac")) {
                return OS.MAC;
            }
            if (os.contains("nix") || os.contains("nux") || os.contains("aix")) {
                return OS.LINUX;
            }
            return OS.UNKNOWN;
        }

        private final String executableSuffix;

        private OS() {
            this(null);
        }

        private OS(String executableSuffix) {
            this.executableSuffix = executableSuffix != null ? "." + executableSuffix : null;
        }

        public String asExecutable(String path) {
            if (executableSuffix == null || path.endsWith(executableSuffix)) {
                return path;
            }
            return path + executableSuffix;
        }

    }

    static void restartWithoutClasspath(ModFinder.GameVersion gameVersion) {
        String[] jvmArgs = new LSettings().jvmArguments.get();
        int offset = OS.CURRENT == OS.MAC ? 1 : 0;
        String[] command = new String[jvmArgs.length + 4 + offset];
        System.arraycopy(jvmArgs, 0, command, 1, jvmArgs.length);
        command[0] = OS.CURRENT.asExecutable(
            ProcessHandle.current().info().command().orElse(Path.of(System.getProperty("java.home"), "bin", "java").toString()));
        if (offset != 0) {
            command[jvmArgs.length + offset] = "-XstartOnFirstThread";
        }
        String baseGamePath = new File("").getAbsolutePath();
        String pathSeparator = System.getProperty("path.separator");
        command[jvmArgs.length + offset + 1] = "-Dmixinloader.game.classpath=" + Arrays.stream(System.getProperty("java.class.path").split(pathSeparator))
            .filter(str -> str.startsWith(baseGamePath)).collect(Collectors.joining(pathSeparator));
        command[jvmArgs.length + offset + 2] = "-Dmixinloader.game.version=" + gameVersion;
        command[jvmArgs.length + offset + 3] = GameStarter.class.getName();
        try {
            new ProcessBuilder(command).inheritIO().start();
        } catch (IOException _ignore) {
        }
        System.exit(0);
    }

}
