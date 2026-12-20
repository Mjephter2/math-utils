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
}
