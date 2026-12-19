package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** equals and hashCode agree for every univariate function type that compares by value. */
public class EqualsHashCodeTests {

    private static PolynomialFunction poly(final String terms) {
        return PolynomialFunction.from(terms, "p", "x");
    }

    private static CompositeFunction composite(final String terms) {
        return new CompositeFunction("c", List.of(poly(terms)));
    }

    private static ComplexFunction complex(final String terms) {
        return new ComplexFunction("s", "x", List.of(composite(terms)));
    }

    private static LogFunction logOf(final double base, final String body) {
        return LogFunction.builder().funcName("l").varName("x").base(base).body(poly(body)).build();
    }

    private static ExponentialFunction exp(final double base, final String exponent) {
        return ExponentialFunction.builder().funcName("e").varName("x").base(base).exponent(poly(exponent)).build();
    }

    private static AbsoluteValueFunction abs(final String varName, final String inner) {
        return AbsoluteValueFunction.builder().funcName("a").varName(varName).innerFunction(poly(inner)).build();
    }

    private static RationalFunction ratio(final String numerator, final String denominator) {
        return new RationalFunction(poly(numerator), poly(denominator), "r", "x");
    }

    private static void assertValueEquality(final Supplier<UnivariateFunction> make, final UnivariateFunction different) {
        final UnivariateFunction a = make.get();
        final UnivariateFunction b = make.get();
        assertEquals(a, b);
        assertEquals(b, a);
        assertEquals(a.hashCode(), b.hashCode());
        assertEquals(a, a);
        assertNotEquals(a, different);
        assertNotEquals(different, a);
        assertFalse(a.equals(null));
        assertFalse(a.equals("x"));
        assertEquals(1, new HashSet<>(List.of(a, b)).size());
        assertEquals(2, new HashSet<>(List.of(a, b, different)).size());
    }

    @Test
    public void constantFunctionsCompareByValue() {
        assertValueEquality(() -> new ConstantFunction("c", 2.0), new ConstantFunction("c", 3.0));
        final ConstantFunction zero = new ConstantFunction("z", 0.0);
        final ConstantFunction negativeZero = new ConstantFunction("n", -0.0);
        assertEquals(zero, negativeZero);
        assertEquals(zero.hashCode(), negativeZero.hashCode());
    }

    @Test
    public void logFunctionsCompareByBaseAndBody() {
        assertValueEquality(() -> logOf(10, "1x"), logOf(2, "1x"));
        assertValueEquality(DefaultFunctions::log, logOf(Math.E, "2x"));
        assertNotEquals(logOf(10, "1x"), logOf(10, "1x + 1"));
    }

    @Test
    public void naturalLogEqualsLogBaseE() {
        final LogFunction natural = new NaturalLogFunction("n", "x", poly("1x"));
        final LogFunction baseE = logOf(Math.E, "1x");
        assertEquals(natural, baseE);
        assertEquals(baseE, natural);
        assertEquals(natural.hashCode(), baseE.hashCode());
    }

    @Test
    public void exponentialFunctionsCompareByBaseAndExponent() {
        assertValueEquality(() -> exp(2, "1x"), exp(3, "1x"));
        assertValueEquality(DefaultFunctions::exponential, exp(2, "2x"));
        assertNotEquals(exp(2, "1x"), exp(2, "2x"));
    }

    @Test
    public void absoluteValueFunctionsCompareByVariableAndInnerFunction() {
        assertValueEquality(() -> abs("x", "1x"), abs("x", "1x + 1"));
        assertValueEquality(DefaultFunctions::absoluteValue, abs("y", "1x"));
    }

    @Test
    public void rationalFunctionsCompareByNumeratorAndDenominator() {
        assertValueEquality(() -> ratio("1", "1x"), ratio("2", "1x"));
        assertValueEquality(DefaultFunctions::rational, ratio("1", "1x + 1"));
        assertNotEquals(ratio("1", "1x"), ratio("1", "2x"));
    }

    @Test
    public void compositeFunctionsCompareByFactors() {
        assertValueEquality(() -> composite("1x"), composite("2x"));
        assertNotEquals(composite("1x"), new CompositeFunction("c", List.of(poly("1x"), new ConstantFunction("k", 2.0))));
        assertNotEquals(composite("1x"), new CompositeFunction("c", List.of(exp(2, "1x"))));
        assertNotEquals(composite("1x"), new CompositeFunction("c", List.of(logOf(2, "1x"))));
    }

    @Test
    public void complexFunctionsCompareByTerms() {
        assertValueEquality(() -> complex("1x"), complex("2x"));
    }

    @Test
    public void defaultFunctionsAreEqualAcrossCalls() {
        for (final Supplier<UnivariateFunction> make : List.<Supplier<UnivariateFunction>>of(
                DefaultFunctions::constant, DefaultFunctions::log, DefaultFunctions::exponential,
                DefaultFunctions::absoluteValue, DefaultFunctions::rational)) {
            assertEquals(make.get(), make.get());
            assertEquals(make.get().hashCode(), make.get().hashCode());
        }
    }

    @Test
    public void largeHashSetsKeepOneOfEachValue() {
        final Set<UnivariateFunction> set = new HashSet<>();
        for (int i = 0; i < 100_000; i++) {
            set.add(new ConstantFunction("c" + i, i % 50_000));
            set.add(exp(2, (i % 1_000 + 1) + "x"));
        }
        assertEquals(51_000, set.size());
    }

    @Test
    public void largeHashMapsFindEqualKeys() {
        final Map<UnivariateFunction, Integer> map = new HashMap<>();
        for (int i = 0; i < 10_000; i++) {
            map.put(ratio("1", (i + 1) + "x"), i);
        }
        for (int i = 0; i < 10_000; i++) {
            assertEquals(i, map.get(ratio("1", (i + 1) + "x")));
        }
    }
}
