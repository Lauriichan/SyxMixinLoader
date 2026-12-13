package me.lauriichan.songsofsyx.mixin.api;

/**
 * Allows access to agent related methods and classes
 */
public interface IMixinAgentAccess {

    void excludeFromModifications(String packagePrefix);
    
    IMixinInstrumentation instrumentation();

}
