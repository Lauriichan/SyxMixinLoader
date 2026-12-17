package me.lauriichan.songsofsyx.mixin.modloader.util;

import org.spongepowered.asm.logging.ILogger;

import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectArraySet;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectLists;
import me.lauriichan.songsofsyx.mixin.api.IMod;
import me.lauriichan.songsofsyx.mixin.api.IModDescription.Dependency;
import me.lauriichan.songsofsyx.mixin.api.IModDescription.Version;

public class DependencyGraph<M extends IMod> {
    
    private static class Node<M extends IMod> {

        private final M mod;

        private final ObjectArrayList<Dependency> unsatisfied = new ObjectArrayList<>();
        private final ObjectArrayList<Dependency> versionMismatch = new ObjectArrayList<>();

        Node(final M mod) {
            this.mod = mod;
        }

        public String fileName() {
            return mod.directory().toString();
        }

        public String id() {
            return mod.description().id();
        }

        public ObjectList<Dependency> dependencies() {
            return mod.description().dependencies();
        }

        public Version version() {
            return mod.description().version();
        }

    }

    private final Object2ObjectArrayMap<String, Node<M>> nodes = new Object2ObjectArrayMap<>();

    private final ObjectArrayList<Node<M>> loaded = new ObjectArrayList<>();

    private final ObjectArrayList<Node<M>> duplicate = new ObjectArrayList<>();
    private final ObjectArrayList<Node<M>> cyclic = new ObjectArrayList<>();
    private final ObjectArrayList<Node<M>> unsatisfied = new ObjectArrayList<>();
    private final ObjectArrayList<Node<M>> dontLoad = new ObjectArrayList<>();

    private final ObjectArrayList<Node<M>> sorted = new ObjectArrayList<>();
    private final ObjectArrayList<Node<M>> visited = new ObjectArrayList<>();
    private final ObjectArraySet<String> notFound = new ObjectArraySet<>();

    private boolean isCyclic = false;

    public DependencyGraph(final ObjectList<M> list) {
        for (final M entry : list) {
            final Node<M> node = new Node<>(entry);
            if (nodes.containsKey(node.id())) {
                duplicate.add(node);
                continue;
            }
            loaded.add(node);
            nodes.put(node.id(), node);
        }
        sort();
    }

    private void sort() {
        while (true) {
            dontLoad.clear();
            for (final Node<M> node : loaded) {
                visit(node);
            }
            if (dontLoad.isEmpty()) {
                break;
            }
            for (final Node<M> node : dontLoad) {
                loaded.remove(node);
            }
            sorted.clear();
            visited.clear();
        }
    }

    private void visit(final Node<M> node) {
        if (dontLoad.contains(node)) {
            return;
        }
        if (visited.contains(node)) {
            if (sorted.contains(node)) {
                return;
            }
            isCyclic = true;
            cyclic.add(node);
            dontLoad.add(node);
            return;
        }
        visited.add(node);
        boolean notAllowedToLoad = false;
        for (final Dependency dependency : node.dependencies()) {
            final Node<M> depNode = nodes.get(dependency.id());
            if (depNode == null || !loaded.contains(depNode)) {
                if (!dependency.required()) {
                    continue;
                }
                notAllowedToLoad = true;
                if (depNode == null) {
                    notFound.add(dependency.id());
                }
                node.unsatisfied.add(dependency);
                continue;
            }
            if (!dependency.isSatisfied(depNode.version())) {
                notAllowedToLoad = true;
                node.versionMismatch.add(dependency);
                continue;
            }
            visit(depNode);
        }
        if (notAllowedToLoad) {
            unsatisfied.add(node);
            dontLoad.add(node);
            return;
        }
        sorted.add(node);
    }

    public boolean isCyclic() {
        return isCyclic;
    }

    public ObjectList<M> sorted() {
        return ObjectLists.unmodifiable(loaded.stream().map(node -> node.mod).collect(ObjectArrayList.toList()));
    }

    public void printReport(final ILogger logger) {
        logger.info(" ____| Mod dependency resolution report");
        logger.info("/");
        logger.info("| Resolved ({}):", nodes.size());
        for (final Node<M> node : nodes.values()) {
            if (node.fileName() == null) {
                logger.info("| - {}", node.id());
            } else {
                logger.info("| - {} ({})", node.id(), node.fileName());
            }
        }
        logger.info("|");
        logger.info("| Loadable ({}):", loaded.size());
        for (final Node<M> node : loaded) {
            if (node.fileName() == null) {
                logger.info("| - {}", node.id());
            } else {
                logger.info("| - {} ({})", node.id(), node.fileName());
            }
        }
        logger.info("|");
        logger.info("| Cyclic: {}", isCyclic ? "Yes" : "No");
        if (isCyclic) {
            logger.info("| Cyclics ({}):", cyclic.size());
            for (final Node<M> node : cyclic) {
                logger.info("| - {} ({})", node.id(), node.fileName());
            }
        }
        logger.info("|");
        logger.info("| Duplicates ({}):", duplicate.size());
        for (final Node<M> node : duplicate) {
            logger.info("| - {} ({})", node.id(), node.fileName());
        }
        logger.info("|");
        logger.info("| Unsatisfied ({}):", unsatisfied.size());
        for (final Node<M> node : unsatisfied) {
            logger.info("| - {} ({}):", node.id(), node.fileName());
            if (!node.unsatisfied.isEmpty()) {
                logger.info("|   Missing ({}):", node.unsatisfied.size());
                for (final Dependency dependency : node.unsatisfied) {
                    logger.info("|   - {}@{}", dependency.id(), dependency.versionString());
                }
            }
            if (!node.versionMismatch.isEmpty()) {
                logger.info("|   Version mismatch ({}):", node.versionMismatch.size());
                for (final Dependency dependency : node.versionMismatch) {
                    logger.info("|   - {}@{} (found {})", dependency.id(), dependency.versionString(),
                        nodes.get(dependency.id()).version());
                }
            }
        }
        logger.info("|");
        logger.info("\\____");
        logger.info("     | Mod dependency resolution report");
    }

}
