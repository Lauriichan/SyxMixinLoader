package me.lauriichan.songsofsyx.mixin.modloader.util;

import java.util.function.Predicate;
import java.util.regex.Pattern;

import me.lauriichan.songsofsyx.mixin.api.IModDescription.Version;
import me.lauriichan.songsofsyx.mixin.api.IModDescription.Dependency;

public final class DependencyParser {

    public static final Predicate<String> ID_PATTERN = Pattern.compile("[a-z0-9_.]+").asMatchPredicate();

    private DependencyParser() {
        throw new UnsupportedOperationException();
    }

    public static Dependency parseDependency(String dependencyId, String version, boolean required) {
        if (dependencyId == null || dependencyId.isBlank()) {
            throw new IllegalArgumentException("Dependency id can not be null or empty");
        }
        dependencyId = dependencyId.toLowerCase();
        if (!ID_PATTERN.test(dependencyId)) {
            throw new IllegalArgumentException(
                "Dependency id '%s' is invalid, it has to comply with the pattern [a-z0-9_.]+".formatted(dependencyId));
        }
        int rangeIdx;
        Version min, max = Version.ANY;
        if ((rangeIdx = version.indexOf('-')) == -1) {
            min = parseDependencyVersion(dependencyId, "min", version);
            max = Version.ANY;
        } else {
            min = parseDependencyVersion(dependencyId, "min", version.substring(0, rangeIdx));
            max = parseDependencyVersion(dependencyId, "max", version.substring(rangeIdx + 1));
        }
        return new Dependency(dependencyId, version, min, max, required);
    }

    private static Version parseDependencyVersion(String dependencyId, String type, String string) {
        final String[] parts = string.split("\\.");
        if (parts.length > 3) {
            throw new IllegalArgumentException("Invalid version string '" + string + "' for dependency '" + dependencyId + "'");
        }
        int major = parseDependencyVersionComponent(dependencyId, type + "-major", parts[0]), minor = 0, patch = 0;
        if (major == -1) {
            return Version.ANY;
        }
        if (parts.length >= 2) {
            minor = parseDependencyVersionComponent(dependencyId, type + "-minor", parts[1]);
            if (parts.length >= 3 && minor != -1) {
                patch = parseDependencyVersionComponent(dependencyId, type + "-patch", parts[2]);
            }
        }
        return new Version(major, minor, patch);
    }

    private static int parseDependencyVersionComponent(final String dependencyId, final String name, final String component) {
        if ("*".equals(component)) {
            return -1;
        }
        try {
            final int value = Integer.parseInt(component);
            if (value < 0) {
                throw new IllegalArgumentException("Invalid " + name + " version component '" + value + "' for dependency '" + dependencyId
                    + "', must be zero or positive");
            }
            return value;
        } catch (final NumberFormatException nfe) {
            throw new IllegalArgumentException(
                "Failed to parse " + name + " version component: '" + component + "' for dependency '" + dependencyId + "'", nfe);
        }
    }

}
