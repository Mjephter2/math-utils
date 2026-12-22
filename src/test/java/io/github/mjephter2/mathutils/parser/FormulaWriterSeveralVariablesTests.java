package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.MultivariateFunctions;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariateConstant;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests that functions of several variables and their partial derivatives are written with
 * exact numbers, as text and as LaTeX, and that the text has the function's values.
 */
class FormulaWriterSeveralVariablesTests {

    private static final Variable X = new Variable("x");
    private static final Variable Y = new Variable("y");
    private static final double[] POINTS = {0.3, 0.7, 1.3, 2.9};

    /** Checks that the written text, read back, has the function's values. */
    private static String text(final MultivariateFunction f) {
        final String text = FormulaWriter.text(f);
        final MultivariateFunction readBack = Functions.parse(text);
        for (final double x : POINTS) {
            for (final double y : POINTS) {
                final Map<Variable, Double> point = Map.of(X, x, Y, y);
                final double expected = f.evaluate(point);
                if (Double.isFinite(expected)) {
                    assertEquals(expected, readBack.evaluate(point), 1e-9 * Math.max(1, Math.abs(expected)),
                            text + " at (" + x + ", " + y + ")");
                }
            }
        }
        return text;
    }

    private static MultivariatePolynomial polynomial(final List<MultivariatePolynomialTerm> terms) {
        return new MultivariatePolynomial("p", List.of(X, Y), terms);
    }

    private static MultivariatePolynomialTerm term(final double coefficient, final double xPower, final double yPower) {
        return new MultivariatePolynomialTerm(Map.of(X, xPower, Y, yPower), coefficient);
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            // polynomials, in the order typed
            "x^2 - y^2; x^2 - y^2; 2*x; -2*y",
            "x*y; x*y; y; x",
            "y^2 + x*y + x^2 + 3; y^2 + x*y + x^2 + 3; y + 2*x; 2*y + x",
            "x^3 - 3*x*y^2; x^3 - 3*x*y^2; 3*x^2 - 3*y^2; -6*x*y",
            "x^4 + y^4 - 4*x*y; x^4 + y^4 - 4*x*y; 4*x^3 - 4*y; 4*y^3 - 4*x",
            "x^2*y/3 + y/2; x^2*y/3 + y/2; 2*x*y/3; x^2/3 + 1/2",
            "0.25*x*y - 0.5; x*y/4 - 1/2; y/4; x/4",
            "(x + y)^2; (x + y)^2; 2*(x + y); 2*(x + y)",
            "(x - y)^3; (x - y)^3; 3*(x - y)^2; -3*(x - y)^2",
            // functions of one variable composed with a function of two
            "sin(x*y); sin(x*y); y*cos(x*y); x*cos(x*y)",
            "sin(x)*cos(y); sin(x)*cos(y); cos(x)*cos(y); -sin(x)*sin(y)",
            "exp(-(x^2 + y^2)); e^(-(x^2 + y^2)); -2*x*e^(-(x^2 + y^2)); -2*y*e^(-(x^2 + y^2))",
            "x*exp(-x^2 - y^2); x*e^(-x^2 - y^2); e^(-x^2 - y^2) - 2*x^2*e^(-x^2 - y^2); -2*x*y*e^(-x^2 - y^2)",
            "ln(x^2 + y^2); ln(x^2 + y^2); 2*x/(x^2 + y^2); 2*y/(x^2 + y^2)",
            "sqrt(x^2 + y^2); sqrt(x^2 + y^2); x*sqrt(x^2 + y^2)/(x^2 + y^2); y*sqrt(x^2 + y^2)/(x^2 + y^2)",
            "pi*x*y; pi*x*y; pi*y; pi*x",
            "arctan(y/x); arctan(y/x); -(y/(x^2*(y^2/x^2 + 1))); 1/(x*(y^2/x^2 + 1))",
            "abs(x - y); abs(x - y); (x - y)/abs(x - y); -((x - y)/abs(x - y))",
            // quotients and powers with a variable exponent
            "x/y; x/y; 1/y; -(x/y^2)",
            "(x^2 - y)/(x + 1); (x^2 - y)/(x + 1); (2*x*(x + 1) - (x^2 - y))/(x + 1)^2; -(1/(x + 1))",
            "x^y; e^(y*ln(x)); y*e^(y*ln(x))/x; e^(y*ln(x))*ln(x)",
            "2^(x + y); 2^(x + y); ln(2)*2^(x + y); ln(2)*2^(x + y)"})
    void functionsAndTheirPartialDerivativesAreWrittenExactly(final String input, final String function,
                                                             final String byX, final String byY) {
        final MultivariateFunction f = Functions.parse(input);
        assertEquals(function, text(f), input);
        assertEquals(byX, text(f.partialDerivative(X)), "d/dx " + input);
        assertEquals(byY, text(f.partialDerivative(Y)), "d/dy " + input);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "x^2*y/3 + y/2 | \\frac{x^{2}y}{3} + \\frac{y}{2}",
            "-6*x*y | -6xy",
            "x^3 - 3*x*y^2 | x^{3} - 3xy^{2}",
            "sin(x*y) | \\sin\\left(xy\\right)",
            "exp(-(x^2 + y^2)) | e^{-\\left(x^{2} + y^{2}\\right)}",
            "ln(x^2 + y^2) | \\ln\\left(x^{2} + y^{2}\\right)"})
    void functionsAreWrittenAsLatex(final String input, final String expected) {
        assertEquals(expected, FormulaWriter.latex(Functions.parse(input)));
    }

    @Test
    void theTreeIsTheTextReadBack() {
        final MultivariateFunction f = Functions.parse("x*y + 1");
        assertEquals(ExpressionParser.parse("x*y + 1").toString().replaceAll("\\d+, \\d+\\)", ""),
                FormulaWriter.tree(f).toString().replaceAll("\\d+, \\d+\\)", ""));
    }

    @Test
    void aFunctionOfSeveralVariablesComposedWithFunctionsHasThemInPlaceOfItsVariables() {
        final MultivariateFunction outer = Functions.parse("x*y + y");
        final MultivariateFunction composed = MultivariateFunctions.compose(outer,
                Map.of(X, Functions.parse("x + 1")));
        assertEquals("y*(x + 1) + y", text(composed));
        final MultivariateFunction both = MultivariateFunctions.compose(outer,
                Map.of(X, Functions.parse("2*y"), Y, Functions.parse("x")));
        assertEquals("2*x*y + x", text(both));
    }

    @Test
    void aConstantOfSeveralVariablesIsAnExactNumber() {
        assertEquals("1/3", text(new MultivariateConstant(1.0 / 3, "c")));
    }

    @Test
    void powersThatAreNotWholeOrArePositiveAreWrittenAsPowersOrFractions() {
        assertEquals("y/x^2", text(polynomial(List.of(term(1, -2, 1)))));
        assertEquals("y*x^(1/2)", FormulaWriter.text(polynomial(List.of(term(1, 0.5, 1)))));
        final MultivariateFunction overASum = MultivariateFunctions.compose(polynomial(List.of(term(3, -2, 0))),
                Map.of(X, Functions.parse("x + y")));
        assertEquals("3/(x + y)^2", text(overASum));
        final MultivariateFunction rootOfASum = MultivariateFunctions.compose(polynomial(List.of(term(1, 0.5, 0))),
                Map.of(X, Functions.parse("x + y")));
        assertEquals("(x + y)^(1/2)", text(rootOfASum));
    }

    @Test
    void termsOfOneDegreeAreWrittenWithTheHigherPowerOfTheFirstVariableFirst() {
        final MultivariatePolynomial p = polynomial(List.of(term(1, 0, 3), term(1, 1, 2), term(1, 3, 0),
                term(1, 2, 1), term(1, 0, 0), term(1, 0, 1)));
        assertEquals("x^3 + x^2*y + x*y^2 + y^3 + y + 1", text(p));
    }

    @Test
    void termsAddUpToZeroAreLeftOut() {
        assertEquals("0", text(Functions.parse("x*y").partialDerivative(X).partialDerivative(X)));
        assertEquals("2*x*y", text(MultivariateFunctions.difference(Functions.parse("3*x*y"),
                Functions.parse("x*y"))));
    }

    @Test
    void kindsThatAreNotKnownAreNotWritten() {
        final MultivariateFunction piecewiseOfASum = MultivariateFunctions.compose(new PieceWiseFunction("f", "u",
                List.of(new PieceWiseFunction.Piece(Functions.parseUnivariate("u"), Range.atMost(0)),
                        new PieceWiseFunction.Piece(Functions.parseUnivariate("u^2"), Range.greaterThan(0)))),
                Functions.parse("x + y"));
        assertThrows(UnsupportedOperationException.class, () -> FormulaWriter.text(piecewiseOfASum));
        final MultivariateFunction unknown = new MultivariateFunction() {
            @Override
            public String getFuncName() {
                return "g";
            }

            @Override
            public Set<Variable> getVariables() {
                return Set.of(X);
            }

            @Override
            public double evaluate(final Map<Variable, Double> values) {
                return 0;
            }

            @Override
            public MultivariateFunction partialDerivative(final Variable variable) {
                return this;
            }

            @Override
            public RealSet getRange() {
                return RealSet.all();
            }

            @Override
            public MultivariateFunction simplify() {
                return this;
            }
        };
        assertThrows(UnsupportedOperationException.class, () -> FormulaWriter.latex(unknown));
    }

    @Test
    void aFunctionIsNeeded() {
        assertThrows(NullPointerException.class, () -> FormulaWriter.text((MultivariateFunction) null));
        assertThrows(NullPointerException.class, () -> FormulaWriter.tree((MultivariateFunction) null));
        assertThrows(NullPointerException.class, () -> FormulaWriter.latex((MultivariateFunction) null));
    }

    @Test
    void largeFunctionsAreWrittenQuickly() {
        // every x^i y^j with i + j <= 40: 861 terms
        final List<String> parts = new ArrayList<>();
        for (int degree = 40; degree >= 0; degree--) {
            for (int i = degree; i >= 0; i--) {
                parts.add("x^" + i + "*y^" + (degree - i));
            }
        }
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            final MultivariateFunction f = Functions.parse(String.join(" + ", parts));
            final String written = FormulaWriter.text(f);
            assertEquals(861, written.split(" \\+ ").length);
            assertEquals("x^40 + x^39*y + ", written.substring(0, 16));
            final String byX = FormulaWriter.text(f.partialDerivative(X));
            assertEquals("40*x^39 + 39*x^38*y + ", byX.substring(0, 22));
            assertEquals("(x + y)^50", FormulaWriter.text(Functions.parse("(x + y)^50")));
            assertEquals("50*(x + y)^49", FormulaWriter.text(Functions.parse("(x + y)^50").partialDerivative(Y)));
        });
    }
}
