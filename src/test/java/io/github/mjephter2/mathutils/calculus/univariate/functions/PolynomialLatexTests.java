package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests for {@link PolynomialFunction#toLatex()}.
 */
class PolynomialLatexTests {

    /** Polynomial in the variable from coefficients listed from the highest power down to the constant. */
    private static PolynomialFunction polynomial(final String variable, final double... coefficientsHighToLow) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], variable, degree - i));
        }
        return new PolynomialFunction(terms, "p", variable);
    }

    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        return polynomial("x", coefficientsHighToLow);
    }

    @Test
    void aQuadratic() {
        assertEquals("2x^{2} + 3x - 2", polynomial(2, 3, -2).toLatex());
    }

    @Test
    void zeroTermsAreLeftOut() {
        assertEquals("x^{3} - 1", polynomial(1, 0, 0, -1).toLatex());
        assertEquals("5x", polynomial(5, 0).toLatex());
    }

    @Test
    void coefficientsOfOneAreLeftOutExceptOnTheConstant() {
        assertEquals("x^{2} - x + 1", polynomial(1, -1, 1).toLatex());
        assertEquals("-x^{2} + x - 1", polynomial(-1, 1, -1).toLatex());
    }

    @Test
    void aLeadingNegativeCoefficientIsWrittenWithoutSpace() {
        assertEquals("-3x + 4", polynomial(-3, 4).toLatex());
    }

    @Test
    void constants() {
        assertEquals("7", polynomial(7).toLatex());
        assertEquals("-7", polynomial(-7).toLatex());
        assertEquals("1", polynomial(1).toLatex());
        assertEquals("-1", polynomial(-1).toLatex());
    }

    @Test
    void theZeroPolynomialIsZero() {
        assertEquals("0", polynomial(0).toLatex());
        assertEquals("0", polynomial(0, 0, 0).toLatex());
    }

    @Test
    void decimalsAreWrittenInFull() {
        assertEquals("0.5x^{2} - 0.25", polynomial(0.5, 0, -0.25).toLatex());
        assertEquals("0.000001x", polynomial(1e-6, 0).toLatex());
    }

    @Test
    void termsAreCombinedAndSortedHighestFirst() {
        final PolynomialFunction mixed = new PolynomialFunction(List.of(
                new PolynomialTerm(1, "x", 0),
                new PolynomialTerm(2, "x", 2),
                new PolynomialTerm(3, "x", 2),
                new PolynomialTerm(-1, "x", 1)), "p", "x");
        assertEquals("5x^{2} - x + 1", mixed.toLatex());
    }

    @Test
    void exponentsOfSeveralDigitsStayInBraces() {
        assertEquals("x^{12} + 1", polynomial(1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1).toLatex());
    }

    @Test
    void theVariableIsWrittenAsLatex() {
        assertEquals("\\theta^{2} - 1", polynomial("theta", 1, 0, -1).toLatex());
        assertEquals("2x_{1} + 1", polynomial("x1", 2, 1).toLatex());
        assertEquals("\\mathit{speed}^{2}", polynomial("speed", 1, 0, 0).toLatex());
    }

    @Test
    void aLargePolynomialIsWrittenQuickly() {
        final double[] coefficients = new double[301];
        Arrays.fill(coefficients, 1);
        final String latex = polynomial(coefficients).toLatex();
        assertEquals(301, latex.split(" \\+ ").length);
        assertEquals("x^{300}", latex.substring(0, 7));
    }
}
