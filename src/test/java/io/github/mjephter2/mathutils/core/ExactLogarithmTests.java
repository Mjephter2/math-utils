package io.github.mjephter2.mathutils.core;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Tests exact natural logarithms of numbers, such as ln(2), and arithmetic with them.
 */
class ExactLogarithmTests {

    private static ExactNumber number(final String text) {
        final int slash = text.indexOf('/');
        return slash < 0 ? ExactNumber.of(Long.parseLong(text))
                : ExactNumber.fraction(Long.parseLong(text.substring(0, slash)), Long.parseLong(text.substring(slash + 1)));
    }

    private static ExactLogarithm ln(final long value) {
        return (ExactLogarithm) ExactLogarithm.ln(ExactNumber.of(value)).orElseThrow();
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "2; ln(2); \\ln 2",
            "4; 2ln(2); 2 \\ln 2",
            "1/2; -ln(2); -\\ln 2",
            "8/27; -3ln(3/2); -3 \\ln \\left(\\frac{3}{2}\\right)",
            "6; ln(6); \\ln 6",
            "1024; 10ln(2); 10 \\ln 2",
            "36; 2ln(6); 2 \\ln 6",
            "3/2; ln(3/2); \\ln \\left(\\frac{3}{2}\\right)",
            "4/3; ln(4/3); \\ln \\left(\\frac{4}{3}\\right)",
            "1; 0; 0"})
    void logarithmsOfFractionsAreKeptInOneForm(final String value, final String text, final String latex) {
        final ExactValue log = ExactLogarithm.ln(number(value)).orElseThrow();
        assertEquals(text, log.toString());
        assertEquals(latex, log.toLatex());
        assertEquals(Math.log(number(value).doubleValue()), log.doubleValue(), 1e-12);
    }

    @Test
    void squareRootsGiveHalfTheLogarithmOfTheirSquare() {
        final ExactNumber halfRootTwo = ExactNumber.of(2).sqrt().orElseThrow().divide(ExactNumber.of(2));
        assertEquals("-ln(2)/2", ExactLogarithm.ln(halfRootTwo).orElseThrow().toString());
        assertEquals("ln(3)/2", ExactLogarithm.ln(ExactNumber.of(3).sqrt().orElseThrow()).orElseThrow().toString());
    }

    @Test
    void fractionsPlusSquareRootsHaveNoExactLogarithm() {
        final ExactNumber onePlusRootTwo = ExactNumber.of(2).sqrt().orElseThrow().add(ExactNumber.ONE);
        final ExactNumber golden = ExactNumber.of(5).sqrt().orElseThrow().add(ExactNumber.ONE).divide(ExactNumber.of(2));
        final ExactNumber threeMinusRootTwo = ExactNumber.of(3).subtract(ExactNumber.of(2).sqrt().orElseThrow());
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            for (final ExactNumber value : List.of(onePlusRootTwo, golden, threeMinusRootTwo)) {
                assertEquals(Optional.empty(), ExactLogarithm.ln(value), value.toString());
                assertEquals(Optional.empty(), Functions.parseUnivariate("ln(x)").exactValueAt(value), value.toString());
                assertEquals(Optional.empty(),
                        Functions.parseUnivariate("1/x").exactIntegral(ExactNumber.ONE, value), value.toString());
            }
        });
    }

    @Test
    void onlyPositiveNumbersHaveLogarithms() {
        assertEquals(Optional.empty(), ExactLogarithm.ln(ExactNumber.ZERO));
        assertEquals(Optional.empty(), ExactLogarithm.ln(ExactNumber.of(-2)));
        assertEquals(Optional.empty(), ExactLogarithm.ln(ExactPower.pi()));
        assertEquals(Optional.empty(), ExactLogarithm.ln(ln(2)));
    }

    @Test
    void addsAndScalesLogarithms() {
        final ExactLogarithm ln2 = ln(2);
        assertEquals("ln(2) + 1", ln2.add(ExactNumber.ONE).toString());
        assertEquals("ln(2)", ln2.add(ExactNumber.ZERO).toString());
        assertEquals("(2ln(2) - 1)/2", ln2.add(ExactNumber.fraction(-1, 2)).toString());
        assertEquals("\\frac{2 \\ln 2 - 1}{2}", ln2.add(ExactNumber.fraction(-1, 2)).toLatex());
        assertEquals("1 - ln(2)", ((ExactLogarithm) ln2.multiply(ExactNumber.of(-1))).add(ExactNumber.ONE).toString());
        assertEquals("\\frac{3 - \\ln 2}{2}", ((ExactLogarithm) ln2.multiply(ExactNumber.of(-1))).add(ExactNumber.of(3)).divide(ExactNumber.of(2)).toLatex());
        assertEquals("3ln(2)/2", ln2.multiply(ExactNumber.fraction(3, 2)).toString());
        assertEquals("-\\frac{\\ln 2}{2}", ln2.divide(ExactNumber.of(-2)).toLatex());
        assertEquals("\\frac{\\ln 2}{2}", ln2.divide(ExactNumber.of(2)).toLatex());
        assertEquals(ExactNumber.ZERO, ln2.multiply(ExactNumber.ZERO));
        assertEquals(Optional.of(ln(4)), ln2.addLogarithm(ln2));
        assertEquals(Optional.of(ExactNumber.ONE), ln2.add(ExactNumber.ONE).addLogarithm((ExactLogarithm) ln2.multiply(ExactNumber.of(-1))));
        assertEquals(Optional.empty(), ln2.addLogarithm(ln(3)));
        assertEquals(ExactNumber.of(2), ln(4).argument());
        assertThrows(IllegalArgumentException.class, () -> ln2.divide(ExactNumber.ZERO));
        assertThrows(IllegalArgumentException.class, () -> ln2.add(null));
        assertThrows(IllegalArgumentException.class, () -> ln2.multiply(ExactNumber.of(2).sqrt().orElseThrow()));
    }

    @Test
    void exactArithmeticWorksWithLogarithms() {
        final ExactLogarithm ln2 = ln(2);
        assertEquals("ln(2) + 1", ExactArithmetic.add(ln2, ExactNumber.ONE).orElseThrow().toString());
        assertEquals("ln(2) + 1", ExactArithmetic.add(ExactNumber.ONE, ln2).orElseThrow().toString());
        assertEquals("3ln(2)", ExactArithmetic.add(ln2, ln(4)).orElseThrow().toString());
        assertEquals(Optional.empty(), ExactArithmetic.add(ln2, ExactPower.pi()));
        assertEquals(Optional.empty(), ExactArithmetic.add(ln2, ExactNumber.of(2).sqrt().orElseThrow()));
        assertEquals("2ln(2)", ExactArithmetic.multiply(ExactNumber.of(2), ln2).orElseThrow().toString());
        assertEquals("2ln(2)", ExactArithmetic.multiply(ln2, ExactNumber.of(2)).orElseThrow().toString());
        assertEquals(Optional.empty(), ExactArithmetic.multiply(ln2, ln2));
        assertEquals(Optional.empty(), ExactArithmetic.multiply(ln2, ExactPower.pi()));
        assertEquals("ln(2)/2", ExactArithmetic.divide(ln2, ExactNumber.of(2)).orElseThrow().toString());
        assertEquals(Optional.empty(), ExactArithmetic.divide(ln2, ExactNumber.of(2).sqrt().orElseThrow()));
        assertEquals(Optional.empty(), ExactArithmetic.divide(ExactNumber.ONE, ln2));
        assertEquals("-ln(2)", ExactArithmetic.negate(ln2).toString());
    }

    @Test
    void valuesComparesAndSigns() {
        assertEquals(1, ln(2).signum());
        assertEquals(-1, ((ExactLogarithm) ln(2).multiply(ExactNumber.of(-1))).signum());
        assertFalse(ln(2).isRational());
        assertEquals(ln(2), ExactLogarithm.ln(ExactNumber.of(2)).orElseThrow());
        assertEquals(ln(2).hashCode(), ExactLogarithm.ln(ExactNumber.of(2)).orElseThrow().hashCode());
        assertNotEquals(ln(2), ln(3));
        assertNotEquals(ln(2), ln(2).add(ExactNumber.ONE));
        assertNotEquals(ln(2), ln(4));
        assertNotEquals(ln(2), ln(2).divide(ExactNumber.of(3)));
        assertNotEquals(ln(2), "ln(2)");
    }

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
            "1/x; 1; 2; ln(2)",
            "1/x; 1; 4; 2ln(2)",
            "1/x; 2; 1; -ln(2)",
            "1/(x + 1); 0; 1; ln(2)",
            "2/(2x + 1); 0; 1; ln(3)",
            "ln(x); 1; 2; 2ln(2) - 1",
            "ln(x); 1; 3; 3ln(3) - 2"})
    void integralsGiveExactLogarithms(final String function, final String from, final String to, final String expected) {
        final UnivariateFunction parsed = Functions.parseUnivariate(function);
        final ExactValue value = parsed.exactIntegral(number(from), number(to)).orElseThrow();
        assertEquals(expected, value.toString());
        assertEquals(parsed.integral(number(from).doubleValue(), number(to).doubleValue()), value.doubleValue(), 1e-6);
    }

    @Test
    void integralsWithPiBoundsGiveExactLogarithms() {
        final ExactValue quarterTurn = ExactPower.pi().multiply(ExactNumber.fraction(1, 4));
        final ExactValue value = Functions.parseUnivariate("tan(x)").exactIntegral(ExactNumber.ZERO, quarterTurn).orElseThrow();
        assertEquals("ln(2)/2", value.toString());
        assertEquals(Math.log(2) / 2, value.doubleValue(), 1e-12);
        final ExactValue sixth = ExactPower.pi().multiply(ExactNumber.fraction(1, 6));
        final ExactValue half = ExactPower.pi().multiply(ExactNumber.fraction(1, 2));
        assertEquals("ln(2)", Functions.parseUnivariate("cot(x)").exactIntegral(sixth, half).orElseThrow().toString());
        assertEquals("√2/2", Functions.parseUnivariate("abs(cos(x))")
                .exactValueAt(ExactPower.pi().multiply(ExactNumber.fraction(3, 4))).orElseThrow().toString());
    }

    @Test
    void logarithmsOfOtherBasesStayEmptyUnlessExact() {
        assertEquals(Optional.empty(), Functions.parseUnivariate("log(x)").exactValueAt(ExactNumber.of(2)));
        assertEquals("2", Functions.parseUnivariate("log(x)").exactValueAt(ExactNumber.of(100)).orElseThrow().toString());
        assertEquals("ln(6)", Functions.parseUnivariate("ln(x)").exactValueAt(ExactNumber.of(6)).orElseThrow().toString());
        assertEquals(Optional.empty(), Functions.parseUnivariate("log(ln(x))").exactValueAt(ExactNumber.of(2)));
        assertEquals(Optional.empty(), Functions.parseUnivariate("ln(ln(x))").exactValueAt(ExactNumber.of(2)));
        assertEquals(Optional.empty(), Functions.parseUnivariate("log(x - 3)").exactValueAt(ExactNumber.of(1)));
        assertEquals(Optional.empty(), Functions.parseUnivariate("cos(x)").exactIntegral(ExactNumber.ONE, ExactNumber.ZERO));
    }

    @Test
    void eToALogarithmIsItsArgumentToAPower() {
        final ExactLogarithm two = (ExactLogarithm) ln(2);
        assertEquals("2", two.exp().orElseThrow().toString());
        assertEquals("1/4", ((ExactLogarithm) two.multiply(ExactNumber.of(-2))).exp().orElseThrow().toString());
        assertEquals("√2", two.divide(ExactNumber.of(2)).exp().orElseThrow().toString());
        assertEquals("2^(1/3)", two.divide(ExactNumber.of(3)).exp().orElseThrow().toString());
        assertEquals(Optional.empty(), two.add(ExactNumber.ONE).exp());
    }

    @Test
    void largeNumbersAreWorkedOutQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            final ExactNumber big = ExactNumber.of(new BigDecimal(BigInteger.valueOf(2).pow(1000)))
                    .divide(ExactNumber.of(new BigDecimal(BigInteger.valueOf(3).pow(1000))));
            assertEquals("-1000ln(3/2)", ExactLogarithm.ln(big).orElseThrow().toString());
            assertEquals("100ln(2)", ExactLogarithm.ln(ExactNumber.of(new BigDecimal(BigInteger.TWO.pow(100)))).orElseThrow().toString());
            ExactValue sum = ExactNumber.ZERO;
            for (int k = 1; k <= 1000; k++) {
                sum = ExactArithmetic.add(sum, ln(2)).orElseThrow();
            }
            assertEquals("1000ln(2)", sum.toString());
        });
    }
}
