package io.github.mjephter2.mathutils.calculus.univariate;

import io.github.mjephter2.mathutils.calculus.univariate.Jumps.Jump;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.StepFunction;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JumpsTests {

    private static final double TOLERANCE = 1e-9;

    private static final double INFINITE = Double.POSITIVE_INFINITY;

    private static List<Jump> jumps(final String function, final double from, final double to) {
        return Jumps.in(Functions.parseUnivariate(function), from, to);
    }

    private static void assertJumps(final List<Jump> actual, final Jump... expected) {
        assertEquals(expected.length, actual.size(), "jumps: " + actual);
        for (int i = 0; i < expected.length; i++) {
            final String message = "jump " + i + " of " + actual;
            assertEquals(expected[i].x(), actual.get(i).x(), TOLERANCE, message);
            assertEquals(expected[i].left(), actual.get(i).left(), TOLERANCE, message);
            assertEquals(expected[i].value(), actual.get(i).value(), TOLERANCE, message);
            assertEquals(expected[i].right(), actual.get(i).right(), TOLERANCE, message);
        }
    }

    private static void assertPlaces(final List<Jump> actual, final double... expected) {
        assertEquals(expected.length, actual.size(), "jumps: " + actual);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], actual.get(i).x(), TOLERANCE, "jumps: " + actual);
        }
    }

    @Test
    void floorHasTheHeightToTheRightAtAJump() {
        assertJumps(jumps("floor(x)", -1.5, 1.5),
                new Jump(-1, -2, -1, -1), new Jump(0, -1, 0, 0), new Jump(1, 0, 1, 1));
    }

    @Test
    void ceilingHasTheHeightToTheLeftAtAJump() {
        assertJumps(jumps("ceil(x)", -1.5, 1.5),
                new Jump(-1, -1, -1, 0), new Jump(0, 0, 0, 1), new Jump(1, 1, 1, 2));
    }

    @Test
    void aFallingLineInsideFloorTurnsTheStepsAround() {
        assertJumps(jumps("floor(-2x)", 0.25, 1.25),
                new Jump(0.5, -1, -1, -2), new Jump(1, -2, -2, -3));
    }

    @Test
    void jumpsAtTheEndsOfTheIntervalAreNotListed() {
        assertPlaces(jumps("floor(x)", 1, 3), 2);
    }

    @Test
    void aFunctionWithoutAStepFunctionHasNoJumps() {
        assertEquals(List.of(), jumps("abs(x)/x + tan(x)", -3, 3));
    }

    @ParameterizedTest
    @ValueSource(strings = {"floor(2)", "x^2 + ceil(1/2)", "floor(x) - floor(x)", "abs(x - floor(x) - 1/2)", "0*floor(x)"})
    void aFunctionWhoseHeightsMeetHasNoJumps(final String function) {
        assertEquals(List.of(), jumps(function, -3.5, 3.5));
    }

    @Test
    void aSawtoothComesFromOneAndStartsAgainAtZero() {
        assertJumps(jumps("x - floor(x)", 0.5, 2.5), new Jump(1, 1, 0, 0), new Jump(2, 1, 0, 0));
    }

    @Test
    void readsTheHeightsOfCurvedPieces() {
        assertJumps(jumps("floor(x) + sin(x)", 0.5, 1.5),
                new Jump(1, Math.sin(1), 1 + Math.sin(1), 1 + Math.sin(1)));
    }

    @Test
    void theHeightOnTheSideThatGoesOnFromTheValueIsTheValueItself() {
        for (final Jump jump : jumps("floor(x) + sin(x)/7", -20.5, 20.5)) {
            assertEquals(jump.value(), jump.right(), "jump: " + jump);
        }
        for (final Jump jump : jumps("ceil(x) + sin(x)/7", -20.5, 20.5)) {
            assertEquals(jump.value(), jump.left(), "jump: " + jump);
        }
    }

    @Test
    void readsTheHeightsOfPiecesThatStartVertically() {
        assertJumps(jumps("sqrt(x - floor(x))", 0.5, 1.5), new Jump(1, 1, 0, 0));
    }

    @Test
    void aSideWithoutValuesHasNoHeight() {
        assertJumps(jumps("1/floor(x)", -0.5, 1.5),
                new Jump(0, -1, Double.NaN, Double.NaN), new Jump(1, Double.NaN, 1, 1));
        assertJumps(jumps("sqrt(floor(x))", -0.5, 0.5), new Jump(0, Double.NaN, 0, 0));
    }

    @Test
    void aSideThatGrowsWithoutBoundHasAnInfiniteHeight() {
        assertJumps(jumps("1/(x - floor(x))", 0.5, 1.5), new Jump(1, 1, Double.NaN, INFINITE));
        assertJumps(jumps("floor(x)/x", -0.5, 0.5), new Jump(0, INFINITE, Double.NaN, 0));
        assertJumps(jumps("ln(x - floor(x))", 0.5, 1.5), new Jump(1, 0, Double.NaN, -INFINITE));
    }

    @Test
    void aSideThatSwingsWithoutSettlingHasNoHeight() {
        assertJumps(jumps("sin(1/(x - floor(x)))", 0.5, 1.5),
                new Jump(1, Math.sin(1), Double.NaN, Double.NaN));
    }

    @Test
    void findsWhereACurveInsidePassesWholeNumbers() {
        assertPlaces(jumps("floor(x^2)", 0.5, 2.1), 1, Math.sqrt(2), Math.sqrt(3), 2);
        assertPlaces(jumps("floor(x^2 + 1/2)", -0.8, 0.8), -Math.sqrt(0.5), Math.sqrt(0.5));
        assertPlaces(jumps("floor(e^x)", -1, 1), 0, Math.log(2));
        assertPlaces(jumps("ceil(3sin(x))", 0.1, 1.5), Math.asin(1.0 / 3), Math.asin(2.0 / 3));
    }

    @Test
    void aPlaceFoundNumericallyIsTheRoundNumberItIsNear() {
        assertEquals(List.of(-2.0, 1.0), jumps("floor(sqrt(x + 3))", -2.9, 5.9).stream().map(Jump::x).toList());
        assertEquals(List.of(0.0), jumps("floor(3sin(x))", -0.3, 0.3).stream().map(Jump::x).toList());
    }

    @Test
    void findsWhereACurveInsideOnlyTouchesAWholeNumber() {
        assertJumps(jumps("floor(sin(x))", 1, 2), new Jump(Math.PI / 2, 0, 1, 0));
        assertJumps(jumps("floor(-x^2)", -0.5, 0.5), new Jump(0, -1, 0, -1));
    }

    @Test
    void aCurveThatTouchesAWholeNumberFromTheOtherSideDoesNotJump() {
        assertEquals(List.of(), jumps("floor(x^2)", -0.5, 0.5));
    }

    @Test
    void aStepFunctionInsideAnotherJumpsOnlyWhereTheOuterOneChanges() {
        assertJumps(jumps("floor(floor(x)/2)", -0.5, 3.5), new Jump(0, -1, 0, 0), new Jump(2, 0, 1, 1));
        assertPlaces(jumps("floor(x*floor(x))", 1.1, 2.4), 2);
    }

    @Test
    void listsNoJumpsAcrossAGapInTheDomainOfTheInnerFunction() {
        final List<Jump> jumps = jumps("floor(tan(x))", 1.2, 2);
        assertEquals(Math.atan(3), jumps.get(0).x(), TOLERANCE);
        for (final Jump jump : jumps) {
            assertEquals(Math.rint(Math.tan(jump.x())), Math.tan(jump.x()), 1e-6, "jump: " + jump);
            assertEquals(1, jump.right() - jump.left(), TOLERANCE, "jump: " + jump);
        }
    }

    @Test
    void crossingAWholeNumberInsideAGapInTheDomainIsNoJump() {
        assertEquals(List.of(), jumps("floor(abs(x)/(2x))", -0.7, 0.8));
    }

    @Test
    void aPlaceWhereTwoStepFunctionsJumpIsListedOnce() {
        assertJumps(jumps("floor(x) + ceil(x) + floor(x^2)", 0.5, 1.2), new Jump(1, 1, 3, 4));
    }

    @ParameterizedTest
    @CsvSource({"1000000, 1000002", "-1000000000, -999999998", "1000000000000, 1000000000002"})
    void findsStepsFarFromZero(final double from, final double to) {
        assertEquals(List.of(new Jump(from + 1, from, from + 1, from + 1)), jumps("floor(x)", from, to));
    }

    @Test
    void listsManyStepsQuickly() {
        final List<Jump> jumps = assertTimeoutPreemptively(Duration.ofSeconds(10),
                () -> jumps("floor(x) + x/2", 0.5, 1_999.5));
        assertEquals(IntStream.rangeClosed(1, 1_999).mapToObj(i -> (double) i).toList(),
                jumps.stream().map(Jump::x).toList());
    }

    @ParameterizedTest
    @ValueSource(strings = {"floor(1000x)", "floor(1000000000x)", "floor(1000sin(x))"})
    void refusesMoreStepsThanItLists(final String function) {
        final IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> jumps(function, -3, 3));
        assertTrue(e.getMessage().contains("more than 2000 steps"), e.getMessage());
    }

    @Test
    void leavesOutTheStepsTooCloseTogetherNextToAnAsymptote() {
        final List<Jump> jumps = jumps("floor(1/x)", -1.5, 1.5);
        assertTrue(jumps.size() > 20 && jumps.size() < 500, "jumps: " + jumps.size());
        assertEquals(-1, jumps.get(0).x(), TOLERANCE);
        assertEquals(1, jumps.get(jumps.size() - 1).x(), TOLERANCE);
    }

    @Test
    void refusesAnIntervalThatIsNotOne() {
        assertThrows(IllegalArgumentException.class, () -> jumps("floor(x)", 1, 1));
        assertThrows(IllegalArgumentException.class, () -> jumps("floor(x)", Double.NEGATIVE_INFINITY, 1));
        assertThrows(IllegalArgumentException.class, () -> jumps("floor(x)", 1, Double.NaN));
        assertThrows(NullPointerException.class, () -> Jumps.in(null, 0, 1));
    }

    @Test
    void saysWhichWayTheGraphGoes() {
        assertTrue(new Jump(0, 1, 2, 2).goesUp());
        assertFalse(new Jump(0, 1, 2, 2).goesDown());
        assertTrue(new Jump(0, 2, 2, 1).goesDown());
        assertFalse(new Jump(0, 2, 2, 1).goesUp());
        assertFalse(new Jump(0, 0, 1, 0).goesUp());
        assertFalse(new Jump(0, 0, 1, 0).goesDown());
        assertFalse(new Jump(0, 1, 0, 1).goesDown());
        assertFalse(new Jump(0, 1, Double.NaN, 2).goesUp());
    }

    @Test
    void heightsApartByRoundingOnlyStillGoOneWay() {
        assertTrue(new Jump(0, 1, 2, 2 - 1e-12).goesUp());
        assertTrue(new Jump(0, 2 - 1e-12, 2, 1).goesDown());
    }

    @Test
    void theFloorOfANumberHasNoJumps() {
        final UnivariateFunction floor = new StepFunction(StepFunction.Rounding.DOWN, "f", "x",
                new ConstantFunction("g", 2));
        assertEquals(List.of(), Jumps.in(floor, -3, 3));
    }

    @Test
    void anInnerFunctionThatCannotBeWorkedOutPastAPointJumpsBeforeIt() {
        final UnivariateFunction inner = new StubFunction(x -> {
            if (x > 2.5) {
                throw new ArithmeticException("no value");
            }
            return x;
        }, RealSet.all(), new ConstantFunction("g", 1));
        assertJumps(Jumps.in(new StepFunction(StepFunction.Rounding.DOWN, "f", "x", inner), 0.5, 3.5),
                new Jump(1, 0, 1, 1), new Jump(2, 1, 2, 2));
    }
}
