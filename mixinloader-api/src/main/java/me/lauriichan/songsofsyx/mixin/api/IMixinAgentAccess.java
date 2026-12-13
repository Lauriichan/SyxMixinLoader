package me.lauriichan.songsofsyx.mixin.api;

//import java.lang.instrument.Instrumentation;

/**
 * Allows access to agent related methods and classes
 */
public interface IMixinAgentAccess {

    void excludeFromModifications(String packagePrefix);
    
    IMixinInstrumentation instrumentation();

}
