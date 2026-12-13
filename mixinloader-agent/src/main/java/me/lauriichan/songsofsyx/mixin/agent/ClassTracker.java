package me.lauriichan.songsofsyx.mixin.agent;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.spongepowered.asm.service.IClassTracker;

public final class ClassTracker implements IClassTracker {

    private final Set<String> loaded = ConcurrentHashMap.newKeySet();
    private final Set<String> invalid = ConcurrentHashMap.newKeySet();
    private final Set<String> exclusions = ConcurrentHashMap.newKeySet();

    final void markLoaded(String className) {
        loaded.add(className);
    }

    public final void exclude(String prefix) {
        exclusions.add(prefix);
    }

    @Override
    public void registerInvalidClass(String className) {
        invalid.add(className);
    }

    @Override
    public boolean isClassLoaded(String className) {
        return loaded.contains(className);
    }

    @Override
    public String getClassRestrictions(String className) {
        for (String exclusion : exclusions) {
            if (className.startsWith(exclusion)) {
                return "PACKAGE_TRANSFORMER_EXCLUSION";
            }
        }
        return "";
    }

}
