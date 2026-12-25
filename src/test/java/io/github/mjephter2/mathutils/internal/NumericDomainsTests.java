package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.StubFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleUnaryOperator;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

class NumericDomainsTests {

    /** {@return where the function is defined in [from, to], with the ends rounded to 6 decimals} */
    private static String within(final UnivariateFunction function, final double from, final double to) {
        return NumericDomains.within(function, Range.closed(from, to)).getIntervals().stream()
                .map(piece -> String.format(Locale.ROOT, "%s%.6f, %.6f%s", piece.isIncludeLowerBound() ? "[" : "(",
                        piece.getLowerBound() + 0.0, piece.getUpperBound() + 0.0, piece.isIncludeUpperBound() ? "]" : ")"))
                .collect(Collectors.joining(" "));
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            // the function's own domain, where it is known
            "1/x; [-5.000000, 0.000000) (0.000000, 5.000000]",
            "tan(x); [-5.000000, -4.712389) (-4.712389, -1.570796) (-1.570796, 1.570796) (1.570796, 4.712389) (4.712389, 5.000000]",
            // zeros of a denominator
            "1/arctan(x); [-5.000000, 0.000000) (0.000000, 5.000000]",
            "1/(x + sin(x)); [-5.000000, 0.000000) (0.000000, 5.000000]",
            "e^(1/arctan(x)); [-5.000000, 0.000000) (0.000000, 5.000000]",
            "arctan(1/arctan(x)); [-5.000000, 0.000000) (0.000000, 5.000000]",
            "abs(1/arctan(x)) + x; [-5.000000, 0.000000) (0.000000, 5.000000]",
            "sin(1/arctan(x)); [-5.000000, 0.000000) (0.000000, 5.000000]",
            "floor(1/arctan(x)); [-5.000000, 0.000000) (0.000000, 5.000000]",
            // a zero the denominator touches without changing sign
            "1/(x + 1 - arctan(x) + sin(x) - x - cos(x) - sin(x) + arctan(x)); [-5.000000, 0.000000) (0.000000, 5.000000]",
            "1/(arctan(x) arctan(x - 1)); [-5.000000, 0.000000) (0.000000, 1.000000) (1.000000, 5.000000]",
            // bodies of logarithms and roots, which end the domain without and with the end itself
            "ln(arctan(x)); (0.000000, 5.000000]",
            "sqrt(arctan(x)); [0.000000, 5.000000]",
            "1/sqrt(arctan(x)); (0.000000, 5.000000]",
            "arctan(x)^(1/3); [-5.000000, 5.000000]",
            "ln(-1 - arctan(x)^2); ''",
            // both at once, and an end of the domain of a part
            "sqrt(arctan(x)) ln(x - 1); (1.000000, 5.000000]",
            "1/(sqrt(x) + arctan(x) - 1); [0.000000, 0.392186) (0.392186, 5.000000]",
            // asymptotes where the angle is not a polynomial
            "tan(sqrt(x)); [0.000000, 2.467401) (2.467401, 5.000000]",
            "sec(abs(x)); [-5.000000, -4.712389) (-4.712389, -1.570796) (-1.570796, 1.570796) (1.570796, 4.712389) (4.712389, 5.000000]",
            "cot(abs(x)); [-5.000000, -3.141593) (-3.141593, 0.000000) (0.000000, 3.141593) (3.141593, 5.000000]",
            "csc(sqrt(x)); (0.000000, 5.000000]",
            // a step function that is 0 over a whole step, or only where it jumps
            "1/floor(x); [-5.000000, 0.000000) [1.000000, 5.000000]",
            "1/ceil(x/4); [-5.000000, -4.000000] (0.000000, 5.000000]",
            "sqrt(floor(x)); [0.000000, 5.000000]",
            "ln(ceil(x)); (0.000000, 5.000000]",
            "1/(floor(x/4) - x/4); [-5.000000, -4.000000) (-4.000000, 0.000000) (0.000000, 4.000000) (4.000000, 5.000000]",
            "1/abs(x - floor(x/8) - 2); [-5.000000, 2.000000) (2.000000, 5.000000]"})
    void findsWhereAFunctionIsDefined(final String function, final String expected) {
        assertEquals(expected, within(Functions.parseUnivariate(function), -5, 5));
    }

    @Test
    void functionsThatCannotSayWhereTheyAreDefinedAreTriedInTheMiddle() {
        assertEquals("[-1.000000, 1.000000]", within(unknownDomain(x -> x), -1, 1));
        assertEquals("", within(unknownDomain(x -> Double.NaN), -1, 1));
        assertEquals("", within(unknownDomain(x -> {
            throw new ArithmeticException("no value");
        }), -1, 1));
        // the ends of the window are left out where the function has no value there
        assertEquals("(-1.000000, 1.000000)", within(unknownDomain(x -> 1 / (x * x - 1)), -1, 1));
    }

    private static UnivariateFunction unknownDomain(final DoubleUnaryOperator values) {
        return new StubFunction(values, null, null) {
            @Override
            public RealSet getDomain() {
                throw new UnsupportedOperationException("no domain");
            }
        };
    }

    @Test
    void functionsWithManyGapsAreQuick() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            // the gaps are the zeros kπ of sin(x), as 2 + arctan(x) is above 0
            final List<Range> pieces = NumericDomains.within(Functions.parseUnivariate("1/(sin(x) (2 + arctan(x)))"),
                    Range.closed(-500, 500)).getIntervals();
            assertEquals(2 * (int) (500 / Math.PI) + 2, pieces.size());
        });
    }
}
