package io.github.mjephter2.mathutils.calculus.univariate;

import io.github.mjephter2.mathutils.calculus.univariate.Asymptotes.End;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AsymptotesTests {

    private static final double TOLERANCE = 1e-9;

    private static List<Double> vertical(final String function, final double from, final double to) {
        return Asymptotes.verticalIn(Functions.parseUnivariate(function), from, to);
    }

    private static OptionalDouble horizontal(final String function, final End end) {
        return Asymptotes.horizontalAt(Functions.parseUnivariate(function), end);
    }

    private static void assertLines(final List<Double> expected, final List<Double> actual) {
        assertEquals(expected.size(), actual.size(), "lines: " + actual);
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i), actual.get(i), TOLERANCE, "lines: " + actual);
        }
    }

    private static void assertLine(final double expected, final OptionalDouble actual) {
        assertTrue(actual.isPresent(), "no asymptote");
        assertEquals(expected, actual.getAsDouble(), TOLERANCE);
    }

    @Test
    void findsTheAsymptotesOfOneOverX() {
        assertLines(List.of(0.0), vertical("1/x", -5, 5));
        assertLine(0, horizontal("1/x", End.LEFT));
        assertLine(0, horizontal("1/x", End.RIGHT));
    }

    @Test
    void findsTheAsymptotesOfAQuotientOfLines() {
        assertLines(List.of(3.0), vertical("(2x + 1)/(x - 3)", -10, 10));
        assertLine(2, horizontal("(2x + 1)/(x - 3)", End.LEFT));
        assertLine(2, horizontal("(2x + 1)/(x - 3)", End.RIGHT));
    }

    @Test
    void findsTheVerticalAsymptotesOfTan() {
        assertLines(List.of(-Math.PI / 2, Math.PI / 2), vertical("tan(x)", -4, 4));
        assertLines(List.of(0.0), vertical("cot(x)", -1, 1));
    }

    @Test
    void keepsOnlyVerticalAsymptotesInTheInterval() {
        assertLines(List.of(-2.0, 2.0), vertical("1/(x^2 - 4)", -5, 5));
        assertLines(List.of(2.0), vertical("1/(x^2 - 4)", 0, 5));
        assertLines(List.of(2.0), vertical("1/(x^2 - 4)", 2, 5));
        assertLines(List.of(), vertical("1/(x^2 - 4)", 3, 5));
    }

    @Test
    void findsTheVerticalAsymptoteOfALogarithmFromItsOneSide() {
        assertLines(List.of(0.0), vertical("ln(x)", -1, 5));
        assertTrue(horizontal("ln(x)", End.RIGHT).isEmpty());
        assertTrue(horizontal("ln(x)", End.LEFT).isEmpty());
    }

    @Test
    void findsNoVerticalAsymptoteAtAHoleOrAnEndpoint() {
        assertLines(List.of(), vertical("(x^2 - 1)/(x - 1)", -5, 5));
        assertLines(List.of(), vertical("sqrt(x)", -5, 5));
        assertLines(List.of(), vertical("sin(x)/x", -5, 5));
        assertLines(List.of(), vertical("x^2", -5, 5));
    }

    @Test
    void findsAHorizontalAsymptoteOnOneSideOnly() {
        assertLine(0, horizontal("e^x", End.LEFT));
        assertTrue(horizontal("e^x", End.RIGHT).isEmpty());
        assertTrue(horizontal("sqrt(x)", End.LEFT).isEmpty());
        assertTrue(horizontal("sqrt(x)", End.RIGHT).isEmpty());
    }

    @Test
    void findsDifferentHorizontalAsymptotesAtEachEnd() {
        assertLine(-Math.PI / 2, horizontal("arctan(x)", End.LEFT));
        assertLine(Math.PI / 2, horizontal("arctan(x)", End.RIGHT));
    }

    @Test
    void findsNoHorizontalAsymptoteWhenTheValuesSwingOrGrow() {
        assertTrue(horizontal("sin(x)", End.RIGHT).isEmpty());
        assertTrue(horizontal("x^3", End.LEFT).isEmpty());
        assertTrue(horizontal("x^2 + 1", End.RIGHT).isEmpty());
    }

    @Test
    void readsALimitOfZeroWithoutRoundingError() {
        assertEquals(0.0, horizontal("sin(x)/x", End.RIGHT).orElseThrow());
        assertEquals(0.0, horizontal("(3x + 2)/(x^2 + 1)", End.LEFT).orElseThrow());
    }

    @Test
    void triesEveryRealNumberForHorizontalAsymptotesWhenTheDomainCannotBeWorkedOut() {
        final UnivariateFunction function = new StubFunction(x -> 1 / (x * x + 1) + 4, null, null) {
            @Override
            public RealSet getDomain() {
                throw new UnsupportedOperationException("no domain");
            }
        };
        assertLine(4, Asymptotes.horizontalAt(function, End.RIGHT));
        assertLines(List.of(), Asymptotes.verticalIn(function, -1, 1));
    }

    @Test
    void findsNoAsymptoteOfAFunctionWithAnEmptyDomain() {
        final UnivariateFunction function = new StubFunction(x -> Double.NaN, RealSet.empty(), null);
        assertTrue(Asymptotes.horizontalAt(function, End.LEFT).isEmpty());
        assertLines(List.of(), Asymptotes.verticalIn(function, -1, 1));
    }

    @Test
    void keepsVerticalAsymptotesOnTheLeftOfTheInterval() {
        assertLines(List.of(-2.0), vertical("1/(x^2 - 4)", -5, 1));
    }

    @Test
    void findsNoVerticalAsymptoteWhereTheValuesSwing() {
        assertLines(List.of(), vertical("sin(1/x)", -1, 1));
    }

    @Test
    void findsNoVerticalAsymptoteAtALonePoint() {
        final UnivariateFunction function = new StubFunction(x -> 1 / (x - 1), RealSet.ofValues(1), null);
        assertLines(List.of(), Asymptotes.verticalIn(function, 0, 2));
    }

    @Test
    void findsNoHorizontalAsymptoteOnARightThatTheDomainNeverReaches() {
        assertTrue(horizontal("sqrt(-x)", End.RIGHT).isEmpty());
        assertTrue(horizontal("sqrt(-x)", End.LEFT).isEmpty());
    }

    @Test
    void findsManyVerticalAsymptotesQuickly() {
        final StringBuilder denominator = new StringBuilder();
        for (int k = 1; k <= 8; k++) {
            denominator.append(k > 1 ? " * " : "").append("(x - ").append(k).append(')');
        }
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            final List<Double> lines = vertical("1/(" + denominator + ")", 0, 10);
            assertLines(List.of(1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0), lines);
        });
    }

    @Test
    void refusesInputsThatAreNotValid() {
        final UnivariateFunction function = Functions.parseUnivariate("1/x");
        assertThrows(IllegalArgumentException.class, () -> Asymptotes.verticalIn(function, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> Asymptotes.verticalIn(function, 2, 1));
        assertThrows(IllegalArgumentException.class, () -> Asymptotes.verticalIn(function, Double.NEGATIVE_INFINITY, 1));
        assertThrows(IllegalArgumentException.class, () -> Asymptotes.verticalIn(function, 0, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> Asymptotes.verticalIn(function, 0, Double.POSITIVE_INFINITY));
        assertThrows(NullPointerException.class, () -> Asymptotes.verticalIn(null, 0, 1));
        assertThrows(NullPointerException.class, () -> Asymptotes.horizontalAt(null, End.LEFT));
        assertThrows(NullPointerException.class, () -> Asymptotes.horizontalAt(function, null));
    }

    @Test
    void findsVerticalAsymptotesWhereTheDomainIsOnlyFoundNumerically() {
        assertLines(List.of(0.0), Asymptotes.verticalIn(Functions.parseUnivariate("1/arctan(x)"), -5, 5));
        assertLines(List.of(0.0), Asymptotes.verticalIn(Functions.parseUnivariate("1/(x + sin(x))"), -5, 5));
        assertLines(List.of(-Math.PI, 0.0, Math.PI), Asymptotes.verticalIn(Functions.parseUnivariate("ln(sin(x))"), -5, 5));
        assertLines(List.of(-1.0, 1.0), Asymptotes.verticalIn(Functions.parseUnivariate("tan(2arctan(x))"), -5, 5));
        assertLines(List.of(), Asymptotes.verticalIn(Functions.parseUnivariate("sqrt(arctan(x))"), -5, 5));
    }

    @Test
    void findsAnAsymptoteOnOneSideOfAJumpWhereTheFunctionHasAValue() {
        assertEquals(List.of(0.0, 2.0),
                Asymptotes.verticalIn(Functions.parseUnivariate("1/(floor(x) - x/2)"), -2.5, 2.5));
    }

    @Test
    void findsTheAsymptotesAtTheStartOfEveryStep() {
        assertEquals(List.of(-1.0, 0.0, 1.0),
                Asymptotes.verticalIn(Functions.parseUnivariate("1/(x - floor(x))"), -1.5, 1.5));
        assertEquals(List.of(), Asymptotes.verticalIn(Functions.parseUnivariate("floor(x)"), -1.5, 1.5));
    }
}
