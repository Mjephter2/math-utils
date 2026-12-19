package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for sums of products ({@link ComplexFunction}): type, limits, copies, text form, equality
 * and the range of a sum built without a variable name.
 */
public class ComplexFunctionTests {

    private static final double DELTA = 1e-9;

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            if (coefficientsHighToLow[i] != 0) {
                terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
            }
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    private static TrigonometricFunction sine() {
        return TrigonometricFunction.builder().funcName("g").varName("x")
                .trigonometricFunctionType(TrigonometricFunctionType.SINE).innerFunction(polynomial(1, 0)).build();
    }

    private static CompositeFunction product(final UnivariateFunction... factors) {
        return new CompositeFunction("c", List.of(factors));
    }

    private static ComplexFunction sum(final CompositeFunction... terms) {
        return ComplexFunction.builder().funcName("s").varName("x").functions(List.of(terms)).build();
    }

    @Test
    void typeIsOther() {
        assertEquals(FunctionType.OTHER, sum(product(polynomial(1, 0))).getFuncType());
    }

    @Test
    void limitIsTheSumOfTheTermsLimits() {
        // x² + 3x at x → 2: 10
        assertEquals(10.0, sum(product(polynomial(1, 0, 0)), product(polynomial(3, 0))).limit(2), DELTA);
    }

    @Test
    void withNameHasTheNewNameAndTheSameValues() {
        final ComplexFunction original = sum(product(polynomial(1, 0, 0)), product(sine()));

        final ComplexFunction copy = assertInstanceOf(ComplexFunction.class, original.withName("t"));

        assertEquals("t", copy.getFuncName());
        assertEquals("x", copy.getVarName());
        assertEquals(original.getFunctions().size(), copy.getFunctions().size());
        // Functions cannot be changed, so the renamed copy shares its terms
        assertSame(original.getFunctions().get(0), copy.getFunctions().get(0));
        assertEquals(original.evaluate(1.3), copy.evaluate(1.3), DELTA);
    }

    @Test
    void toStringIsThePrintedFunction() {
        final ComplexFunction f = sum(product(polynomial(1, 0, 0)), product(polynomial(2, 0)));

        assertEquals(f.printFunc(), f.toString());
        assertTrue(f.toString().startsWith("s(x) = "));
    }

    @Test
    void equalsComparesTheTerms() {
        final ComplexFunction f = sum(product(polynomial(1, 0, 0)), product(polynomial(2, 0)));

        assertTrue(f.equals(f));
        assertTrue(f.equals(sum(product(polynomial(1, 0, 0)), product(polynomial(2, 0)))));
        assertFalse(f.equals(sum(product(polynomial(1, 0, 0)), product(polynomial(3, 0)))));
        assertFalse(f.equals(polynomial(1, 0, 0)));
    }

    @Test
    void rangeWithoutAVariableNameUsesX() {
        // x² + 1 built with no variable name still ranges over [1, ∞)
        final ComplexFunction f = ComplexFunction.builder().funcName("s")
                .functions(List.of(product(polynomial(1, 0, 0)), product(polynomial(1)))).build();

        assertEquals(RealSet.of(Range.atLeast(1)), f.getRange());
    }
}
