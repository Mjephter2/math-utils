package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.LinkedList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

class ExponentialSumsTests {

    private static OptionalDouble limits(final UnivariateFunction function, final boolean right) {
        return ExponentialSums.limitAtInfinity(function, right);
    }

    private static PolynomialFunction x() {
        return new PolynomialFunction(new LinkedList<>(List.of(new PolynomialTerm(1, "x", 1))), "p", "x");
    }

    private static ExponentialFunction power(final double base, final UnivariateFunction exponent) {
        return ExponentialFunction.builder().base(base).funcName("b").varName("x").exponent(exponent).build();
    }

    private static ComplexFunction sum(final CompositeFunction... terms) {
        return new ComplexFunction("s", "x", new LinkedList<>(List.of(terms)));
    }

    private static CompositeFunction product(final UnivariateFunction... factors) {
        return new CompositeFunction("t", List.of(factors));
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            // the term with the exponent that grows fastest decides
            "e^(2x) - 2e^x; 0; Infinity",
            "e^(2x) - e^x; 0; Infinity",
            "2^x - 3^x; 0; -Infinity",
            "e^(-x) - e^(-2x); -Infinity; 0",
            "x^2 e^(-x) - e^(-2x); -Infinity; 0",
            // the same exponent: the polynomials in front are added
            "x e^x - e^x; 0; Infinity",
            "e^(x + 1) - e^x; 0; Infinity",
            "(1 - x) e^x + x e^x; 0; Infinity",
            // a term with no power of e decides where the powers go to 0
            "e^x - x^3; Infinity; Infinity",
            "e^(-x) + 2; Infinity; 2",
            "e^(-x^2) - 3; -3; -3",
            "e^x + x; -Infinity; Infinity"})
    void findsTheLimitAtEachEnd(final String function, final double atMinusInfinity, final double atPlusInfinity) {
        final UnivariateFunction parsed = Functions.parseUnivariate(function);
        assertEquals(atMinusInfinity, limits(parsed, false).orElseThrow(), 1e-12, function);
        assertEquals(atPlusInfinity, limits(parsed, true).orElseThrow(), 1e-12, function);
    }

    @Test
    void findsTheLimitOfASingleProduct() {
        final CompositeFunction falling = product(x(), new ConstantFunction("c", -2), power(Math.E, x()));
        assertEquals(0.0, limits(falling, false).orElseThrow());
        assertEquals(Double.NEGATIVE_INFINITY, limits(falling, true).orElseThrow());
    }

    @Test
    void findsTheLimitWhenTheExponentIsAConstantOrAProduct() {
        // 3·e^1 at both ends
        final CompositeFunction constantPower = product(power(Math.E, new ConstantFunction("c", 1)), new ConstantFunction("c", 3));
        assertEquals(3 * Math.E, limits(constantPower, true).orElseThrow(), 1e-12);
        // e^(2·x) written as a product in the exponent
        final CompositeFunction productPower = product(power(Math.E, product(x(), new ConstantFunction("c", 2))));
        assertEquals(Double.POSITIVE_INFINITY, limits(productPower, true).orElseThrow());
    }

    @Test
    void findsZeroWhenTheTermsCancel() {
        final ComplexFunction cancelling = sum(product(power(Math.E, x())),
                product(new ConstantFunction("c", -1), power(Math.E, x())));
        assertEquals(0.0, limits(cancelling, true).orElseThrow());
    }

    @Test
    void readsRoundingErrorInTheExponentsAsTheSameExponent() {
        // 0.1 + 0.2 is 0.30000000000000004 in doubles, so the first two terms cancel
        final ComplexFunction sum = sum(product(power(Math.E, Functions.parseUnivariate("0.1x + 0.2x"))),
                product(new ConstantFunction("c", -1), power(Math.E, Functions.parseUnivariate("0.3x"))),
                product(new ConstantFunction("c", -1), power(Math.E, Functions.parseUnivariate("0.1x"))));
        assertEquals(Double.NEGATIVE_INFINITY, limits(sum, true).orElseThrow());
    }

    @Test
    void readsPowersThatMultiplyToAnotherAsTheSameExponent() {
        // ln(2) + ln(5) and ln(10) differ in the last digit as doubles, so 2^x·5^x cancels 10^x and -3^x is left
        final ComplexFunction sum = sum(product(power(2, x()), power(5, x())),
                product(new ConstantFunction("c", -1), power(10, x())),
                product(new ConstantFunction("c", -1), power(3, x())));
        assertEquals(Double.NEGATIVE_INFINITY, limits(sum, true).orElseThrow());
        assertEquals(0.0, limits(sum, false).orElseThrow());
    }

    @Test
    void findsNothingForOtherFunctions() {
        for (final String function : new String[] {"sin(x) + e^x", "sqrt(x) - e^x", "1/x + e^x", "ln(x) - e^x",
                "e^(sin(x)) - e^x", "x^2 + 1", "ln(x)"}) {
            assertEquals(OptionalDouble.empty(), limits(Functions.parseUnivariate(function), true), function);
        }
        final CompositeFunction negativeBase = product(power(-2, x()));
        assertEquals(OptionalDouble.empty(), limits(negativeBase, true));
    }

    @Test
    void findsTheLimitOfALongSumQuickly() {
        // e^(200x) - e^(199x) + ... - e^x: the first term decides at +∞, the last at -∞
        final String text = IntStream.rangeClosed(1, 200)
                .mapToObj(k -> (k % 2 == 0 ? "+ " : "- ") + "e^(" + k + "x)").collect(Collectors.joining(" "));
        final UnivariateFunction function = Functions.parseUnivariate(text);
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            assertEquals(Double.POSITIVE_INFINITY, limits(function, true).orElseThrow());
            assertEquals(0.0, limits(function, false).orElseThrow());
        });
    }
}
