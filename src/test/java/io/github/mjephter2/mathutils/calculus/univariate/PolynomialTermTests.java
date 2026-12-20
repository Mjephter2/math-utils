package io.github.mjephter2.mathutils.calculus.univariate;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PolynomialTermTests {

    @Test
    public void parse_string_tests() {
        final String termString1 = "3.0x^2";
        final String variable1 = "x";
        final PolynomialTerm term1 = PolynomialTerm.from(termString1, variable1);
        assertEquals("x", term1.getVarName());
        assertEquals(3.0, term1.getCoefficient());
        assertEquals(2, term1.getExponent());
        assertEquals("+ 3x²", term1.toString(false));

        final String termString2 = "- x^2";
        final String variable2 = "x";
        final PolynomialTerm term2 = PolynomialTerm.from(termString2, variable2);
        assertEquals("x", term2.getVarName());
        assertEquals(-1.0, term2.getCoefficient());
        assertEquals(2, term2.getExponent());
        assertEquals("- x²", term2.toString(false));

        final String termString3 = "+ x^2";
        final String variable3 = "x";
        final PolynomialTerm term3 = PolynomialTerm.from(termString3, variable3);
        assertEquals("x", term3.getVarName());
        assertEquals(+1.0, term3.getCoefficient());
        assertEquals(2, term3.getExponent());
        assertEquals("+ x²", term3.toString(false));
    }

    @Test
    public void parse_string_fails() {
        final String variableX = "x";
        final String variableY = "y";

        final String termString1 = "3.0x^2";
        assertThrows(IllegalArgumentException.class, () -> PolynomialTerm.from(termString1, variableY));

        final String termString2 = "3.x^2";
        assertThrows(IllegalArgumentException.class, () -> PolynomialTerm.from(termString2, variableX));

        final String termString3 = "3.0x^";
        assertThrows(IllegalArgumentException.class, () -> PolynomialTerm.from(termString3, variableX));

        assertThrows(IllegalArgumentException.class, () -> PolynomialTerm.from("", variableX));

        final String termString5 = "3.0x^2";
        assertThrows(IllegalArgumentException.class, () -> PolynomialTerm.from(termString5, null));

        final String termString7 = null;
        assertThrows(IllegalArgumentException.class, () -> PolynomialTerm.from(termString7, variableX));

        final String termString8 = "";
        assertThrows(IllegalArgumentException.class, () -> PolynomialTerm.from(termString8, variableX));
    }

    @Test
    public void negate_tests() {
        final PolynomialTerm term1 = PolynomialTerm.builder()
                .varName("x")
                .coefficient(3.0)
                .exponent(2)
                .build();
        final PolynomialTerm term2 = PolynomialTerm.builder()
                .varName("x")
                .coefficient(-3.0)
                .exponent(2)
                .build();
        assertEquals(term2.getCoefficient(), term1.negate().getCoefficient());
        assertEquals(term2.getExponent(), term1.negate().getExponent());
    }

    @Test
    public void equals_tests() {
        PolynomialTerm term1 = this.sampleTerms()[0]; // 3x^2

        PolynomialTerm term2 = PolynomialTerm.builder()
                .varName("x")
                .coefficient(3.0)
                .exponent(2)
                .build();

        PolynomialTerm term3 = PolynomialTerm.builder()
                .varName("y")
                .coefficient(3.0)
                .exponent(5)
                .build();

        assertTrue(term1.equals(term2));
        assertNotEquals(term1, term3);
    }

    @Test
    public void terms_multiply_succeeds() {
        final PolynomialTerm term1 = this.sampleTerms()[0];
        final PolynomialTerm product = term1.multiplyBy(this.sampleTerms()[1]);
        assertEquals("x", product.getVarName());
        assertEquals(21.0, product.getCoefficient());
        assertEquals(5, product.getExponent());
        // term1 itself is unchanged
        assertEquals(3.0, term1.getCoefficient());
        assertEquals(2, term1.getExponent());
    }

    @Test
    public void terms_multiply_fails() {
        final PolynomialTerm term1 = PolynomialTerm.builder()
                .varName("x")
                .coefficient(3.0)
                .exponent(2)
                .build();
        final PolynomialTerm term2 = PolynomialTerm.builder()
                .varName("y")
                .coefficient(7.0)
                .exponent(3)
                .build();

        assertThrows(IllegalArgumentException.class, () -> term1.multiplyBy(term2));
    }

    @Test
    public void term_evaluate_succeeds() {
        PolynomialTerm term1 = this.sampleTerms()[0];
        PolynomialTerm term2 = this.sampleTerms()[1];

        assertEquals(3.0, term1.evaluate(1.0));
        assertEquals(56.0, term2.evaluate(2.0));
    }

    @Test
    public void term_derivative_tests() {
        final PolynomialTerm term1 = PolynomialTerm.builder()
                .varName("x")
                .coefficient(3.0)
                .exponent(2)
                .build();
        final PolynomialTerm derivativeTerm1 = term1.derivative();
        assertEquals(6.0, derivativeTerm1.getCoefficient());
        assertEquals(1, derivativeTerm1.getExponent());

        final PolynomialTerm term2 = PolynomialTerm.builder()
                .varName("x")
                .coefficient(0.0)
                .exponent(1)
                .build();
        final PolynomialTerm derivativeTerm2 = term2.derivative();
        assertEquals(0.0, derivativeTerm2.getCoefficient());
        assertEquals(0, derivativeTerm2.getExponent());
    }

    @Test
    public void term_integral() {
        final PolynomialTerm term1 = PolynomialTerm.builder()
                .varName("x")
                .coefficient(3.0)
                .exponent(2)
                .build();
        final PolynomialTerm integralTerm1 = term1.integral();
        assertEquals(1.0, integralTerm1.getCoefficient());
        assertEquals(3, integralTerm1.getExponent());

        final PolynomialTerm term2 = PolynomialTerm.builder()
                .varName("x")
                .coefficient(0.0)
                .exponent(1)
                .build();
        final PolynomialTerm integralTerm2 = term2.integral();
        assertEquals(0.0, integralTerm2.getCoefficient());
        assertEquals(0, integralTerm2.getExponent());
    }

    @Test
    public void term_integral_of_constant_is_linear() {
        // ∫ 5 dx = 5x
        final PolynomialTerm integral = new PolynomialTerm(5.0, "x", 0).integral();
        assertEquals(5.0, integral.getCoefficient());
        assertEquals(1, integral.getExponent());
        assertEquals("x", integral.getVarName());
    }

    @Test
    public void term_integral_of_negative_constant() {
        // ∫ -2.5 dx = -2.5x
        final PolynomialTerm integral = new PolynomialTerm(-2.5, "x", 0).integral();
        assertEquals(-2.5, integral.getCoefficient());
        assertEquals(1, integral.getExponent());
    }

    @Test
    public void term_integral_of_zero_constant_is_zero() {
        final PolynomialTerm integral = new PolynomialTerm(0.0, "x", 0).integral();
        assertEquals(0.0, integral.getCoefficient());
        assertEquals(0, integral.getExponent());
    }

    @Test
    public void term_integral_of_linear_term() {
        // ∫ 4x dx = 2x²
        final PolynomialTerm integral = new PolynomialTerm(4.0, "x", 1).integral();
        assertEquals(2.0, integral.getCoefficient());
        assertEquals(2, integral.getExponent());
    }

    @Test
    public void term_integral_of_high_degree_term() {
        // ∫ -3x^10 dx = -3/11 x^11
        final PolynomialTerm integral = new PolynomialTerm(-3.0, "x", 10).integral();
        assertEquals(-3.0 / 11, integral.getCoefficient(), 1e-15);
        assertEquals(11, integral.getExponent());
    }

    @Test
    public void term_integral_keeps_variable_name() {
        final PolynomialTerm integral = new PolynomialTerm(7.0, "t", 0).integral();
        assertEquals("t", integral.getVarName());
        assertEquals(1, integral.getExponent());
    }

    @Test
    public void term_integral_does_not_modify_original() {
        final PolynomialTerm term = new PolynomialTerm(6.0, "x", 0);
        term.integral();
        assertEquals(6.0, term.getCoefficient());
        assertEquals(0, term.getExponent());
    }

    @Test
    public void term_derivative_of_integral_gives_original_term() {
        final double[] coefficients = {-4.0, -1.0, 0.5, 1.0, 3.0, 12.25};
        for (final double coefficient : coefficients) {
            for (int exponent = 0; exponent <= 6; exponent++) {
                final PolynomialTerm term = new PolynomialTerm(coefficient, "x", exponent);
                final PolynomialTerm roundTrip = term.integral().derivative();
                assertEquals(coefficient, roundTrip.getCoefficient(), 1e-12,
                        "coefficient for " + coefficient + "x^" + exponent);
                assertEquals(exponent, roundTrip.getExponent(),
                        "exponent for " + coefficient + "x^" + exponent);
            }
        }
    }

    @Test
    public void term_integral_evaluates_to_area_from_zero() {
        // ∫_0^2 3 dx = 6, ∫_0^2 3x² dx = 8
        assertEquals(6.0, new PolynomialTerm(3.0, "x", 0).integral().evaluate(2.0), 1e-12);
        assertEquals(8.0, new PolynomialTerm(3.0, "x", 2).integral().evaluate(2.0), 1e-12);
    }

    @Test
    public void term_toString_tests() {
        PolynomialTerm term1 = this.sampleTerms()[0];
        PolynomialTerm term2 = this.sampleTerms()[1];
        PolynomialTerm term3 = this.sampleTerms()[2];
        PolynomialTerm term4 = this.sampleTerms()[3];
        PolynomialTerm term5 = this.sampleTerms()[4];
        PolynomialTerm term6 = this.sampleTerms()[5];
        PolynomialTerm term7 = this.sampleTerms()[6];

        assertEquals("+ 3x²", term1.toString(false));
        assertEquals("7x³", term2.toString(true));
        assertEquals("+ 7x", term3.toString(false));
        assertEquals("0.0", term4.toString(false));
        assertEquals("+ 7", term5.toString(false));
        assertEquals("- 7", term6.toString(false));
        assertEquals("x", term7.toString(true));
    }

    @Test
    public void term_toString_writes_a_zero_before_the_point_for_coefficients_below_one() {
        assertEquals("0.0083x⁵", new PolynomialTerm(0.0083, "x", 5).toString(true));
        assertEquals("- 0.1667x³", new PolynomialTerm(-0.1667, "x", 3).toString(false));
        assertEquals("+ 0.5x", new PolynomialTerm(0.5, "x", 1).toString(false));
        assertEquals("+ 0.25", new PolynomialTerm(0.25, "x", 0).toString(false));
        assertEquals("+ 1.5x²", new PolynomialTerm(1.5, "x", 2).toString(false));
        assertEquals("+ 12.3457x", new PolynomialTerm(12.345678, "x", 1).toString(false));
    }

    @Test
    public void term_compare_test() {
        PolynomialTerm term1 = this.sampleTerms()[0];
        PolynomialTerm term2 = this.sampleTerms()[1];

        assertTrue(PolynomialTerm.TERM_COMPARATOR.compare(term2, term1) < 0);
    }

    private PolynomialTerm[] sampleTerms() {
        return new PolynomialTerm[]{
            PolynomialTerm.builder()
                .varName("x")
                .coefficient(3.0)
                .exponent(2)
            .build(),
            PolynomialTerm.builder()
                .varName("x")
                .coefficient(7.0)
                .exponent(3)
            .build(),
            PolynomialTerm.builder()
                .varName("x")
                .coefficient(7.0)
                .exponent(1)
            .build(),
            PolynomialTerm.builder()
                .varName("x")
                .coefficient(0.0)
                .exponent(1)
            .build(),
            PolynomialTerm.builder()
                .varName("y")
                .coefficient(7.0)
                .exponent(0).build(),
            PolynomialTerm.builder()
                .varName("x")
                .coefficient(-7.0)
                .exponent(0)
            .build(),
            PolynomialTerm.builder()
                .varName("x")
                .coefficient(1.0)
                .exponent(1)
                .build()
        };
    }
}
