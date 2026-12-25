package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.core.Range;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests that functions, their derivatives and their antiderivatives are written with exact
 * numbers and without needless factors, as text and as LaTeX, and that the text has the
 * function's values.
 */
class FormulaWriterTests {

    private static final double[] POINTS = {0.3, 0.7, 1.3, 2.9};

    /** Checks that the written text, read back, has the function's values. */
    private static String text(final UnivariateFunction f) {
        final String text = FormulaWriter.text(f);
        final UnivariateFunction readBack = Functions.parseUnivariate(text);
        for (final double x : POINTS) {
            final double expected = f.evaluate(x);
            if (Double.isFinite(expected)) {
                assertEquals(expected, readBack.evaluate(x), 1e-9 * Math.max(1, Math.abs(expected)), text + " at " + x);
            }
        }
        return text;
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            // polynomials: fractions instead of decimals
            "x^2; x^2; 2*x; x^3/3",
            "x^3/3 + x/7; x^3/3 + x/7; x^2 + 1/7; x^4/12 + x^2/14",
            "x^2 + 1/3; x^2 + 1/3; 2*x; x^3/3 + x/3",
            "-3x^2 + x; -3*x^2 + x; -6*x + 1; -x^3 + x^2/2",
            "(x - 1)(x + 1); x^2 - 1; 2*x; x^3/3 - x",
            "0.1234x + 0.5; 0.1234*x + 1/2; 0.1234; 0.0617*x^2 + x/2",
            // roots, powers of e and logarithms
            "sqrt(x); sqrt(x); sqrt(x)/(2*x); 2*x*sqrt(x)/3",
            "exp(2x); e^(2*x); 2*e^(2*x); e^(2*x)/2",
            "exp(-x); e^(-x); -e^(-x); -e^(-x)",
            "x * exp(x); x*e^x; e^x + x*e^x; x*e^x - e^x",
            "-2x * exp(x); -2*x*e^x; -2*e^x - 2*x*e^x; -2*x*e^x + 2*e^x",
            "ln(x); ln(x); 1/x; x*ln(x) - x",
            "2^x; 2^x; ln(2)*2^x; 2^x/ln(2)",
            "log(x); log(x); 1/(ln(10)*x); x*ln(x)/ln(10) - x/ln(10)",
            // quotients
            "1/x^2; 1/x^2; -(2/x^3); -(1/x)",
            "(x^2 + 1)/(x - 3); (x^2 + 1)/(x - 3); (2*x*(x - 3) - (x^2 + 1))/(x - 3)^2; x^2/2 + 3*x + 10*ln(abs(x - 3))",
            "-(x^2)/2; -(x^2/2); -x; -(x^3/6)",
            // coefficients with roots and constants
            "sqrt(2) * x; sqrt(2)*x; sqrt(2); sqrt(2)*x^2/2",
            "x / sqrt(3); sqrt(3)*x/3; sqrt(3)/3; sqrt(3)*x^2/6",
            "-sqrt(2) * x; -sqrt(2)*x; -sqrt(2); -(sqrt(2)*x^2/2)",
            "sqrt(8) * x; 2*sqrt(2)*x; 2*sqrt(2); sqrt(2)*x^2",
            "pi * x^2; pi*x^2; 2*pi*x; pi*x^3/3",
            "e * x; e*x; e; e*x^2/2",
            // like terms whose coefficients add up to a whole number plus a root
            "sqrt(2)*sin(x) + sin(x); (1 + sqrt(2))*sin(x); (1 + sqrt(2))*cos(x); -(1 + sqrt(2))*cos(x)",
            "2*sin(x) - sqrt(2)*sin(x); (2 - sqrt(2))*sin(x); (2 - sqrt(2))*cos(x); -(2 - sqrt(2))*cos(x)",
            "sqrt(2)*sin(x) - sin(x); (-1 + sqrt(2))*sin(x); (-1 + sqrt(2))*cos(x); -(-1 + sqrt(2))*cos(x)",
            // trigonometric functions and absolute values
            "sin(x) * exp(x); e^x*sin(x); sin(x)*e^x + e^x*cos(x); e^x*sin(x)/2 - e^x*cos(x)/2",
            "cos(2x); cos(2*x); -2*sin(2*x); sin(2*x)/2"})
    void functionsDerivativesAndIntegralsAreWrittenExactly(final String function, final String written,
                                                           final String derivative, final String integral) {
        final UnivariateFunction f = Functions.parseUnivariate(function);
        assertEquals(written, text(f), function);
        assertEquals(derivative, text(f.derivative()), function);
        assertEquals(integral, text(f.integral()), function);
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "tan(x); tan(x)",
            "sec(x); sec(x)",
            "csc(x); csc(x)",
            "cot(x); cot(x)",
            "arctan(x^2); arctan(x^2)",
            "abs(x - 1); abs(x - 1)",
            "2floor(x/3) + 1; 2*floor(x/3) + 1",
            "ceil(x)^2; ceil(x)^2",
            "sin(x)/x; sin(x)/x",
            "5; 5",
            "0; 0",
            "-7/2; -(7/2)",
            "pi; pi"})
    void everyKindOfFunctionIsWritten(final String function, final String written) {
        assertEquals(written, text(Functions.parseUnivariate(function)));
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "x^2 + 1/3; x^{2} + \\frac{1}{3}",
            "-3x^2 + x; -3x^{2} + x",
            "exp(2x)/2; \\frac{e^{2x}}{2}",
            "1/x^2; \\frac{1}{x^{2}}",
            "-(x^3)/6; -\\frac{x^{3}}{6}",
            "sqrt(x)/x; \\frac{\\sqrt{x}}{x}",
            "ln(abs(x - 3)); \\ln\\left(\\left|x - 3\\right|\\right)"})
    void functionsAreWrittenAsLatex(final String function, final String latex) {
        assertEquals(latex, FormulaWriter.latex(Functions.parseUnivariate(function)));
    }

    @Test
    void theTreeIsTheTextReadBack() {
        final UnivariateFunction f = Functions.parseUnivariate("x^3/3 + x/7");
        assertEquals(ExpressionParser.parse("x^3/3 + x/7"), FormulaWriter.tree(f));
    }

    @Test
    void numbersThatAreNotSimpleAreWrittenAsTheyStandFor() {
        // ln(3/2), -ln(2), 1/ln(3), and a decimal that stands for nothing simpler
        assertEquals("ln(3/2)*x", text(Functions.parseUnivariate(Math.log(1.5) + "x")));
        assertEquals("-ln(2)*x", text(Functions.parseUnivariate("-" + Math.log(2) + "x")));
        assertEquals("x/ln(3)", text(Functions.parseUnivariate((1 / Math.log(3)) + "x")));
        assertEquals("0.12345678901234568*x", text(Functions.parseUnivariate("0.12345678901234568x")));
        assertEquals("-0.12345678901234568*x", text(Functions.parseUnivariate("-0.12345678901234568x")));
    }

    @Test
    void otherLogarithmsAndRootsAreWrittenWithLnAndFractionalPowers() {
        final UnivariateFunction x = Functions.parseUnivariate("x");
        final UnivariateFunction log2 = LogFunction.builder().funcName("f").varName("x").base(2).body(x).build();
        assertEquals("ln(x)/ln(2)", FormulaWriter.text(log2));
        final UnivariateFunction cubeRoot = RadicalFunction.builder().funcName("f").varName("x").rootIndex(3)
                .body(x).build();
        assertEquals("x^(1/3)", FormulaWriter.text(cubeRoot));
        assertEquals("x^{\\frac{1}{3}}", FormulaWriter.latex(cubeRoot));
    }

    @Test
    void equalFactorsAboveAndBelowCancel() {
        final UnivariateFunction overItself = RationalFunction.builder().funcName("f").varName("x")
                .numerator(Functions.parseUnivariate("x")).denominator(Functions.parseUnivariate("x")).build();
        assertEquals("1", FormulaWriter.text(overItself));
    }

    @Test
    void aSumOverANumberIsWrittenTermByTerm() {
        final UnivariateFunction half = RationalFunction.builder().funcName("f").varName("x")
                .numerator(Functions.parseUnivariate("sin(x) + cos(x)"))
                .denominator(ConstantFunction.builder().value(2).build()).build();
        assertEquals("sin(x)/2 + cos(x)/2", text(half));
    }

    @Test
    void aZeroDenominatorCannotBeWritten() {
        final UnivariateFunction overZero = RationalFunction.builder().funcName("f").varName("x")
                .numerator(Functions.parseUnivariate("x")).denominator(ConstantFunction.builder().value(0).build())
                .build();
        assertThrows(ArithmeticException.class, () -> FormulaWriter.text(overZero));
    }

    @Test
    void aPiecewiseFunctionIsNotWritten() {
        final UnivariateFunction piecewise = new PieceWiseFunction("f", "x", List.of(
                new PieceWiseFunction.Piece(Functions.parseUnivariate("x"), Range.atMost(0)),
                new PieceWiseFunction.Piece(Functions.parseUnivariate("x^2"), Range.greaterThan(0))));
        assertThrows(UnsupportedOperationException.class, () -> FormulaWriter.text(piecewise));
        assertThrows(UnsupportedOperationException.class, () -> FormulaWriter.latex(piecewise));
    }

    @Test
    void aFunctionIsNeeded() {
        assertThrows(NullPointerException.class, () -> FormulaWriter.text(null));
        assertThrows(NullPointerException.class, () -> FormulaWriter.tree(null));
        assertThrows(NullPointerException.class, () -> FormulaWriter.latex(null));
    }

    @Test
    void largeFunctionsAreWrittenQuickly() {
        final StringBuilder sum = new StringBuilder("x");
        final StringBuilder integral = new StringBuilder();
        for (int k = 2; k <= 200; k++) {
            sum.append(" + x^").append(k);
        }
        for (int k = 200; k >= 1; k--) {
            integral.append(k == 200 ? "" : " + ").append("x^").append(k + 1).append('/').append(k + 1);
        }
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            final UnivariateFunction f = Functions.parseUnivariate(sum.toString());
            assertEquals(integral.toString(), FormulaWriter.text(f.integral()));
        });
    }
}
