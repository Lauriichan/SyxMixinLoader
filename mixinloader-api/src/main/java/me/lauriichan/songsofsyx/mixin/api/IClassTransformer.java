package me.lauriichan.songsofsyx.mixin.api;

import org.spongepowered.asm.service.ITreeClassTransformer;

/**
 * Allows to transform classes
 */
public interface IClassTransformer extends ITreeClassTransformer {

    @Override
    default String getName() {
        return getClass().getName();
    }

    @Override
    default boolean isDelegationExcluded() {
        return false;
    }
    
    boolean isApplicable(String className);

}
