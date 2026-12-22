package io.github.mjephter2.mathutils.core;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import io.github.mjephter2.mathutils.parser.Functions;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for adding and multiplying exact values of any kind with {@link ExactValue#plus} and
 * {@link ExactValue#times}: fractions, roots, powers of e, π and other bases, and logarithms.
 */
class ExactValueArithmeticTests {

    private static final ExactValue LN_2 = ExactLogarithm.ln(ExactNumber.of(2)).orElseThrow();
    private static final ExactValue E = ExactPower.exp(ExactNumber.ONE);

    private static ExactNumber root(final long n) {
        return ExactNumber.of(n).sqrt().orElseThrow();
    }

    private static String text(final Optional<ExactValue> value) {
        return value.map(Object::toString).orElse("none");
    }

    @Test
    void fractionsAndRootsOfOneNumberAddAndMultiply() {
        assertEquals("1/2", text(ExactNumber.fraction(1, 3).plus(ExactNumber.fraction(1, 6))));
        assertEquals("3√2", text(root(2).plus(root(8))));
        assertEquals("1 + √2", text(ExactNumber.ONE.plus(root(2))));
        assertEquals("4", text(root(2).times(root(8))));
        assertEquals("-2/9", text(ExactNumber.fraction(1, 3).times(ExactNumber.fraction(-2, 3))));
        assertEquals("none", text(root(2).plus(root(3))));
    }

    @Test
    void differentRootsMultiply() {
        assertEquals("√6", text(root(2).times(root(3))));
        assertEquals("4√3", text(root(24).times(root(2))));
        final ExactNumber minusRootTwo = root(2).negate();
        assertEquals("-√6", text(minusRootTwo.times(root(3))));
        assertEquals("-√6", text(root(3).times(minusRootTwo)));
        assertEquals("√6", text(minusRootTwo.times(root(3).negate())));
        assertEquals("√6/8", text(root(2).divide(ExactNumber.of(4)).times(root(3).divide(ExactNumber.of(2)))));
        // (1 + √2) · √3 would be √3 + √6
        assertEquals("none", text(ExactNumber.ONE.add(root(2)).times(root(3))));
        assertEquals("none", text(root(3).times(ExactNumber.ONE.add(root(2)))));
    }

    @Test
    void differentRootsDivide() {
        assertEquals("√6/3", text(ExactArithmetic.divide(root(2), root(3))));
        assertEquals("-√6/2", text(ExactArithmetic.divide(root(3).negate(), root(2))));
        assertEquals("none", text(ExactArithmetic.divide(ExactNumber.ONE.add(root(2)), root(3))));
    }

    /** Every product and quotient of ±√m and √n with m and n from 1 to 60, against doubles. */
    @Test
    void productsAndQuotientsOfRootsMatchDoubles() {
        for (int m = 1; m <= 60; m++) {
            for (int n = 1; n <= 60; n++) {
                final ExactNumber x = m % 2 == 0 ? root(m) : root(m).negate();
                assertEquals(x.doubleValue() * Math.sqrt(n), x.times(root(n)).orElseThrow().doubleValue(), 1e-12);
                assertEquals(x.doubleValue() / Math.sqrt(n),
                        ExactArithmetic.divide(x, root(n)).orElseThrow().doubleValue(), 1e-12);
            }
        }
    }

    @Test
    void powersWithRootsMultiply() {
        final ExactValue cubeRoot = ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(1, 3));
        final ExactValue rootThree = root(3).times(cubeRoot).orElseThrow();
        assertEquals("3·2^(2/3)", text(rootThree.times(rootThree)));
        assertEquals("√3·2^(2/3)", text(rootThree.times(cubeRoot)));
        assertEquals("√6·e^2", text(root(2).times(E).flatMap(x -> root(3).times(E).flatMap(x::times))));
        // √3·e · √2·e^(-1), where the powers cancel
        assertEquals("√6", text(root(3).times(E).flatMap(x -> root(2).times(ExactPower.exp(ExactNumber.of(-1)))
                .flatMap(x::times))));
    }

    @Test
    void powersAddToPowersOfTheSameBaseAndToFractions() {
        assertEquals("2e", text(E.plus(E)));
        assertEquals("e + 1", text(E.plus(ExactNumber.ONE)));
        assertEquals("e + 1", text(ExactNumber.ONE.plus(E)));
        assertEquals("3e^2/2", text(ExactPower.exp(ExactNumber.of(2)).times(ExactNumber.fraction(3, 2))));
        assertEquals("2π", text(ExactPower.pi().plus(ExactPower.pi())));
        assertEquals("none", text(E.plus(ExactPower.pi())));
        assertEquals("none", text(E.plus(root(2))));
    }

    @Test
    void logarithmsAddToLogarithmsAndFractions() {
        assertEquals("2ln(2)", text(LN_2.plus(LN_2)));
        assertEquals("2ln(2)", text(LN_2.times(ExactNumber.of(2))));
        assertEquals("ln(2) - 1", text(LN_2.plus(ExactNumber.of(-1))));
        assertEquals("none", text(E.plus(LN_2)));
        assertEquals("none", text(E.times(LN_2)));
    }

    @Test
    void theAreaPartsOfACubeRootTimesALineAddUpExactly() {
        // ∛x·(x - 4) is below the axis from 0 to 4 and above it from 4 to 8
        final UnivariateFunction f = Functions.parseUnivariate("x^(1/3) (x - 4)");
        final ExactValue below = f.exactIntegral(ExactNumber.ZERO, ExactNumber.of(4)).orElseThrow();
        final ExactValue above = f.exactIntegral(ExactNumber.of(4), ExactNumber.of(8)).orElseThrow();
        final ExactValue total = below.times(ExactNumber.of(-1)).flatMap(above::plus).orElseThrow();
        assertEquals("(72·2^(2/3) + 48)/7", total.toString());
        assertEquals(Math.abs(below.doubleValue()) + above.doubleValue(), total.doubleValue(), 1e-12);
    }

    @Test
    void theAreaPartsOfALogarithmAddUpExactly() {
        final UnivariateFunction f = Functions.parseUnivariate("ln(x)");
        final ExactValue below = f.exactIntegral(ExactNumber.fraction(1, 2), ExactNumber.ONE).orElseThrow();
        final ExactValue above = f.exactIntegral(ExactNumber.ONE, ExactNumber.of(2)).orElseThrow();
        final ExactValue total = below.times(ExactNumber.of(-1)).flatMap(above::plus).orElseThrow();
        assertEquals("(3ln(2) - 1)/2", total.toString());
        assertEquals(Math.abs(below.doubleValue()) + above.doubleValue(), total.doubleValue(), 1e-12);
    }

    @Test
    void largeNumbersAddQuickly() {
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            final ExactValue huge = ExactNumber.of(new java.math.BigDecimal(BigInteger.TEN.pow(5000).add(BigInteger.ONE)));
            ExactValue sum = ExactNumber.ZERO;
            for (int i = 0; i < 1000; i++) {
                sum = sum.plus(huge).orElseThrow();
            }
            assertTrue(sum.toString().startsWith("1000"));
            assertEquals(1, sum.signum());
            ExactValue powers = E;
            for (int i = 0; i < 1000; i++) {
                powers = powers.plus(E).orElseThrow();
            }
            assertEquals("1001e", powers.toString());
        });
    }
}
