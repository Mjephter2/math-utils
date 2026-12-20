package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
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
 * Tests that trigonometric functions are worked out exactly at multiples of π, and that definite
 * integrals with such bounds are exact.
 */
class ExactPiValuesTests {

    /** {@return p/q times π, or 0 when p is 0} */
    private static ExactValue piTimes(final long p, final long q) {
        return p == 0 ? ExactNumber.ZERO : ExactPower.pi().multiply(ExactNumber.fraction(p, q));
    }

    private static String valueAt(final String function, final ExactValue x) {
        final UnivariateFunction parsed = Functions.parseUnivariate(function);
        final Optional<ExactValue> value = parsed.exactValueAt(x);
        value.ifPresent(exact -> assertEquals(parsed.evaluate(x.doubleValue()), exact.doubleValue(), 1e-9));
        return value.map(Object::toString).orElse("none");
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "sin(x); 1; 6; 1/2",
            "sin(x); 1; 4; √2/2",
            "sin(x); 1; 3; √3/2",
            "sin(x); 1; 2; 1",
            "sin(x); 5; 6; 1/2",
            "sin(x); 7; 6; -1/2",
            "sin(x); 5; 3; -√3/2",
            "sin(x); -1; 6; -1/2",
            "sin(x); -7; 4; √2/2",
            "sin(x); 13; 6; 1/2",
            "sin(x); 2; 1; 0",
            "cos(x); 1; 3; 1/2",
            "cos(x); 3; 4; -√2/2",
            "cos(x); 1; 1; -1",
            "tan(x); 1; 4; 1",
            "tan(x); 1; 3; √3",
            "tan(x); 5; 6; -√3/3",
            "tan(x); 1; 2; none",
            "sec(x); 1; 4; √2",
            "sec(x); 1; 2; none",
            "csc(x); 1; 6; 2",
            "csc(x); 1; 1; none",
            "cot(x); 1; 3; √3/3",
            "cot(x); 1; 2; 0",
            "cot(x); 0; 1; none",
            "sin(x); 1; 5; none",
            "sin(x); 1; 12; none",
            // the angle as the inner function gives it
            "sin(2x); 1; 12; 1/2",
            "cos(x/2); 2; 3; 1/2",
            "sin(x + 1); 1; 6; none",
            "sin(x^2); 1; 2; none",
            "2 sin(x) + 1; 1; 6; 2",
            "x sin(x); 1; 2; π/2"})
    void trigonometricFunctionsAreExactAtMultiplesOfPi(final String function, final long p, final long q,
                                                      final String expected) {
        assertEquals(expected, valueAt(function, piTimes(p, q)));
    }

    @Test
    void anglesThatAreNotMultiplesOfPiHaveNoExactValue() {
        assertEquals("none", valueAt("sin(x)", ExactPower.exp(ExactNumber.ONE)));
        assertEquals("none", valueAt("sin(x)", ExactPower.pi().add(ExactNumber.ONE)));
        assertEquals("none", valueAt("sin(x)", ExactPower.piPower(ExactNumber.of(2))));
        assertEquals("none", valueAt("sin(x)", ExactNumber.ONE));
        assertEquals("none", valueAt("sin(sqrt(x))", ExactNumber.of(2)));
        assertEquals("0", valueAt("sin(x)", ExactNumber.ZERO));
        assertEquals("1", valueAt("cos(x)", ExactNumber.ZERO));
        assertThrows(IllegalArgumentException.class, () -> Functions.parseUnivariate("sin(x)").exactValueAt((ExactValue) null));
    }

    @Test
    void piMultiplesAreRecognized() {
        assertEquals(Optional.of(ExactNumber.fraction(3, 2)), ((ExactPower) piTimes(3, 2)).piMultiple());
        assertEquals(Optional.empty(), ExactPower.pi().add(ExactNumber.ONE).piMultiple());
        assertEquals(Optional.empty(), ((ExactPower) ExactPower.piPower(ExactNumber.of(2))).piMultiple());
        assertEquals(Optional.empty(), ((ExactPower) ExactPower.exp(ExactNumber.ONE)).piMultiple());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "sin(x); 0; 1; 1; 2",
            "sin(x); 0; 1; 2; 1",
            "cos(x); 0; 1; 1; 0",
            "cos(x); 0; 1; 6; 1/2",
            "sin(x); 0; 1; 4; (2 - √2)/2",
            "x sin(x); 0; 1; 1; π",
            "sin(2x); 0; 1; 2; 1",
            "x^2; 0; 1; 1; π^3/3",
            "x; -1; 1; 1; 0",
            "x sin(x); 0; 1; 4; none",
            "1/(x^2 + 1); 0; 1; 1; none"})
    void integralsWithMultiplesOfPiAsBoundsAreExact(final String function, final long lowerP, final long upperP,
                                                    final long q, final String expected) {
        final UnivariateFunction parsed = Functions.parseUnivariate(function);
        final ExactValue lower = piTimes(lowerP, q);
        final ExactValue upper = piTimes(upperP, q);
        final Optional<ExactValue> value = parsed.exactIntegral(lower, upper);
        value.ifPresent(exact -> assertEquals(parsed.integral(lower.doubleValue(), upper.doubleValue()),
                exact.doubleValue(), 1e-6));
        assertEquals(expected, value.map(Object::toString).orElse("none"));
    }

    @Test
    void exactBoundsAreNeeded() {
        final UnivariateFunction sin = Functions.parseUnivariate("sin(x)");
        assertThrows(IllegalArgumentException.class, () -> sin.exactIntegral(null, ExactPower.pi()));
        assertThrows(IllegalArgumentException.class, () -> sin.exactIntegral(ExactNumber.ZERO, (ExactValue) null));
    }

    @Test
    void largeAnglesAreWorkedOutQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            for (long k = -100_000; k <= 100_000; k += 997) {
                final ExactValue x = piTimes(12 * k + 1, 6);
                assertEquals("1/2", Functions.parseUnivariate("sin(x)").exactValueAt(x).orElseThrow().toString(), "at " + x);
            }
            assertEquals("2", Functions.parseUnivariate("sin(x)").exactIntegral(piTimes(2_000_000, 1), piTimes(2_000_001, 1))
                    .orElseThrow().toString());
        });
    }
}
