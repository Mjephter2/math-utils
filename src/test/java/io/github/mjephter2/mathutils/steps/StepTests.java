package io.github.mjephter2.mathutils.steps;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StepTests {

    @Test
    void holdsItsParts() {
        final Step inner = Step.of("arithmetic.multiply", "4 \\cdot 2 = 8");
        final Step step = new Step("quadratic.discriminant", "\\Delta = 25",
                Map.of("a", "2"), List.of(inner));
        assertEquals("quadratic.discriminant", step.rule());
        assertEquals("\\Delta = 25", step.latex());
        assertEquals(Map.of("a", "2"), step.values());
        assertEquals(List.of(inner), step.substeps());
        assertTrue(step.hasSubsteps());
    }

    @Test
    void ofWithoutValuesHasNoValuesOrSubsteps() {
        final Step step = Step.of("equation.check", "");
        assertEquals("", step.latex());
        assertTrue(step.values().isEmpty());
        assertTrue(step.substeps().isEmpty());
        assertFalse(step.hasSubsteps());
    }

    @Test
    void ofWithValuesHasNoSubsteps() {
        final Step step = Step.of("quadratic.coefficients", "2x^2 + 3x - 2 = 0", Map.of("a", "2"));
        assertEquals(Map.of("a", "2"), step.values());
        assertFalse(step.hasSubsteps());
    }

    @Test
    void valuesKeepTheirOrder() {
        final Map<String, String> values = new LinkedHashMap<>();
        values.put("c", "-2");
        values.put("a", "2");
        values.put("b", "3");
        final Step step = Step.of("quadratic.coefficients", "", values);
        assertEquals(List.of("c", "a", "b"), new ArrayList<>(step.values().keySet()));
    }

    @Test
    void valuesAndSubstepsAreCopied() {
        final Map<String, String> values = new HashMap<>(Map.of("a", "2"));
        final List<Step> substeps = new ArrayList<>(List.of(Step.of("r", "x")));
        final Step step = new Step("rule", "x", values, substeps);
        values.put("b", "3");
        substeps.add(Step.of("r", "y"));
        assertEquals(Map.of("a", "2"), step.values());
        assertEquals(1, step.substeps().size());
    }

    @Test
    void valuesAndSubstepsCannotBeChanged() {
        final Step step = new Step("rule", "x", Map.of("a", "2"), List.of(Step.of("r", "x")));
        assertThrows(UnsupportedOperationException.class, () -> step.values().put("b", "3"));
        assertThrows(UnsupportedOperationException.class, () -> step.substeps().clear());
    }

    @Test
    void missingOrBlankRuleThrows() {
        assertThrows(IllegalArgumentException.class, () -> Step.of(null, "x"));
        assertThrows(IllegalArgumentException.class, () -> Step.of("", "x"));
        assertThrows(IllegalArgumentException.class, () -> Step.of("  ", "x"));
    }

    @Test
    void nullPartsThrow() {
        assertThrows(IllegalArgumentException.class, () -> Step.of("rule", null));
        assertThrows(IllegalArgumentException.class, () -> Step.of("rule", "x", null));
        assertThrows(IllegalArgumentException.class,
                () -> new Step("rule", "x", Map.of(), null));
    }

    @Test
    void nullKeysValuesOrSubstepsThrow() {
        final Map<String, String> nullValue = new HashMap<>();
        nullValue.put("a", null);
        final Map<String, String> nullKey = new HashMap<>();
        nullKey.put(null, "2");
        assertThrows(IllegalArgumentException.class, () -> Step.of("rule", "x", nullValue));
        assertThrows(IllegalArgumentException.class, () -> Step.of("rule", "x", nullKey));
        assertThrows(IllegalArgumentException.class,
                () -> new Step("rule", "x", Map.of(), Arrays.asList(Step.of("r", "x"), null)));
    }

    @Test
    void equalStepsHaveEqualHashCodes() {
        final Step one = Step.of("rule", "x", Map.of("a", "1"));
        final Step two = Step.of("rule", "x", Map.of("a", "1"));
        assertEquals(one, two);
        assertEquals(one.hashCode(), two.hashCode());
        assertNotEquals(one, Step.of("rule", "y", Map.of("a", "1")));
        assertNotEquals(one, Step.of("other", "x", Map.of("a", "1")));
    }
}
