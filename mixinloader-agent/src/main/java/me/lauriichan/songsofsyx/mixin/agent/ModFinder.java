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
    
    public static record GameVersion(int major, int minor, int patch) implements Comparable<GameVersion> {
        
        public static final GameVersion of(String string) {
            if (string.startsWith("V")) {
                // Parser folder version
                String[] parts = string.substring(1).split("_");
                switch (parts.length) {
                case 1:
                    return new GameVersion(0, Integer.parseInt(parts[0]), 0);
                case 2:
                    return new GameVersion(0, Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
                default:
                    if (parts.length == 0) {
                        return null;
                    }
                    return new GameVersion(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
                }
            }
            String[] parts = string.split("\\.");
            switch (parts.length) {
            case 1:
                return new GameVersion(Integer.parseInt(parts[0]), 0, 0);
            case 2:
                return new GameVersion(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), 0);
            default:
                if (parts.length == 0) {
                    return null;
                }
                return new GameVersion(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
            }
        }

        @Override
        public int compareTo(final GameVersion version) {
            int compare = Integer.compare(major, version.major);
            if (compare != 0) {
                return compare;
            }
            compare = Integer.compare(minor, version.minor);
            if (compare != 0) {
                return compare;
            }
            return Integer.compare(patch, version.patch);
        }

        @Override
        public final String toString() {
            return new StringBuilder().append(major).append('.').append(minor).append('.').append(patch).toString();
        }
        
    }

    public static record ModInfo(String name, String description, String version, String author, String info, GameVersion targetedGameVersion,
        int textureCacheSize, JsonEditor editor) {}

    public static record Mod(String id, ModInfo info, Path directory, Path versionDirectory, List<File> jars) {}

    public static record ModResult(String id, Path directory, Mod mod, ModDiscoveryException error) {}

    private final Path[] directories;
    private final GameVersion gameVersion;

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
    
    public GameVersion gameVersion() {
        return gameVersion;
    }
    
    private GameVersion detectGameVersion() {
        String gameVersionStr = System.getProperty("mixinloader.game.version");
        if (gameVersionStr != null) {
            return GameVersion.of(gameVersionStr);
        }
        return GameVersion.of(VERSION.VERSION_STRING);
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

                GameVersion bestVersion = null;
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
                        try {
                            GameVersion folderVersion = GameVersion.of(name);
                            if (folderVersion == null) {
                                continue;
                            }
                            int suitability = gameVersion.compareTo(folderVersion);
                            if (suitability < 0) {
                                continue;
                            }
                            if (bestVersion == null || suitability == 0 || bestVersion.compareTo(folderVersion) < 0) {
                                bestVersion = folderVersion;
                                versionDirectory = path;
                                if (suitability == 0) {
                                    break;
                                }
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
                if (bestVersion == null || versionDirectory == null) {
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
