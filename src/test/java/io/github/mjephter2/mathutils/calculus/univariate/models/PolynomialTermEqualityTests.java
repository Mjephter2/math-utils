package io.github.mjephter2.mathutils.calculus.univariate.models;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link PolynomialTerm#equals(Object)} and {@link PolynomialTerm#hashCode()}: terms
 * are equal when their coefficient, variable name and exponent are, also where only an
 * Object is known, such as in collections.
 */
public class PolynomialTermEqualityTests {

    private static PolynomialTerm term(final double coefficient, final String varName, final int exponent) {
        return new PolynomialTerm(coefficient, varName, exponent);
    }

    @Test
    void sameValuesAreEqual() {
        assertEquals(term(3, "x", 2), term(3, "x", 2));
        assertEquals(term(3, "x", 2).hashCode(), term(3, "x", 2).hashCode());
    }

    @Test
    void aTermEqualsItself() {
        final PolynomialTerm t = term(3, "x", 2);
        assertTrue(t.equals(t));
    }

    @Test
    void equalWhenOnlyKnownAsAnObject() {
        final Object other = term(3, "x", 2);
        assertTrue(term(3, "x", 2).equals(other));
    }

    @Test
    void differentCoefficientsAreNotEqual() {
        assertNotEquals(term(3, "x", 2), term(4, "x", 2));
    }

    @Test
    void differentVariablesAreNotEqual() {
        assertNotEquals(term(3, "x", 2), term(3, "y", 2));
    }

    @Test
    void differentExponentsAreNotEqual() {
        assertNotEquals(term(3, "x", 2), term(3, "x", 3));
    }

    @Test
    void nullAndOtherTypesAreNotEqual() {
        assertFalse(term(3, "x", 2).equals(null));
        assertFalse(term(3, "x", 2).equals("3x^2"));
    }

    @Test
    void collectionsCompareTermsByValue() {
        assertTrue(List.of(term(1, "x", 1), term(2, "x", 0)).contains(term(2, "x", 0)));
        assertEquals(List.of(term(1, "x", 1)), List.of(term(1, "x", 1)));

        final Set<PolynomialTerm> set = new HashSet<>(List.of(term(1, "x", 1), term(1, "x", 1), term(1, "x", 2)));
        assertEquals(2, set.size());
    }
}
