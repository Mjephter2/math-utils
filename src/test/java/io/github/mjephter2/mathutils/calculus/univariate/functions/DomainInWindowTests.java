package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests where functions are defined within a window, with the gaps of tan, sec, cot and csc taken out.
 */
class DomainInWindowTests {

    private static final double HALF_PI = Math.PI / 2;

    private static RealSet domain(final String function, final double from, final double to) {
        return Functions.parseUnivariate(function).getDomain(Range.closed(from, to));
    }

    /** Checks that the set has the given gaps inside [from, to] and nothing else missing there. */
    private static void assertGaps(final RealSet domain, final double from, final double to, final double... gaps) {
        assertEquals(gaps.length + 1, domain.getIntervals().size(), domain::toString);
        assertEquals(from, domain.infimum(), 1e-12);
        assertEquals(to, domain.supremum(), 1e-12);
        assertTrue(domain.contains(from), domain::toString);
        assertTrue(domain.contains(to), domain::toString);
        for (final double gap : gaps) {
            final double at = domain.getIntervals().stream().map(Range::getUpperBound)
                    .filter(bound -> Math.abs(bound - gap) < 1e-12).findFirst().orElseThrow(() ->
                            new AssertionError("no gap at " + gap + " in " + domain));
            assertFalse(domain.contains(at), domain::toString);
            assertTrue(domain.contains(gap - 1e-9) && domain.contains(gap + 1e-9), domain::toString);
        }
    }

    @Test
    void takesTheAsymptotesOfTanOutOfTheWindow() {
        assertGaps(domain("tan(x)", 0, 4), 0, 4, HALF_PI);
        assertGaps(domain("tan(x)", -4, 4), -4, 4, -HALF_PI, HALF_PI);
        assertGaps(domain("tan(x)", 2, 4), 2, 4);
    }

    @Test
    void takesTheAsymptotesOfSecCotAndCscOutOfTheWindow() {
        assertGaps(domain("sec(x)", -4, 4), -4, 4, -HALF_PI, HALF_PI);
        assertGaps(domain("cot(x)", -4, 4), -4, 4, -Math.PI, 0, Math.PI);
        assertGaps(domain("csc(x)", -1, 1), -1, 1, 0);
        assertGaps(domain("cot(2x)", -1, 1), -1, 1, 0);
    }

    @Test
    void findsTheAsymptotesOfAPolynomialAngle() {
        final double first = Math.sqrt(HALF_PI);
        final double second = Math.sqrt(3 * HALF_PI);
        assertGaps(domain("tan(x^2)", -2.5, 2.5), -2.5, 2.5, -second, -first, first, second);
        assertGaps(domain("tan(3x + 1)", 0, 1), 0, 1, (HALF_PI - 1) / 3);
        assertGaps(domain("tan(x^2)", 0, 2.5), 0, 2.5, first, second);
    }

    @Test
    void leavesSineAndCosineWhole() {
        assertEquals(RealSet.of(Range.closed(-4, 4)), domain("sin(x)", -4, 4));
        assertEquals(RealSet.of(Range.closed(-4, 4)), domain("cos(2x)", -4, 4));
    }

    @Test
    void keepsTheInnerFunctionsOwnGaps() {
        assertEquals(RealSet.of(Range.closed(0, 4)), domain("sin(sqrt(x))", -4, 4));
        assertEquals(RealSet.of(), domain("tan(ln(x))", -3, -1));
    }

    @Test
    void findsNoAsymptotesForAnAngleThatIsNotAPolynomial() {
        assertEquals(RealSet.of(Range.closed(0, 2)), domain("tan(e^x)", 0, 2));
    }

    @Test
    void findsNoAsymptotesForAConstantAngle() {
        final TrigonometricFunction tan = TrigonometricFunction.builder().funcName("f").varName("x")
                .trigonometricFunctionType(TrigonometricFunctionType.TANGENT)
                .innerFunction(PolynomialFunction.constant(1, "c", "x")).build();
        assertEquals(RealSet.of(Range.closed(-4, 4)), tan.getDomain(Range.closed(-4, 4)));
    }

    @Test
    void refusesAWindowWithTooManyAsymptotes() {
        assertThrows(IllegalArgumentException.class, () -> domain("tan(x)", 0, 1e6));
    }

    @Test
    void findsHundredsOfAsymptotesQuickly() {
        final RealSet domain = assertTimeoutPreemptively(Duration.ofSeconds(5), () -> domain("tan(x)", -1000, 1000));
        assertEquals(637, domain.getIntervals().size()); // 636 asymptotes, π/2 + kπ for k from -318 to 317
        assertFalse(domain.contains(HALF_PI + 300 * Math.PI));
    }

    @Test
    void takesOutTheGapsOfEveryPart() {
        assertGaps(domain("sec(x) + 1", -4, 4), -4, 4, -HALF_PI, HALF_PI);
        assertGaps(domain("x^2 csc(x)", -4, 4), -4, 4, -Math.PI, 0, Math.PI);
        assertGaps(domain("tan(x)/(x - 3)", 0, 4), 0, 4, HALF_PI, 3);
        assertGaps(domain("e^(tan(x))", 0, 4), 0, 4, HALF_PI);
        assertGaps(domain("abs(tan(x))", 0, 4), 0, 4, HALF_PI);
        assertGaps(domain("arctan(tan(x))", 0, 4), 0, 4, HALF_PI);
        assertEquals(RealSet.of(Range.closed(0, 4)), domain("sqrt(x)", -4, 4));
        assertGaps(domain("ln(x^2)", -4, 4), -4, 4, 0);
    }

    @Test
    void takesOutEachPiecesGapsOnlyInItsOwnRange() {
        final PieceWiseFunction piecewise = new PieceWiseFunction("f", "x", List.of(
                new PieceWiseFunction.Piece(Functions.parseUnivariate("tan(x)"), Range.atMost(0)),
                new PieceWiseFunction.Piece(Functions.parseUnivariate("x"), Range.greaterThan(0))));
        assertGaps(piecewise.getDomain(Range.closed(-4, 4)), -4, 4, -HALF_PI);
    }

    @Test
    void cutsAnyOtherFunctionDownToTheWindow() {
        assertEquals(RealSet.of(Range.closed(-1, 2)), domain("x^2", -1, 2));
        assertEquals(RealSet.of(Range.closed(-1, 2)), domain("5", -1, 2));
    }
}
