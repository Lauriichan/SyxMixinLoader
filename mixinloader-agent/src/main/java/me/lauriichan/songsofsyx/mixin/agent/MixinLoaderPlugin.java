package me.lauriichan.songsofsyx.mixin.agent;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.logging.ILogger;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class MixinLoaderPlugin implements IMixinConfigPlugin {

    private final MixinService service = (MixinService) org.spongepowered.asm.service.MixinService.getService();
    private final ILogger logger = service.getLogger("MixinLoaderPlugin");

    private IMixinConfigPlugin delegate;

    @Override
    public void onLoad(String mixinPackage) {
        String originalPluginPath = service.originalPlugin(mixinPackage);
        if (originalPluginPath == null) {
            return;
        }
        try {
            this.delegate = (IMixinConfigPlugin) service.getClassProvider().findClass(originalPluginPath, true).getDeclaredConstructor()
                .newInstance();
        } catch (ReflectiveOperationException e) {
            logger.error("Failed to instantiate original mixin plugin: {}", originalPluginPath, e);
            return;
        }
        this.delegate.onLoad(mixinPackage);
    }

    @Override
    public String getRefMapperConfig() {
        return delegate != null ? delegate.getRefMapperConfig() : null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (delegate != null && !delegate.shouldApplyMixin(targetClassName, mixinClassName)) {
            return false;
        }
        try {
            if (excludesMixin(mixinClassName)) {
                return false;
            }
            int index = mixinClassName.length();
            while ((index = mixinClassName.lastIndexOf('$', index - 1)) != -1) {
                if (excludesMixin(mixinClassName.substring(0, index))) {
                    return false;
                }
            }
            return true;
        } catch (ClassNotFoundException | IOException e) {
            logger.error("Mixin class '%s' could not be processed".formatted(mixinClassName), e);
            return false;
        }
    }

    private boolean excludesMixin(String name) throws ClassNotFoundException, IOException {
        return AnnotationScanner.shouldBeExcluded(service.getBytecodeProvider().getClassNode(name, false,
            ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES).invisibleAnnotations);
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
        if (delegate == null) {
            return;
        }
        delegate.acceptTargets(myTargets, otherTargets);
    }

    @Override
    public List<String> getMixins() {
        return delegate != null ? delegate.getMixins() : null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (delegate == null) {
            return;
        }
        delegate.preApply(targetClassName, targetClass, mixinClassName, mixinInfo);
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (delegate == null) {
            return;
        }
        delegate.postApply(targetClassName, targetClass, mixinClassName, mixinInfo);
    }

}
