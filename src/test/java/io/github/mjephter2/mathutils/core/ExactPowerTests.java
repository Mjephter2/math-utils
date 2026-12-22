package io.github.mjephter2.mathutils.core;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExactPowerTests {

    private static final ExactNumber TWO = ExactNumber.of(2);
    private static final ExactNumber THIRD = ExactNumber.fraction(1, 3);

    private static ExactPower ePower(final long exponent) {
        return (ExactPower) ExactPower.exp(ExactNumber.of(exponent));
    }

    @Test
    void ePowersAreWrittenWithTheirExponent() {
        assertEquals("e^2", ePower(2).toString());
        assertEquals("e^{2}", ePower(2).toLatex());
        assertEquals("e^(-1)", ePower(-1).toString());
        assertEquals("e^{-1}", ePower(-1).toLatex());
        assertEquals("e^(1/3)", ExactPower.exp(THIRD).toString());
        assertEquals("e^{\\frac{1}{3}}", ExactPower.exp(THIRD).toLatex());
        assertEquals(Math.exp(2), ePower(2).doubleValue());
    }

    @Test
    void eToThePowerZeroIsOne() {
        assertEquals(ExactNumber.ONE, ExactPower.exp(ExactNumber.ZERO));
    }

    @Test
    void powersWithAnExactFormGiveAnExactNumber() {
        assertEquals(ExactNumber.of(8), ExactPower.power(TWO, ExactNumber.of(3)));
        assertEquals(ExactNumber.fraction(1, 8), ExactPower.power(TWO, ExactNumber.of(-3)));
        assertEquals(ExactNumber.of(2), ExactPower.power(ExactNumber.of(4), ExactNumber.fraction(1, 2)));
        assertEquals("2√2", ExactPower.power(ExactNumber.of(8), ExactNumber.fraction(1, 2)).toString());
        assertEquals("√2/4", ExactPower.power(TWO, ExactNumber.fraction(-3, 2)).toString());
        assertEquals(ExactNumber.ONE, ExactPower.power(TWO, ExactNumber.ZERO));
        assertEquals(ExactNumber.ONE, ExactPower.power(ExactNumber.ONE, THIRD));
    }

    @Test
    void eToThePowerOneIsWrittenAsE() {
        assertEquals("e", ePower(1).toString());
        assertEquals("e", ePower(1).toLatex());
        assertEquals("(e - 1)/2", ePower(1).add(ExactNumber.of(-1)).divide(TWO).toString());
        assertEquals("\\frac{e - 1}{2}", ePower(1).add(ExactNumber.of(-1)).divide(TWO).toLatex());
        assertEquals("3e", ePower(1).multiply(ExactNumber.of(3)).toString());
    }

    @Test
    void aFractionalRootOfTheBaseGivesAFraction() {
        assertEquals(ExactNumber.of(2), ExactPower.power(ExactNumber.of(8), THIRD));
        assertEquals(ExactNumber.fraction(4, 9), ExactPower.power(ExactNumber.fraction(8, 27), ExactNumber.fraction(2, 3)));
        assertEquals(ExactNumber.fraction(1, 4), ExactPower.power(ExactNumber.of(8), ExactNumber.fraction(-2, 3)));
        assertEquals("(8/9)^(1/3)", ExactPower.power(ExactNumber.fraction(8, 9), THIRD).toString());
        assertEquals("(9/8)^(1/3)", ExactPower.power(ExactNumber.fraction(9, 8), THIRD).toString());
        assertEquals("2^(3/65)", ExactPower.power(ExactNumber.of(8), ExactNumber.fraction(1, 65)).toString());
        assertEquals("2^65", ExactPower.power(ExactNumber.of(8), ExactNumber.fraction(65, 3)).toString());
    }

    @Test
    void aRootOfAVeryLargeBaseIsFoundQuickly() {
        final ExactNumber huge = ExactNumber.of(new BigDecimal("1" + "0".repeat(600)));
        assertTimeoutPreemptively(java.time.Duration.ofSeconds(1), () -> assertEquals(
                ExactNumber.of(new BigDecimal("1" + "0".repeat(10))),
                ExactPower.power(huge, ExactNumber.fraction(1, 60))));
    }

    @Test
    void otherPowersStayPowers() {
        assertEquals("2^(1/3)", ExactPower.power(TWO, THIRD).toString());
        assertEquals("2^{\\frac{1}{3}}", ExactPower.power(TWO, THIRD).toLatex());
        assertEquals("(3/2)^(1/3)", ExactPower.power(ExactNumber.fraction(3, 2), THIRD).toString());
        assertEquals("\\left(\\frac{3}{2}\\right)^{\\frac{1}{3}}",
                ExactPower.power(ExactNumber.fraction(3, 2), THIRD).toLatex());
        assertEquals(Math.cbrt(2), ExactPower.power(TWO, THIRD).doubleValue(), 1e-15);
    }

    @Test
    void aLargeWholeExponentStaysAPower() {
        assertEquals("2^65", ExactPower.power(TWO, ExactNumber.of(65)).toString());
        assertEquals("2^(-65)", ExactPower.power(TWO, ExactNumber.of(-65)).toString());
        assertEquals("2^(131/2)", ExactPower.power(TWO, ExactNumber.fraction(131, 2)).toString());
    }

    @Test
    void theLargestWholeExponentIsWorkedOutQuickly() {
        assertTimeoutPreemptively(java.time.Duration.ofSeconds(1), () -> {
            final ExactValue power = ExactPower.power(ExactNumber.fraction(999_999, 1_000_000), ExactNumber.of(-64));
            assertTrue(power instanceof ExactNumber);
            assertEquals(Math.pow(0.999999, -64), power.doubleValue(), 1e-12);
        });
    }

    @Test
    void addingAFractionKeepsThePowerFirst() {
        assertEquals("e^2 + 1", ePower(2).add(ExactNumber.ONE).toString());
        assertEquals("e^{2} + 1", ePower(2).add(ExactNumber.ONE).toLatex());
        assertEquals("e^2 - 1", ePower(2).add(ExactNumber.of(-1)).toString());
        assertEquals(ePower(2), ePower(2).add(ExactNumber.ONE).add(ExactNumber.of(-1)));
    }

    @Test
    void dividingGivesAFraction() {
        final ExactPower half = ePower(3).add(ExactNumber.of(-1)).divide(TWO);
        assertEquals("(e^3 - 1)/2", half.toString());
        assertEquals("\\frac{e^{3} - 1}{2}", half.toLatex());
        assertEquals((Math.exp(3) - 1) / 2, half.doubleValue(), 1e-14);
        assertEquals("e^2/3", ePower(2).divide(ExactNumber.of(3)).toString());
        assertEquals("\\frac{e^{2}}{3}", ePower(2).divide(ExactNumber.of(3)).toLatex());
    }

    @Test
    void aNegativeCoefficientPutsTheWholeNumberFirst() {
        final ExactValue negative = ePower(2).multiply(ExactNumber.of(-1));
        assertEquals("-e^2", negative.toString());
        assertEquals("-e^{2}", negative.toLatex());
        assertEquals("1 - e^2", ((ExactPower) negative).add(ExactNumber.ONE).toString());
        assertEquals("1 - e^{2}", ((ExactPower) negative).add(ExactNumber.ONE).toLatex());
        assertEquals("(1 - e^2)/3", ((ExactPower) negative).add(ExactNumber.ONE).divide(ExactNumber.of(3)).toString());
        assertEquals("-e^2/3", ((ExactPower) negative).divide(ExactNumber.of(3)).toString());
        assertEquals("-\\frac{e^{2}}{3}", ((ExactPower) negative).divide(ExactNumber.of(3)).toLatex());
        assertEquals(-1, negative.signum());
    }

    @Test
    void aCoefficientIsWrittenBeforeThePower() {
        assertEquals("3e^2", ePower(2).multiply(ExactNumber.of(3)).toString());
        assertEquals("3e^{2}", ePower(2).multiply(ExactNumber.of(3)).toLatex());
        final ExactValue scaled = ExactPower.power(TWO, THIRD) instanceof ExactPower power ? power.multiply(ExactNumber.of(3)) : null;
        assertEquals("3·2^(1/3)", scaled.toString());
        assertEquals("3 \\cdot 2^{\\frac{1}{3}}", scaled.toLatex());
    }

    @Test
    void timesZeroIsZero() {
        assertEquals(ExactNumber.ZERO, ePower(2).multiply(ExactNumber.ZERO));
    }

    @Test
    void aPowerIsNeverAFraction() {
        assertFalse(ePower(2).isRational());
        assertEquals(1, ePower(2).signum());
    }

    @Test
    void equalPowersAreEqual() {
        assertEquals(ePower(2), ePower(2));
        assertEquals(ePower(2).hashCode(), ePower(2).hashCode());
        assertNotEquals(ePower(2), ePower(3));
        assertNotEquals(ePower(2), ePower(2).add(ExactNumber.ONE));
        assertNotEquals(ePower(2), ePower(2).multiply(TWO));
        assertNotEquals(ePower(2), ePower(2).divide(TWO));
        assertNotEquals(ExactPower.power(TWO, THIRD), ExactPower.exp(THIRD));
        assertNotEquals(ExactPower.power(TWO, THIRD), ExactPower.power(ExactNumber.of(3), THIRD));
        assertNotEquals(ePower(2), "e^2");
    }

    @Test
    void onlyFractionsAreAccepted() {
        final ExactNumber root = TWO.sqrt().orElseThrow();
        assertThrows(IllegalArgumentException.class, () -> ExactPower.exp(null));
        assertThrows(IllegalArgumentException.class, () -> ExactPower.power(root, TWO));
        assertThrows(IllegalArgumentException.class, () -> ExactPower.power(ExactNumber.ZERO, THIRD));
        assertThrows(IllegalArgumentException.class, () -> ExactPower.power(ExactNumber.of(-2), THIRD));
        assertThrows(IllegalArgumentException.class, () -> ePower(2).add(root));
        assertThrows(IllegalArgumentException.class, () -> ePower(2).multiply(null));
        assertThrows(IllegalArgumentException.class, () -> ePower(2).divide(root));
        assertThrows(ArithmeticException.class, () -> ePower(2).divide(ExactNumber.ZERO));
    }

    @Test
    void aVeryLargeCoefficientIsKeptInFull() {
        final ExactNumber huge = ExactNumber.of(new BigDecimal("1" + "0".repeat(200)));
        final ExactPower big = ePower(2).add(huge);
        assertEquals("e^2 + 1" + "0".repeat(200), big.toString());
    }

    @Test
    void approximationsOfPowersAreRounded() {
        assertEquals("e^2 ≈ 7.3891", Latex.approximate(ePower(2)));
        assertEquals("e^{2} \\approx 7.3891", Latex.approximateLatex(ePower(2)));
    }

    @Test
    void powersOfTheSameBaseAndExponentAddUp() {
        final ExactPower e = (ExactPower) ExactPower.exp(ExactNumber.ONE);
        assertEquals("2e", e.addPower(e).orElseThrow().toString());
        assertEquals(Optional.of(ExactNumber.ZERO), e.addPower((ExactPower) e.multiply(ExactNumber.of(-1))));
        // (e + 1)/2 + (e - 3)/2 = e - 1
        final ExactPower first = e.add(ExactNumber.ONE).divide(ExactNumber.of(2));
        final ExactPower second = e.add(ExactNumber.of(-3)).divide(ExactNumber.of(2));
        assertEquals("e - 1", first.addPower(second).orElseThrow().toString());
        // e - (e - 1) = 1
        assertEquals(Optional.of(ExactNumber.ONE), e.addPower((ExactPower) e.add(ExactNumber.of(-1)).multiply(ExactNumber.of(-1))));
        assertEquals(Optional.empty(), e.addPower((ExactPower) ExactPower.exp(ExactNumber.of(2))));
        assertEquals(Optional.empty(), e.addPower((ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(1, 3))));
    }

    @Test
    void barePowersOfTheSameBaseMultiply() {
        final ExactPower e = (ExactPower) ExactPower.exp(ExactNumber.ONE);
        assertEquals("e^2", e.multiplyPower(e).orElseThrow().toString());
        assertEquals(Optional.of(ExactNumber.ONE), e.multiplyPower((ExactPower) ExactPower.exp(ExactNumber.of(-1))));
        // (e/2)(3e^(1/2)) = 3e^(3/2)/2
        assertEquals("3e^(3/2)/2", e.divide(ExactNumber.of(2))
                .multiplyPower((ExactPower) ((ExactPower) ExactPower.exp(ExactNumber.fraction(1, 2))).multiply(ExactNumber.of(3))).orElseThrow().toString());
        final ExactPower cubeRoot = (ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(1, 3));
        assertEquals("2", cubeRoot.multiplyPower((ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(2, 3)))
                .orElseThrow().toString());
        assertEquals(Optional.empty(), e.multiplyPower(cubeRoot));
        assertEquals(Optional.empty(), e.add(ExactNumber.ONE).multiplyPower(e));
        assertEquals(Optional.empty(), e.multiplyPower(e.add(ExactNumber.ONE)));
    }

    @Test
    void piIsAPowerOfItsOwn() {
        final ExactPower pi = ExactPower.pi();
        assertEquals("π", pi.toString());
        assertEquals("\\pi", pi.toLatex());
        assertEquals(Math.PI, pi.doubleValue());
        assertEquals("π/2", pi.divide(ExactNumber.of(2)).toString());
        assertEquals("\\frac{\\pi}{2}", pi.divide(ExactNumber.of(2)).toLatex());
        assertEquals("-π/4", pi.multiply(ExactNumber.fraction(-1, 4)).toString());
        assertEquals("(π + 2)/2", pi.add(ExactNumber.of(2)).divide(ExactNumber.of(2)).toString());
        assertEquals("3π", pi.multiply(ExactNumber.of(3)).toString());
        assertEquals("2π", pi.addPower(pi).orElseThrow().toString());
        assertEquals("π^2", pi.multiplyPower(pi).orElseThrow().toString());
        assertEquals("\\pi^{2}", ExactPower.piPower(ExactNumber.of(2)).toLatex());
        assertEquals(ExactNumber.ONE, ExactPower.piPower(ExactNumber.ZERO));
        assertEquals(Math.PI * Math.PI, ExactPower.piPower(ExactNumber.of(2)).doubleValue(), 1e-12);
        // π and e are different bases
        final ExactPower e = (ExactPower) ExactPower.exp(ExactNumber.ONE);
        assertEquals(Optional.empty(), pi.addPower(e));
        assertEquals(Optional.empty(), pi.multiplyPower(e));
        assertNotEquals(pi, e);
        assertNotEquals(pi.hashCode(), e.hashCode());
        assertEquals(pi, ExactPower.piPower(ExactNumber.ONE));
        assertEquals(pi.hashCode(), ExactPower.piPower(ExactNumber.ONE).hashCode());
        assertThrows(IllegalArgumentException.class, () -> ExactPower.piPower(null));
    }

    @Test
    void rootsOfPowers() {
        final ExactPower square = (ExactPower) ExactPower.exp(ExactNumber.of(-2));
        assertEquals("e^(-1)", square.root(2).orElseThrow().toString());
        assertEquals("e^(-2)", square.root(1).orElseThrow().toString());
        assertEquals("2e^(3/2)", ((ExactPower) ((ExactPower) ExactPower.exp(ExactNumber.of(3))).multiply(ExactNumber.of(4))).root(2).orElseThrow().toString());
        assertEquals("2^(1/6)", ((ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(1, 3))).root(2)
                .orElseThrow().toString());
        assertEquals("π^(1/2)", ExactPower.pi().root(2).orElseThrow().toString());
    }

    @Test
    void rootsThatAreNotPowers() {
        final ExactPower e = (ExactPower) ExactPower.exp(ExactNumber.ONE);
        assertEquals(Optional.empty(), e.add(ExactNumber.ONE).root(2));
        assertEquals(Optional.empty(), ((ExactPower) e.multiply(ExactNumber.of(2))).root(2));
        assertEquals(Optional.empty(), ((ExactPower) e.multiply(ExactNumber.of(4))).root(3));
        assertEquals(Optional.empty(), ((ExactPower) e.multiply(ExactNumber.of(-1))).root(2));
        assertEquals(Optional.empty(), e.root(0));
    }

    @Test
    void powersAreWrittenWithTheSmallestBase() {
        assertEquals("2^(2/3)", ExactPower.power(ExactNumber.of(4), ExactNumber.fraction(1, 3)).toString());
        assertEquals("(2/3)^(2/3)", ExactPower.power(ExactNumber.fraction(4, 9), ExactNumber.fraction(1, 3)).toString());
        assertEquals("2^(5/7)", ExactPower.power(ExactNumber.of(32), ExactNumber.fraction(1, 7)).toString());
        assertEquals("12^(1/3)", ExactPower.power(ExactNumber.of(12), ExactNumber.fraction(1, 3)).toString());
        // a root too deep to be tried first, which the smallest base shows is a whole number
        assertEquals(ExactNumber.of(2), ExactPower.power(ExactNumber.of(new java.math.BigDecimal(java.math.BigInteger.TWO.pow(65))),
                ExactNumber.fraction(1, 65)));
        assertEquals(ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(2, 3)),
                ExactPower.power(ExactNumber.of(4), ExactNumber.fraction(1, 3)));
    }

    @Test
    void powersWhoseExponentsDifferByAWholeNumberAreAdded() {
        final ExactPower cubeRoot = (ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(1, 3));
        final ExactPower lower = (ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(-2, 3));
        final ExactPower higher = (ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(4, 3));
        // 2^(1/3) + 2^(-2/3) = (2 + 1)·2^(-2/3)
        assertEquals("3·2^(-2/3)", cubeRoot.addPower(lower).orElseThrow().toString());
        assertEquals("3·2^(-2/3)", lower.addPower(cubeRoot).orElseThrow().toString());
        assertEquals(Math.cbrt(2) + Math.pow(2, -2.0 / 3),
                cubeRoot.addPower(lower).orElseThrow().doubleValue(), 1e-12);
        // (2^(1/3) + 1) + 2^(4/3) = 3·2^(1/3) + 1
        assertEquals("3·2^(1/3) + 1", cubeRoot.add(ExactNumber.ONE).addPower(higher).orElseThrow().toString());
        // 2·2^(1/3) - 2^(4/3) = 0
        assertEquals(ExactNumber.ZERO, ((ExactPower) cubeRoot.multiply(ExactNumber.of(2)))
                .addPower((ExactPower) higher.multiply(ExactNumber.of(-1))).orElseThrow());
    }

    @Test
    void powersWhoseExponentsDoNotDifferByAWholeNumberAreNotAdded() {
        final ExactPower cubeRoot = (ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(1, 3));
        assertEquals(Optional.empty(), cubeRoot.addPower((ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(1, 5))));
        assertEquals(Optional.empty(), cubeRoot.addPower((ExactPower) ExactPower.power(ExactNumber.of(3), ExactNumber.fraction(4, 3))));
        assertEquals(Optional.empty(), cubeRoot.addPower((ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(3001, 3))));
        final ExactPower e = (ExactPower) ExactPower.exp(ExactNumber.ONE);
        assertEquals(Optional.empty(), e.addPower((ExactPower) ExactPower.exp(ExactNumber.of(2))));
    }

    @Test
    void powersAreMultipliedByMultiplesOfSquareRoots() {
        final ExactPower e = (ExactPower) ExactPower.exp(ExactNumber.fraction(-1, 2));
        final ExactNumber halfRootTwo = ExactNumber.fraction(1, 2).sqrt().orElseThrow();
        final ExactPower product = (ExactPower) e.multiplyRoot(halfRootTwo).orElseThrow();
        assertEquals("√2·e^(-1/2)/2", product.toString());
        assertEquals("\\frac{\\sqrt{2} \\cdot e^{-\\frac{1}{2}}}{2}", product.toLatex());
        assertEquals(Math.sqrt(0.5) * Math.exp(-0.5), product.doubleValue(), 1e-15);
        assertEquals(1, product.signum());
        // √2 times √2·e^(-1/2)/2 is e^(-1/2)
        assertEquals(e, product.multiplyRoot(ExactNumber.of(2).sqrt().orElseThrow()).orElseThrow());
        // √3 times √2·e^(-1/2)/2 is √6·e^(-1/2)/2, and 3√2 times it is 3e^(-1/2)
        assertEquals("√6·e^(-1/2)/2", product.multiplyRoot(ExactNumber.of(3).sqrt().orElseThrow()).orElseThrow().toString());
        assertEquals("3e^(-1/2)", product.multiplyRoot(ExactNumber.of(18).sqrt().orElseThrow()).orElseThrow().toString());
        assertEquals("3√2·e^(-1/2)", ((ExactPower) product.multiply(ExactNumber.of(6))).toString());
        assertEquals("-√2·e^(-1/2)/2", ((ExactPower) product.multiply(ExactNumber.of(-1))).toString());
        assertEquals("3√2·2^(1/3)", ((ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(1, 3)))
                .multiplyRoot(ExactNumber.of(18).sqrt().orElseThrow()).orElseThrow().toString());
        // fractions multiply as before
        assertEquals("3e^(-1/2)", e.multiplyRoot(ExactNumber.of(3)).orElseThrow().toString());
        // a number added to either factor
        assertEquals(Optional.empty(), e.add(ExactNumber.ONE).multiplyRoot(halfRootTwo));
        assertEquals(Optional.empty(), e.multiplyRoot(halfRootTwo.add(ExactNumber.ONE)));
        assertThrows(NullPointerException.class, () -> e.multiplyRoot(null));
    }

    @Test
    void powersWithARootKeepItThroughOtherOperations() {
        final ExactPower e = (ExactPower) ExactPower.exp(ExactNumber.ONE);
        final ExactPower rootTwoE = (ExactPower) e.multiplyRoot(ExactNumber.of(2).sqrt().orElseThrow()).orElseThrow();
        // 1/(√2·e) = √2·e^(-1)/2
        assertEquals("√2·e^(-1)/2", rootTwoE.reciprocal().orElseThrow().toString());
        assertEquals("√2·e + 1", rootTwoE.add(ExactNumber.ONE).toString());
        assertEquals("2√2·e", rootTwoE.addPower(rootTwoE).orElseThrow().toString());
        assertEquals(Optional.empty(), rootTwoE.addPower(e));
        assertEquals(Optional.empty(), e.addPower(rootTwoE));
        assertNotEquals(e, rootTwoE);
        assertNotEquals(e.hashCode(), rootTwoE.hashCode());
        assertEquals(rootTwoE, e.multiplyRoot(ExactNumber.of(2).sqrt().orElseThrow()).orElseThrow());
        assertEquals("√2·e^2", rootTwoE.multiplyPower(e).orElseThrow().toString());
        assertEquals("√2·e^2", e.multiplyPower(rootTwoE).orElseThrow().toString());
        assertEquals(Optional.empty(), rootTwoE.root(2));
        assertEquals(Optional.empty(), rootTwoE.naturalLogarithm());
        final ExactPower rootTwoPi = (ExactPower) ExactPower.pi().multiplyRoot(ExactNumber.of(2).sqrt().orElseThrow()).orElseThrow();
        assertEquals(Optional.empty(), rootTwoPi.piMultiple());
        final ExactPower two = (ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(1, 3));
        final ExactPower rootThreeTwo = (ExactPower) two.multiplyRoot(ExactNumber.of(3).sqrt().orElseThrow()).orElseThrow();
        // √3·2^(1/3) + √3·2^(-2/3) = 3√3·2^(-2/3), and the roots must match
        final ExactPower lower = (ExactPower) ((ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(-2, 3)))
                .multiplyRoot(ExactNumber.of(3).sqrt().orElseThrow()).orElseThrow();
        assertEquals("3√3·2^(-2/3)", rootThreeTwo.addPower(lower).orElseThrow().toString());
        assertEquals(Optional.empty(), rootThreeTwo.addPower((ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(-2, 3))));
    }

    @Test
    void eCanBeRaisedToANumberWithASquareRoot() {
        final ExactNumber root = TWO.sqrt().orElseThrow();
        final ExactNumber golden = ExactNumber.of(-3).add(ExactNumber.of(5).sqrt().orElseThrow()).divide(TWO);
        final ExactPower power = (ExactPower) ExactPower.exp(root);
        final ExactPower goldenPower = (ExactPower) ExactPower.exp(golden);
        assertEquals("e^(√2)", power.toString());
        assertEquals("e^{\\sqrt{2}}", power.toLatex());
        assertEquals("e^(-√2)", ExactPower.exp(root.negate()).toString());
        assertEquals("e^((-3 + √5)/2)", goldenPower.toString());
        assertEquals("e^{\\frac{-3 + \\sqrt{5}}{2}}", goldenPower.toLatex());
        assertEquals(Math.exp(Math.sqrt(2)), power.doubleValue(), 1e-12);
        assertEquals(Math.exp((-3 + Math.sqrt(5)) / 2), goldenPower.doubleValue(), 1e-12);
        assertEquals(Optional.of(root), power.naturalLogarithm());
        assertEquals(Optional.of(golden), goldenPower.naturalLogarithm());
        assertEquals("e^(-√2)", power.reciprocal().orElseThrow().toString());
        assertEquals("e^(√2/2)", power.root(2).orElseThrow().toString());
        assertEquals("e^(2√2)", power.multiplyPower(power).orElseThrow().toString());
        assertEquals(ExactNumber.ONE, power.multiplyPower((ExactPower) ExactPower.exp(root.negate())).orElseThrow());
        assertEquals("(3e^(√2) + 1)/2", ((ExactPower) power.multiply(ExactNumber.of(3))).add(ExactNumber.ONE).divide(TWO).toString());
        assertEquals(ExactPower.exp(root), ExactPower.exp(TWO.sqrt().orElseThrow()));
        assertNotEquals(ExactPower.exp(root), ExactPower.exp(golden));
    }

    @Test
    void powersOfEWhoseExponentsHoldDifferentSquareRootsAreNotMultiplied() {
        final ExactPower rootTwo = (ExactPower) ExactPower.exp(TWO.sqrt().orElseThrow());
        final ExactPower rootThree = (ExactPower) ExactPower.exp(ExactNumber.of(3).sqrt().orElseThrow());
        assertEquals(Optional.empty(), rootTwo.multiplyPower(rootThree));
        assertEquals("e^(2 + √2)", rootTwo.multiplyPower(ePower(2)).orElseThrow().toString());
    }

    @Test
    void largeSquareRootsInTheExponentAreQuick() {
        assertTimeoutPreemptively(java.time.Duration.ofSeconds(5), () -> {
            ExactPower power = (ExactPower) ExactPower.exp(ExactNumber.of(1_000_003).sqrt().orElseThrow());
            for (int i = 0; i < 1000; i++) {
                final ExactPower square = (ExactPower) power.multiplyPower(power).orElseThrow();
                power = (ExactPower) ((ExactPower) square.reciprocal().orElseThrow()).root(2).orElseThrow();
            }
            // the sign flips once per round, so after an even number of rounds it is positive again
            assertEquals("e^(√1000003)", power.toString());
        });
    }

    @Test
    void fractionsCanBeRaisedToANumberWithASquareRoot() {
        final ExactNumber root = TWO.sqrt().orElseThrow();
        final ExactPower ten = (ExactPower) ExactPower.power(ExactNumber.of(10), root);
        assertEquals("10^(√2)", ten.toString());
        assertEquals("10^{\\sqrt{2}}", ten.toLatex());
        assertEquals(Math.pow(10, Math.sqrt(2)), ten.doubleValue(), 1e-12);
        assertEquals("2^(2√2)", ExactPower.power(ExactNumber.of(4), root).toString());
        assertEquals("(3/2)^(-3√2)", ExactPower.power(ExactNumber.fraction(27, 8), root.negate()).toString());
        assertEquals(ExactNumber.ONE, ExactPower.power(ExactNumber.ONE, root));
        assertEquals(Optional.of(root), ten.logarithm(ExactNumber.of(10)));
        assertEquals("10^(-√2)", ten.reciprocal().orElseThrow().toString());
        assertEquals("10^(√2/2)", ten.root(2).orElseThrow().toString());
        assertEquals("10^(2√2)", ten.multiplyPower(ten).orElseThrow().toString());
        assertThrows(IllegalArgumentException.class, () -> ExactPower.power(TWO, null));
    }

    @Test
    void powersOfAFractionWithSquareRootsInTheExponentAreAddedOnlyWhenTheyDifferByAWholeNumber() {
        final ExactNumber root = TWO.sqrt().orElseThrow();
        final ExactPower low = (ExactPower) ExactPower.power(TWO, root);
        final ExactPower high = (ExactPower) ExactPower.power(TWO, root.add(ExactNumber.ONE));
        assertEquals("3·2^(√2)", low.addPower(high).orElseThrow().toString());
        assertEquals(Optional.empty(), low.addPower((ExactPower) ExactPower.power(TWO, ExactNumber.of(3).sqrt().orElseThrow())));
        assertEquals(Optional.empty(), low.addPower((ExactPower) ExactPower.power(TWO, root.add(root))));
        assertEquals(Optional.empty(), low.addPower((ExactPower) ExactPower.power(TWO, THIRD)));
    }

    @org.junit.jupiter.api.Nested
    class WholeFactorsOfTheBase {

        private ExactPower twoTo(final long numerator, final long denominator) {
            return (ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.fraction(numerator, denominator));
        }

        @Test
        void moveFromTheCoefficientIntoANegativeExponent() {
            assertEquals("5·2^(-7/5)", twoTo(-12, 5).multiply(ExactNumber.of(10)).toString());
            assertEquals("2^(2/3)", twoTo(-1, 3).multiply(ExactNumber.of(2)).toString());
            assertEquals("10^(2/3)", ((ExactPower) ExactPower.power(ExactNumber.of(10), ExactNumber.fraction(-7, 3)))
                    .multiply(ExactNumber.of(1000)).toString());
            assertEquals("3·2^(-1/3)", twoTo(-1, 3).multiply(ExactNumber.of(3)).toString());
            assertEquals(10 * Math.pow(2, -2.4), twoTo(-12, 5).multiply(ExactNumber.of(10)).doubleValue(), 1e-12);
        }

        @Test
        void moveFromTheDenominatorOutOfAnExponentAboveOne() {
            assertEquals("2^(1/3)", twoTo(7, 3).divide(ExactNumber.of(4)).toString());
            assertEquals("2^(1/3)/3", twoTo(7, 3).divide(ExactNumber.of(12)).toString());
            assertEquals("2^(1/3)/2", twoTo(1, 3).divide(ExactNumber.of(2)).toString());
            assertEquals("2^(7/3)", twoTo(7, 3).toString());
        }

        @Test
        void stayWhenANumberIsAddedOrTheBaseIsNotWhole() {
            assertEquals("2·2^(-1/3) + 2", twoTo(-1, 3).add(ExactNumber.ONE).multiply(ExactNumber.of(2)).toString());
            final ExactPower half = (ExactPower) ExactPower.power(ExactNumber.fraction(1, 2), ExactNumber.fraction(-1, 3));
            assertEquals("2·" + half, half.multiply(ExactNumber.of(2)).toString());
            assertEquals("2e^(-1/3)", ((ExactPower) ExactPower.exp(ExactNumber.fraction(-1, 3))).multiply(ExactNumber.of(2)).toString());
        }

        @Test
        void neverReachAnExponentOfZero() {
            final ExactPower tiny = (ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.of(-65));
            assertEquals("2^(-64)", tiny.multiply(ExactNumber.of(2)).toString());
            final ExactNumber twoToThe65 = ExactNumber.of(new java.math.BigDecimal(java.math.BigInteger.TWO.pow(65)));
            assertEquals("2·2^(-1)", tiny.multiply(twoToThe65).toString());
            assertEquals(1, tiny.multiply(twoToThe65).doubleValue(), 1e-12);
            final ExactPower big = (ExactPower) ExactPower.power(ExactNumber.of(2), ExactNumber.of(65));
            assertEquals("2^64", big.divide(ExactNumber.of(2)).toString());
        }
    }

    @Test
    void signOfNumbersTooSmallForADouble() {
        final ExactPower tiny = (ExactPower) ExactPower.exp(ExactNumber.of(-1000));
        assertEquals(0, tiny.doubleValue());
        assertEquals(1, tiny.signum());
        assertEquals(-1, tiny.multiply(ExactNumber.fraction(-2, 3)).signum());
        assertEquals(1, ExactPower.power(ExactNumber.fraction(1, 10), ExactNumber.fraction(2001, 2)).signum());
        assertEquals(1, ExactPower.piPower(ExactNumber.of(-1000)).signum());
        // √2·e^(-1000), and (1 - √2)·e^(-1000)
        final ExactNumber root = ExactNumber.of(2).sqrt().orElseThrow();
        assertEquals(1, tiny.multiplyRoot(root).orElseThrow().signum());
        assertEquals(-1, ExactScaledPower.of(ExactNumber.ONE.subtract(root), tiny).orElseThrow().signum());
        assertEquals(1, tiny.plus(ExactNumber.ONE).orElseThrow().signum());
        assertEquals(-1, tiny.plus(ExactNumber.of(-1)).orElseThrow().signum());
    }

    @Test
    void signOfNumbersTooLargeForADouble() {
        final ExactPower huge = (ExactPower) ExactPower.exp(ExactNumber.of(1000));
        assertEquals(1, huge.signum());
        assertEquals(-1, huge.multiply(ExactNumber.of(-3)).signum());
        assertEquals(1, huge.plus(ExactNumber.of(-5)).orElseThrow().signum());
        assertEquals(-1, huge.multiply(ExactNumber.of(-1)).plus(ExactNumber.of(5)).orElseThrow().signum());
    }
}
