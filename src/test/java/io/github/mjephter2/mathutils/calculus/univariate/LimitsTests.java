package io.github.mjephter2.mathutils.calculus.univariate;

import io.github.mjephter2.mathutils.calculus.univariate.Asymptotes.End;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

class LimitsTests {

    private static final double TOLERANCE = 1e-9;

    private static double left(final String function, final double point) {
        return Limits.left(Functions.parseUnivariate(function), point);
    }

    private static double right(final String function, final double point) {
        return Limits.right(Functions.parseUnivariate(function), point);
    }

    private static double atInfinity(final String function, final End end) {
        return Limits.atInfinity(Functions.parseUnivariate(function), end);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "x^2 + 1|2|5|5",
        "(x^2 - 1)/(x - 1)|1|2|2",
        "sin(x)/x|0|1|1",
        "abs(x)/x|0|-1|1",
        "1/x|0|-Infinity|Infinity",
        "1/x^2|0|Infinity|Infinity",
        "-1/(x - 3)|3|Infinity|-Infinity",
        "tan(x)|1.5707963267948966|Infinity|-Infinity",
    })
    void findsTheLimitFromEachSide(final String function, final double point, final double fromLeft,
            final double fromRight) {
        assertEquals(fromLeft, left(function, point), TOLERANCE);
        assertEquals(fromRight, right(function, point), TOLERANCE);
    }

    @Test
    void findsTheLimitFromTheOnlySideWhereTheFunctionIsDefined() {
        assertEquals(0.0, right("sqrt(x)", 0));
        assertThrows(ArithmeticException.class, () -> left("sqrt(x)", 0));
        assertEquals(Double.NEGATIVE_INFINITY, right("ln(x)", 0));
        assertThrows(ArithmeticException.class, () -> left("ln(x)", 0));
    }

    @Test
    void findsTheLimitOfAJumpFromTheSideTheValueAtThePointIsNotOn() {
        final UnivariateFunction step = new StubFunction(x -> x < 0 ? -1 : 1, RealSet.all(), null);
        assertEquals(-1, Limits.left(step, 0), TOLERANCE);
        assertEquals(1, Limits.right(step, 0), TOLERANCE);
    }

    @Test
    void findsNoLimitWhereTheValuesSwing() {
        assertThrows(ArithmeticException.class, () -> right("sin(1/x)", 0));
        assertThrows(ArithmeticException.class, () -> left("sin(1/x)", 0));
    }

    @Test
    void readsALimitOfZeroWithoutRoundingError() {
        assertEquals(0.0, right("x sin(1/x)", 0));
        assertEquals(0.0, left("x^3", 0));
    }

    @Test
    void findsNoLimitWhereTheFunctionThrowsInsteadOfGivingAValue() {
        final UnivariateFunction function = new StubFunction(x -> {
            if (x < 0) {
                throw new IllegalArgumentException("not defined");
            }
            return x + 1;
        }, RealSet.all(), null);
        assertThrows(ArithmeticException.class, () -> Limits.left(function, 0));
        assertEquals(1, Limits.right(function, 0), TOLERANCE);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "(2x + 1)/(x - 3)|2|2",
        "1/x|0|0",
        "e^x|0|Infinity",
        "x^3|-Infinity|Infinity",
        "x^2 + 1|Infinity|Infinity",
        "arctan(x)|-1.5707963267948966|1.5707963267948966",
        "(3x + 2)/(x^2 + 1)|0|0",
    })
    void findsTheLimitAtEachEnd(final String function, final double atMinusInfinity, final double atPlusInfinity) {
        assertEquals(atMinusInfinity, atInfinity(function, End.LEFT), TOLERANCE);
        assertEquals(atPlusInfinity, atInfinity(function, End.RIGHT), TOLERANCE);
    }

    @Test
    void findsNoLimitAtAnEndTheDomainDoesNotReach() {
        assertEquals(Double.POSITIVE_INFINITY, atInfinity("ln(x)", End.RIGHT));
        assertThrows(ArithmeticException.class, () -> atInfinity("ln(x)", End.LEFT));
        assertThrows(ArithmeticException.class, () -> atInfinity("sqrt(-x)", End.RIGHT));
        final UnivariateFunction empty = new StubFunction(x -> Double.NaN, RealSet.empty(), null);
        assertThrows(ArithmeticException.class, () -> Limits.atInfinity(empty, End.RIGHT));
    }

    @Test
    void findsNoLimitAtAnEndWhereTheValuesSwing() {
        assertThrows(ArithmeticException.class, () -> atInfinity("sin(x)", End.RIGHT));
        assertThrows(ArithmeticException.class, () -> atInfinity("x sin(x)", End.LEFT));
    }

    @Test
    void readsValuesPastTheLargestDoubleAtAnEndAsThatInfinity() {
        assertEquals(Double.NEGATIVE_INFINITY, atInfinity("-e^x", End.RIGHT));
        assertEquals(Double.POSITIVE_INFINITY, atInfinity("e^(-x)", End.LEFT));
    }

    @Test
    void findsTheLimitOfASumOfPowersOfEWhoseFarValuesAreInfinityMinusInfinity() {
        assertEquals(Double.POSITIVE_INFINITY, atInfinity("e^(2x) - 2e^x", End.RIGHT));
        assertEquals(0.0, atInfinity("e^(2x) - 2e^x", End.LEFT));
        assertEquals(Double.NEGATIVE_INFINITY, atInfinity("e^x - e^(2x)", End.RIGHT));
        assertEquals(Double.POSITIVE_INFINITY, atInfinity("x e^x - e^x", End.RIGHT));
    }

    @Test
    void findsNoLimitAtAnEndWhereFarValuesAreNotAllTheSameInfinity() {
        final UnivariateFunction flipping = new StubFunction(
                x -> x < 1e5 ? Double.POSITIVE_INFINITY : Double.NEGATIVE_INFINITY, RealSet.all(), null);
        assertThrows(ArithmeticException.class, () -> Limits.atInfinity(flipping, End.RIGHT));
        final UnivariateFunction throwingFarOut = new StubFunction(x -> {
            if (x < -500) {
                throw new IllegalStateException("too far");
            }
            return Math.sin(x);
        }, RealSet.all(), null);
        assertThrows(ArithmeticException.class, () -> Limits.atInfinity(throwingFarOut, End.LEFT));
    }

    @Test
    void triesEveryRealNumberAtAnEndWhenTheDomainCannotBeWorkedOut() {
        final UnivariateFunction function = new StubFunction(x -> 1 / (x * x + 1) + 4, null, null) {
            @Override
            public RealSet getDomain() {
                throw new UnsupportedOperationException("no domain");
            }
        };
        assertEquals(4, Limits.atInfinity(function, End.LEFT), TOLERANCE);
    }

    @Test
    void findsTheLimitsOfALongPolynomialQuickly() {
        final UnivariateFunction polynomial = Functions.parseUnivariate(IntStream.rangeClosed(0, 300)
                .mapToObj(k -> "x^" + k).collect(Collectors.joining(" + ")));
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            assertEquals(1, Limits.left(polynomial, 0), TOLERANCE);
            assertEquals(1, Limits.right(polynomial, 0), TOLERANCE);
            assertEquals(Double.POSITIVE_INFINITY, Limits.atInfinity(polynomial, End.RIGHT));
        });
    }

    @Test
    void findsALimitOfZeroThatALogarithmApproachesSlowly() {
        assertEquals(0.0, right("1/ln(x)", 0));
        assertEquals(0.0, atInfinity("1/ln(x)", End.RIGHT));
        assertEquals(0.0, right("1/ln(x)^2", 0));
        assertEquals(0.0, atInfinity("(1 + 1/x)/ln(x)", End.RIGHT));
        assertEquals(Double.NEGATIVE_INFINITY, left("1/ln(x)", 1));
        assertEquals(Double.POSITIVE_INFINITY, right("1/ln(x)", 1));
    }

    @Test
    void findsNoLimitOfAQuotientWhosePartsDoNotGiveOne() {
        // the numerator has no limit
        assertThrows(ArithmeticException.class, () -> right("sin(1/x)/x", 0));
        // the denominator does not grow without bound
        assertThrows(ArithmeticException.class, () -> right("x sin(1/x)/x", 0));
        // the numerator grows without bound too
        assertThrows(ArithmeticException.class, () -> right("(2/x + sin(1/x)/x)/(1/x)", 0));
        // the denominator has no limit
        assertThrows(ArithmeticException.class, () -> atInfinity("x/(x sin(x))", End.RIGHT));
    }

    @Test
    void findsZeroOverZeroLimitsFromTheSlopesOfTheParts() {
        // x/√x is √x, whose limit at 0 is 0 exactly
        assertEquals(0.0, right("x/sqrt(x)", 0));
        assertEquals(1.0, right("sin(x)/x", 0), TOLERANCE);
        assertEquals(1.0, left("sin(x)/x", 0), TOLERANCE);
        // two steps: (1 - cos x)/x² → sin(x)/(2x) → cos(x)/2
        assertEquals(0.5, right("(1 - cos(x))/x^2", 0), TOLERANCE);
        // four steps, more than are taken: the numeric limit of what is left gives 1/24
        assertEquals(1.0 / 24, right("(e^x - 1 - x - x^2/2 - x^3/6)/x^4", 0), 1e-6);
        // a numerator going to 0 over a denominator that does not
        assertEquals(0.0, right("x/(x + 1)", 0));
    }

    @Test
    void findsNoLimitAtAnEndForQuotientsWhosePartsDoNotGiveOne() {
        // the denominator does not grow without bound
        assertThrows(ArithmeticException.class, () -> atInfinity("sin(x)/(1 + 1/x)", End.RIGHT));
        // the numerator grows without bound too
        assertThrows(ArithmeticException.class, () -> atInfinity("(2x^2 + x^2 sin(x))/(x^2 + 1)", End.RIGHT));
    }

    @Test
    void refusesInputsThatAreNotValid() {
        final UnivariateFunction function = Functions.parseUnivariate("1/x");
        assertThrows(IllegalArgumentException.class, () -> Limits.left(function, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> Limits.right(function, Double.POSITIVE_INFINITY));
        assertThrows(NullPointerException.class, () -> Limits.left(null, 0));
        assertThrows(NullPointerException.class, () -> Limits.right(null, 0));
        assertThrows(NullPointerException.class, () -> Limits.atInfinity(null, End.LEFT));
        assertThrows(NullPointerException.class, () -> Limits.atInfinity(function, null));
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x^(1/3) ln(x)", "x^(1/5) ln(x)", "2x^(1/3) ln(x) ln(x)", "x^(1/100) ln(x)", "x^2 ln(x)",
            "x^(2/3) x^(1/3) ln(x)", "3x", "x^(1/3)", "-x^(1/4) log(x)"})
    void powersOfXTimesLogarithmsHaveTheLimit0AtZeroFromTheRight(final String function) {
        assertEquals(0.0, right(function, 0));
    }

    @Test
    void otherProductsAtZeroAreLeftToTheOtherRules() {
        // the power of x is not above 0, or a factor is not a power or logarithm of x
        assertEquals(Double.NEGATIVE_INFINITY, right("x^(-1/3) ln(x)", 0));
        assertEquals(Double.NEGATIVE_INFINITY, right("ln(x)", 0));
        assertEquals(0.0, right("x sin(x)", 0), TOLERANCE);
        assertEquals(0.0, right("(x + 1)^(1/3) x ln(x + 1)", 0), TOLERANCE);
        assertEquals(0.0, right("x^(1/3) ln(2x)", 0), TOLERANCE);
        assertEquals(1.0, right("(1/x) x", 0), TOLERANCE);
        assertEquals(Math.cbrt(-2), left("x^(1/3) - x^(1/3) + (x - 2)^(1/3)", 0), TOLERANCE);
        // at other points and from the left the product is worked out as before
        assertEquals(Math.cbrt(8) * Math.log(8), right("x^(1/3) ln(x)", 8), TOLERANCE);
        assertEquals(0.0, left("x^(1/3)", 0));
        assertEquals(0.0, left("-2x^(2/3) x", 0));
        assertThrows(ArithmeticException.class, () -> left("x^(1/4)", 0));
        assertThrows(ArithmeticException.class, () -> left("x^(1/3) ln(-x) ln(x)", 0));
        assertThrows(ArithmeticException.class, () -> left("x^(1/3) ln(x)", 0));
        // roots and logarithms of other bodies
        assertEquals(0.0, right("sin(x)^(1/3) ln(x)", 0));
        assertEquals(0.0, right("x ln(sin(x))", 0), TOLERANCE);
        assertEquals(0.0, right("x ln(x^2)", 0), TOLERANCE);
        assertEquals(0.0, right("x ln(x + x^2)", 0), TOLERANCE);
        assertEquals(0.0, right("x (x + x^2)^(1/3)", 0), TOLERANCE);
        assertEquals(0.0, right("x^2 (-x)^(1/3)", 0), TOLERANCE);
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "ln(x)/sqrt(x)",
        "ln(x)/x^(1/3)",
        "ln(x)^3/sqrt(x)",
        "ln(x)^2/(x ln(x)^3)",
        "ln(5x^2)/x",
        "3/(x^2 sqrt(x))",
    })
    void givesExactlyZeroAtInfinityWhenTheDenominatorOutgrowsTheNumerator(final String function) {
        assertEquals(0.0, atInfinity(function, End.RIGHT));
        assertEquals(0.0, Asymptotes.horizontalAt(Functions.parseUnivariate(function), End.RIGHT).orElseThrow());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        // these settle as slowly as a root of x
        "1/(sqrt(x) - 1); 0", "1/sqrt(x) + 1; 1", "(sqrt(x) + 1)/(sqrt(x) - 1); 1", "1/x^(1/3) + 2; 2",
        "e^(1/sqrt(x)); 1", "2^(1/x^(1/4)); 1", "1000000/(sqrt(x) + 1); 0", "sqrt(x + sqrt(x)) - sqrt(x); 0.5",
        // and these as slowly as a logarithm
        "1/ln(x) + 1; 1", "3 - 2/ln(x); 3", "(1/ln(x)) (1/ln(x) + 5); 0", "e^x + 1/ln(x); Infinity"})
    void findsLimitsThatSettleSlowlyExactly(final String function, final double expected) {
        assertEquals(expected, atInfinity(function, End.RIGHT));
    }

    @Test
    void givesTheLimitOfAnArctangentOfARootAccurately() {
        assertEquals(Math.PI / 2, atInfinity("arctan(sqrt(x))", End.RIGHT), TOLERANCE);
    }

    @Test
    void aPartWithoutALimitLeavesASumOrProductThatDoesNotSettleWithoutOne() {
        for (final String text : new String[] {"sin(x) + 1/ln(x)", "ln(x) - ln(x + 1) + 1/ln(x)", "cos(x) (1/ln(x) + 1)"}) {
            assertThrows(ArithmeticException.class, () -> atInfinity(text, End.RIGHT), text);
        }
    }

    @Test
    void comparesOnlyQuotientsOfPowersAndLogarithms() {
        // same growth, a log body that is not a positive power of x, and factors that are not powers or logs
        assertEquals(2.0, atInfinity("(2x)/x", End.RIGHT), TOLERANCE);
        assertEquals(Double.POSITIVE_INFINITY, atInfinity("x/ln(x)", End.RIGHT));
        assertEquals(Double.POSITIVE_INFINITY, atInfinity("x^2/(x ln(x))", End.RIGHT));
        assertEquals(0.0, atInfinity("ln(x + 1)/x", End.RIGHT), 1e-6);
        assertEquals(0.0, atInfinity("(x e^(-x))/x", End.RIGHT), 1e-6);
        assertEquals(0.0, atInfinity("(sin(x) x)/x^3", End.RIGHT), 1e-6);
        assertEquals(1.0, atInfinity("ln(x)/ln(x)", End.RIGHT), TOLERANCE);
        assertEquals(0.0, atInfinity("ln(sqrt(x))/x", End.RIGHT), 1e-6);
        // ln of a constant body is a number, not a logarithm of x
        final UnivariateFunction lnOfTwo = new NaturalLogFunction("f", "x", PolynomialFunction.constant(2, "c", "x"));
        assertEquals(Math.log(2), Limits.atInfinity(
                new RationalFunction(lnOfTwo, PolynomialFunction.constant(1, "c", "x"), "f", "x"), End.RIGHT), TOLERANCE);
    }
}
