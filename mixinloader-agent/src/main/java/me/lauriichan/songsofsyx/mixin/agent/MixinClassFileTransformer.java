package me.lauriichan.songsofsyx.mixin.agent;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.IllegalClassFormatException;
import java.security.ProtectionDomain;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.transformers.MixinClassReader;
import org.spongepowered.asm.transformers.MixinClassWriter;

final class MixinClassFileTransformer implements ClassFileTransformer {

    private final IMixinTransformer transformer;
    private final MixinService service;
    private final ClassTracker tracker;

    public MixinClassFileTransformer(MixinService service) {
        this.service = service;
        this.transformer = service.getTransformer();
        this.tracker = (ClassTracker) service.getClassTracker();
    }

    @Override
    public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined, ProtectionDomain protectionDomain,
        byte[] classfileBuffer) throws IllegalClassFormatException {
        if (className == null || classfileBuffer == null) {
            return null;
        }
        className = className.replace('/', '.');
        if (!tracker.getClassRestrictions(className).isEmpty()) {
            return null;
        }
        service.setCurrentLoader(loader);
        if (!service.hasTransformers()) {
            byte[] newBytes = transformer.transformClassBytes(className, className, classfileBuffer);
            return newBytes == classfileBuffer ? null : newBytes;
        }
        ClassNode node = new ClassNode();
        new MixinClassReader(classfileBuffer, className).accept(node, ClassReader.EXPAND_FRAMES);
        boolean modified = service.runTransformers(className, node);
        modified |= transformer.transformClass(MixinEnvironment.getCurrentEnvironment(), className, node);
        if (!modified) {
            return null;
        }
        MixinClassWriter writer = new MixinClassWriter(ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
        node.accept(node);
        return writer.toByteArray();
    }

}
