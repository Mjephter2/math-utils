package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.LinkedList;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link TrigonometricFunction#getDomain()}: the inner function's domain, with
 * asymptote points (for tan, sec, csc and cot) left in.
 */
public class TrigonometricDomainTests {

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

    private static TrigonometricFunction trig(final TrigonometricFunctionType type, final Function inner) {
        return TrigonometricFunction.builder().funcName("t").varName("x")
                .trigonometricFunctionType(type).innerFunction(inner).build();
    }

    @ParameterizedTest
    @EnumSource(TrigonometricFunctionType.class)
    void polynomialInnerFunctionGivesAllReals(final TrigonometricFunctionType type) {
        // sin x ... cot x, and of 2x + 1: asymptotes such as π/2 for tan are not removed
        assertEquals(RealSet.of(Range.all()), trig(type, polynomial(1, 0)).getDomain());
        assertEquals(RealSet.of(Range.all()), trig(type, polynomial(2, 1)).getDomain());
    }

    @ParameterizedTest
    @EnumSource(TrigonometricFunctionType.class)
    void squareRootInnerFunctionKeepsItsDomain(final TrigonometricFunctionType type) {
        // tan √x and friends on [0, ∞)
        assertEquals(RealSet.of(Range.atLeast(0)),
                trig(type, new SquareRootFunction("r", "x", polynomial(1, 0))).getDomain());
    }

    @ParameterizedTest
    @EnumSource(TrigonometricFunctionType.class)
    void logInnerFunctionKeepsItsDomain(final TrigonometricFunctionType type) {
        // sec(ln x) and friends on (0, ∞)
        assertEquals(RealSet.of(Range.greaterThan(0)),
                trig(type, new NaturalLogFunction("l", "x", polynomial(1, 0))).getDomain());
    }

    @ParameterizedTest
    @EnumSource(value = TrigonometricFunctionType.class, names = {"TANGENT", "SECANT"})
    void asymptoteInsideTheDomainEvaluatesToTheRightHandLimit(final TrigonometricFunctionType type) {
        // π/2 is in the domain, and tan or sec there is the limit from the right, -∞
        final TrigonometricFunction f = trig(type, polynomial(1, 0));
        assertEquals(true, f.getDomain().getIntervals().get(0).includes(Math.PI / 2));
        assertEquals(Double.NEGATIVE_INFINITY, f.evaluate(Math.PI / 2));
    }
}
