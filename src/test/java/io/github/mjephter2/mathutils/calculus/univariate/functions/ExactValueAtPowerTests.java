package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests that a function's value at an exact x that is a power, such as e^(-1), is worked out
 * exactly where it has an exact form, and is close to the value worked out with doubles.
 */
class ExactValueAtPowerTests {

    private static ExactNumber number(final String text) {
        final int slash = text.indexOf('/');
        return slash < 0 ? ExactNumber.of(Long.parseLong(text))
                : ExactNumber.fraction(Long.parseLong(text.substring(0, slash)), Long.parseLong(text.substring(slash + 1)));
    }

    private static String valueAt(final UnivariateFunction function, final ExactValue x) {
        final Optional<ExactValue> value = function.exactValueAt(x);
        value.ifPresent(exact -> assertEquals(function.evaluate(x.doubleValue()), exact.doubleValue(),
                1e-9 * Math.max(1, Math.abs(exact.doubleValue())), function.formula() + " at " + x));
        return value.map(Object::toString).orElse("none");
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            // polynomials and constants
            "x; -1; e^(-1)",
            "x^2; -1; e^(-2)",
            "2x^2 + 1; 1; 2e^2 + 1",
            "x/2 - 3; 2; (e^2 - 6)/2",
            "x^2 + x; 1; none",
            "5; 3; 5",
            "pi x; 1; none",
            // logarithms
            "ln(x); -1; -1",
            "ln(x); 1/2; 1/2",
            "ln(x^2); -1; -2",
            "ln(2x); 1; none",
            "ln(x + 1); 1; none",
            "ln(x^2 + x); 1; none",
            "log(x); 1; none",
            // sums, products and quotients
            "x ln(x); -1; -e^(-1)",
            "x ln(x); 1; e",
            "x^2 ln(x); 1/2; e/2",
            "ln(x) + 1; -1; 0",
            "ln(x) / x; 1; e^(-1)",
            "1 / (x - 1); 1; none",
            "ln(x)^2; 3; 9",
            "abs(x); 1; e",
            "abs(-x); 2; e^2",
            "abs(ln(x)); -2; 2",
            // roots of powers
            "sqrt(x); 1; e^(1/2)",
            "sqrt(x); -2; e^(-1)",
            "sqrt(4x); 3; 2e^(3/2)",
            // functions with no exact value at a power
            "sqrt(2x); 1; none",
            "sqrt(x + 1); 1; none",
            "sin(x); 1; none",
            "exp(x); 1; none",
            "abs(sin(x)); 1; none"})
    void valuesAtPowersOfEAreExactWherePossible(final String function, final String exponent, final String expected) {
        assertEquals(expected, valueAt(Functions.parseUnivariate(function), ExactPower.exp(number(exponent))));
    }

    @Test
    void powersOfEWithASquareRootInTheExponent() {
        final ExactNumber root = ExactNumber.of(2).sqrt().orElseThrow();
        assertEquals("e^(√2)", valueAt(Functions.parseUnivariate("exp(x)"), root));
        assertEquals("e^(1 + 2√2)", valueAt(Functions.parseUnivariate("exp(2x + 1)"), root));
        assertEquals("e^(-√2)", valueAt(Functions.parseUnivariate("exp(-x)"), root));
        assertEquals("1", valueAt(Functions.parseUnivariate("exp(x^2 - 2)"), root));
        assertEquals("2^(√2)", valueAt(Functions.parseUnivariate("2^x"), root));
        assertEquals("2^(2√2)", valueAt(Functions.parseUnivariate("4^x"), root));
        assertEquals("none", valueAt(Functions.parseUnivariate("pi^x"), root));
        assertEquals("√2", valueAt(Functions.parseUnivariate("exp(ln(x))"), root));
        assertEquals("1/2", valueAt(Functions.parseUnivariate("exp(-2ln(x))"), root));
        final ExactValue power = ExactPower.exp(root);
        assertEquals("e^(√2)", valueAt(Functions.parseUnivariate("exp(ln(x))"), power));
        assertEquals("e^(-2√2)", valueAt(Functions.parseUnivariate("exp(-2ln(x))"), power));
        assertEquals("2e^(2√2)", valueAt(Functions.parseUnivariate("x^2 ln(x)^2"), power));
        assertEquals("√2", valueAt(Functions.parseUnivariate("ln(x)"), power));
        assertEquals("none", valueAt(Functions.parseUnivariate("exp(x)"), power));
    }

    @Test
    void numbersGiveTheSameValueAsBefore() {
        for (final String function : List.of("x^2 + 1/3", "ln(x)", "log(x)", "x ln(x)", "1/(x - 1)", "sqrt(x)", "exp(x)")) {
            final UnivariateFunction parsed = Functions.parseUnivariate(function);
            for (final ExactNumber x : List.of(ExactNumber.of(1), ExactNumber.of(100), ExactNumber.fraction(1, 2))) {
                assertEquals(parsed.exactValueAt(x), parsed.exactValueAt((ExactValue) x), function + " at " + x);
            }
        }
    }

    @Test
    void logarithmsOfOtherBasesUndoTheirOwnPowers() {
        final PolynomialFunction identity = PolynomialFunction.from("x", "p", "x");
        final LogFunction base2 = LogFunction.builder().funcName("l").varName("x").base(2).body(identity).build();
        final ExactValue cubeRootOf2 = ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(1, 3));
        assertEquals("1/3", valueAt(base2, cubeRootOf2));
        assertEquals("none", valueAt(base2, ExactPower.power(ExactNumber.of(3), ExactNumber.fraction(1, 3))));
        assertEquals("none", valueAt(base2, ExactPower.exp(ExactNumber.ONE)));
        final LogFunction basePi = LogFunction.builder().funcName("l").varName("x").base(Math.PI).body(identity).build();
        assertEquals("none", valueAt(basePi, cubeRootOf2));
        assertEquals("none", valueAt(Functions.parseUnivariate("ln(x)"), cubeRootOf2));
        assertEquals("none", valueAt(Functions.parseUnivariate("ln(x)"), ExactPower.pi()));
    }

    @Test
    void naturalLogarithmsAndLogarithmsOfPowers() {
        final ExactPower e3 = (ExactPower) ExactPower.exp(ExactNumber.of(3));
        assertEquals(Optional.of(ExactNumber.of(3)), e3.naturalLogarithm());
        assertEquals(Optional.empty(), ((ExactPower) e3.multiply(ExactNumber.of(2))).naturalLogarithm());
        assertEquals(Optional.empty(), e3.add(ExactNumber.ONE).naturalLogarithm());
        assertEquals(Optional.empty(), ExactPower.pi().naturalLogarithm());
        final ExactPower root = (ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(1, 3));
        assertEquals(Optional.empty(), root.naturalLogarithm());
        assertEquals(Optional.of(ExactNumber.fraction(1, 3)), root.logarithm(ExactNumber.of(2)));
        assertEquals(Optional.empty(), root.logarithm(ExactNumber.of(3)));
        assertEquals(Optional.empty(), root.logarithm(null));
        assertEquals(Optional.empty(), e3.logarithm(ExactNumber.of(3)));
    }

    @Test
    void reciprocalsOfPowers() {
        final ExactPower e3 = (ExactPower) ExactPower.exp(ExactNumber.of(3));
        assertEquals("e^(-3)/2", ((ExactPower) e3.multiply(ExactNumber.of(2))).reciprocal().orElseThrow().toString());
        assertEquals("2π^(-1)/3", ((ExactPower) ExactPower.pi().multiply(ExactNumber.fraction(3, 2))).reciprocal()
                .orElseThrow().toString());
        assertEquals("2^(-1/3)", ((ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(1, 3)))
                .reciprocal().orElseThrow().toString());
        assertEquals(Optional.empty(), e3.add(ExactNumber.ONE).reciprocal());
    }

    @Test
    void anExactXIsNeeded() {
        for (final String function : List.of("x", "5", "ln(x)", "x ln(x)", "1/x", "ln(x) + 1", "sqrt(x)", "arctan(x)")) {
            assertThrows(IllegalArgumentException.class,
                    () -> Functions.parseUnivariate(function).exactValueAt((ExactValue) null), function);
        }
    }

    @Test
    void largePolynomialsAreWorkedOutQuickly() {
        final StringBuilder sum = new StringBuilder("x ln(x)");
        for (int k = 1; k < 200; k++) {
            sum.append(" + x ln(x)");
        }
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            assertEquals("-200e^(-1)", valueAt(Functions.parseUnivariate(sum.toString()), ExactPower.exp(ExactNumber.of(-1))));
            assertEquals("e^(-500)", Functions.parseUnivariate("x^500").exactValueAt(ExactPower.exp(ExactNumber.of(-1)))
                    .orElseThrow().toString());
            assertEquals("-500", valueAt(Functions.parseUnivariate("ln(x^500)"), ExactPower.exp(ExactNumber.of(-1))));
        });
    }
}
