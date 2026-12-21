package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.ExactBounds;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that domains and ranges can be written with their bounds exact, such as √2 or 1/3.
 */
class ExactDomainAndRangeTests {

    private static String domain(final String function) {
        final UnivariateFunction f = Functions.parseUnivariate(function);
        return f.getDomain().toString(f.exactDomainValues());
    }

    private static String range(final String function) {
        final UnivariateFunction f = Functions.parseUnivariate(function);
        return f.getRange().toString(f.exactRangeValues());
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "sqrt(2 - 3x); (-∞, 2/3]",
            "sqrt(x^2 - 2); (-∞, -√2] ∪ [√2, ∞)",
            "sqrt(2x^2 + 3x - 1); (-∞, (-3 - √17)/4] ∪ [(-3 + √17)/4, ∞)",
            "sqrt(2 - x^2); [-√2, √2]",
            "ln(3x + 1); (-1/3, ∞)",
            "ln(x^2 - 2); (-∞, -√2) ∪ (√2, ∞)",
            "log(x - 1/3); (1/3, ∞)",
            "1/(3x - 1); (-∞, 1/3) ∪ (1/3, ∞)",
            "1/(x^2 - 2); (-∞, -√2) ∪ (-√2, √2) ∪ (√2, ∞)",
            "(x + 1)/(x^2 - 3); (-∞, -√3) ∪ (-√3, √3) ∪ (√3, ∞)",
            "sqrt(x)/(x^2 - 2); [0, √2) ∪ (√2, ∞)",
            "2 sqrt(x^2 - 2); (-∞, -√2] ∪ [√2, ∞)",
            "sqrt(x^2 - 2) + 1/3; (-∞, -√2] ∪ [√2, ∞)",
            "abs(sqrt(x^2 - 2)); (-∞, -√2] ∪ [√2, ∞)",
            "e^(sqrt(x^2 - 2)); (-∞, -√2] ∪ [√2, ∞)",
            "x^2 - 2; (-∞, ∞)",
            "sin(x); (-∞, ∞)"})
    void domainsAreExact(final String function, final String expected) {
        assertEquals(expected, domain(function));
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x^2 - 2; [-2, ∞)",
            "sqrt(x^2 - 2); [0, ∞)",
            "3x^2 - 2x; [-1/3, ∞)",
            "-3x^2 + 2x; (-∞, 1/3]",
            "x^4 - x^2; [-1/4, ∞)",
            "x^3 - 3x; (-∞, ∞)",
            "sqrt(2 - x^2); [0, √2]",
            "sqrt(3 - x^2/3); [0, √3]",
            "2 sqrt(2 - x^2); [0, 2√2]",
            "sqrt(2 - x^2)/3; [0, √2/3]",
            "sqrt(2 - x^2) + 1; [1, 1 + √2]",
            "1 - sqrt(2 - x^2); [1 - √2, 1]",
            "abs(1 - sqrt(2 - x^2)); [0, 1]",
            "abs(sqrt(2 - x^2) - 3); [3 - √2, 3]",
            "1/(x^2 - 2); (-∞, -1/2] ∪ (0, ∞)",
            "2 sin(x) + 1/3; [-5/3, 7/3]",
            "sin(x)/3; [-1/3, 1/3]",
            "sqrt(x) + 1/3; [1/3, ∞)",
            "e^x + 1/3; (1/3, ∞)",
            // powers of e and of fractions
            "e^(x^2 + 1); [e, ∞)",
            "e^(1 - x^2); (0, e]",
            "e^(x^2 + 1/2); [e^(1/2), ∞)",
            "e^(x^2 - 3); [e^(-3), ∞)",
            "2^(x^2 - 1); [1/2, ∞)",
            "2^(x^2 + 1/2); [√2, ∞)",
            "e^(x^2 + 1) + 1; [e + 1, ∞)",
            "3e^(x^2 + 1); [3e, ∞)",
            "abs(-e^(x^2 + 1)); [e, ∞)",
            "e^(-x^2); (0, 1]",
            // angles of arctan
            "arctan(x); (-π/2, π/2)",
            "arctan(x^2); [0, π/2)",
            "arctan(x^2 + 1); [π/4, π/2)",
            "arctan(-x^2 - 1); (-π/2, -π/4]",
            "2 arctan(x); (-π, π)",
            "arctan(x^2) + 1; [1, (π + 2)/2)",
            // no exact bound for the exponent
            "e^(pi x^2 + 1); [e, ∞)"})
    void rangesAreExact(final String function, final String expected) {
        assertEquals(expected, range(function));
    }

    @Test
    void coefficientsThatAreNoFractionKeepDecimalBounds() {
        assertEquals("[-1, ∞)", range("pi x^2 - 1"));
        assertEquals("[0.0, 1.7724538509055159]", Functions.parseUnivariate("sqrt(pi - x^2)").getRange()
                .toString(Map.of()));
        assertEquals("[0, 1.7724538509055159]", range("sqrt(pi - x^2)"));
    }

    @Test
    void aBoundNearAKnownValueTakesIt() {
        final ExactNumber root2 = ExactNumber.of(2).sqrt().orElseThrow();
        final RealSet set = RealSet.of(Range.closed(Math.sqrt(2) + Math.ulp(Math.sqrt(2)), 5));
        assertEquals(Map.of(Math.sqrt(2) + Math.ulp(Math.sqrt(2)), root2, 5.0, ExactNumber.of(5)),
                ExactBounds.of(set, List.of(root2)));
        final RealSet far = RealSet.of(Range.closed(1.4143, 2.5));
        assertEquals(Map.of(1.4143, ExactNumber.of(1.4143), 2.5, ExactNumber.of(2.5)),
                ExactBounds.of(far, List.of(root2)));
        assertTrue(ExactBounds.of(RealSet.of(Range.closed(Math.PI, Math.E + 1)), List.of()).isEmpty());
    }

    @Test
    void aBoundNearAKnownPowerTakesIt() {
        final ExactValue e2 = ExactPower.exp(ExactNumber.of(2));
        final RealSet set = RealSet.of(Range.closed(1.5, Math.exp(2)));
        assertEquals(Map.of(1.5, ExactNumber.fraction(3, 2), Math.exp(2), e2),
                ExactBounds.valuesOf(set, List.of(e2, ExactNumber.of(7))));
        assertEquals(Map.of(1.5, ExactNumber.fraction(3, 2)), ExactBounds.valuesOf(RealSet.of(Range.closed(1.5, Math.PI)),
                List.of(e2)));
        // a bound with no exact value nearby keeps its decimal
        final RealSet piBound = RealSet.of(Range.closed(1.5, Math.PI));
        assertEquals("[3/2, 3.141592653589793]", piBound.toString(ExactBounds.valuesOf(piBound, List.of(e2))));
    }

    @Test
    void aRangeWithAPowerOfEIsWrittenAsLatex() {
        final UnivariateFunction f = Functions.parseUnivariate("e^(x^2 + 1/2)");
        assertEquals("[e^{\\frac{1}{2}}, \\infty)", Latex.set(f.getRange(), f.exactRangeValues()));
    }

    @Test
    void boundsWithNoExactFormHereKeepTheirDecimals() {
        // e to the power 2^(1/3) has no exact form here, e^√2 and the square root of e do
        final String powerOfCubeRoot = range("e^((2 - x^2)^(1/3))");
        assertTrue(powerOfCubeRoot.startsWith("(0, 3.525"), powerOfCubeRoot);
        assertEquals("[1, e^(√2)]", range("e^(sqrt(2 - x^2))"));
        assertEquals("(0, e^(-√3)]", range("e^(-sqrt(x^2 + 3))"));
        assertEquals("[e^(1/2), ∞)", range("sqrt(e^(x^2 + 1))"));
    }

    @Test
    void largeExponentsAreHandledQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () ->
                assertEquals("[e^200, ∞)", range("e^(x^2 + 200)")));
    }

    @Test
    void onlyPolynomialsHaveExactRoots() {
        assertEquals(List.of(), ExactBounds.rootsOf(Functions.parseUnivariate("sin(x)")));
        assertEquals(List.of(), ExactBounds.rootsOf(new ConstantFunction("c", 2)));
        assertEquals(2, ExactBounds.rootsOf(Functions.parseUnivariate("(x - 1)(x + 2)")).size());
    }

    @Test
    void manyTermsAreHandledQuickly() {
        final StringBuilder sum = new StringBuilder("sqrt(x^2 - 1)");
        for (int k = 2; k <= 200; k++) {
            sum.append(" + sqrt(x^2 - ").append(k).append(")");
        }
        final UnivariateFunction f = Functions.parseUnivariate(sum.toString());
        assertTimeoutPreemptively(Duration.ofSeconds(10),
                () -> assertEquals("(-∞, -10√2] ∪ [10√2, ∞)", f.getDomain().toString(f.exactDomainValues())));
    }

    private static PolynomialFunction polynomial(final String text) {
        return PolynomialFunction.from(text, "p", "x");
    }

    private static CompositeFunction product(final PolynomialFunction... factors) {
        return CompositeFunction.builder().funcName("c").varName("x").polynomialFactors(List.of(factors)).build();
    }

    @Test
    void aProductOfPolynomialsUsesItsTurningPoints() {
        // (x - 1)(3x + 1) = 3x² - 2x - 1 has its lowest value -4/3 at x = 1/3
        final CompositeFunction f = product(polynomial("x - 1"), polynomial("3x + 1"));
        assertEquals("[-4/3, ∞)", f.getRange().toString(f.exactRangeValues()));
        assertEquals(List.of(ExactNumber.fraction(-1, 3), ExactNumber.ONE),
                ExactBounds.rootsOf(f).stream().sorted(java.util.Comparator.comparingDouble(ExactNumber::doubleValue)).toList());
    }

    @Test
    void aSumOfPolynomialsUsesItsTurningPoints() {
        final ComplexFunction f = ComplexFunction.builder().funcName("s")
                .functions(List.of(product(polynomial("3x^2")), product(polynomial("-2x")))).build();
        assertEquals("[-1/3, ∞)", f.getRange().toString(f.exactRangeValues()));
    }

    @Test
    void aCubeRootKeepsOnlyFractionBounds() {
        final RadicalFunction f = RadicalFunction.builder().funcName("r").varName("x").rootIndex(3)
                .body(Functions.parseUnivariate("sqrt(2 - x^2)")).build();
        assertEquals(Map.of(0.0, ExactNumber.ZERO), f.exactRangeValues());
    }
}
