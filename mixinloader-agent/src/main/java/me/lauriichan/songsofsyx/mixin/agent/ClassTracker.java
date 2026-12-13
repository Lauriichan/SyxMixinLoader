package me.lauriichan.songsofsyx.mixin.agent;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.stream.Collectors;

import org.spongepowered.asm.service.IClassTracker;

public final class ClassTracker implements IClassTracker {

    public static enum ExclusionType {

        TRANSFORMER("PACKAGE_TRANSFORMER_EXCLUSION"),
        CLASSLOADER("PACKAGE_CLASSLOADER_EXCLUSION");

        private final String restriction;

        private ExclusionType(String restriction) {
            this.restriction = restriction;
        }

        public String restriction() {
            return restriction;
        }

    }

    private static final ExclusionType[] ALL = ExclusionType.values();

    private final Set<String> loaded = ConcurrentHashMap.newKeySet();
    private final Set<String> invalid = ConcurrentHashMap.newKeySet();

    private final ConcurrentHashMap<String, CopyOnWriteArraySet<ExclusionType>> exclusions = new ConcurrentHashMap<>();

    final void markLoaded(String className) {
        loaded.add(className);
    }

    public final void excludeAll(String prefix) {
        exclude(prefix, ALL);
    }

    public final void exclude(String prefix, ExclusionType type, ExclusionType... types) {
        if (type == null || types.length == 0) {
            return;
        }
        CopyOnWriteArraySet<ExclusionType> set = exclusions.get(prefix);
        boolean put;
        if (put = (set == null)) {
            set = new CopyOnWriteArraySet<>();
        }
        int size = set.size();
        set.add(type);
        if (types != null && types.length != 0) {
            for (ExclusionType additionalType : types) {
                set.add(additionalType);
            }
        }
        if (!put || set.size() == size || set.isEmpty()) {
            return;
        }
        exclusions.put(prefix, set);
    }

    public final void exclude(String prefix, ExclusionType[] types) {
        if (types == null || types.length == 0) {
            return;
        }
        CopyOnWriteArraySet<ExclusionType> set = exclusions.get(prefix);
        boolean put;
        if (put = (set == null)) {
            set = new CopyOnWriteArraySet<>();
        }
        int size = set.size();
        for (ExclusionType type : types) {
            set.add(type);
        }
        if (!put || set.size() == size || set.isEmpty()) {
            return;
        }
        exclusions.put(prefix, set);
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
        for (ConcurrentHashMap.Entry<String, CopyOnWriteArraySet<ExclusionType>> entry : exclusions.entrySet()) {
            if (className.startsWith(entry.getKey())) {
                return entry.getValue().stream().map(ExclusionType::restriction).collect(Collectors.joining(","));
            }
        }
        return "";
    }

}
