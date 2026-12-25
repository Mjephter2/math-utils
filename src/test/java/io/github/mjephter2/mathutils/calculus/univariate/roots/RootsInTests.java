package io.github.mjephter2.mathutils.calculus.univariate.roots;

import io.github.mjephter2.mathutils.calculus.univariate.StubFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RootsInTests {

    private static final double TOLERANCE = 1e-12;

    private static List<Double> roots(final String function, final double from, final double to) {
        return RootFinding.rootsIn(Functions.parseUnivariate(function), from, to);
    }

    private static void assertRoots(final List<Double> expected, final List<Double> actual) {
        assertEquals(expected.size(), actual.size(), "roots: " + actual);
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i), actual.get(i), TOLERANCE, "roots: " + actual);
        }
    }

    @Test
    void findsEveryRootOfAPolynomialSmallestFirst() {
        assertRoots(List.of(-Math.sqrt(3), 0.0, Math.sqrt(3)), roots("x^3 - 3x", -3.3, 3.1));
    }

    @Test
    void findsEveryRootOfSineInTheInterval() {
        assertRoots(List.of(-3 * Math.PI, -2 * Math.PI, -Math.PI, 0.0, Math.PI, 2 * Math.PI, 3 * Math.PI),
                roots("sin(x)", -10, 10));
    }

    @Test
    void findsARootAtAnEndOfTheInterval() {
        assertRoots(List.of(-2.0, 2.0), roots("x^2 - 4", -2, 2));
    }

    @Test
    void findsARootAtTheEndOfTheDomain() {
        assertRoots(List.of(1.0), roots("sqrt(x - 1)", 0, 2));
        assertRoots(List.of(-2.0, 2.0), roots("sqrt(4 - x^2)", -5, 5));
    }

    @Test
    void findsTheRootOfALogarithm() {
        assertRoots(List.of(1.0), roots("ln(x)", -3, 5));
    }

    @Test
    void doesNotReportTheJumpOfOneOverXAsARoot() {
        assertRoots(List.of(), roots("1/x", -1, 1));
        assertRoots(List.of(), roots("1/x", -1, 1.37));
        assertRoots(List.of(1.0), roots("(x - 1)/(x - 2)", 0, 3.3));
    }

    @Test
    void doesNotReportTheAsymptotesOfTangentAsRoots() {
        assertRoots(List.of(-Math.PI, 0.0, Math.PI), roots("tan(x)", -4, 4));
    }

    @Test
    void doesNotReportAJumpInsideOnePieceOfTheDomain() {
        // A step function: defined everywhere, -1 left of 0.5 and 1 from there on
        final UnivariateFunction step = new StubFunction(x -> x < 0.5 ? -1 : 1, RealSet.all(), null);
        assertRoots(List.of(), RootFinding.rootsIn(step, 0, 1.01));
    }

    @Test
    void findsATouchingRootOnlyWhenItFallsOnAStep() {
        assertRoots(List.of(0.0), roots("x^2", -1, 1));
        assertRoots(List.of(), roots("x^2", -1, 1.0003));
    }

    @Test
    void reportsNoRootsWhereTheFunctionIsZeroOnAWholeStretch() {
        assertRoots(List.of(), roots("0", -1, 1));
        final UnivariateFunction flat = new StubFunction(x -> x <= 0 ? 0 : x, RealSet.all(), null);
        assertRoots(List.of(), RootFinding.rootsIn(flat, -1, 1));
    }

    @Test
    void reportsAZeroAtTheFirstAndLastPoint() {
        assertRoots(List.of(0.0, 1.0), roots("x(x - 1)", 0, 1));
    }

    @Test
    void reportsNoRootsWhereTheFunctionIsNeverZero() {
        assertRoots(List.of(), roots("x^2 + 1", -100, 100));
        assertRoots(List.of(), roots("e^x", -10, 10));
    }

    @Test
    void reportsNoRootsOutsideTheDomain() {
        assertRoots(List.of(), roots("ln(x)", -5, -1));
    }

    @Test
    void skipsPointsWhereTheFunctionFailsOrIsNotFinite() {
        final UnivariateFunction failing = new StubFunction(x -> {
            if (x > 0.25 && x < 0.3) {
                throw new ArithmeticException("no value");
            }
            return x > 0.7 && x < 0.75 ? Double.POSITIVE_INFINITY : x - 0.5;
        }, RealSet.all(), null);
        assertRoots(List.of(0.5), RootFinding.rootsIn(failing, 0, 1));
    }

    @Test
    void skipsASignChangeWhereTheRootCannotBeFound() {
        // Finite at every scan point, but not a number just around its root 0.5, between two scan points
        final UnivariateFunction hole = new StubFunction(x -> x > 0.4997 && x < 0.5001 ? Double.NaN : x - 0.5,
                RealSet.of(Range.closed(0, 2)), null);
        assertRoots(List.of(), RootFinding.rootsIn(hole, 0, 1.0003));
    }

    @Test
    void triesEveryPointWhenTheDomainCannotBeWorkedOut() {
        final UnivariateFunction noDomain = new StubFunction(x -> x == 0 ? Double.NaN : 1 / x - 1, null, null) {
            @Override
            public RealSet getDomain() {
                throw new UnsupportedOperationException("no domain");
            }
        };
        assertRoots(List.of(1.0), RootFinding.rootsIn(noDomain, -2, 2.3));
    }

    @Test
    void handlesAFunctionWithManyRootsQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            final List<Double> roots = roots("sin(x)", 0.5, 1000);
            assertEquals(318, roots.size());
            for (int k = 1; k <= 318; k++) {
                assertEquals(k * Math.PI, roots.get(k - 1), 1e-9);
            }
        });
    }

    @Test
    void refusesAnIntervalThatIsNotValid() {
        final UnivariateFunction x = Functions.parseUnivariate("x");
        assertThrows(NullPointerException.class, () -> RootFinding.rootsIn(null, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> RootFinding.rootsIn(x, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> RootFinding.rootsIn(x, 2, 1));
        assertThrows(IllegalArgumentException.class, () -> RootFinding.rootsIn(x, Double.NEGATIVE_INFINITY, 1));
        assertThrows(IllegalArgumentException.class, () -> RootFinding.rootsIn(x, 0, Double.NaN));
    }

    @Test
    void keepsRootsInOrder() {
        final List<Double> roots = roots("sin(x)", -50, 50);
        for (int i = 1; i < roots.size(); i++) {
            assertTrue(roots.get(i - 1) < roots.get(i));
        }
    }

    @Test
    void findsTheZerosWhereASawtoothJumps() {
        assertRoots(List.of(-1.0, 0.0, 1.0, 2.0), roots("x - floor(x)", -1.7, 2.6));
        assertRoots(List.of(-1.0, 0.0, 1.0, 2.0), roots("sqrt(x - floor(x))", -1, 2));
    }

    @Test
    void findsTheZerosBetweenTheJumps() {
        assertRoots(List.of(-0.5, 0.5, 1.5), roots("floor(x) - x + 1/2", -1, 2));
    }

    @Test
    void aJumpAcrossZeroIsNoRoot() {
        assertRoots(List.of(), roots("floor(x) + 1/2", -2, 2));
    }

    @Test
    void aStepThatStaysZeroHasNoSingleRoot() {
        assertRoots(List.of(), roots("floor(x)", -2, 2));
        assertRoots(List.of(), roots("ceil(x)", -2.3, 2));
    }

    @Test
    void findsASinglePointWhereAStepFunctionIsZero() {
        assertRoots(List.of(0.0), roots("floor(-x^2)", -0.9, 0.8));
    }

    @Test
    void findsTheZerosOfManySteps() {
        final List<Double> roots = assertTimeoutPreemptively(Duration.ofSeconds(10),
                () -> roots("x - floor(x)", 0.5, 1_500.5));
        assertEquals(1_500, roots.size());
    }
}
