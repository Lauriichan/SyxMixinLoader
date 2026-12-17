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
import org.spongepowered.asm.util.asm.ASM;

import me.lauriichan.songsofsyx.mixin.agent.ClassTracker.ExclusionType;
import me.lauriichan.songsofsyx.mixin.api.IClassTransformer;
import me.lauriichan.songsofsyx.mixin.modloader.ModManagerImpl;
import net.fabricmc.accesswidener.AccessWidener;
import net.fabricmc.accesswidener.AccessWidenerClassVisitor;

final class MixinClassFileTransformer implements ClassFileTransformer {

    private final IMixinTransformer transformer;
    private final MixinService service;
    private final ClassTracker tracker;
    private final AccessWidener widener;

    public MixinClassFileTransformer(ModManagerImpl modManager, MixinService service) {
        this.service = service;
        this.transformer = service.getTransformer();
        this.tracker = (ClassTracker) service.getClassTracker();
        this.widener = service.accessWidener();
    }

    @Override
    public byte[] transform(ClassLoader loader, String classPath, Class<?> classBeingRedefined, ProtectionDomain protectionDomain,
        byte[] classfileBuffer) throws IllegalClassFormatException {
        if (loader == null || classPath == null || classfileBuffer == null) {
            return null;
        }
        String className = classPath.replace('/', '.');
        if (tracker.getClassRestrictions(className).contains(ExclusionType.TRANSFORMER.restriction())) {
            return null;
        }
        service.setCurrentLoader(loader);
        boolean widen = widener.getTargets().contains(className);
        var transformerList = service.applicableTransformers(className);
        if (!widen && transformerList == null) {
            byte[] newBytes = transformer.transformClassBytes(className, className, classfileBuffer);
            return newBytes == classfileBuffer ? null : newBytes;
        }
        ClassNode node = new ClassNode();
        new MixinClassReader(classfileBuffer, className)
            .accept(widen ? AccessWidenerClassVisitor.createClassVisitor(ASM.API_VERSION, node, widener) : node, ClassReader.EXPAND_FRAMES);
        boolean modified = widen;
        if (transformerList != null) {
            for (IClassTransformer transformer : transformerList) {
                modified |= transformer.transformClassNode(className, className, node);
            }
        }
        modified |= transformer.transformClass(MixinEnvironment.getCurrentEnvironment(), className, node);
        if (!modified) {
            return null;
        }
        MixinClassWriter writer = new MixinClassWriter(ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
        node.accept(writer);
        return writer.toByteArray();
    }

}
