package me.lauriichan.songsofsyx.mixin.agent;

import java.util.List;

import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.spongepowered.asm.util.Annotations;

import me.lauriichan.songsofsyx.mixin.api.ModManager;
import me.lauriichan.songsofsyx.mixin.api.annotation.Mod.ModState;
import me.lauriichan.songsofsyx.mixin.api.annotation.Mod.SearchMode;
import me.lauriichan.songsofsyx.mixin.api.annotation.OnlyIf;

final class AnnotationScanner {

    private static final ModManager MOD_MANAGER = ModManager.get();
    private static final String ONLY_IF_DESCRIPTOR = Type.getDescriptor(OnlyIf.class);

    public static boolean shouldBeExcluded(List<AnnotationNode> annotations) {
        if (annotations == null) {
            return false;
        }
        for (AnnotationNode annotation : annotations) {
            if (!ONLY_IF_DESCRIPTOR.equals(annotation.desc)) {
                continue;
            }
            List<AnnotationNode> modAnnotations = Annotations.getValue(annotation, "mod");
            if (modAnnotations != null && modExclude(modAnnotations)) {
                return true;
            }
            // Early exit
            return false;
        }
        return false;
    }

    private static boolean modExclude(List<AnnotationNode> annotations) {
        for (AnnotationNode annotation : annotations) {
            String modIdOrName = Annotations.getValue(annotation, "value");
            SearchMode searchMode = Annotations.getValue(annotation, "searchMode", SearchMode.class, SearchMode.ANY);
            ModState state = Annotations.getValue(annotation, "state", ModState.class, ModState.LOADED);
            if ((state == ModState.LOADED) != switch (searchMode) {
            default:
            case ANY:
                yield MOD_MANAGER.isAnyModActive(modIdOrName);
            case ID:
                yield MOD_MANAGER.isModIdActive(modIdOrName);
            case NAME:
                yield MOD_MANAGER.isModNameActive(modIdOrName);
            }) {
                return true;
            }
        }
        return false;
    }

    private AnnotationScanner() {
        throw new UnsupportedOperationException();
    }

}
