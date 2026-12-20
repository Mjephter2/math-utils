package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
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
 * Tests that a definite integral over exact bounds is worked out exactly where the
 * antiderivative's values at the bounds have exact forms, and agrees with numeric integration.
 */
class ExactIntegralTests {

    private static ExactNumber number(final String text) {
        final int slash = text.indexOf('/');
        return slash < 0 ? ExactNumber.of(Long.parseLong(text))
                : ExactNumber.fraction(Long.parseLong(text.substring(0, slash)), Long.parseLong(text.substring(slash + 1)));
    }

    private static String integral(final String function, final String a, final String b) {
        final UnivariateFunction f = Functions.parseUnivariate(function);
        final Optional<ExactValue> value = f.exactIntegral(number(a), number(b));
        value.ifPresent(exact -> assertEquals(f.integral(number(a).doubleValue(), number(b).doubleValue()),
                exact.doubleValue(), 1e-6 * Math.max(1, Math.abs(exact.doubleValue())), function));
        return value.map(Object::toString).orElse("none");
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            // polynomials and constants
            "x^2; 0; 1; 1/3",
            "3x^2 + 2x; 1; 2; 10",
            "(x - 1)(x + 3); 0; 1; -5/3",
            "5; 0; 3; 15",
            "x^2; 1; 0; -1/3",
            "x^3; -1/2; 1/2; 0",
            // powers of e
            "exp(x); 0; 1; e - 1",
            "exp(x/2); 0; 2; 2e - 2",
            "exp(2x); 0; 1; (e^2 - 1)/2",
            "x * exp(x); 0; 1; 1",
            "exp(x); 1; 2; none",
            // roots, quotients and absolute values
            "sqrt(x); 1; 4; 14/3",
            "sqrt(x + 1); 0; 3; 14/3",
            "1/x^2; 1; 2; 1/2",
            "abs(x); -1; 2; 5/2",
            // no exact form here
            "1/(x + 1); 0; 1; ln(2)",
            "cos(x); 0; 1; none",
            "ln(x); 1; 2; 2ln(2) - 1",
            "ln(x); 2; 1; 1 - 2ln(2)",
            "1/(x^2 + 1); 0; 1; π/4",
            "1/(x^2 + 1); -1; 1; π/2",
            "1/(x^2 + 1); 1; 2; none",
            // equal bounds
            "sin(x); 0; 0; 0",
            // not defined on the whole interval
            "1/x^2; -1; 1; none",
            "sqrt(x); -1; 1; none",
            // no antiderivative known
            "2x * exp(x^2); 0; 1; none",
            "1/sqrt(x); 1; 4; none"})
    void integralsAreExactWherePossible(final String function, final String a, final String b, final String expected) {
        assertEquals(expected, integral(function, a, b));
    }

    @Test
    void anAntiderivativeThatDoesNotHoldOverTheIntervalGivesNothing() {
        // 3x² with x + 1 given as its antiderivative: F(2) - F(0) = 2, but the integral is 8
        final UnivariateFunction f = Functions.parseUnivariate("3x^2");
        final UnivariateFunction withWrongAntiderivative = new UnivariateFunction() {
            @Override public String getFuncName() { return "f"; }
            @Override public String getVarName() { return "x"; }
            @Override public FunctionType getFuncType() { return f.getFuncType(); }
            @Override public RealSet getDomain() { return RealSet.all(); }
            @Override public RealSet getRange() { return f.getRange(); }
            @Override public double evaluate(final double x) { return f.evaluate(x); }
            @Override public UnivariateFunction simplify() { return this; }
            @Override public UnivariateFunction derivative() { return f.derivative(); }
            @Override public UnivariateFunction integral() { return Functions.parseUnivariate("x + 1"); }
            @Override public String formula() { return f.formula(); }
            @Override public UnivariateFunction withName(final String newFuncName) { return this; }
            @Override public double getMaxValue() { return 0; }
            @Override public double getMaxValue(final Range range) { return 0; }
            @Override public double getMinValue() { return 0; }
            @Override public double getMinValue(final Range range) { return 0; }
        };
        assertEquals(Optional.empty(), withWrongAntiderivative.exactIntegral(ExactNumber.ZERO, ExactNumber.of(2)));
    }

    @Test
    void exactBoundsAreNeeded() {
        final UnivariateFunction f = Functions.parseUnivariate("x");
        assertThrows(IllegalArgumentException.class, () -> f.exactIntegral(null, ExactNumber.ONE));
        assertThrows(IllegalArgumentException.class, () -> f.exactIntegral(ExactNumber.ONE, null));
    }

    @Test
    void largeIntegralsAreWorkedOutQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            assertEquals("1/301", integral("x^300", "0", "1"));
            final StringBuilder sum = new StringBuilder("x");
            for (int k = 2; k <= 100; k++) {
                sum.append(" + x^").append(k);
            }
            // the sum of 1/(k + 1) for k = 1 to 100, over [0, 1]
            ExactNumber expected = ExactNumber.ZERO;
            for (int k = 1; k <= 100; k++) {
                expected = expected.add(ExactNumber.fraction(1, k + 1));
            }
            assertEquals(expected.toString(), integral(sum.toString(), "0", "1"));
        });
    }

}
