package me.lauriichan.songsofsyx.mixin.agent;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Stream;

import game.VERSION;
import me.lauriichan.songsofsyx.mixin.modloader.ModDiscoveryException;

public final class ModFinder {

    public static record ModInfo(String name, String description, String version, String author, String info, int targetedGameVersion,
        int textureCacheSize, JsonEditor editor) {}

    public static record Mod(String id, ModInfo info, Path directory, Path versionDirectory, List<File> jars) {}

    public static record ModResult(String id, Path directory, Mod mod, ModDiscoveryException error) {}

    private final Path[] directories;
    private final int gameVersion;

    public ModFinder(Path... directories) {
        ArrayList<Path> paths = new ArrayList<>(directories.length);
        for (Path directory : directories) {
            if (directory != null && Files.isDirectory(directory)) {
                paths.add(directory);
            }
        }
        this.directories = paths.toArray(Path[]::new);
        this.gameVersion = detectGameVersion();
    }
    
    public int gameVersion() {
        return gameVersion;
    }
    
    private int detectGameVersion() {
        String gameVersionStr = System.getProperty("mixinloader.game.version");
        if (gameVersionStr != null) {
            return Integer.parseInt(gameVersionStr);
        }
        return VERSION.versionMajor(VERSION.VERSION);
    }

    public ModResult findMod(String modId) {
        ModResult result = null, tmp = null;
        for (Path directory : directories) {
            try {
                directory = directory.resolve(modId);
                if (!Files.isDirectory(directory)) {
                    continue;
                }
                ArrayList<File> files = new ArrayList<>();

                int bestVersion = -1;
                Path versionDirectory = null;
                try (Stream<Path> dirFiles = Files.list(directory)) {
                    Iterator<Path> dirIter = dirFiles.iterator();
                    String name;
                    while (dirIter.hasNext()) {
                        Path path = dirIter.next();
                        if (!Files.isDirectory(path)) {
                            continue;
                        }
                        name = path.getFileName().toString();
                        if (name.charAt(0) != 'V') {
                            continue;
                        }
                        int folderVersion;
                        try {
                            folderVersion = Integer.parseInt(name.substring(1));
                            if (folderVersion > bestVersion && folderVersion < gameVersion) {
                                bestVersion = folderVersion;
                                versionDirectory = path;
                            } else if (folderVersion == gameVersion) {
                                bestVersion = gameVersion;
                                versionDirectory = path;
                                break;
                            }
                        } catch (RuntimeException _ignore) {
                        }
                    }
                } catch (IOException exp) {
                    if (result != null && result.error == null) {
                        continue;
                    }
                    tmp = new ModResult(modId, directory, null,
                        new ModDiscoveryException(modId, directory, "Couldn't determine targeted game version", exp));
                    continue;
                }
                if (bestVersion == -1 || versionDirectory == null) {
                    return null;
                }
                try (Stream<Path> scriptFolderFiles = Files.list(versionDirectory.resolve("script"))) {
                    scriptFolderFiles.forEach(path -> {
                        if (!Files.isRegularFile(path) || !path.getFileName().toString().endsWith(".jar")) {
                            return;
                        }
                        files.add(path.toFile());
                    });
                } catch (IOException _ignore) {
                }
                JsonEditor editor = new JsonEditor(directory.resolve("_Info.txt"));
                try {
                    editor.read();
                } catch (IOException exp) {
                    tmp = new ModResult(modId, directory, null,
                        new ModDiscoveryException(modId, directory, "Unable to read _Info.txt", exp));
                }
                String name = editor.getString("NAME").orElse("???");
                String description = editor.getString("DESC").orElse("???");
                String version = editor.getString("VERSION").orElse("???");
                String author = editor.getString("AUTHOR").orElse("???");
                String info = editor.getString("INFO").orElse("???");
                int textureCacheSize = editor.getNumber("TEXTURE_CACHE_SIZE").orElse(4096).intValue();
                if (textureCacheSize != 4096 && textureCacheSize != 8192 && textureCacheSize != 16384) {
                    tmp = new ModResult(modId, directory, null, new ModDiscoveryException(modId, directory,
                        "TEXTURE_CACHE_SIZE out of range - Accepted values are 4096, 8192 and 16384"));
                    continue;
                }
                tmp = new ModResult(modId, directory,
                    new Mod(modId, new ModInfo(name, description, version, author, info, bestVersion, textureCacheSize, editor), directory,
                        versionDirectory, files),
                    null);
            } finally {
                if (tmp != null && (result == null || tmp.error == null && result.error != null)) {
                    result = tmp;
                    if (result.error == null) {
                        break;
                    }
                    continue;
                }
            }
        }
        return result;
    }

}
