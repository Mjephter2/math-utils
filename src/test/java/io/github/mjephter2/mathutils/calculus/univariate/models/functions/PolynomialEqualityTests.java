package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link PolynomialFunction#equals(Object)} and {@link PolynomialFunction#hashCode()}.
 */
public class PolynomialEqualityTests {

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final String name, final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, name, "x");
    }

    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        return polynomial("p", coefficientsHighToLow);
    }

    private static void assertEqualWithSameHash(final PolynomialFunction a, final PolynomialFunction b) {
        assertEquals(a, b);
        assertEquals(b, a);
        assertEquals(a.hashCode(), b.hashCode());
    }

    // ---------- equal polynomials ----------

    @Nested
    class Equal {

        @Test
        void samePolynomialBuiltTwice() {
            assertEqualWithSameHash(polynomial(3, -2, 1), polynomial(3, -2, 1));
        }

        @Test
        void functionNameIsIgnored() {
            assertEqualWithSameHash(polynomial("f", 1, 0, 0), polynomial("g", 1, 0, 0));
        }

        @Test
        void termOrderIsIgnored() {
            final PolynomialFunction a = new PolynomialFunction(new LinkedList<>(List.of(
                    new PolynomialTerm(1, "x", 0), new PolynomialTerm(2, "x", 3))), "a", "x");
            final PolynomialFunction b = new PolynomialFunction(new LinkedList<>(List.of(
                    new PolynomialTerm(2, "x", 3), new PolynomialTerm(1, "x", 0))), "b", "x");
            assertEqualWithSameHash(a, b);
        }

        @Test
        void termsWithTheSameExponentAreCombined() {
            // x + x = 2x
            final PolynomialFunction a = new PolynomialFunction(new LinkedList<>(List.of(
                    new PolynomialTerm(1, "x", 1), new PolynomialTerm(1, "x", 1))), "a", "x");
            assertEqualWithSameHash(a, polynomial(2, 0));
        }

        @Test
        void zeroCoefficientTermsAreIgnored() {
            assertEqualWithSameHash(polynomial(0, 0, 1, 5), polynomial(1, 5));
        }

        @Test
        void termsThatCancelAfterSubtractingAreIgnored() {
            // (x + 1) - x leaves a 0x term behind, which still equals the constant 1
            final PolynomialFunction a = polynomial(1, 1);
            a.subtract(polynomial(1, 0));
            assertEqualWithSameHash(a, PolynomialFunction.constant(1, "c", "x"));
        }

        @Test
        void polynomialsBuiltByAddingAreEqualToTheirSum() {
            final PolynomialFunction a = polynomial(1, 0, 0);
            a.add(polynomial(2, 3));
            assertEqualWithSameHash(a, polynomial(1, 2, 3));
        }

        @Test
        void zeroPolynomialsAreEqual() {
            final PolynomialFunction empty = new PolynomialFunction(new LinkedList<>(), "z", "x");
            assertEqualWithSameHash(empty, PolynomialFunction.constant(0, "c", "x"));
            assertEqualWithSameHash(empty, polynomial(0, 0, 0));
        }

        @Test
        void derivativeEqualsTheExpectedPolynomial() {
            // (x³ - 2x)' = 3x² - 2
            assertEqualWithSameHash((PolynomialFunction) polynomial(1, 0, -2, 0).derivative(), polynomial(3, 0, -2));
        }

        @Test
        void equalsIsReflexive() {
            final PolynomialFunction p = polynomial(4, 0, -1);
            assertEquals(p, p);
        }
    }

    // ---------- unequal polynomials ----------

    @Nested
    class NotEqual {

        @Test
        void differentCoefficient() {
            assertNotEquals(polynomial(1, 2, 3), polynomial(1, 2, 4));
        }

        @Test
        void differentExponent() {
            assertNotEquals(polynomial(1, 0), polynomial(1, 0, 0));
        }

        @Test
        void oneHasAnExtraTerm() {
            // The old check compared only the first polynomial's terms, so a prefix could match
            assertNotEquals(polynomial(1, 0, 0), polynomial(1, 1, 0));
            assertNotEquals(polynomial(1, 1, 0), polynomial(1, 0, 0));
        }

        @Test
        void differentVariableName() {
            final PolynomialFunction inY = new PolynomialFunction(new LinkedList<>(List.of(
                    new PolynomialTerm(1, "y", 2))), "p", "y");
            assertNotEquals(polynomial(1, 0, 0), inY);
        }

        @Test
        void differentIndefiniteIntegralFlag() {
            final PolynomialFunction integralForm = new PolynomialFunction(new LinkedList<>(List.of(
                    new PolynomialTerm(1, "x", 2))), "p", "x", true);
            assertNotEquals(polynomial(1, 0, 0), integralForm);
        }

        @Test
        void nullIsNotEqual() {
            assertFalse(polynomial(1, 0).equals(null));
        }

        @Test
        void otherFunctionTypesAreNotEqual() {
            final ConstantFunction three = ConstantFunction.builder().funcName("c").value(3).build();
            assertNotEquals(PolynomialFunction.constant(3, "c", "x"), three);
            assertFalse(polynomial(1, 0).equals("x"));
        }

        @Test
        void coefficientsAreComparedExactly() {
            // 0.1 + 0.2 is not exactly 0.3 in floating point
            assertNotEquals(polynomial(0.1 + 0.2), polynomial(0.3));
        }

        @Test
        void negatedPolynomialIsNotEqual() {
            assertNotEquals(polynomial(1, -2, 3), polynomial(1, -2, 3).negate());
        }
    }

    // ---------- hash-based collections and random checks ----------

    @Test
    void equalPolynomialsCollapseInASet() {
        final Set<PolynomialFunction> set = new HashSet<>();
        set.add(polynomial("a", 1, 2, 3));
        set.add(polynomial("b", 1, 2, 3));
        set.add(polynomial("c", 0, 1, 2, 3));
        set.add(polynomial("d", 1, 2, 4));
        assertEquals(2, set.size());
        assertTrue(set.contains(polynomial("e", 1, 2, 3)));
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
    void samePolynomialFromShuffledAndSplitTermsIsEqual(final long seed) {
        final Random random = new Random(seed);
        final List<PolynomialTerm> whole = new ArrayList<>();
        final List<PolynomialTerm> split = new ArrayList<>();
        for (int exponent = 0; exponent <= 6; exponent++) {
            final double coefficient = random.nextInt(21) - 10;
            whole.add(new PolynomialTerm(coefficient, "x", exponent));
            // the same coefficient written as two terms, with integers so the sum is exact
            final double part = random.nextInt(21) - 10;
            split.add(new PolynomialTerm(part, "x", exponent));
            split.add(new PolynomialTerm(coefficient - part, "x", exponent));
        }
        Collections.shuffle(split, random);
        final PolynomialFunction a = new PolynomialFunction(new LinkedList<>(whole), "a", "x");
        final PolynomialFunction b = new PolynomialFunction(new LinkedList<>(split), "b", "x");
        assertEqualWithSameHash(a, b);
    }

    @ParameterizedTest
    @ValueSource(longs = {11, 12, 13, 14, 15})
    void changingOneCoefficientBreaksEquality(final long seed) {
        final Random random = new Random(seed);
        final double[] coefficients = new double[6];
        for (int i = 0; i < coefficients.length; i++) {
            coefficients[i] = random.nextInt(19) - 9;
        }
        final double[] changed = coefficients.clone();
        changed[random.nextInt(changed.length)] += 0.5;
        assertNotEquals(polynomial(coefficients), polynomial(changed));
    }
}
