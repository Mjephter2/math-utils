package io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials;

/**
 * The result of polynomial long division, as returned by {@link PolynomialFunction#divideBy}:
 * dividend = quotient · divisor + remainder, where the remainder has a lower degree than the
 * divisor.
 *
 * @param quotient the quotient
 * @param remainder the remainder (the zero polynomial when the divisor divides exactly)
 */
public record PolynomialDivision(PolynomialFunction quotient, PolynomialFunction remainder) {

    /**
     * Checks that both parts are given.
     * @param quotient the quotient
     * @param remainder the remainder (the zero polynomial when the divisor divides exactly)
     * @throws IllegalArgumentException when the quotient or the remainder is null
     */
    public PolynomialDivision {
        if (quotient == null || remainder == null) {
            throw new IllegalArgumentException("The quotient and the remainder cannot be null");
        }
    }
}
