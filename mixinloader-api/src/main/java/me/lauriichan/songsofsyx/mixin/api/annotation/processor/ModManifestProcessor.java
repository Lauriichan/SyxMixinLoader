package me.lauriichan.songsofsyx.mixin.api.annotation.processor;

import java.io.File;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.Manifest;
import java.util.stream.Stream;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.Messager;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import javax.tools.Diagnostic.Kind;
import javax.tools.FileObject;
import javax.tools.StandardLocation;

import me.lauriichan.songsofsyx.mixin.api.IClassTransformer;
import me.lauriichan.songsofsyx.mixin.api.IMixinActivator;
import me.lauriichan.songsofsyx.mixin.api.IModTransformer;
import me.lauriichan.songsofsyx.mixin.api.ModManifestAttributes;
import me.lauriichan.songsofsyx.mixin.api.annotation.AutoRegister;
import me.lauriichan.songsofsyx.mixin.api.annotation.InitializeOnLoad;

public final class ModManifestProcessor extends AbstractProcessor {

    private static record RegisterableResource(String manifestEntry, String fileExtension) {}

    private static record Registerable(String manifestEntry, boolean multiple, Class<?> type) {}

    private static record RegisterableMirror(String manifestEntry, boolean multiple, TypeMirror type) {}

    private static final Registerable[] registerables = new Registerable[] {
        new Registerable(ModManifestAttributes.MIXIN_ACTIVATOR, false, IMixinActivator.class),
        new Registerable(ModManifestAttributes.MIXIN_MOD_TRANSFORMER, false, IModTransformer.class),
        new Registerable(ModManifestAttributes.MIXIN_CLASS_TRANSFORMERS, true, IClassTransformer.class)
    };

    private static final RegisterableResource[] resources = new RegisterableResource[] {
        new RegisterableResource(ModManifestAttributes.MIXIN_CONFIGS, ".mixins.json"),
        new RegisterableResource(ModManifestAttributes.MIXIN_ACCESS_WIDENERS, ".accesswidener"),
    };

    private final RegisterableMirror[] registerMirrors = new RegisterableMirror[registerables.length];
    private final HashMap<String, LinkedHashSet<String>> manifestEntries = new HashMap<>();

    @Override
    public synchronized void init(ProcessingEnvironment processingEnv) {
        super.init(processingEnv);
        manifestEntries.clear();
        Types types = processingEnv.getTypeUtils();
        Elements elements = processingEnv.getElementUtils();
        Registerable registerable;
        for (int i = 0; i < registerables.length; i++) {
            registerable = registerables[i];
            registerMirrors[i] = new RegisterableMirror(registerable.manifestEntry(), registerable.multiple(),
                types.erasure(elements.getTypeElement(registerable.type().getCanonicalName()).asType()));
        }
    }

    @Override
    public Set<String> getSupportedAnnotationTypes() {
        return Set.of("*");
    }

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        Messager messager = processingEnv.getMessager();
        if (roundEnv.processingOver()) {
            try {
                FileObject probe = processingEnv.getFiler().getResource(StandardLocation.CLASS_OUTPUT, "", "__probe__");
                Path outputDir = Path.of(probe.toUri()).getParent();
                if (outputDir != null && Files.isDirectory(outputDir)) {
                    try (Stream<Path> files = Files.walk(outputDir)) {
                        files.filter(Files::isRegularFile).forEach(path -> {
                            String fileName = path.getFileName().toString();
                            for (RegisterableResource resource : resources) {
                                if (fileName.endsWith(resource.fileExtension())) {
                                    LinkedHashSet<String> list = manifestEntries.get(resource.manifestEntry());
                                    if (list == null) {
                                        list = new LinkedHashSet<>();
                                        manifestEntries.put(resource.manifestEntry(), list);
                                    }
                                    list.add(outputDir.relativize(path).toString().replace(File.separatorChar, '/'));
                                    return;
                                }
                            }
                        });
                    }
                }
                if (!manifestEntries.isEmpty()) {
                    FileObject manifestFile = processingEnv.getFiler().createResource(StandardLocation.CLASS_OUTPUT, "",
                        "META-INF/MANIFEST.MF");
                    Manifest manifest = new Manifest();
                    Attributes attributes = manifest.getMainAttributes();
                    attributes.put(Attributes.Name.MANIFEST_VERSION, "1.0");
                    for (HashMap.Entry<String, LinkedHashSet<String>> entry : manifestEntries.entrySet()) {
                        attributes.putValue(entry.getKey(), String.join(",", entry.getValue()));
                    }
                    try (OutputStream fileOut = manifestFile.openOutputStream()) {
                        manifest.write(fileOut);
                    }
                }
            } catch (Exception exp) {
                StringWriter writer = new StringWriter();
                exp.printStackTrace(new PrintWriter(writer));
                messager.printMessage(Kind.ERROR, "Failed to walk through processed resources:\n" + writer.toString());
            }
            return false;
        }
        Types types = processingEnv.getTypeUtils();
        Elements elements = processingEnv.getElementUtils();
        for (Element element : roundEnv.getElementsAnnotatedWith(AutoRegister.class)) {
            if (element.getKind() != ElementKind.CLASS || !(element instanceof TypeElement typeElement)
                || typeElement.getModifiers().contains(Modifier.ABSTRACT)) {
                continue;
            }
            TypeMirror type = types.erasure(typeElement.asType());
            boolean registered = false;
            for (RegisterableMirror registerable : registerMirrors) {
                if (types.isAssignable(type, registerable.type())) {
                    if (registered) {
                        messager.printMessage(Kind.ERROR, "Classes can not be registered as two different types, please split the class.");
                        continue;
                    }
                    registered = true;
                    LinkedHashSet<String> list = manifestEntries.get(registerable.manifestEntry());
                    if (list == null) {
                        list = new LinkedHashSet<>();
                        manifestEntries.put(registerable.manifestEntry(), list);
                    } else if (!registerable.multiple()) {
                        messager.printMessage(Kind.ERROR, "There can only be one entry for '%s'".formatted(registerable.manifestEntry()),
                            typeElement);
                        continue;
                    }
                    list.add(elements.getBinaryName(typeElement).toString());
                    messager.printMessage(Kind.NOTE,
                        "Registered '%s' as %s".formatted(typeElement.getQualifiedName().toString(), registerable.manifestEntry()));
                }
            }
        }
        for (Element element : roundEnv.getElementsAnnotatedWith(InitializeOnLoad.class)) {
            if (element.getKind() != ElementKind.CLASS || !(element instanceof TypeElement typeElement)) {
                continue;
            }
            LinkedHashSet<String> list = manifestEntries.get(ModManifestAttributes.INITIALIZE_CLASSES_ON_LOAD);
            if (list == null) {
                list = new LinkedHashSet<>();
                manifestEntries.put(ModManifestAttributes.INITIALIZE_CLASSES_ON_LOAD, list);
            }
            list.add(elements.getBinaryName(typeElement).toString());
            messager.printMessage(Kind.NOTE,
                "Marked '%s' as to be initialized on load".formatted(typeElement.getQualifiedName().toString()));
        }
        return false;
    }

}
