package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.Extrema;
import io.github.mjephter2.mathutils.calculus.univariate.Extrema.Extremum;
import io.github.mjephter2.mathutils.calculus.univariate.Extrema.Kind;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.Domains;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests finding the zeros of trigonometric functions, absolute values and products within a window,
 * and the domains and corners that need them.
 */
class ZerosInWindowTests {

    private static final double HALF_PI = Math.PI / 2;
    private static final Range WINDOW = Range.closed(-4, 4);

    private static TrigonometricFunction trig(final TrigonometricFunctionType type, final UnivariateFunction inner) {
        return TrigonometricFunction.builder().funcName("f").varName("x")
                .trigonometricFunctionType(type).innerFunction(inner).build();
    }

    private static TrigonometricFunction trig(final TrigonometricFunctionType type) {
        return (TrigonometricFunction) Functions.parseUnivariate(TrigonometricFunctionType.toShortName(type) + "(x)");
    }

    private static void assertPoints(final RealSet set, final double... points) {
        assertEquals(points.length, set.getIntervals().size(), set::toString);
        for (int i = 0; i < points.length; i++) {
            final Range point = set.getIntervals().get(i);
            assertEquals(points[i], point.getLowerBound(), 1e-12, set::toString);
            assertEquals(points[i], point.getUpperBound(), 1e-12, set::toString);
        }
    }

    private static Optional<RealSet> zeros(final String function, final Range window) {
        return Domains.zerosIn(Functions.parseUnivariate(function), window);
    }

    @Test
    void findsTheZerosOfSinCosTanAndCotOfX() {
        assertPoints(trig(TrigonometricFunctionType.SINE).zerosIn(WINDOW).orElseThrow(), -Math.PI, 0, Math.PI);
        assertPoints(trig(TrigonometricFunctionType.TANGENT).zerosIn(WINDOW).orElseThrow(), -Math.PI, 0, Math.PI);
        assertPoints(trig(TrigonometricFunctionType.COSINE).zerosIn(WINDOW).orElseThrow(), -HALF_PI, HALF_PI);
        assertPoints(trig(TrigonometricFunctionType.COTANGENT).zerosIn(WINDOW).orElseThrow(), -HALF_PI, HALF_PI);
    }

    @Test
    void findsNoZerosForSecAndCsc() {
        assertEquals(RealSet.of(), trig(TrigonometricFunctionType.SECANT).zerosIn(WINDOW).orElseThrow());
        assertEquals(RealSet.of(), trig(TrigonometricFunctionType.COSECANT).zerosIn(WINDOW).orElseThrow());
    }

    @Test
    void findsTheZerosOfAPolynomialAngle() {
        // sin(x²) is 0 where x² is 0, π or 2π... up to 16 in [-4, 4]
        final RealSet zeros = zeros("sin(x^2)", WINDOW).orElseThrow();
        assertEquals(11, zeros.getIntervals().size(), zeros::toString);
        for (final double zero : new double[] {-Math.sqrt(5 * Math.PI), 0, Math.sqrt(Math.PI)}) {
            assertTrue(zeros.getIntervals().stream().anyMatch(point -> Math.abs(point.getLowerBound() - zero) < 1e-9),
                    zeros::toString);
        }
    }

    @Test
    void doesNotKnowTheZerosOfAnAngleThatIsNotAPolynomialOrIsConstant() {
        assertEquals(Optional.empty(), zeros("sin(e^x)", WINDOW));
        assertEquals(Optional.empty(), trig(TrigonometricFunctionType.SINE, PolynomialFunction.constant(1, "c", "x"))
                .zerosIn(WINDOW));
    }

    @Test
    void findsTheZerosOfAbsoluteValuesAndProducts() {
        assertPoints(zeros("abs(sin(x))", WINDOW).orElseThrow(), -Math.PI, 0, Math.PI);
        assertPoints(zeros("abs(sin(x)) abs(cos(x))", WINDOW).orElseThrow(), -Math.PI, -HALF_PI, 0, HALF_PI, Math.PI);
        assertPoints(zeros("(x - 1) sin(x)", WINDOW).orElseThrow(), -Math.PI, 0, 1, Math.PI);
        assertPoints(zeros("x^2 - 1", WINDOW).orElseThrow(), -1, 1);
        assertPoints(zeros("x^2 - 25", WINDOW).orElseThrow());
    }

    @Test
    void doesNotKnowTheZerosOfAProductWithAFactorWhoseZerosAreNotKnown() {
        assertEquals(Optional.empty(), zeros("sin(x) sin(e^x)", WINDOW));
        assertEquals(Optional.empty(), zeros("sin(x) + x^3", WINDOW));
    }

    @Test
    void takesTheZerosOfATrigonometricDenominatorOutOfTheWindow() {
        final RealSet domain = Functions.parseUnivariate("x / abs(sin(x))").getDomain(WINDOW);
        assertEquals(4, domain.getIntervals().size(), domain::toString);
        assertFalse(domain.contains(Math.PI) || domain.contains(0) || domain.contains(-Math.PI), domain::toString);
        assertTrue(domain.contains(-4) && domain.contains(4) && domain.contains(1), domain::toString);
    }

    @Test
    void refusesADenominatorWhoseZerosInTheWindowAreNotKnown() {
        final UnivariateFunction function = Functions.parseUnivariate("1 / sin(e^x)");
        assertThrows(UnsupportedOperationException.class, () -> function.getDomain(WINDOW));
    }

    @Test
    void refusesAWindowWithTooManyZeros() {
        assertThrows(IllegalArgumentException.class,
                () -> trig(TrigonometricFunctionType.SINE).zerosIn(Range.closed(0, 1e6)));
    }

    @Test
    void findsTheCornersOfTheAbsoluteValueOfSin() {
        final List<Extremum> extrema = Extrema.localIn(Functions.parseUnivariate("abs(sin(x))"), -4, 4);
        final double[] xs = {-Math.PI, -HALF_PI, 0, HALF_PI, Math.PI};
        assertEquals(xs.length, extrema.size(), extrema::toString);
        for (int i = 0; i < xs.length; i++) {
            assertEquals(xs[i], extrema.get(i).x(), 1e-9, extrema::toString);
            assertEquals(i % 2 == 0 ? Kind.MINIMUM : Kind.MAXIMUM, extrema.get(i).kind(), extrema::toString);
        }
    }

    @Test
    void findsHundredsOfCornersQuickly() {
        final List<Extremum> extrema = assertTimeoutPreemptively(Duration.ofSeconds(10),
                () -> Extrema.localIn(Functions.parseUnivariate("abs(sin(x))"), -300, 300));
        // 191 corners kπ and 190 peaks π/2 + kπ in [-300, 300]
        assertEquals(381, extrema.size());
        assertEquals(190, extrema.stream().filter(e -> e.kind() == Kind.MAXIMUM).count());
    }

    @Test
    void givesTheExactZerosOfTheAbsoluteValueOfSin() {
        final var zeros = Functions.parseUnivariate("abs(sin(x))").exactZerosIn(Range.closed(0, 7));
        assertEquals(List.of(0.0, Math.PI, 2 * Math.PI), List.copyOf(zeros.keySet()));
        assertEquals("π", zeros.get(Math.PI).toString());
        assertEquals("2π", zeros.get(2 * Math.PI).toString());
    }
}
