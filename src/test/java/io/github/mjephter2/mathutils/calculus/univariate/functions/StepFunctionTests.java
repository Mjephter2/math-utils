package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.Asymptotes;
import io.github.mjephter2.mathutils.calculus.univariate.Limits;
import io.github.mjephter2.mathutils.calculus.univariate.StubFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.StepFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.StepFunction.Rounding;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.parser.FormulaWriter;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/** The floor and the ceiling of a function. */
class StepFunctionTests {

    private static UnivariateFunction f(final String text) {
        return Functions.parseUnivariate(text);
    }

    private static StepFunction step(final String text) {
        return assertInstanceOf(StepFunction.class, f(text));
    }

    @Nested
    class Values {

        @ParameterizedTest
        @CsvSource({
            "2, 2, 2", "2.7, 2, 3", "2.2, 2, 3", "0, 0, 0", "-0.0, 0, 0", "0.5, 0, 1", "-0.5, -1, 0", "-2, -2, -2",
            "-2.7, -3, -2", "1000000000000.5, 1000000000000, 1000000000001", "1e300, 1e300, 1e300"})
        void roundsDownAndUp(final double x, final double floor, final double ceiling) {
            assertEquals(floor, f("floor(x)").evaluate(x));
            assertEquals(ceiling, f("ceil(x)").evaluate(x));
        }

        @Test
        void hasNoValueWhereTheInnerFunctionHasNone() {
            assertEquals(Double.NaN, f("floor(ln(x))").evaluate(-1));
            assertEquals(Double.NaN, f("ceil(sqrt(x))").evaluate(-1));
        }

        /** x/n worked out in doubles can fall just beside a whole number at a multiple of n. */
        @Test
        void isRightAtEveryMultipleDespiteRounding() {
            for (int n = 1; n <= 200; n++) {
                final UnivariateFunction floor = f("floor(x/" + n + ")");
                final UnivariateFunction ceiling = f("ceil(x/" + n + ")");
                for (int k = -50; k <= 50; k++) {
                    assertEquals(k, floor.evaluate(k * n), k * n + "/" + n);
                    assertEquals(k, ceiling.evaluate(k * n), k * n + "/" + n);
                }
            }
        }

        @Test
        void tellsValuesCloseToAWholeNumberApart() {
            assertEquals(2, f("floor(x)").evaluate(3 - 1e-8));
            assertEquals(4, f("ceil(x)").evaluate(3 + 1e-8));
        }
    }

    @Nested
    class ExactValues {

        @ParameterizedTest
        @CsvSource({
            "floor(x), 7, 2, 3", "ceil(x), 7, 2, 4", "floor(x), -7, 2, -4", "ceil(x), -7, 2, -3",
            "floor(x), 6, 2, 3", "ceil(x), -6, 2, -3", "floor(x/3), 1, 1, 0", "ceil(x/3), 1, 1, 1",
            "floor(sqrt(x)), 2, 1, 1", "ceil(sqrt(x)), 2, 1, 2", "floor(-sqrt(x)), 2, 1, -2", "ceil(exp(x)), 1, 1, 3"})
        void areWholeNumbers(final String text, final long top, final long bottom, final long expected) {
            assertEquals(Optional.of(ExactNumber.of(expected)), f(text).exactValueAt(ExactNumber.fraction(top, bottom)));
        }

        @Test
        void areWorkedOutAtMultiplesOfPi() {
            assertEquals(Optional.of(ExactNumber.of(3)), f("floor(x)").exactValueAt((ExactValue) ExactPower.pi()));
        }

        @Test
        void areLeftOutWhereDoublesCannotTell() {
            // e^50 is far beyond the whole numbers a double can tell apart
            assertEquals(Optional.empty(), f("floor(exp(x))").exactValueAt(ExactNumber.of(50)));
            // e^(-30) is above 0 by less than the noise allowed for
            assertEquals(Optional.empty(), f("ceil(exp(x))").exactValueAt(ExactNumber.of(-30)));
            assertEquals(Optional.empty(), f("floor(ln(x))").exactValueAt(ExactNumber.of(-1)));
        }

        @Test
        void needAnX() {
            assertThrows(IllegalArgumentException.class, () -> f("floor(x)").exactValueAt((ExactNumber) null));
            assertThrows(IllegalArgumentException.class, () -> f("floor(x)").exactValueAt((ExactValue) null));
        }
    }

    @Nested
    class DomainAndRange {

        @Test
        void domainIsThatOfTheInnerFunction() {
            assertEquals(RealSet.all(), f("floor(x)").getDomain());
            assertEquals(RealSet.of(Range.greaterThan(0)), f("ceil(ln(x))").getDomain());
            assertEquals(RealSet.of(Range.closedOpen(0, Math.PI / 2), Range.openClosed(Math.PI / 2, 3)),
                    f("floor(tan(x))").getDomain(Range.closed(0, 3)));
        }

        @Test
        void exactDomainBoundsAreThoseOfTheInnerFunction() {
            assertEquals("√2", f("floor(sqrt(x^2 - 2))").exactDomainValues().get(Math.sqrt(2)).toString());
            final Map<Double, ExactValue> exact = f("floor(tan(x))").exactDomainValues(Range.closed(0, 3));
            assertEquals("π/2", exact.get(Math.PI / 2).toString());
        }

        /** An end of the inner range that is left out, as 0 is for 1/(x^2 + 1), does not give its own whole number. */
        @ParameterizedTest
        @CsvSource({
            "floor(3sin(x)), -3, 3", "ceil(3sin(x)), -3, 3", "floor(1/(x^2 + 1)), 0, 1", "ceil(1/(x^2 + 1)), 1, 1",
            "floor(-1/(x^2 + 1)), -1, -1", "ceil(-1/(x^2 + 1)), -1, 0", "floor(arctan(x)), -2, 1", "ceil(arctan(x)), -1, 2"})
        void rangeListsEachWholeNumber(final String text, final int lowest, final int highest) {
            final double[] values = new double[highest - lowest + 1];
            for (int i = 0; i < values.length; i++) {
                values[i] = lowest + i;
            }
            final UnivariateFunction function = f(text);
            assertEquals(RealSet.ofValues(values), function.getRange());
            assertEquals(lowest, function.getMinValue());
            assertEquals(highest, function.getMaxValue());
        }

        @ParameterizedTest
        @CsvSource({"floor(x), -Infinity, Infinity", "floor(x^2), 0, Infinity", "ceil(2^x), 1, Infinity",
            "ceil(-x^2), -Infinity, 0"})
        void rangeOfInfinitelyManyValuesIsNotListed(final String text, final double lowest, final double highest) {
            assertThrows(UnsupportedOperationException.class, f(text)::getRange);
            assertEquals(lowest, f(text).getMinValue());
            assertEquals(highest, f(text).getMaxValue());
        }

        @Test
        void rangeListsAtMostAThousandValues() {
            assertEquals(StepFunction.MAX_VALUES, f("floor(499.5sin(x) + 0.5)").getRange().getIntervals().size());
            assertThrows(UnsupportedOperationException.class, f("floor(1000sin(x))")::getRange);
        }

        @Test
        void aFunctionWithNoValuesHasNoHighestOrLowest() {
            final StepFunction nowhere = new StepFunction(Rounding.DOWN, "f", "x",
                    new StubFunction(x -> Double.NaN, RealSet.empty(), null) {
                        @Override public RealSet getRange() { return RealSet.empty(); }
                    });
            assertEquals(RealSet.empty(), nowhere.getRange());
            assertEquals(Double.NaN, nowhere.getMaxValue());
            assertEquals(Double.NaN, nowhere.getMinValue());
        }

        @Test
        void highestAndLowestOverARangeAreFound() {
            assertEquals(4, f("floor(x)").getMaxValue(Range.closed(-1.5, 4.2)));
            assertEquals(-2, f("floor(x)").getMinValue(Range.closed(-1.5, 4.2)));
        }
    }

    @Nested
    class Calculus {

        @ParameterizedTest
        @ValueSource(strings = {"floor(x)", "ceil(x^2)", "floor(sin(x))"})
        void derivativeIsZero(final String text) {
            assertEquals("0", FormulaWriter.text(f(text).derivative()));
        }

        @ParameterizedTest
        @CsvSource({"x*floor(x), 2.5", "x - floor(x), 2.5", "sin(x) + ceil(x/2), 1.3", "x^2*ceil(x), -0.4", "floor(x)/x, 2.5"})
        void derivativeOfACombinationIsItsSlopeBetweenJumps(final String text, final double x) {
            final UnivariateFunction function = f(text);
            assertEquals((function.evaluate(x + 1e-6) - function.evaluate(x - 1e-6)) / 2e-6,
                    function.derivative().evaluate(x), 1e-6);
        }

        @ParameterizedTest
        @CsvSource(delimiter = ';', value = {
            "floor(x); x*floor(x) - floor(x)^2/2 - floor(x)/2",
            "ceil(x); x*ceil(x) - ceil(x)^2/2 + ceil(x)/2"})
        void integralIsWritten(final String text, final String expected) {
            assertEquals(expected, FormulaWriter.text(f(text).integral()));
        }

        /** Adds up the rectangles under the steps and compares with the antiderivative, across many jumps. */
        @ParameterizedTest
        @ValueSource(strings = {"floor(x)", "ceil(x)", "floor(2x + 1)", "ceil(1 - 3x)", "floor(x/4 - 7)", "ceil(-x/2)"})
        void integralHoldsAcrossJumps(final String text) {
            final UnivariateFunction function = f(text);
            final UnivariateFunction antiderivative = function.integral();
            // every jump of these is at a multiple of 1/6, so each slice is flat
            double area = 0;
            for (int i = -60; i < 60; i++) {
                area += function.evaluate((i + 0.5) / 6) / 6;
                assertEquals(area, antiderivative.evaluate((i + 1) / 6.0) - antiderivative.evaluate(-10), 1e-9,
                        "up to " + (i + 1) / 6.0);
            }
        }

        @Test
        void integralOfAConstantIsLinear() {
            final UnivariateFunction constant = new StepFunction(Rounding.UP, "f", "x", new ConstantFunction("c", 2.5));
            assertEquals("3*x", FormulaWriter.text(constant.integral()));
        }

        @Test
        void integralIsExactBetweenExactBounds() {
            // 1 + 2 + 3
            assertEquals(Optional.of(ExactNumber.of(6)), f("floor(x)").exactIntegral(ExactNumber.ONE, ExactNumber.of(4)));
            // the triangle under one tooth of the saw, five times
            assertEquals(Optional.of(ExactNumber.fraction(5, 2)),
                    f("x - floor(x)").exactIntegral(ExactNumber.ZERO, ExactNumber.of(5)));
        }

        @Test
        void integralOfOtherInnerFunctionsIsOnlyNumeric() {
            final UnivariateFunction function = f("floor(x^2)");
            assertThrows(UnsupportedOperationException.class, function::integral);
            // 0 up to 1, 1 up to √2, 2 up to √3 and 3 up to 2
            assertEquals(5 - Math.sqrt(2) - Math.sqrt(3), function.integral(0, 2), 1e-8);
        }
    }

    @Nested
    class LimitsAndRangesOfCombinations {

        @ParameterizedTest
        @CsvSource({"floor(x), 2, 1, 2", "ceil(x), 2, 2, 3", "x - floor(x), 3, 1, 0", "floor(x)/x, 1, 0, 1",
            "floor(x)*sqrt(x), 4, 6, 8", "floor(1/x), 0, -Infinity, Infinity", "x*floor(1/x), 0, 1, 1"})
        void oneSidedLimitsDifferAtAJump(final String text, final double point, final double left, final double right) {
            assertEquals(left, Limits.left(f(text), point), 1e-8);
            assertEquals(right, Limits.right(f(text), point), 1e-8);
        }

        @ParameterizedTest
        @CsvSource({"floor(x), -Infinity, Infinity", "floor(x)/x, 1, 1", "floor(1/x), -1, 0", "ceil(1/x), 0, 1"})
        void limitsAtInfinityAreFound(final String text, final double left, final double right) {
            assertEquals(left, Limits.atInfinity(f(text), Asymptotes.End.LEFT), 1e-8);
            assertEquals(right, Limits.atInfinity(f(text), Asymptotes.End.RIGHT), 1e-8);
        }

        /** These take the same value at every whole number, or at every 2^n, but go on changing between them. */
        @ParameterizedTest
        @ValueSource(strings = {"x - floor(x)", "ceil(x) - x", "abs(x - floor(x) - 1/2)", "floor(sin(x))", "x*(x - floor(x))",
            "x*(floor(x) - x + 1/2)"})
        void functionsThatKeepStepping(final String text) {
            assertThrows(ArithmeticException.class, () -> Limits.atInfinity(f(text), Asymptotes.End.RIGHT));
            assertEquals(OptionalDouble.empty(), Asymptotes.horizontalAt(f(text), Asymptotes.End.LEFT));
        }

        @Test
        void aSawtoothSpeedingUpHasNoLimit() {
            assertThrows(ArithmeticException.class, () -> Limits.right(f("1/x - floor(1/x)"), 0));
        }

        @ParameterizedTest
        @ValueSource(strings = {"x - floor(x)", "x*exp(floor(x))", "abs(x - floor(x) - 1/2)", "x*floor(x)", "floor(x)/x"})
        void rangeOfAFunctionThatJumpsIsNotWorkedOut(final String text) {
            assertThrows(UnsupportedOperationException.class, f(text)::getRange);
        }
    }

    @Nested
    class Forms {

        @Test
        void areWrittenWithBrackets() {
            assertEquals("f(x) = ⌊x²⌋", f("floor(x^2)").toString());
            assertEquals("f(x) = ⌈x²⌉", f("ceil(x^2)").toString());
            assertEquals("g(x) = ⌊x²⌋", f("floor(x^2)").withName("g").toString());
        }

        @Test
        void keepTheirParts() {
            final StepFunction floor = step("floor(x^2)");
            assertEquals(Rounding.DOWN, floor.getRounding());
            assertEquals(Rounding.UP, step("ceil(x)").getRounding());
            assertEquals(f("x^2"), floor.getInnerFunction());
            assertEquals("f", floor.getFuncName());
            assertEquals("x", floor.getVarName());
            assertEquals(FunctionType.STEP, floor.getFuncType());
            assertThrows(NullPointerException.class, () -> new StepFunction(null, "f", "x", f("x")));
            assertThrows(NullPointerException.class, () -> new StepFunction(Rounding.UP, "f", "x", null));
        }

        @Test
        void simplifyRoundsAConstant() {
            final UnivariateFunction constant = new ConstantFunction("c", 2.5);
            assertEquals(new ConstantFunction("f", 2), new StepFunction(Rounding.DOWN, "f", "x", constant).simplify());
            assertEquals(new ConstantFunction("f", 3), new StepFunction(Rounding.UP, "f", "x", constant).simplify());
            assertEquals(f("floor(x)"), f("floor(x)").simplify());
        }

        @Test
        void areEqualWhenAllPartsAre() {
            assertEquals(f("floor(x)"), f("floor(x)"));
            assertEquals(f("floor(x)").hashCode(), f("floor(x)").hashCode());
            assertNotEquals(f("floor(x)"), f("ceil(x)"));
            assertNotEquals(f("floor(x)"), f("floor(2x)"));
            assertNotEquals(f("floor(x)"), f("floor(t)"));
            assertNotEquals(f("floor(x)"), new StepFunction(Rounding.DOWN, "f", "t", f("x")));
            assertNotEquals(f("floor(x)"), f("x"));
        }
    }

    /** A thousand steps inside one another, worked out ten thousand times. */
    @Test
    void largeInputsAreFast() {
        UnivariateFunction nested = f("x/2");
        for (int i = 0; i < 1_000; i++) {
            nested = new StepFunction(i % 2 == 0 ? Rounding.DOWN : Rounding.UP, "f", "x", nested);
        }
        final UnivariateFunction function = nested;
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            for (int x = 0; x < 10_000; x++) {
                assertEquals(x / 2, function.evaluate(x));
            }
        });
    }
}
