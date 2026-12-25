package io.github.mjephter2.mathutils.calculus.univariate;

import io.github.mjephter2.mathutils.calculus.univariate.Extrema.Extremum;
import io.github.mjephter2.mathutils.calculus.univariate.Extrema.Kind;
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

class ExtremaTests {

    private static final double TOLERANCE = 1e-9;

    private static List<Extremum> extrema(final String function, final double from, final double to) {
        return Extrema.localIn(Functions.parseUnivariate(function), from, to);
    }

    private static void assertExtrema(final List<Extremum> expected, final List<Extremum> actual) {
        assertEquals(expected.size(), actual.size(), "extrema: " + actual);
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i).x(), actual.get(i).x(), TOLERANCE, "extrema: " + actual);
            assertEquals(expected.get(i).y(), actual.get(i).y(), TOLERANCE, "extrema: " + actual);
            assertEquals(expected.get(i).kind(), actual.get(i).kind(), "extrema: " + actual);
        }
    }

    @Test
    void findsThePeakAndValleyOfACubic() {
        assertExtrema(List.of(new Extremum(-1, 2, Kind.MAXIMUM), new Extremum(1, -2, Kind.MINIMUM)),
                extrema("x^3 - 3x", -3, 3.1));
    }

    @Test
    void findsThePeaksAndValleyOfSecBetweenItsAsymptotes() {
        assertExtrema(List.of(new Extremum(-Math.PI, -1, Kind.MAXIMUM), new Extremum(0, 1, Kind.MINIMUM),
                        new Extremum(Math.PI, -1, Kind.MAXIMUM)),
                extrema("sec(x)", -4, 4));
    }

    @Test
    void findsTheValleyOfAParabolaOnAStep() {
        assertExtrema(List.of(new Extremum(0, -2, Kind.MINIMUM)), extrema("x^2 - 2", -1, 1));
        assertExtrema(List.of(new Extremum(0, 3, Kind.MAXIMUM)), extrema("3 - x^2", -1.37, 2));
    }

    @Test
    void findsThePeaksAndValleysOfSine() {
        assertExtrema(List.of(
                        new Extremum(-Math.PI / 2, -1, Kind.MINIMUM),
                        new Extremum(Math.PI / 2, 1, Kind.MAXIMUM),
                        new Extremum(3 * Math.PI / 2, -1, Kind.MINIMUM)),
                extrema("sin(x)", -3, 6));
    }

    @Test
    void findsTheExtremaOfARationalFunctionOnBothSidesOfItsAsymptote() {
        final double a = 2 - Math.sqrt(3);
        final double b = 2 + Math.sqrt(3);
        assertExtrema(List.of(
                        new Extremum(a, (a * a - 1) / (a - 2), Kind.MAXIMUM),
                        new Extremum(b, (b * b - 1) / (b - 2), Kind.MINIMUM)),
                extrema("(x^2 - 1)/(x - 2)", -4, 8));
    }

    @Test
    void findsNoExtremumWhereTheSlopeIsZeroButKeepsItsSign() {
        assertExtrema(List.of(), extrema("x^3", -1, 1));
        assertExtrema(List.of(), extrema("-x^3", -1, 1));
    }

    @Test
    void findsNoExtremaForFunctionsThatOnlyRiseOrFall() {
        assertExtrema(List.of(), extrema("e^x", -5, 5));
        assertExtrema(List.of(), extrema("ln(x)", -5, 5));
        assertExtrema(List.of(), extrema("1/x", -5, 5));
        assertExtrema(List.of(), extrema("2x + 1", -5, 5));
    }

    @Test
    void findsNoExtremaOutsideTheInterval() {
        assertExtrema(List.of(), extrema("x^3 - 3x", 2, 5));
    }

    @Test
    void skipsCriticalPointsOutsideTheDomainOrWhereTheValueIsNotFinite() {
        final UnivariateFunction slope = Functions.parseUnivariate("2x");
        final UnivariateFunction undefinedAtZero = new StubFunction(x -> x * x,
                RealSet.of(Range.lessThan(0), Range.greaterThan(0)), slope);
        assertExtrema(List.of(), Extrema.localIn(undefinedAtZero, -1, 1));
        final UnivariateFunction infiniteAtZero = new StubFunction(x -> x == 0 ? Double.POSITIVE_INFINITY : x * x,
                RealSet.all(), slope);
        assertExtrema(List.of(), Extrema.localIn(infiniteAtZero, -1, 1));
    }

    @Test
    void skipsACriticalPointWhereTheSlopeCannotBeWorkedOutBesideIt() {
        final UnivariateFunction slope = new StubFunction(x -> {
            if (x != 0 && Math.abs(x) <= 2e-5) {
                throw new ArithmeticException("no slope");
            }
            return 2 * x;
        }, RealSet.all(), null);
        assertExtrema(List.of(), Extrema.localIn(new StubFunction(x -> x * x, RealSet.all(), slope), -1, 1));
    }

    @Test
    void findsCornersWhereTheSlopeIsNotDefinedButChangesSign() {
        assertExtrema(List.of(new Extremum(0, 0, Kind.MINIMUM)), extrema("abs(x)", -5, 5));
        assertExtrema(List.of(new Extremum(-2, 0, Kind.MINIMUM), new Extremum(0, 4, Kind.MAXIMUM),
                new Extremum(2, 0, Kind.MINIMUM)), extrema("abs(x^2 - 4)", -5, 5));
        assertExtrema(List.of(new Extremum(0, 0, Kind.MINIMUM)), extrema("x^(2/3)", -5, 5));
        assertExtrema(List.of(new Extremum(1, 3, Kind.MAXIMUM)), extrema("3 - abs(x - 1)", -5, 5));
    }

    @Test
    void findsNoExtremumAtACornerWhereTheSlopeKeepsItsSign() {
        // x + |x| / 2 rises on both sides of 0, and the cube root rises through 0 with no slope there
        assertExtrema(List.of(), extrema("x + abs(x)/2", -5, 5));
        assertExtrema(List.of(), extrema("x^(1/3)", -5, 5));
        // a corner at an end of the interval is not inside it
        assertExtrema(List.of(), extrema("abs(x)", 0, 5));
    }

    @Test
    void findsNoCornersWhenTheDomainOfTheSlopeIsNotKnown() {
        final UnivariateFunction slope = new StubFunction(x -> x < 0 ? -1 : 1, RealSet.all(), null) {
            @Override
            public RealSet getDomain(final Range window) {
                throw new UnsupportedOperationException("domain not known");
            }
        };
        assertExtrema(List.of(), Extrema.localIn(new StubFunction(Math::abs, RealSet.all(), slope), -1, 1));
    }

    @Test
    void findsNoCornerAtAnEndThatTheDomainOfTheSlopeContains() {
        final UnivariateFunction slope = new StubFunction(x -> 3 * x * x, RealSet.all(), null) {
            @Override
            public RealSet getDomain(final Range window) {
                return RealSet.of(Range.closed(0, window.getUpperBound()));
            }
        };
        assertExtrema(List.of(), Extrema.localIn(new StubFunction(x -> x * x * x, RealSet.all(), slope), -1, 1));
    }

    @Test
    void findsTheOneValleyAmongManyCornersQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            // |x - 1| + |x - 2| + ... + |x - 41| has 41 corners; only the middle one, 21, is a valley
            final StringBuilder sum = new StringBuilder("abs(x - 1)");
            for (int k = 2; k <= 41; k++) {
                sum.append(" + abs(x - ").append(k).append(")");
            }
            assertExtrema(List.of(new Extremum(21, 420, Kind.MINIMUM)), extrema(sum.toString(), 0, 50));
        });
    }

    @Test
    void handlesAFunctionWithManyExtremaQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            final List<Extremum> extrema = extrema("sin(x)", 0, 1000);
            assertEquals(318, extrema.size());
            assertEquals(Kind.MAXIMUM, extrema.get(0).kind());
            assertEquals(Kind.MINIMUM, extrema.get(1).kind());
        });
    }

    @Test
    void refusesANullFunctionAndAnIntervalThatIsNotValid() {
        assertThrows(NullPointerException.class, () -> Extrema.localIn(null, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> extrema("x^2", 1, 0));
        assertThrows(IllegalArgumentException.class, () -> extrema("x^2", 0, Double.POSITIVE_INFINITY));
    }

    @Test
    void findsExtremaWhereTheDomainIsOnlyFoundNumerically() {
        final List<Extremum> extrema = Extrema.localIn(Functions.parseUnivariate("ln(sin(x))"), -5, 5);
        assertEquals(2, extrema.size());
        assertEquals(-3 * Math.PI / 2, extrema.get(0).x(), 1e-9);
        assertEquals(Math.PI / 2, extrema.get(1).x(), 1e-9);
        assertEquals(List.of(), Extrema.localIn(Functions.parseUnivariate("1/(x + sin(x))"), -5, 5));
    }

    @Test
    void aJumpIsNoExtremum() {
        assertEquals(List.of(), Extrema.localIn(Functions.parseUnivariate("x - floor(x)"), -2.5, 2.5));
    }

    @Test
    void findsTheTurningPointsBetweenJumps() {
        final List<Extrema.Extremum> extrema =
                Extrema.localIn(Functions.parseUnivariate("floor(x) + sin(x)"), -3, 3);
        assertEquals(2, extrema.size(), "extrema: " + extrema);
        assertEquals(-Math.PI / 2, extrema.get(0).x(), 1e-9);
        assertEquals(-3, extrema.get(0).y(), 1e-9);
        assertEquals(Math.PI / 2, extrema.get(1).x(), 1e-9);
        assertEquals(2, extrema.get(1).y(), 1e-9);
    }

    @Test
    void findsTheCornersWhereOnlyTheSlopeJumps() {
        final List<Extrema.Extremum> extrema =
                Extrema.localIn(Functions.parseUnivariate("abs(x - floor(x) - 1/2)"), 0.2, 1.8);
        assertEquals(List.of(0.5, 1.0, 1.5), extrema.stream().map(Extrema.Extremum::x).toList());
        assertEquals(List.of(0.0, 0.5, 0.0), extrema.stream().map(Extrema.Extremum::y).toList());
    }

    @Test
    void aCornerWhereTheFunctionAlsoJumpsIsNoExtremum() {
        assertEquals(List.of(), Extrema.localIn(Functions.parseUnivariate("floor(x) + 2abs(x)"), -0.5, 0.5));
    }
}
