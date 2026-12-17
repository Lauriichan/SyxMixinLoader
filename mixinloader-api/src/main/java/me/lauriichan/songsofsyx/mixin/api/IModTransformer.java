package me.lauriichan.songsofsyx.mixin.api;

import java.util.Optional;

import it.unimi.dsi.fastutil.objects.ObjectList;
import me.lauriichan.songsofsyx.mixin.api.IModDescription.Dependency;

public interface IModTransformer {

    public static interface ITransformableMod {

        String modId();

        void modId(String modId);

        ObjectList<Dependency> dependencies();
        
        Optional<Dependency> findDependency(String dependencyId);

        default void addDependency(String dependencyId) {
            addDependency(dependencyId, "*", true);
        }

        default void addDependency(String dependencyId, boolean required) {
            addDependency(dependencyId, "*", required);
        }

        void addDependency(String dependencyId, String version, boolean required);
        
        void removeDependency(String dependencyId);

    }

    void transform(ITransformableMod mod);

    boolean transforms(String modId);

}
