package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Test;

import java.lang.module.ModuleDescriptor;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModuleDescriptorTests {

    private static final String ROOT = "io.github.mjephter2.mathutils";

    private static ModuleDescriptor descriptor() {
        final Module module = RealSet.class.getModule();
        assertTrue(module.isNamed(), "library classes are loaded as a named module");
        final ModuleDescriptor descriptor = module.getDescriptor();
        assertNotNull(descriptor);
        return descriptor;
    }

    private static Set<String> exportedPackages() {
        return descriptor().exports().stream()
                .peek(export -> assertFalse(export.isQualified(), export.source() + " is exported to everyone"))
                .map(ModuleDescriptor.Exports::source)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    @Test
    void moduleNameMatchesTheEarlierAutomaticModuleName() {
        assertEquals(ROOT, descriptor().name());
    }

    @Test
    void everyPublicPackageIsExportedToEveryone() {
        final Set<String> expected = new TreeSet<>();
        for (final String name : new String[] {
                "calculus",
                "calculus.multivariate",
                "calculus.multivariate.combinations",
                "calculus.multivariate.models.functions",
                "calculus.multivariate.models.functions.polynomials",
                "calculus.univariate.models.equations",
                "calculus.univariate.models.equations.log",
                "calculus.univariate.models.equations.polynomial",
                "calculus.univariate.models.functions",
                "calculus.univariate.models.functions.combinations",
                "calculus.univariate.models.functions.logarithmic",
                "calculus.univariate.models.functions.polynomials",
                "calculus.univariate.models.functions.radicals",
                "calculus.univariate.models.functions.specials",
                "calculus.univariate.models.functions.trigonometric",
                "calculus.univariate.models.inequalities",
                "calculus.univariate.roots",
                "core",
                "geometry.shapes.curves",
                "geometry.shapes.polygons",
                "geometry.shapes.polygons.quadrilaterals",
                "linalg",
                "parser",
                "sets"}) {
            expected.add(ROOT + "." + name);
        }
        assertEquals(expected, exportedPackages());
    }

    @Test
    void internalPackageIsNotExported() {
        assertTrue(descriptor().packages().contains(ROOT + ".internal"));
        assertFalse(exportedPackages().contains(ROOT + ".internal"));
        assertFalse(RealSet.class.getModule().isExported(ROOT + ".internal"));
    }

    @Test
    void requiresOnlyJavaBaseJavaLoggingAndCompileTimeLombok() {
        final Set<String> required = descriptor().requires().stream()
                .map(ModuleDescriptor.Requires::name)
                .collect(Collectors.toCollection(TreeSet::new));
        assertEquals(Set.of("java.base", "java.logging", "lombok"), required);

        final ModuleDescriptor.Requires lombok = descriptor().requires().stream()
                .filter(requires -> requires.name().equals("lombok"))
                .findFirst()
                .orElseThrow();
        assertTrue(lombok.modifiers().contains(ModuleDescriptor.Requires.Modifier.STATIC),
                "Lombok is needed only at compile time");
    }

    @Test
    void moduleIsNotOpenForReflection() {
        assertFalse(descriptor().isOpen());
        assertTrue(descriptor().opens().isEmpty());
    }
}
