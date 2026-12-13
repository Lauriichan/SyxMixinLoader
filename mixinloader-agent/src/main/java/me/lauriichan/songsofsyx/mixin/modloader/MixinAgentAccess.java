package me.lauriichan.songsofsyx.mixin.modloader;

import java.lang.instrument.ClassDefinition;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.lang.instrument.UnmodifiableClassException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import me.lauriichan.songsofsyx.mixin.agent.ClassTracker;
import me.lauriichan.songsofsyx.mixin.agent.MixinService;
import me.lauriichan.songsofsyx.mixin.agent.ClassTracker.ExclusionType;
import me.lauriichan.songsofsyx.mixin.api.IMixinAgentAccess;
import me.lauriichan.songsofsyx.mixin.api.IMixinInstrumentation;

final class MixinAgentAccess implements IMixinAgentAccess {

    private static class RestrictedInstrumentation implements IMixinInstrumentation {

        private final Instrumentation delegate;

        public RestrictedInstrumentation(Instrumentation delegate) {
            this.delegate = delegate;
        }

        @Override
        public void addTransformer(ClassFileTransformer transformer, boolean canRetransform) {
            delegate.addTransformer(transformer, canRetransform);
        }

        @Override
        public void addTransformer(ClassFileTransformer transformer) {
            delegate.addTransformer(transformer);
        }

        @Override
        public boolean removeTransformer(ClassFileTransformer transformer) {
            return delegate.removeTransformer(transformer);
        }

        @Override
        public boolean isRetransformClassesSupported() {
            return delegate.isRetransformClassesSupported();
        }

        @Override
        public void retransformClasses(Class<?>... classes) throws UnmodifiableClassException {
            delegate.retransformClasses(classes);
        }

        @Override
        public boolean isRedefineClassesSupported() {
            return delegate.isRedefineClassesSupported();
        }

        @Override
        public void redefineClasses(ClassDefinition... definitions) throws ClassNotFoundException, UnmodifiableClassException {
            delegate.redefineClasses(definitions);
        }

        @Override
        public boolean isModifiableClass(Class<?> theClass) {
            return delegate.isModifiableClass(theClass);
        }

        @SuppressWarnings("rawtypes")
        @Override
        public Class[] getAllLoadedClasses() {
            return delegate.getAllLoadedClasses();
        }

        @SuppressWarnings("rawtypes")
        @Override
        public Class[] getInitiatedClasses(ClassLoader loader) {
            return delegate.getInitiatedClasses(loader);
        }

        @Override
        public long getObjectSize(Object objectToSize) {
            return delegate.getObjectSize(objectToSize);
        }

        @Override
        public boolean isNativeMethodPrefixSupported() {
            return delegate.isNativeMethodPrefixSupported();
        }

        @Override
        public void setNativeMethodPrefix(ClassFileTransformer transformer, String prefix) {
            delegate.setNativeMethodPrefix(transformer, prefix);
        }

        @Override
        public void redefineModule(Module module, Set<Module> extraReads, Map<String, Set<Module>> extraExports,
            Map<String, Set<Module>> extraOpens, Set<Class<?>> extraUses, Map<Class<?>, List<Class<?>>> extraProvides) {
            delegate.redefineModule(module, extraReads, extraExports, extraOpens, extraUses, extraProvides);
        }

        @Override
        public boolean isModifiableModule(Module module) {
            return delegate.isModifiableModule(module);
        }

    }

    private final ClassTracker tracker;
    private final IMixinInstrumentation instrumentation;

    MixinAgentAccess(MixinService service, Instrumentation instrumentation) {
        this.tracker = (ClassTracker) service.getClassTracker();
        this.instrumentation = new RestrictedInstrumentation(instrumentation);
    }

    @Override
    public void excludeFromModifications(String packagePrefix) {
        tracker.exclude(packagePrefix, ExclusionType.TRANSFORMER);
    }

    @Override
    public IMixinInstrumentation instrumentation() {
        return instrumentation;
    }

}
