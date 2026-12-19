package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for copying products ({@link CompositeFunction#withName(String)}), comparing them and
 * their text form.
 */
public class CompositeCopyEqualsTests {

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

    private static ConstantFunction constant(final double value) {
        return ConstantFunction.builder().funcName("c").value(value).build();
    }

    private static TrigonometricFunction trig(final TrigonometricFunctionType type) {
        return TrigonometricFunction.builder().funcName("g").varName("x")
                .trigonometricFunctionType(type).innerFunction(polynomial(1, 0)).build();
    }

    private static ExponentialFunction twoToTheX() {
        return ExponentialFunction.builder().funcName("e").varName("x").base(2).exponent(polynomial(1, 0)).build();
    }

    private static RationalFunction oneOverXPlusOne() {
        return RationalFunction.builder().funcName("q").varName("x")
                .numerator(constant(1)).denominator(polynomial(1, 1)).build();
    }

    private static SquareRootFunction squareRoot() {
        return new SquareRootFunction("r", "x", polynomial(1, 0));
    }

    private static CompositeFunction product(final UnivariateFunction... factors) {
        return new CompositeFunction("f", List.of(factors));
    }

    @Test
    void copyKeepsTheConstantFactor() {
        // 3 · x · sin x at x = 1
        final CompositeFunction original = product(constant(3), polynomial(1, 0), trig(TrigonometricFunctionType.SINE));

        assertEquals(original.evaluate(1.0), original.withName("h").evaluate(1.0), DELTA);
        assertEquals(3 * Math.sin(1), original.withName("h").evaluate(1.0), DELTA);
    }

    @Test
    void copyKeepsOtherFactors() {
        // x · ln x at x = 2
        final CompositeFunction original = product(polynomial(1, 0), new NaturalLogFunction("l", "x", polynomial(1, 0)));

        assertEquals(2 * Math.log(2), original.withName("h").evaluate(2.0), DELTA);
    }

    @Test
    void copyKeepsEveryKindOfFactor() {
        // x · √x · 2^x · sin x · 1/(x + 1) at x = 1.5
        final CompositeFunction original = product(polynomial(1, 0), squareRoot(), twoToTheX(),
                trig(TrigonometricFunctionType.SINE), oneOverXPlusOne());

        final CompositeFunction copy = assertInstanceOf(CompositeFunction.class, original.withName("h"));

        assertEquals(original.evaluate(1.5), copy.evaluate(1.5), DELTA);
        assertEquals(1, copy.getRadicalFactors().size());
        assertEquals(1, copy.getExponentialFunctions().size());
        assertEquals(1, copy.getTrigonometricFunctions().size());
        assertEquals(1, copy.getRationalFunctions().size());
        // Functions cannot be changed, so the renamed copy shares its factors
        assertSame(original.getTrigonometricFunctions().get(0), copy.getTrigonometricFunctions().get(0));
    }

    @Test
    void copyTakesTheNewNameAndKeepsTheVariable() {
        final CompositeFunction copy = assertInstanceOf(CompositeFunction.class,
                product(polynomial(1, 0), trig(TrigonometricFunctionType.SINE)).withName("h"));

        assertEquals("h", copy.getFuncName());
        assertEquals("x", copy.getVarName());
    }

    @Test
    void equalsWithItselfAndAnEqualProduct() {
        final CompositeFunction f = product(constant(2), polynomial(1, 0), trig(TrigonometricFunctionType.SINE));

        assertTrue(f.equals(f));
        assertTrue(f.equals(product(constant(2), polynomial(1, 0), trig(TrigonometricFunctionType.SINE))));
    }

    @Test
    void equalsComparesTrigonometricFactors() {
        // x · sin x and x · cos x differ only in a trigonometric factor
        assertFalse(product(polynomial(1, 0), trig(TrigonometricFunctionType.SINE))
                .equals(product(polynomial(1, 0), trig(TrigonometricFunctionType.COSINE))));
    }

    @Test
    void equalsComparesConstants() {
        // 2x and 3x differ only in a constant factor
        assertFalse(product(constant(2), polynomial(1, 0)).equals(product(constant(3), polynomial(1, 0))));
    }

    @Test
    void equalsComparesPolynomials() {
        assertFalse(product(polynomial(1, 0)).equals(product(polynomial(1, 1))));
    }

    @Test
    void equalsComparesRadicals() {
        assertFalse(product(polynomial(1, 0), squareRoot()).equals(product(polynomial(1, 0))));
    }

    @Test
    void equalsComparesExponentials() {
        assertFalse(product(polynomial(1, 0), twoToTheX()).equals(product(polynomial(1, 0))));
    }

    @Test
    void equalsComparesFractions() {
        assertFalse(product(polynomial(1, 0), oneOverXPlusOne()).equals(product(polynomial(1, 0))));
    }

    @Test
    void equalsComparesOtherFactors() {
        assertFalse(product(polynomial(1, 0), new NaturalLogFunction("l", "x", polynomial(1, 0)))
                .equals(product(polynomial(1, 0))));
    }

    @Test
    void notEqualToOtherTypes() {
        assertFalse(product(polynomial(1, 0)).equals(polynomial(1, 0)));
    }

    @Test
    void printBodyWrapsEveryFactorInParentheses() {
        // every factor, the square root included, is wrapped in "( " and " )"
        final String body = product(polynomial(1, 0), squareRoot()).printBody();

        assertEquals(body.chars().filter(c -> c == '(').count(), body.chars().filter(c -> c == ')').count());
        assertTrue(body.contains("( " + squareRoot().printBody() + " )"));
    }
}
