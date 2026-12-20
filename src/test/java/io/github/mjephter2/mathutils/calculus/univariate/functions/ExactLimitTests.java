package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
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
 * Tests that a limit at an exact point is worked out exactly where it exists and has an exact
 * form, and agrees with the numeric limit.
 */
class ExactLimitTests {

    private static ExactNumber number(final String text) {
        final int slash = text.indexOf('/');
        return slash < 0 ? ExactNumber.of(Long.parseLong(text))
                : ExactNumber.fraction(Long.parseLong(text.substring(0, slash)), Long.parseLong(text.substring(slash + 1)));
    }

    private static String limit(final String function, final String point) {
        final UnivariateFunction f = Functions.parseUnivariate(function);
        final Optional<ExactValue> value = f.exactLimit(number(point));
        value.ifPresent(exact -> assertEquals(f.limit(number(point).doubleValue()), exact.doubleValue(),
                1e-6 * Math.max(1, Math.abs(exact.doubleValue())), function));
        return value.map(Object::toString).orElse("none");
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            // the function's value where it is continuous
            "x^2; 3; 9",
            "x^2 + 1/3; 1/2; 7/12",
            "sqrt(x); 2; √2",
            "exp(x); 2; e^2",
            "abs(x - 5); 1; 4",
            "7; 4; 7",
            "1/(x + 1); 1; 1/2",
            // holes: the top and the bottom are both 0 at the point
            "(x^2 - 1)/(x - 1); 1; 2",
            "(x^3 - 8)/(x - 2); 2; 12",
            "sin(x)/x; 0; 1",
            "(exp(x) - 1)/x; 0; 1",
            "(1 - cos(x))/x^2; 0; 1/2",
            "(sqrt(x) - 1)/(x - 1); 1; 1/2",
            "ln(x)/(x - 1); 1; 1",
            "(x^3 - 3x + 2)/(x^2 - 2x + 1); 1; 3",
            "(x^4 - 1)/(x^2 - 1); -1; 2",
            // no limit, or an infinite one
            "1/x; 0; none",
            "1/x^2; 0; none",
            "abs(x)/x; 0; none",
            "(x + 1)/(x - 1)^2; 1; none",
            // the value has no exact form here
            "ln(x); 2; ln(2)",
            "cos(x); 1; none",
            "sin(2x)/sin(x); 1; none",
            // a decimal coefficient (√2 read as 1.4142...)
            "(x^2 - 2)/(x - sqrt(2)); 0; none"})
    void limitsAreExactWherePossible(final String function, final String point, final String expected) {
        assertEquals(expected, limit(function, point));
    }

    @Test
    void aJumpHasNoLimit() {
        final UnivariateFunction step = Functions.parseUnivariate("abs(x)/x");
        assertEquals(Optional.empty(), step.exactLimit(ExactNumber.ZERO));
        // away from the jump the limit is the value
        assertEquals("-1", step.exactLimit(ExactNumber.of(-3)).map(Object::toString).orElse("none"));
    }

    @Test
    void aHoleNeedingTooManyDerivativesGivesNothing() {
        // the top and the bottom stay 0 at 0 through their first eleven derivatives
        assertEquals("none", limit("(x^12 + x^13)/x^12", "0"));
        // a few derivatives are enough here
        assertEquals("1", limit("(x^3 + x^4)/x^3", "0"));
    }

    @Test
    void anExactPointIsNeeded() {
        assertThrows(IllegalArgumentException.class, () -> Functions.parseUnivariate("x").exactLimit(null));
        assertThrows(IllegalArgumentException.class, () -> Functions.parseUnivariate("sin(x)/x").exactLimit(null));
    }

    @Test
    void largeLimitsAreWorkedOutQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            // (x^200 - 1)/(x - 1) at 1 is 200
            assertEquals("200", limit("(x^200 - 1)/(x - 1)", "1"));
            // the sum of x^k for k = 1 to 100 at 1/2 is 1 - 1/2^100
            final StringBuilder sum = new StringBuilder("x");
            for (int k = 2; k <= 100; k++) {
                sum.append(" + x^").append(k);
            }
            ExactNumber expected = ExactNumber.ZERO;
            ExactNumber power = ExactNumber.ONE;
            for (int k = 1; k <= 100; k++) {
                power = power.multiply(ExactNumber.fraction(1, 2));
                expected = expected.add(power);
            }
            assertEquals(expected.toString(), limit(sum.toString(), "1/2"));
        });
    }

}
