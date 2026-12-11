package com.gtnewhorizons.wdmla.wailacompat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.jar.JarFile;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;

/** Compares shipped upstream bytecode, rather than duplicating the implementation's API assumptions. */
class WailaBinaryCompatibilityTest {

    /** Ensures all public Waila API members and renderer entry points remain linkable. */
    @Test
    void implementsWaila1202Contracts() throws Exception {
        try (JarFile jar = reference("waila-1.20.2")) {
            List<String> failures = new ArrayList<>();
            int classes = 0;
            for (var entries = jar.entries(); entries.hasMoreElements();) {
                var entry = entries.nextElement();
                String name = entry.getName();
                if (!name.endsWith(".class") || name.contains("$") || name.contains("package-info")) continue;
                if (!name.startsWith("mcp/mobius/waila/api/")
                        && !name.startsWith("mcp/mobius/waila/overlay/tooltiprenderers/") && !Arrays.asList(
                        "mcp/mobius/waila/overlay/Tooltip.class", "mcp/mobius/waila/overlay/OverlayRenderer.class",
                        "mcp/mobius/waila/overlay/RayTracing.class", "mcp/mobius/waila/overlay/EntityIconRenderer.class",
                        "mcp/mobius/waila/utils/ColorUtils.class", "mcp/mobius/waila/utils/LoadedMods.class",
                        "mcp/mobius/waila/utils/Constants.class", "mcp/mobius/waila/overlay/OverlayConfig.class",
                        "mcp/mobius/waila/overlay/DisplayUtil.class", "mcp/mobius/waila/overlay/DashboardHud.class")
                        .contains(name)) continue;
                ClassNode upstream = read(jar.getInputStream(entry));
                ClassNode current = current(upstream.name);
                classes++;
                assertNotNull(current, name);
                for (FieldNode field : upstream.fields) {
                    if ((field.access & Opcodes.ACC_PUBLIC) == 0) continue;
                    FieldNode found = current.fields.stream().filter(f -> f.name.equals(field.name)
                            && f.desc.equals(field.desc)).findFirst().orElse(null);
                    if (found == null || (found.access & Opcodes.ACC_PUBLIC) == 0
                            || (found.access & Opcodes.ACC_STATIC) != (field.access & Opcodes.ACC_STATIC)) {
                        failures.add(name + ": field " + field.name + field.desc);
                    }
                }
                for (MethodNode method : upstream.methods) {
                    if ((method.access & Opcodes.ACC_PUBLIC) == 0) continue;
                    MethodNode found = findMethod(current, method.name, method.desc);
                    if (found == null || (found.access & Opcodes.ACC_PUBLIC) == 0
                            || (found.access & Opcodes.ACC_STATIC) != (method.access & Opcodes.ACC_STATIC)) {
                        failures.add(name + ": method " + method.name + method.desc);
                    }
                }
            }
            assertTrue(failures.isEmpty(), String.join("\n", failures));
            assertTrue(classes >= 35, "The upstream API/renderer fixture must contain the expected classes");
        }
    }

    /** Checks shadow, accessor, invoker, overwrite and injection targets from both shipped Compat versions. */
    @Test
    void exposesChromaticMixinTargets() throws Exception {
        for (String version : Arrays.asList("1.0.40-GTNH", "1.1.10-GTNH")) {
            try (JarFile jar = reference("ChromaticTooltipsCompat-" + version)) {
                int mixins = 0;
                for (var entries = jar.entries(); entries.hasMoreElements();) {
                    var entry = entries.nextElement();
                    if (!entry.getName().contains("/mixins/late/waila/") || !entry.getName().endsWith(".class")) continue;
                    ClassNode mixin = read(jar.getInputStream(entry));
                    mixins++;
                    AnnotationNode annotation = annotation(mixin.invisibleAnnotations, "Mixin");
                    assertNotNull(annotation, mixin.name);
                    @SuppressWarnings("unchecked")
                    List<Type> targets = (List<Type>) value(annotation, "value");
                    ClassNode target = current(targets.get(0).getInternalName());
                    assertNotNull(target, mixin.name);
                    for (FieldNode field : mixin.fields) {
                        if (annotation(field.visibleAnnotations, "Shadow") == null) continue;
                        assertTrue(target.fields.stream().anyMatch(f -> f.name.equals(field.name)
                                && f.desc.equals(field.desc)), mixin.name + ": shadow " + field.name);
                    }
                    for (MethodNode method : mixin.methods) {
                        AnnotationNode accessor = annotation(method.visibleAnnotations, "Accessor");
                        if (accessor != null) {
                            String name = (String) value(accessor, "value");
                            String desc = Type.getReturnType(method.desc).getSort() == Type.VOID
                                    ? Type.getArgumentTypes(method.desc)[0].getDescriptor()
                                    : Type.getReturnType(method.desc).getDescriptor();
                            assertTrue(target.fields.stream().anyMatch(f -> f.name.equals(name)
                                    && f.desc.equals(desc)), mixin.name + ": accessor " + name);
                        }
                        AnnotationNode invoker = annotation(method.visibleAnnotations, "Invoker");
                        if (invoker != null) assertNotNull(findMethod(target, (String) value(invoker, "value"),
                                method.desc), mixin.name + ": invoker " + method.name);
                        if (annotation(method.visibleAnnotations, "Shadow") != null
                                || annotation(method.visibleAnnotations, "Overwrite") != null) {
                            assertNotNull(findMethod(target, method.name, method.desc), mixin.name + ": " + method.name);
                        }
                        AnnotationNode inject = annotation(method.visibleAnnotations, "Inject");
                        if (inject != null) {
                            @SuppressWarnings("unchecked")
                            List<String> names = (List<String>) value(inject, "method");
                            for (String name : names) assertTrue(target.methods.stream().anyMatch(m -> m.name.equals(name)),
                                    mixin.name + ": injection " + name);
                        }
                    }
                }
                assertEquals(4, mixins, "Every shipped Waila Mixin must be checked for " + version);
            }
        }
    }

    /** Confirms entry classes can link when the optional mods are absent from the runtime. */
    @Test
    void loadsWithoutOptionalMods() throws Exception {
        assertEquals(null, getClass().getClassLoader().getResource("com/slprime/chromatictooltips/TooltipHandler.class"));
        assertEquals(null, getClass().getClassLoader().getResource("com/gtnewhorizons/dashboard/api/HudRegistry.class"));
        for (String name : Arrays.asList("com.gtnewhorizons.wdmla.wailacompat.ChromaticTooltipsBridge",
                "com.gtnewhorizons.wdmla.impl.ui.component.RootComponent", "mcp.mobius.waila.overlay.OverlayRenderer")) {
            Class.forName(name, false, getClass().getClassLoader()).getDeclaredMethods();
        }
    }

    /** Verifies every native Chromatic call against the oldest supported and current deployed API jars. */
    @Test
    void nativeBridgeLinksAgainstBothChromaticApis() throws Exception {
        for (String version : Arrays.asList("1.0.17-GTNH", "1.1.1-GTNH")) {
            try (JarFile jar = reference("ChromaticTooltips-" + version)) {
                int references = 0;
                for (String name : Arrays.asList("NativeChromaticTooltip", "NativeChromaticTooltip$NativeComponent")) {
                    ClassNode node = current("com/gtnewhorizons/wdmla/wailacompat/" + name);
                    for (MethodNode method : node.methods) for (var instruction : method.instructions.toArray()) {
                        if (instruction instanceof MethodInsnNode call && call.owner.startsWith("com/slprime/chromatictooltips/")) {
                            ClassNode target = read(jar.getInputStream(jar.getJarEntry(call.owner + ".class")));
                            assertTrue(target.methods.stream().anyMatch(m -> m.name.equals(call.name)
                                    && m.desc.equals(call.desc)), version + ": " + call.owner + "." + call.name + call.desc);
                            references++;
                        }
                        if (instruction instanceof FieldInsnNode field && field.owner.startsWith("com/slprime/chromatictooltips/")) {
                            ClassNode target = read(jar.getInputStream(jar.getJarEntry(field.owner + ".class")));
                            assertTrue(target.fields.stream().anyMatch(f -> f.name.equals(field.name)
                                    && f.desc.equals(field.desc)), version + ": " + field.owner + "." + field.name);
                            references++;
                        }
                    }
                }
                assertTrue(references >= 10, "Inspect every native ChromaticTooltips reference");
            }
        }
    }

    /** Finds one resolved upstream fixture without adding it to the runtime classpath. */
    private static JarFile reference(String prefix) throws Exception {
        for (String path : System.getProperty("wdmla.compatibilityReferences").split(File.pathSeparator)) {
            if (new File(path).getName().startsWith(prefix)) return new JarFile(path);
        }
        throw new IllegalStateException("Missing compatibility reference " + prefix);
    }

    /** Reads a class without initializing Minecraft or optional integrations. */
    private static ClassNode read(InputStream input) throws Exception {
        try (InputStream stream = input) {
            ClassNode node = new ClassNode();
            new ClassReader(stream).accept(node, ClassReader.SKIP_DEBUG);
            return node;
        }
    }

    /** Locates WDMla's class bytes on the test runtime. */
    private static ClassNode current(String name) throws Exception {
        InputStream stream = WailaBinaryCompatibilityTest.class.getClassLoader().getResourceAsStream(name + ".class");
        return stream == null ? null : read(stream);
    }

    /** Resolves a declared or inherited method by JVM descriptor. */
    private static MethodNode findMethod(ClassNode node, String name, String descriptor) throws Exception {
        for (MethodNode method : node.methods) if (method.name.equals(name) && method.desc.equals(descriptor)) return method;
        for (String implemented : node.interfaces) {
            ClassNode parent = current(implemented);
            if (parent != null) {
                MethodNode found = findMethod(parent, name, descriptor);
                if (found != null) return found;
            }
        }
        if (node.superName != null && !node.superName.startsWith("java/") && !name.equals("<init>")) {
            ClassNode parent = current(node.superName);
            if (parent != null) return findMethod(parent, name, descriptor);
        }
        return null;
    }

    /** Finds a Mixin annotation by its simple name. */
    private static AnnotationNode annotation(List<AnnotationNode> annotations, String name) {
        if (annotations != null) for (AnnotationNode annotation : annotations) {
            if (annotation.desc.endsWith("/" + name + ";")) return annotation;
        }
        return null;
    }

    /** Reads an annotation element from ASM's alternating name/value list. */
    private static Object value(AnnotationNode annotation, String key) {
        for (int index = 0; index < annotation.values.size(); index += 2) {
            if (key.equals(annotation.values.get(index))) return annotation.values.get(index + 1);
        }
        return null;
    }
}
