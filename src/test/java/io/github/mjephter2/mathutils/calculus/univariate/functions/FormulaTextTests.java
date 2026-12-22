package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** How products, sums and whole numbers are written by formula() and toString(). */
class FormulaTextTests {

    private static UnivariateFunction f(final String text) {
        return Functions.parseUnivariate(text);
    }

    private static CompositeFunction product(final UnivariateFunction... factors) {
        return new CompositeFunction("c", List.of(factors));
    }

    private static ConstantFunction constant(final double value) {
        return new ConstantFunction("k", value);
    }

    @Test
    void productOfOneFactorIsThatFactor() {
        assertEquals("c(x) = x²", product(f("x^2")).toString());
    }

    @Test
    void factorsOfOneAreLeftOut() {
        assertEquals("( x )( sin(x) )", product(constant(1), f("x"), f("sin(x)")).formula());
        assertEquals("sin(x)", product(PolynomialFunction.constant(1, "p", "x"), f("sin(x)")).formula());
        assertEquals("sin(x)", product(f("sin(x)"), product(constant(1))).formula());
    }

    @Test
    void otherConstantsStay() {
        assertEquals("( -1 )( sin(x) )", product(constant(-1), f("sin(x)")).formula());
        assertEquals("( 0 )( x )", product(constant(0), f("x")).formula());
        assertEquals("( 11 )( x )", product(constant(11), f("x")).formula());
    }

    @Test
    void productOfOnesIsOne() {
        assertEquals("1", product(constant(1), PolynomialFunction.constant(1, "p", "x")).formula());
    }

    @Test
    void sumInsideAProductKeepsItsParentheses() {
        final ComplexFunction sum = new ComplexFunction("s", "x", List.of(product(f("x")), product(f("sin(x)"))));
        assertEquals("( 2 )( x + sin(x) )", product(constant(2), sum).formula());
        assertEquals("x + sin(x)", product(sum).formula());
    }

    @Test
    void sumWritesAMinusSignForATermThatStartsWithOne() {
        final ComplexFunction sum = new ComplexFunction("s", "x",
                List.of(product(f("sin(x)")), product(f("-x + 1")), product(constant(-2)), product(f("cos(x)"))));
        assertEquals("sin(x) - x + 1 - 2 + cos(x)", sum.formula());
    }

    @Test
    void sumThatStartsWithAMinusSignKeepsIt() {
        final ComplexFunction sum = new ComplexFunction("s", "x", List.of(product(f("-x")), product(f("sin(x)"))));
        assertEquals("- x + sin(x)", sum.formula());
    }

    @Test
    void manyFactorsOfOneAreAllLeftOut() {
        final List<UnivariateFunction> factors = new ArrayList<>(
                Collections.nCopies(100_000, PolynomialFunction.constant(1, "p", "x")));
        factors.add(f("x"));
        assertEquals("x", new CompositeFunction("c", factors).formula());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x*sin(x); f(x) = ( x )( sin(x) )",
            "sin(x) + x; f(x) = sin(x) + x",
            "x - 2sin(x); f(x) = x + ( -2 )( sin(x) )",
            "2^x; f(x) = 2^(x)",
            "1.5^x; f(x) = 1.5^(x)",
            "x^(1/3); f(x) = [3]√(x)",
            "log(x); f(x) = log_10(x)",
    })
    void parsedFunctions(final String text, final String expected) {
        assertEquals(expected, f(text).toString());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "sin(x); f'(x) = cos(x)",
            "x*sin(x); f'(x) = sin(x) + ( x )( cos(x) )",
            "e^x; f'(x) = 2.72^(x)",
            "tan(x); f'(x) = ( sec(x) )( sec(x) )",
            "ln(x); f'(x) = ( 1 ) / ( x )",
    })
    void derivatives(final String text, final String expected) {
        assertEquals(expected, f(text).derivative().toString());
    }

    @Test
    void logarithmOfAFractionalBaseKeepsIt() {
        assertEquals("log_2.5(x)", LogFunction.builder().funcName("l").varName("x").base(2.5)
                .body(f("x")).build().formula());
    }

    @Test
    void zeroPolynomialIsZero() {
        assertEquals("0", PolynomialFunction.constant(0, "p", "x").formula());
    }

    @Test
    void wholeBoundsOfAnInequality() {
        assertEquals("(-∞, 2)", Functions.parseInequality("2x + 1 < 5").solve().toString());
        assertEquals("(-∞, -2] ∪ [2, ∞)", Functions.parseInequality("x^2 >= 4").solve().toString());
        assertEquals("(-∞, 0.5)", Functions.parseInequality("x < 0.5").solve().toString());
    }
}
