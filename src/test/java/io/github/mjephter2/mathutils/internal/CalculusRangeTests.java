package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CalculusRangeTests {

    /** {@return the range of the parsed function, written with its exact bounds} */
    private static String rangeOf(final String text) {
        final UnivariateFunction function = Functions.parseUnivariate(text);
        return function.getRange().toString(function.exactRangeValues());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            // products of a polynomial and a power of e
            "x e^(-x); (-∞, e^(-1)]",
            "-x e^(-x); [-e^(-1), ∞)",
            "x e^x; [-e^(-1), ∞)",
            "x^2 e^(-x); [0, ∞)",
            "x^3 e^(-x); (-∞, 27e^(-3)]",
            "(x - 1) e^x; [-1, ∞)",
            // a turning point that is not a peak or valley (x = 1), and a bound that is only a limit
            "(x^2 + 1) e^(-x); (0, ∞)",
            // products of a polynomial and a logarithm
            "x ln(x); [-e^(-1), ∞)",
            "(x + 1) ln(x + 1); [-e^(-1), ∞)",
            // a domain in two parts: (-∞, 2e^(-1)] and [-2e^(-1), ∞) together
            "x ln(x^2); (-∞, ∞)",
            // quotients, from the zeros of the numerator of the slope, f'g - fg'
            "ln(x)/x; (-∞, e^(-1)]",
            "x/e^x; (-∞, e^(-1)]",
            "(x^2 + 1)/e^x; (0, ∞)",
            "e^x/x; (-∞, 0) ∪ [e, ∞)",
            "x/ln(x); (-∞, 0) ∪ [e, ∞)",
            // quotients over a logarithm, which come near 0 only as slowly as 1/ln(x) does
            "1/ln(x); (-∞, 0) ∪ (0, ∞)",
            "2/(ln(x) + 1); (-∞, 0) ∪ (0, ∞)",
            "1/ln(x)^2; (0, ∞)",
            // sums of powers of e whose far values are ∞ - ∞ in doubles
            "e^(2x) - 2e^x; [-1, ∞)",
            "e^(2x) - e^x; [-1/4, ∞)",
            "x e^x - e^x; [-1, ∞)",
            "e^(2x) - 4e^x + 3; [-1, ∞)",
            // a number added to a product
            "x e^(-x) + 1; (-∞, e^(-1) + 1]"})
    void rangesOfProductsAreExact(final String function, final String expected) {
        assertEquals(expected, rangeOf(function));
    }

    @Test
    void rangesWithTurningPointsThatHaveNoExactValueAreNumeric() {
        // turning points ±√2/2, where x·e^(-x²) has no exact value here
        final UnivariateFunction bell = Functions.parseUnivariate("x e^(-x^2)");
        final double top = Math.sqrt(0.5) * Math.exp(-0.5);
        final Range range = bell.getRange().getIntervals().get(0);
        assertEquals(-top, range.getLowerBound(), 1e-12);
        assertEquals(top, range.getUpperBound(), 1e-12);
        assertTrue(range.isIncludeLowerBound() && range.isIncludeUpperBound());
        assertTrue(bell.exactRangeValues().isEmpty());
        // turning points that are roots of x³ + 3x² - 3x - 3, found only as decimals
        final UnivariateFunction cubic = Functions.parseUnivariate("e^x (x^3 - 3x)");
        final Range low = cubic.getRange().getIntervals().get(0);
        double least = Double.POSITIVE_INFINITY;
        for (int i = -100_000; i <= 100_000; i++) {
            least = Math.min(least, cubic.evaluate(i / 10_000.0));
        }
        assertEquals(least, low.getLowerBound(), 1e-6);
        assertEquals(Double.POSITIVE_INFINITY, low.getUpperBound());
        assertTrue(low.isIncludeLowerBound());
    }

    @Test
    void rangesStayUnknownWhenTheTurningPointsCannotBeSolvedExactly() {
        for (final String text : new String[] {"x sin(x)", "e^x sin(x)", "1/(ln(x) - x)", "sqrt(x) + ln(x)/x"}) {
            final UnivariateFunction function = Functions.parseUnivariate(text);
            assertThrows(UnsupportedOperationException.class, function::getRange, text);
            assertThrows(UnsupportedOperationException.class, function::exactRangeValues, text);
        }
    }

    /** {@return the function with its derivative replaced by another function} */
    private static UnivariateFunction withDerivative(final UnivariateFunction function, final UnivariateFunction derivative) {
        final InvocationHandler handler = (proxy, method, args) -> "derivative".equals(method.getName())
                && method.getParameterCount() == 0 ? derivative : method.invoke(function, args);
        return (UnivariateFunction) Proxy.newProxyInstance(UnivariateFunction.class.getClassLoader(),
                new Class<?>[] {UnivariateFunction.class}, handler);
    }

    @Test
    void rangesStayUnknownWhenTheDerivativeIsZeroOnAWholeInterval() {
        final UnivariateFunction function = withDerivative(Functions.parseUnivariate("x"), new ConstantFunction("zero", 0));
        assertEquals(Optional.empty(), CalculusRange.of(function));
    }

    @Test
    void rangesStayUnknownWhenALimitAtAnEndDoesNotExist() {
        final UnivariateFunction function = withDerivative(Functions.parseUnivariate("sin(x)"), Functions.parseUnivariate("x - 1"));
        assertEquals(Optional.empty(), CalculusRange.of(function));
    }

    @Test
    void closedEndsOfTheDomainCount() {
        // x·e^(-x) on [0, ∞): the value 0 at the closed end x = 0 is the smallest and is taken
        final UnivariateFunction function = withDerivative(Functions.parseUnivariate("x e^(-x)"), Functions.parseUnivariate("e^(-x) - x e^(-x)"));
        final UnivariateFunction halfLine = (UnivariateFunction) Proxy.newProxyInstance(UnivariateFunction.class.getClassLoader(),
                new Class<?>[] {UnivariateFunction.class}, (proxy, method, args) -> "getDomain".equals(method.getName())
                        && method.getParameterCount() == 0 ? RealSet.of(Range.atLeast(0)) : method.invoke(function, args));
        final CalculusRange.Result result = CalculusRange.of(halfLine).orElseThrow();
        assertEquals("[0, e^(-1)]", result.range().toString(result.exactValues()));
    }

    @Test
    void largeInputsAreQuick() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            assertEquals("[0, ∞)", rangeOf("x^60 e^(-x)"));
            // the top is at x = 61, where x^61·e^(-x) is 61^61·e^(-61)
            assertEquals("(-∞, " + java.math.BigInteger.valueOf(61).pow(61) + "e^(-61)]", rangeOf("x^61 e^(-x)"));
            // the tops are at x = ±√30, where x^60·e^(-x²) is 30^30·e^(-30)
            assertEquals("[0, " + java.math.BigInteger.valueOf(30).pow(30) + "e^(-30)]", rangeOf("x^60 e^(-x^2)"));
        });
    }
}
