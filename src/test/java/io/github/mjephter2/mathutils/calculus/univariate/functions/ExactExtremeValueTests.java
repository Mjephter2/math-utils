package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests that the largest and smallest values of a function are given exactly where they have an
 * exact form, and agree with the numeric values.
 */
class ExactExtremeValueTests {

    private static String text(final Optional<ExactValue> value, final double numeric) {
        // the numeric value of a quotient is sampled, so it may fall a little short
        value.ifPresent(exact -> assertEquals(numeric, exact.doubleValue(), 1e-3 * Math.max(1, Math.abs(numeric))));
        return value.map(Object::toString).orElse("none");
    }

    private static double value(final String text) {
        final int slash = text.indexOf('/');
        return slash < 0 ? Double.parseDouble(text)
                : Double.parseDouble(text.substring(0, slash)) / Double.parseDouble(text.substring(slash + 1));
    }

    private static Range range(final String text) {
        final String[] ends = text.substring(1, text.length() - 1).split(",");
        final double lower = value(ends[0].trim());
        final double upper = value(ends[1].trim());
        final boolean closedLower = text.startsWith("[");
        final boolean closedUpper = text.endsWith("]");
        if (closedLower && closedUpper) {
            return Range.closed(lower, upper);
        } else if (!closedLower && !closedUpper) {
            return Range.open(lower, upper);
        }
        return closedLower ? Range.closedOpen(lower, upper) : Range.openClosed(lower, upper);
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "2 + x - x^2; 9/4; none",
            "3x^2 - 2x; none; -1/3",
            "x^2 - 2; none; -2",
            "sin(x); 1; -1",
            "x^2/(x^2 + 1); 1; 0",
            "x/(x^2 + 1); 1/2; -1/2",
            "sqrt(4 - x^2); 2; 0",
            "e^(x^2 + 1); none; e",
            "e^(1 - x^2); e; 0",
            "abs(x) + 1/3; none; 1/3",
            "1/x; none; none",
            "ln(x); none; none",
            // no range known
            "sin(x)/x; none; none"})
    void extremesOverTheDomainAreExactWherePossible(final String function, final String max, final String min) {
        final UnivariateFunction f = Functions.parseUnivariate(function);
        assertEquals(max, f.exactMaxValue().map(Object::toString).orElse("none"), function);
        assertEquals(min, f.exactMinValue().map(Object::toString).orElse("none"), function);
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            // at a turning point or an end
            "x^3 - 3x; [-2, 2]; 2; -2",
            "x^2; [-1, 3]; 9; 0",
            "x^4 - 4x^2; [-3, 3]; 45; -4",
            "x^3 - 2x; [0, 2]; 4; -4√6/9",
            "x/(x^2 + 1); [0, 5]; 1/2; 0",
            "1/x; [1, 4]; 1; 1/4",
            "(x^2 + 1)/(x - 3); [-2, 2]; 6 - 2√10; -5",
            // roots and powers of e at the ends
            "sqrt(x); [0, 2]; √2; 0",
            "exp(x); [0, 2]; e^2; 1",
            "x * exp(-x); [0, 3]; e^(-1); 0",
            // a bound of the whole range
            "sin(x); [0, 3]; 1; 0",
            // open ends: the value approached
            "x^2; (0, 1); 1; 0",
            "1/x; (1, 4]; 1; 1/4",
            // no exact form here
            "cos(x); [1, 2]; none; none",
            "x^3 - x - 1; [0, 2]; 5; (-9 - 2√3)/9",
            // turning points with no exact form: only an end can be the answer
            "x^4 - 2x^2 + x; [-2, 2]; 10; none",
            // the top of sin's range is not reached on this range
            "sin(x); [1.56, 1.565]; none; none",
            // a hole or a pole in the range
            "(x^2 - 1)/(x - 1); [0, 2]; 3; 1",
            "1/(2x - 1); [0, 1]; none; none",
            // turning points of a quotient whose parts are not polynomials are not known
            "sin(x)/x; [1, 2]; none; none"})
    void extremesOnARangeAreExactWherePossible(final String function, final String interval,
                                               final String max, final String min) {
        final UnivariateFunction f = Functions.parseUnivariate(function);
        final Range r = range(interval);
        assertEquals(max, text(f.exactMaxValue(r), f.getMaxValue(r)), function);
        assertEquals(min, text(f.exactMinValue(r), f.getMinValue(r)), function);
    }

    @Test
    void aRangeOutsideTheDomainGivesNothing() {
        final UnivariateFunction f = Functions.parseUnivariate("sqrt(x)");
        assertEquals(Optional.empty(), f.exactMaxValue(Range.closed(-3, -1)));
        assertEquals(Optional.empty(), f.exactMinValue(Range.closed(-3, -1)));
    }

    @Test
    void anUnboundedRangeGivesItsExactValueOrNothing() {
        final UnivariateFunction f = Functions.parseUnivariate("2 + x - x^2");
        assertEquals("9/4", f.exactMaxValue(Range.atLeast(0)).map(Object::toString).orElse("none"));
        assertEquals(Optional.empty(), f.exactMinValue(Range.atLeast(0)));
    }

    @Test
    void aFunctionWithNoKnownDomainGivesNothing() {
        final UnivariateFunction f = Functions.parseUnivariate("x/sin(x)");
        assertEquals(Optional.empty(), f.exactMaxValue(Range.closed(1, 1.5)));
        assertEquals(Optional.empty(), f.exactMinValue(Range.closed(1, 1.5)));
    }

    @Test
    void aConstantHasItsValueAsItsExtremes() {
        final UnivariateFunction f = Functions.parseUnivariate("5");
        assertEquals("5", f.exactMaxValue(Range.all()).map(Object::toString).orElse("none"));
        assertEquals("5", f.exactMinValue(Range.closed(0, 1)).map(Object::toString).orElse("none"));
        final UnivariateFunction polynomial = PolynomialFunction.constant(5, "p", "x");
        assertEquals("5", polynomial.exactMaxValue(Range.all()).map(Object::toString).orElse("none"));
        assertEquals("5", polynomial.exactMinValue(Range.atMost(2)).map(Object::toString).orElse("none"));
    }

    @Test
    void aRangeIsNeeded() {
        final UnivariateFunction f = Functions.parseUnivariate("x");
        assertThrows(IllegalArgumentException.class, () -> f.exactMaxValue(null));
        assertThrows(IllegalArgumentException.class, () -> f.exactMinValue(null));
    }

    @Test
    void largeFunctionsAreWorkedOutQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(20), () -> {
            final UnivariateFunction power = Functions.parseUnivariate("x^200 - 1");
            final Range r = Range.closed(-1, 1);
            assertEquals("0", text(power.exactMaxValue(r), power.getMaxValue(r)));
            assertEquals("-1", text(power.exactMinValue(r), power.getMinValue(r)));
            assertEquals("-1", power.exactMinValue().map(Object::toString).orElse("none"));
        });
    }
}
