package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;

import java.util.Arrays;
import java.util.List;

/**
 * A polynomial in one variable with exact coefficients.
 * @param coefficients the coefficients from the constant up, where the last one is not 0; none for the polynomial 0
 */
record ExactPolynomial(List<ExactNumber> coefficients) {

    static final ExactPolynomial ZERO = new ExactPolynomial(List.of());

    static final ExactPolynomial ONE = constant(ExactNumber.ONE);

    /** A quotient and what is left over. */
    record Division(ExactPolynomial quotient, ExactPolynomial remainder) {
    }

    ExactPolynomial {
        int size = coefficients.size();
        while (size > 0 && coefficients.get(size - 1).signum() == 0) {
            size--;
        }
        coefficients = List.copyOf(coefficients.subList(0, size));
    }

    static ExactPolynomial constant(final ExactNumber value) {
        return new ExactPolynomial(List.of(value));
    }

    /** {@return the degree, or -1 for the polynomial 0} */
    int degree() {
        return this.coefficients.size() - 1;
    }

    boolean isZero() {
        return this.coefficients.isEmpty();
    }

    /** {@return the coefficient of a power, 0 above the degree} */
    ExactNumber coefficient(final int power) {
        return power <= degree() ? this.coefficients.get(power) : ExactNumber.ZERO;
    }

    /** {@return the coefficient of the highest power of a polynomial other than 0} */
    ExactNumber leading() {
        return this.coefficients.get(degree());
    }

    ExactPolynomial plus(final ExactPolynomial other) {
        final ExactNumber[] sum = new ExactNumber[Math.max(degree(), other.degree()) + 1];
        Arrays.setAll(sum, i -> coefficient(i).add(other.coefficient(i)));
        return new ExactPolynomial(List.of(sum));
    }

    ExactPolynomial minus(final ExactPolynomial other) {
        return plus(other.times(ExactNumber.of(-1)));
    }

    ExactPolynomial times(final ExactNumber factor) {
        return new ExactPolynomial(this.coefficients.stream().map(factor::multiply).toList());
    }

    ExactPolynomial times(final ExactPolynomial other) {
        if (isZero() || other.isZero()) {
            return ZERO;
        }
        final ExactNumber[] product = new ExactNumber[degree() + other.degree() + 1];
        Arrays.fill(product, ExactNumber.ZERO);
        for (int i = 0; i <= degree(); i++) {
            for (int j = 0; j <= other.degree(); j++) {
                product[i + j] = product[i + j].add(coefficient(i).multiply(other.coefficient(j)));
            }
        }
        return new ExactPolynomial(List.of(product));
    }

    ExactPolynomial power(final int exponent) {
        ExactPolynomial power = ONE;
        for (int i = 0; i < exponent; i++) {
            power = power.times(this);
        }
        return power;
    }

    /** {@return the quotient and the remainder of a division by a polynomial other than 0} */
    Division divide(final ExactPolynomial divisor) {
        final ExactNumber[] rest = this.coefficients.toArray(ExactNumber[]::new);
        final ExactNumber[] quotient = new ExactNumber[Math.max(0, degree() - divisor.degree() + 1)];
        for (int i = quotient.length - 1; i >= 0; i--) {
            quotient[i] = rest[i + divisor.degree()].divide(divisor.leading());
            for (int j = 0; j <= divisor.degree(); j++) {
                rest[i + j] = rest[i + j].subtract(quotient[i].multiply(divisor.coefficient(j)));
            }
        }
        return new Division(new ExactPolynomial(List.of(quotient)), new ExactPolynomial(List.of(rest)));
    }

    /** {@return the polynomial of the highest degree that divides this one and another, with 1 as its first coefficient} */
    ExactPolynomial commonFactor(final ExactPolynomial other) {
        ExactPolynomial a = this;
        ExactPolynomial b = other;
        while (!b.isZero()) {
            final ExactPolynomial rest = a.divide(b).remainder();
            a = b;
            // smaller numbers, and the same factors
            b = rest.isZero() ? rest : rest.monic();
        }
        return a.monic();
    }

    /** {@return this polynomial divided by its first coefficient, which is not 0} */
    ExactPolynomial monic() {
        return times(ExactNumber.ONE.divide(leading()));
    }

    ExactPolynomial derivative() {
        final ExactNumber[] derivative = new ExactNumber[Math.max(0, degree())];
        Arrays.setAll(derivative, i -> coefficient(i + 1).multiply(ExactNumber.of(i + 1)));
        return new ExactPolynomial(List.of(derivative));
    }

    /**
     * {@return the polynomial R of a lower degree than the modulus for which R times this one leaves the rest 1}
     * @param modulus a polynomial that has no factor in common with this one
     */
    ExactPolynomial inverse(final ExactPolynomial modulus) {
        ExactPolynomial a = modulus;
        ExactPolynomial b = divide(modulus).remainder();
        ExactPolynomial before = ZERO;
        ExactPolynomial factor = ONE;
        while (b.degree() > 0) {
            final Division division = a.divide(b);
            final ExactPolynomial next = before.minus(division.quotient().times(factor));
            a = b;
            b = division.remainder();
            before = factor;
            factor = next;
        }
        return factor.times(ExactNumber.ONE.divide(b.leading())).divide(modulus).remainder();
    }
}
