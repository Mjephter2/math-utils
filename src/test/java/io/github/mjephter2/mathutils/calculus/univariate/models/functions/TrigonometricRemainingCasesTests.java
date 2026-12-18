package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.ArcTangentFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.LinkedList;
import java.util.List;

import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COSINE;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.SECANT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.SINE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests for the parts of the trigonometric functions and their type not covered elsewhere. */
public class TrigonometricRemainingCasesTests {

    private static final double DELTA = 1e-12;

    private static PolynomialFunction x() {
        return new PolynomialFunction(new LinkedList<>(List.of(new PolynomialTerm(1, "x", 1))), "g", "x");
    }

    /** x, reporting a narrower range, so a test can pick the angles directly. */
    private static Function angles(final Range range) {
        return new PolynomialFunction(new LinkedList<>(List.of(new PolynomialTerm(1, "x", 1))), "g", "x") {
            @Override
            public RealSet getRange() {
                return RealSet.of(range);
            }
        };
    }

    private static TrigonometricFunction trig(final TrigonometricFunctionType type, final Function inner) {
        return TrigonometricFunction.builder().funcName("t").varName("x")
                .trigonometricFunctionType(type).innerFunction(inner).build();
    }

    @Nested
    class Type {

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void fromStringFindsEveryTypeByNameIgnoringCase(final TrigonometricFunctionType type) {
            assertEquals(type, TrigonometricFunctionType.fromString(type.getName()));
            assertEquals(type, TrigonometricFunctionType.fromString(type.getName().toUpperCase()));
        }

        @Test
        void fromStringRejectsAnUnknownName() {
            assertThrows(IllegalArgumentException.class, () -> TrigonometricFunctionType.fromString("Versine"));
        }

        @Test
        void shortNames() {
            assertEquals("sin", TrigonometricFunctionType.toShortName(TrigonometricFunctionType.SINE));
            assertEquals("cos", TrigonometricFunctionType.toShortName(TrigonometricFunctionType.COSINE));
            assertEquals("tan", TrigonometricFunctionType.toShortName(TrigonometricFunctionType.TANGENT));
            assertEquals("sec", TrigonometricFunctionType.toShortName(TrigonometricFunctionType.SECANT));
            assertEquals("csc", TrigonometricFunctionType.toShortName(TrigonometricFunctionType.COSECANT));
            assertEquals("cot", TrigonometricFunctionType.toShortName(TrigonometricFunctionType.COTANGENT));
        }
    }

    @Nested
    class Equality {

        @Test
        void notEqualToNull() {
            assertFalse(trig(SINE, x()).equals(null));
        }

        @Test
        void equalToItself() {
            final TrigonometricFunction sine = trig(SINE, x());
            assertEquals(sine, sine);
        }

        @Test
        void equalFunctionsHaveTheSameHashCode() {
            assertEquals(trig(SINE, x()), trig(SINE, x()));
            assertEquals(trig(SINE, x()).hashCode(), trig(SINE, x()).hashCode());
        }

        @Test
        void notEqualToAnotherKindOfFunction() {
            assertNotEquals(trig(SINE, x()), x());
        }

        @Test
        void differentInnerFunctionsAreNotEqual() {
            final PolynomialFunction twoX = new PolynomialFunction(
                    new LinkedList<>(List.of(new PolynomialTerm(2, "x", 1))), "g", "x");
            assertNotEquals(trig(SINE, x()), trig(SINE, twoX));
        }

        @Test
        void differentTypesAreNotEqual() {
            assertNotEquals(trig(SINE, x()), trig(COSINE, x()));
        }
    }

    @Nested
    class Ranges {

        @Test
        void sineRangeStartingJustBelowAPeakCountsThePeakOnce() {
            // the peak π/2 is within rounding of the lower bound, so it is the bound's own value
            final double lower = Math.nextDown(Math.PI / 2);
            final List<Range> range = trig(SINE, angles(Range.closed(lower, 2))).getRange().getIntervals();
            assertEquals(1, range.size());
            assertEquals(Math.sin(2), range.get(0).getLowerBound(), DELTA);
            assertEquals(1.0, range.get(0).getUpperBound(), DELTA);
            assertTrue(range.get(0).isIncludeUpperBound());
        }

        @Test
        void cosineRangeStartingAtATurningPoint() {
            final List<Range> range = trig(COSINE, angles(Range.open(0, 1))).getRange().getIntervals();
            assertEquals(1, range.size());
            assertEquals(Math.cos(1), range.get(0).getLowerBound(), DELTA);
            assertEquals(1.0, range.get(0).getUpperBound(), DELTA);
            assertFalse(range.get(0).isIncludeUpperBound());
        }

        @Test
        void secantWhereCosineIsNegativeStaysNegative() {
            // cos runs over [-1, cos(π - 0.5)] around π, all negative, so sec stays in one negative range
            final List<Range> range = trig(SECANT, angles(Range.closed(Math.PI - 0.5, Math.PI + 0.5))).getRange().getIntervals();
            assertEquals(1, range.size());
            assertEquals(1 / Math.cos(Math.PI - 0.5), range.get(0).getLowerBound(), DELTA);
            assertEquals(-1.0, range.get(0).getUpperBound(), DELTA);
            assertTrue(range.get(0).isIncludeLowerBound());
            assertTrue(range.get(0).isIncludeUpperBound());
        }
    }

    @Nested
    class MaxAndMinOverARange {

        @Test
        void constantInnerGivesItsOneValue() {
            // sin(π/6) for every x
            final TrigonometricFunction f = trig(SINE, new ConstantFunction("c", Math.PI / 6, false));
            assertEquals(0.5, f.getMaxValue(Range.closed(0, 10)), DELTA);
            assertEquals(0.5, f.getMinValue(Range.closed(0, 10)), DELTA);
        }
    }

    @Nested
    class ArcTangent {

        private ArcTangentFunction arctan(final boolean indefiniteIntegral) {
            return new ArcTangentFunction("a", "x", x(), indefiniteIntegral);
        }

        @Test
        void remembersWhetherItIsAnIndefiniteIntegral() {
            assertTrue(arctan(true).isIndefiniteIntegral());
            assertFalse(arctan(false).isIndefiniteIntegral());
        }

        @Test
        void toStringPrintsTheFunction() {
            assertEquals(arctan(false).printFunc(), arctan(false).toString());
        }

        @Test
        void constructorRequiresAnInnerFunction() {
            assertThrows(NullPointerException.class, () -> new ArcTangentFunction("a", "x", null, false));
        }

        @Test
        void rangeOverAClosedRangeKeepsBothBounds() {
            final ArcTangentFunction f = ArcTangentFunction.builder().funcName("a").varName("x")
                    .innerFunction(angles(Range.closed(-1, 1))).build();
            assertEquals(RealSet.of(Range.closed(-Math.PI / 4, Math.PI / 4)), f.getRange());
        }
    }
}
