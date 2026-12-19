package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link Variable}: a named variable, equal to another variable with the same name.
 */
public class VariableTests {

    @Test
    void nameIsRequired() {
        assertThrows(NullPointerException.class, () -> new Variable(null));
    }

    @Test
    void keepsItsName() {
        assertEquals("y_1", new Variable("y_1").getName());
        assertEquals("x", Variable.defaultVariable().getName());
    }

    @Test
    void variablesWithTheSameNameAreEqual() {
        assertEquals(new Variable("x"), new Variable("x"));
        assertEquals(new Variable("x").hashCode(), new Variable("x").hashCode());
    }

    @Test
    void variablesWithDifferentNamesAreNotEqual() {
        assertNotEquals(new Variable("x"), new Variable("y"));
    }

    @Test
    void variableIsNotEqualToOtherTypes() {
        assertNotEquals(new Variable("x"), "x");
        assertNotEquals(new Variable("x"), null);
    }

    @Test
    void ordersByName() {
        assertTrue(new Variable("a").compareTo(new Variable("b")) < 0);
        assertEquals(0, new Variable("x").compareTo(new Variable("x")));
    }

    @Test
    void manyVariablesHashIntoASet() {
        final Set<Variable> variables = new HashSet<>();
        for (int i = 0; i < 100_000; i++) {
            variables.add(new Variable("x_" + i));
            variables.add(new Variable("x_" + i));
        }
        assertEquals(100_000, variables.size());
    }
}
