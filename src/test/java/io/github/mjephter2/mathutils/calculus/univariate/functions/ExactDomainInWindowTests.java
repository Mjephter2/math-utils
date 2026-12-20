package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests that the bounds of where a function is defined within a window, including the gaps of
 * tan, sec, cot and csc, are given exactly where they can be.
 */
class ExactDomainInWindowTests {

    /** {@return the function's domain in [from, to], written with its exact bounds} */
    private static String exactDomain(final String function, final double from, final double to) {
        final UnivariateFunction parsed = Functions.parseUnivariate(function);
        final Range window = Range.closed(from, to);
        final Map<Double, ExactValue> exact = parsed.exactDomainValues(window);
        exact.forEach((bound, value) -> assertEquals(bound, value.doubleValue(), 1e-9 * Math.max(1, Math.abs(bound))));
        return parsed.getDomain(window).toString(exact);
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            // gaps of tan, sec, cot and csc
            "tan(x); 0; 4; [0, π/2) ∪ (π/2, 4]",
            "tan(x); -5; 5; [-5, -3π/2) ∪ (-3π/2, -π/2) ∪ (-π/2, π/2) ∪ (π/2, 3π/2) ∪ (3π/2, 5]",
            "sec(x); -2; 2; [-2, -π/2) ∪ (-π/2, π/2) ∪ (π/2, 2]",
            "cot(x); -4; 4; [-4, -π) ∪ (-π, 0) ∪ (0, π) ∪ (π, 4]",
            "csc(x); -1; 1; [-1, 0) ∪ (0, 1]",
            "tan(2x); 0; 1; [0, π/4) ∪ (π/4, 1]",
            "tan(x/2); 0; 4; [0, π) ∪ (π, 4]",
            "tan(x + 1); 0; 1; [0, (π - 2)/2) ∪ ((π - 2)/2, 1]",
            "tan(-x); -2; 0; [-2, -π/2) ∪ (-π/2, 0]",
            "cot(3x - 1); 0; 1; [0, 1/3) ∪ (1/3, 1]",
            "tan(x); 2; 4; [2, 4]",
            "sin(x); 0; 4; [0, 4]",
            "cos(x); 0; 4; [0, 4]",
            "tan(x + pi); 0; 2; [0, 1.5707963267948966) ∪ (1.5707963267948966, 2]",
            "tan(x)/(x - 1); 0; 2; [0, 1) ∪ (1, π/2) ∪ (π/2, 2]",
            // a gap whose position has no exact form here stays a decimal
            "tan(x^2); 0; 2; [0, 1.2533141373155003) ∪ (1.2533141373155003, 2]",
            "tan(pi x); 0; 1; [0, 1/2) ∪ (1/2, 1]",
            // functions made of other functions keep their parts' gaps
            "x tan(x); 0; 4; [0, π/2) ∪ (π/2, 4]",
            "tan(x) + 1; 0; 4; [0, π/2) ∪ (π/2, 4]",
            "abs(tan(x)); 0; 2; [0, π/2) ∪ (π/2, 2]",
            "ln(x + 1) + tan(x); 0; 2; [0, π/2) ∪ (π/2, 2]",
            "exp(tan(x)); 0; 2; [0, π/2) ∪ (π/2, 2]",
            "arctan(tan(x)); 0; 2; [0, π/2) ∪ (π/2, 2]",
            "tan(sqrt(x)); 0; 3; [0, 3]",
            // other bounds stay exact as before
            "sqrt(x^2 - 2); -2; 2; [-2, -√2] ∪ [√2, 2]",
            "ln(x); -1; 1; (0, 1]"})
    void boundsInTheWindowAreExact(final String function, final double from, final double to, final String expected) {
        assertEquals(expected, exactDomain(function, from, to));
    }

    @Test
    void aPieceWiseFunctionKeepsItsPiecesGaps() {
        final PieceWiseFunction function = new PieceWiseFunction("f", "x", List.of(
                new PieceWiseFunction.Piece(Functions.parseUnivariate("tan(x)"), new Range(0, 3, true, false)),
                new PieceWiseFunction.Piece(Functions.parseUnivariate("x"), new Range(3, 5, true, true))));
        final Range window = Range.closed(0, 4);
        assertEquals("[0, π/2) ∪ (π/2, 4]", function.getDomain(window).toString(function.exactDomainValues(window)));
    }

    @Test
    void aFunctionWithoutItsOwnExactValuesUsesFractions() {
        final PolynomialFunction identity = PolynomialFunction.from("x", "p", "x");
        final UnivariateFunction plain = new UnivariateFunction() {
            @Override public String getFuncName() { return "f"; }
            @Override public String getVarName() { return "x"; }
            @Override public FunctionType getFuncType() { return null; }
            @Override public RealSet getDomain() { return RealSet.of(new Range(0.5, 2, true, false)); }
            @Override public RealSet getRange() { return null; }
            @Override public double evaluate(final double x) { return x; }
            @Override public UnivariateFunction simplify() { return this; }
            @Override public UnivariateFunction derivative() { return identity; }
            @Override public UnivariateFunction integral() { return identity; }
            @Override public String formula() { return "x"; }
            @Override public UnivariateFunction withName(final String newFuncName) { return this; }
            @Override public double getMaxValue() { return 0; }
            @Override public double getMaxValue(final Range range) { return 0; }
            @Override public double getMinValue() { return 0; }
            @Override public double getMinValue(final Range range) { return 0; }
        };
        assertEquals("[1/2, 1]", plain.getDomain(Range.closed(0, 1)).toString(plain.exactDomainValues(Range.closed(0, 1))));
    }

    @Test
    void tooManyGapsAreRefused() {
        final UnivariateFunction tan = Functions.parseUnivariate("tan(1000000x)");
        assertThrows(IllegalArgumentException.class, () -> tan.exactDomainValues(Range.closed(0, 1)));
    }

    @Test
    void manyGapsAreGivenExactlyAndQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            final UnivariateFunction tan = Functions.parseUnivariate("tan(x)");
            final Range window = Range.closed(-3000, 3000);
            final Map<Double, ExactValue> exact = tan.exactDomainValues(window);
            // 1910 gaps and the two ends of the window
            assertEquals(1912, exact.size());
            assertEquals("1909π/2", exact.get(tan.getDomain(window).getIntervals().get(1910).getLowerBound()).toString());
        });
    }
}
