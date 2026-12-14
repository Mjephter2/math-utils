package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import io.github.mjephter2.mathutils.calculus.univariate.utils.NumericLimit;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COSECANT;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.COSINE;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.SINE;
import static io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType.TANGENT;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for the default {@link Function#limit(double)}, which falls back to
 * {@link NumericLimit} for function types without an exact limit.
 */
public class LimitFallbackTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-8;

    // ---------- builders ----------

    /** Polynomial in x from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final LinkedList<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    private static PolynomialFunction x() {
        return polynomial(1, 0);
    }

    private static TrigonometricFunction trig(final TrigonometricFunctionType type, final Function inner) {
        return TrigonometricFunction.builder()
                .funcName("f")
                .varName("x")
                .trigonometricFunctionType(type)
                .innerFunction(inner)
                .build();
    }

    private static RationalFunction rational(final Function numerator, final Function denominator) {
        return RationalFunction.builder()
                .funcName("f")
                .varName("x")
                .numerator(numerator)
                .denominator(denominator)
                .build();
    }

    private static AbsoluteValueFunction abs(final Function inner) {
        return AbsoluteValueFunction.builder()
                .funcName("f")
                .varName("x")
                .innerFunction(inner)
                .build();
    }

    /** f(x) = x² for x ≤ 0, x - 1 for x > 0. */
    private static PieceWiseFunction jumpAtZero() {
        final Map<Function, Range> pieces = new LinkedHashMap<>();
        pieces.put(polynomial(1, 0, 0), Range.atMost(0.0));
        pieces.put(polynomial(1, -1), Range.greaterThan(0.0));
        return new PieceWiseFunction("f", "x", pieces);
    }

    /** f(x) = x² for x ≤ 1, 2x - 1 for x > 1: continuous at 1. */
    private static PieceWiseFunction continuousAtOne() {
        final Map<Function, Range> pieces = new LinkedHashMap<>();
        pieces.put(polynomial(1, 0, 0), Range.atMost(1.0));
        pieces.put(polynomial(2, -1), Range.greaterThan(1.0));
        return new PieceWiseFunction("f", "x", pieces);
    }

    // ---------- trigonometric ----------

    @Nested
    class Trigonometric {

        @ParameterizedTest
        @EnumSource(TrigonometricFunctionType.class)
        void continuousPointsGiveTheValue(final TrigonometricFunctionType type) {
            final TrigonometricFunction f = trig(type, x());
            for (final double point : new double[] {-1.1, 0.4, 0.9, 2.5}) {
                assertEquals(f.evaluate(point), f.limit(point), ALLOWED_ERROR * Math.max(1, Math.abs(f.evaluate(point))),
                        type + " at " + point);
            }
        }

        @Test
        void tangentAtAsymptoteHasNoTwoSidedLimit() {
            // +∞ from the left, -∞ from the right
            assertThrows(ArithmeticException.class, () -> trig(TANGENT, x()).limit(Math.PI / 2));
        }

        @Test
        void cosecantAtZeroHasNoTwoSidedLimit() {
            assertThrows(ArithmeticException.class, () -> trig(COSECANT, x()).limit(0));
        }

        @Test
        void sineOfScaledArgument() {
            assertEquals(1.0, trig(SINE, polynomial(2, 0)).limit(Math.PI / 4), ALLOWED_ERROR);
        }
    }

    // ---------- rational ----------

    @Nested
    class Rational {

        @Test
        void awayFromPolesGivesTheValue() {
            // (x + 1)/(x - 2) at 3 → 4
            assertEquals(4.0, rational(polynomial(1, 1), polynomial(1, -2)).limit(3), ALLOWED_ERROR);
        }

        @Test
        void removableHoleIsFilled() {
            // (x² - 1)/(x - 1) is undefined at 1 but → 2
            assertEquals(2.0, rational(polynomial(1, 0, -1), polynomial(1, -1)).limit(1), ALLOWED_ERROR);
        }

        @Test
        void removableHoleOfHigherDegree() {
            // (x³ - 8)/(x - 2) → 12 at 2
            assertEquals(12.0, rational(polynomial(1, 0, 0, -8), polynomial(1, -2)).limit(2), 1e-7);
        }

        @Test
        void evenPoleIsPositiveInfinity() {
            // 1/x² at 0
            assertEquals(Double.POSITIVE_INFINITY, rational(polynomial(1), polynomial(1, 0, 0)).limit(0));
        }

        @Test
        void oddPoleHasNoTwoSidedLimit() {
            // 1/x at 0: -∞ on the left, +∞ on the right
            assertThrows(ArithmeticException.class, () -> rational(polynomial(1), x()).limit(0));
        }
    }

    // ---------- absolute value ----------

    @Nested
    class AbsoluteValue {

        @Test
        void kinkPoint() {
            assertEquals(0.0, abs(x()).limit(0), ALLOWED_ERROR);
        }

        @Test
        void awayFromKink() {
            assertEquals(3.0, abs(polynomial(1, -1)).limit(-2), ALLOWED_ERROR);
        }

        @Test
        void absOfSine() {
            assertEquals(1.0, abs(trig(SINE, x())).limit(-Math.PI / 2), ALLOWED_ERROR);
        }
    }

    // ---------- piecewise ----------

    @Nested
    class PieceWise {

        @Test
        void insideAPiece() {
            assertEquals(4.0, jumpAtZero().limit(-2), ALLOWED_ERROR);
            assertEquals(2.0, jumpAtZero().limit(3), ALLOWED_ERROR);
        }

        @Test
        void jumpBetweenPiecesHasNoLimit() {
            final ArithmeticException e = assertThrows(ArithmeticException.class, () -> jumpAtZero().limit(0));
            assertEquals(true, e.getMessage().contains("left limit"), e.getMessage());
        }

        @Test
        void continuousJoinHasALimit() {
            assertEquals(1.0, continuousAtOne().limit(1), ALLOWED_ERROR);
        }
    }

    // ---------- shared behaviour ----------

    static Stream<Arguments> fallbackFunctions() {
        return Stream.of(
                Arguments.of("cos(x)", trig(COSINE, x())),
                Arguments.of("1/(1 + x²)", rational(polynomial(1), polynomial(1, 0, 1))),
                Arguments.of("|x - 0.3|", abs(polynomial(1, -0.3))),
                Arguments.of("piecewise continuous", continuousAtOne())
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fallbackFunctions")
    void matchesNumericLimit(final String label, final Function f) {
        for (final double point : new double[] {-1.5, 0.3, 1.0, 2.2}) {
            assertEquals(NumericLimit.limit(f, point), f.limit(point), 0.0, label + " at " + point);
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fallbackFunctions")
    void nonFinitePointsAreRejected(final String label, final Function f) {
        assertThrows(IllegalArgumentException.class, () -> f.limit(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> f.limit(Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> f.limit(Double.NEGATIVE_INFINITY));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("fallbackFunctions")
    void noLongerUnsupported(final String label, final Function f) {
        assertDoesNotThrow(() -> f.limit(0.5));
    }

    // ---------- classes with their own limit keep it ----------

    @Nested
    class ExactOverridesStillApply {

        @Test
        void polynomialUsesItsOwnLimit() {
            // PolynomialFunction.limit evaluates exactly; no tolerance needed.
            assertEquals(13.0, polynomial(3, -2, 5).limit(2), 0.0);
        }

        @Test
        void constantUsesItsOwnLimit() {
            assertEquals(2.5, ConstantFunction.builder().funcName("c").value(2.5).build().limit(100), 0.0);
        }

        @Test
        void compositeKeepsItsOwnLimitForNow() {
            // CompositeFunction overrides limit (product of factor limits); it is not switched
            // to the fallback in this change.
            final CompositeFunction f = new CompositeFunction("f", List.of(x(), polynomial(1, 1)));
            assertEquals(6.0, f.limit(2), 0.0);
        }
    }
}
