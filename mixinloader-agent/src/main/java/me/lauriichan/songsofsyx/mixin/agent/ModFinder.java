package me.lauriichan.songsofsyx.mixin.agent;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import game.VERSION;

public final class ModFinder {

    public static record Mod(String name, String description, String version, Path directory, List<File> jars) {}

    private final Path[] directories;
    private final String scriptPath;

    public ModFinder(Path... directories) {
        ArrayList<Path> paths = new ArrayList<>(directories.length);
        for (Path directory : directories) {
            if (directory != null && Files.isDirectory(directory)) {
                paths.add(directory);
            }
        }
        this.directories = paths.toArray(Path[]::new);
        this.scriptPath = "V" + VERSION.versionMajor(VERSION.VERSION) + "/script";
    }

    public Mod findMod(String modName) {
        for (Path directory : directories) {
            directory = directory.resolve(modName);
            if (!Files.isDirectory(directory)) {
                continue;
            }
            ArrayList<File> files = new ArrayList<>();
            try (Stream<Path> dirFiles = Files.list(directory.resolve(scriptPath))) {
                dirFiles.forEach(path -> {
                    if (!Files.isRegularFile(path) || !path.getFileName().toString().endsWith(".jar")) {
                        return;
                    }
                    files.add(path.toFile());
                });
            } catch (IOException _ignore) {
                return null;
            }
            SettingsEditor editor = new SettingsEditor(directory.resolve("_Info.txt"));
            try {
                editor.read();
            } catch (IOException _ignore) {
                return null;
            }
            String name = editor.getString("NAME").orElse(null);
            String version = editor.getString("VERSION").orElse(null);
            String description = editor.getString("DESC").orElse("");
            if (name == null || version == null || files.isEmpty()) {
                return null;
            }
            return new Mod(name, description, version, directory, files);
        }
        return null;
    }

}
