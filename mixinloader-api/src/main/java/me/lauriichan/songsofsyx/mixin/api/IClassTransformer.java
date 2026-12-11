package me.lauriichan.songsofsyx.mixin.api;

import org.spongepowered.asm.service.ITreeClassTransformer;

@FunctionalInterface
public interface IClassTransformer extends ITreeClassTransformer {

    @Override
    default String getName() {
        return getClass().getName();
    }

    @Override
    default boolean isDelegationExcluded() {
        return false;
    }

}
