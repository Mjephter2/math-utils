package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.ArcTangentFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link ArcTangentFunction}: arctan(g(x)), the angle in (-π/2, π/2) whose tangent is g(x).
 */
public class ArcTangentFunctionTests {

    private static final double DELTA = 1e-12;
    private static final double HALF_PI = Math.PI / 2;
    private static final double[] POINTS = {-4, -1.5, -1, -0.3, 0, 0.5, 1, 2.5, 10};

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

    private static PolynomialFunction x() {
        return polynomial(1, 0);
    }

    private static ArcTangentFunction arctan(final UnivariateFunction inner) {
        return ArcTangentFunction.builder().funcName("a").varName("x").innerFunction(inner).build();
    }

    private static ExponentialFunction exp(final UnivariateFunction exponent) {
        return ExponentialFunction.builder().funcName("e").varName("x").base(Math.E).exponent(exponent).build();
    }

    private static void assertValues(final UnivariateFunction f, final double[] points, final DoubleUnaryOperator expected) {
        for (final double x : points) {
            assertEquals(expected.applyAsDouble(x), f.evaluate(x), 1e-10, "at x = " + x);
        }
    }

    private static void assertRanges(final List<Range> expected, final RealSet values) {
        final List<Range> actual = values.getIntervals();
        assertEquals(expected.size(), actual.size(), "ranges: " + actual);
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i).getLowerBound(), actual.get(i).getLowerBound(), DELTA, "lower bound of " + actual);
            assertEquals(expected.get(i).getUpperBound(), actual.get(i).getUpperBound(), DELTA, "upper bound of " + actual);
            assertEquals(expected.get(i).isIncludeLowerBound(), actual.get(i).isIncludeLowerBound(), "lower included in " + actual);
            assertEquals(expected.get(i).isIncludeUpperBound(), actual.get(i).isIncludeUpperBound(), "upper included in " + actual);
        }
    }

    @Nested
    class Basics {

        @Test
        void evaluatesKnownAngles() {
            final ArcTangentFunction f = arctan(x());
            assertEquals(0, f.evaluate(0.0), DELTA);
            assertEquals(Math.PI / 4, f.evaluate(1.0), DELTA);
            assertEquals(-Math.PI / 4, f.evaluate(-1.0), DELTA);
            assertEquals(Math.PI / 3, f.evaluate(Math.sqrt(3)), DELTA);
        }

        @Test
        void evaluatesTheInnerFunctionFirst() {
            // arctan(2x - 1)
            assertValues(arctan(polynomial(2, -1)), POINTS, x -> Math.atan(2 * x - 1));
        }

        @Test
        void functionType() {
            assertEquals(FunctionType.INVERSE_TRIGONOMETRIC, arctan(x()).getFuncType());
        }

        @Test
        void printsBody() {
            assertEquals("arctan(" + x().formula() + ")", arctan(x()).formula());
        }

        @Test
        void defaultFunctionIsArctanX() {
            assertValues(DefaultFunctions.arcTangent(), POINTS, Math::atan);
        }

        @Test
        void exposesTheInnerFunction() {
            final PolynomialFunction inner = polynomial(2, 1);
            assertSame(inner, arctan(inner).getInnerFunction());
        }

        @Test
        void innerFunctionIsRequired() {
            assertThrows(NullPointerException.class, () -> arctan(null));
        }
    }

    @Nested
    class DomainAndRange {

        @Test
        void domainIsTheInnerFunctionsDomain() {
            assertEquals(RealSet.of(Range.all()), arctan(x()).getDomain());
            final SquareRootFunction root = new SquareRootFunction("r", "x", x());
            assertEquals(root.getDomain(), arctan(root).getDomain());
        }

        @Test
        void rangeOfArctanXIsOpen() {
            assertRanges(List.of(Range.open(-HALF_PI, HALF_PI)), arctan(x()).getRange());
        }

        @Test
        void rangeKeepsAnIncludedBound() {
            // x² + 1 ≥ 1, so arctan(x² + 1) is in [π/4, π/2)
            assertRanges(List.of(Range.closedOpen(Math.PI / 4, HALF_PI)), arctan(polynomial(1, 0, 1)).getRange());
        }

        @Test
        void rangeOfAnUpperBoundedInner() {
            // -x² ≤ 0, so arctan(-x²) is in (-π/2, 0]
            assertRanges(List.of(Range.openClosed(-HALF_PI, 0)), arctan(polynomial(-1, 0, 0)).getRange());
        }

        @Test
        void rangeOfAConstant() {
            assertRanges(List.of(Range.singleton(Math.PI / 4)), arctan(polynomial(1)).getRange());
        }
    }

    @Nested
    class MaxAndMin {

        @Test
        void wholeDomainOfUnboundedInner() {
            // never reached, but the supremum and infimum
            assertEquals(HALF_PI, arctan(x()).getMaxValue(), DELTA);
            assertEquals(-HALF_PI, arctan(x()).getMinValue(), DELTA);
        }

        @Test
        void wholeDomainOfBoundedBelowInner() {
            assertEquals(Math.PI / 4, arctan(polynomial(1, 0, 1)).getMinValue(), DELTA);
        }

        @Test
        void overARange() {
            // arctan(x² - 1) on [-1, 2]: inner from -1 (x = 0) to 3 (x = 2)
            final ArcTangentFunction f = arctan(polynomial(1, 0, -1));
            assertEquals(Math.atan(3), f.getMaxValue(Range.closed(-1, 2)), DELTA);
            assertEquals(-Math.PI / 4, f.getMinValue(Range.closed(-1, 2)), DELTA);
        }
    }

    @Nested
    class Derivative {

        @Test
        void ofArctanX() {
            // (arctan x)' = 1 / (1 + x²)
            assertValues(arctan(x()).derivative(), POINTS, x -> 1 / (1 + x * x));
        }

        @Test
        void ofALinearInner() {
            // (arctan(3x + 1))' = 3 / (1 + (3x + 1)²)
            assertValues(arctan(polynomial(3, 1)).derivative(), POINTS, x -> 3 / (1 + Math.pow(3 * x + 1, 2)));
        }

        @Test
        void ofAQuadraticInner() {
            // (arctan(x²))' = 2x / (1 + x⁴)
            assertValues(arctan(polynomial(1, 0, 0)).derivative(), POINTS, x -> 2 * x / (1 + Math.pow(x, 4)));
        }

        @Test
        void ofANonPolynomialInner() {
            // (arctan(eˣ))' = eˣ / (1 + e²ˣ)
            assertValues(arctan(exp(x())).derivative(), POINTS, x -> Math.exp(x) / (1 + Math.exp(2 * x)));
        }

        @Test
        void ofAConstantIsZero() {
            assertValues(arctan(polynomial(5)).derivative(), POINTS, x -> 0);
            assertValues(arctan(ConstantFunction.builder().funcName("c").value(5).build()).derivative(), POINTS, x -> 0);
        }
    }

    @Nested
    class Integral {

        @Test
        void ofArctanX() {
            // ∫arctan x = x·arctan x - ½·ln(1 + x²)
            final UnivariateFunction integral = arctan(x()).integral();
            assertValues(integral, POINTS, x -> x * Math.atan(x) - 0.5 * Math.log(1 + x * x));
        }

        @Test
        void ofALinearInner() {
            // ∫arctan(2x - 3) = ((2x - 3)·arctan(2x - 3) - ½·ln(1 + (2x - 3)²)) / 2
            assertValues(arctan(polynomial(2, -3)).integral(), POINTS,
                    x -> ((2 * x - 3) * Math.atan(2 * x - 3) - 0.5 * Math.log(1 + Math.pow(2 * x - 3, 2))) / 2);
        }

        @Test
        void ofANegativeSlope() {
            final UnivariateFunction integral = arctan(polynomial(-0.5, 2)).integral();
            final double h = 1e-5;
            for (final double x : POINTS) {
                final double slope = (integral.evaluate(x + h) - integral.evaluate(x - h)) / (2 * h);
                assertEquals(Math.atan(-0.5 * x + 2), slope, 1e-6, "at x = " + x);
            }
        }

        @Test
        void ofAConstant() {
            // ∫arctan(1) = (π/4)·x
            final UnivariateFunction integral = arctan(polynomial(1)).integral();
            assertInstanceOf(PolynomialFunction.class, integral);
            assertValues(integral, POINTS, x -> Math.PI / 4 * x);
        }

        @Test
        void ofANonLinearInnerThrows() {
            assertThrows(UnsupportedOperationException.class, () -> arctan(polynomial(1, 0, 0)).integral());
        }

        @Test
        void definiteIntegral() {
            // ∫ from 0 to 1 of arctan x = π/4 - ½·ln 2
            assertEquals(Math.PI / 4 - 0.5 * Math.log(2), arctan(x()).integral(0.0, 1.0), 1e-9);
        }
    }

    @Nested
    class LimitsAndSimplify {

        @Test
        void limitIsArctanOfTheInnerLimit() {
            assertEquals(Math.PI / 4, arctan(x()).limit(1), DELTA);
        }

        @Test
        void simplifyOfAConstantInnerIsAConstant() {
            final UnivariateFunction simplified = arctan(ConstantFunction.builder().funcName("c").value(1).build()).simplify();
            assertInstanceOf(ConstantFunction.class, simplified);
            assertEquals(Math.PI / 4, simplified.evaluate(0.0), DELTA);
        }

        @Test
        void simplifyKeepsANonConstantInner() {
            final UnivariateFunction simplified = arctan(x()).simplify();
            assertInstanceOf(ArcTangentFunction.class, simplified);
            assertValues(simplified, POINTS, Math::atan);
        }
    }

    @Nested
    class CopiesAndEquality {

        @Test
        void withNameHasTheNewNameAndSameValues() {
            final UnivariateFunction copy = arctan(polynomial(2, 1)).withName("copy");
            assertEquals("copy", copy.getFuncName());
            assertValues(copy, POINTS, x -> Math.atan(2 * x + 1));
        }

        @Test
        void equalWhenInnerFunctionsAreEqual() {
            assertEquals(arctan(polynomial(2, 1)), arctan(polynomial(2, 1)).withName("other"));
            assertEquals(arctan(polynomial(2, 1)).hashCode(), arctan(polynomial(2, 1)).hashCode());
        }

        @Test
        void notEqualToADifferentInnerOrType() {
            assertNotEquals(arctan(polynomial(2, 1)), arctan(polynomial(2, 2)));
            assertNotEquals(arctan(x()), x());
        }
    }
}
