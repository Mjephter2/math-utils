package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Takes derivatives one after another while keeping each one small, as Taylor polynomials need.
 * A plain derivative of a quotient follows the quotient rule and doubles in size every time, so
 * the 20th derivative of 1/(1 - x) would not fit in memory.
 */
public final class RepeatedDerivatives {

    /** How small, beside the largest coefficient divided, a remainder must be to count as 0. */
    private static final double TOLERANCE = 1e-9;

    private RepeatedDerivatives() {
    }

    /**
     * {@return the derivative of f, kept small} When f is a polynomial P over a polynomial D (a
     * constant, a polynomial or a product of only those counts as a polynomial), the result is a
     * polynomial over a polynomial: with g = gcd(D, D'), (P/D)' = (P'·(D/g) - P·(D'/g)) / (D·(D/g)),
     * so the k-th derivative of 1/(1 - x) is k!/(1 - x)^(k+1). The denominator keeps every root of
     * D, so the domain does not change. Any other function gives its simplified derivative.
     * @param f the function to differentiate
     */
    public static UnivariateFunction next(final UnivariateFunction f) {
        if (f instanceof RationalFunction fraction) {
            final double[] p = coefficients(fraction.getNumerator());
            final double[] d = coefficients(fraction.getDenominator());
            if (p != null && d != null && d.length >= 2) {
                return derivative(p, d, fraction.getVarName() == null ? "x" : fraction.getVarName());
            }
        }
        return f.derivative().simplify();
    }

    private static RationalFunction derivative(final double[] p, final double[] d, final String variable) {
        final double[] dPrime = derivative(d);
        final double[] g = commonFactor(d, dPrime);
        final double[] reducedD = divide(d, g)[0];
        final double[] top = subtract(multiply(derivative(p), reducedD), multiply(p, divide(dPrime, g)[0]));
        return RationalFunction.builder()
                .funcName("f")
                .varName(variable)
                .numerator(top.length == 0
                        ? ConstantFunction.builder().funcName("0").value(0).build()
                        : polynomial(top, variable))
                .denominator(polynomial(multiply(d, reducedD), variable))
                .build();
    }

    /**
     * {@return a common factor of a and b found by Euclid's algorithm, made monic} A remainder
     * whose coefficients are all below 1e-9 of the largest coefficient divided is taken as 0. The
     * factor is kept only when it divides both a and b to that tolerance; otherwise it is 1.
     * Coefficients are indexed by exponent, with a nonzero last one.
     */
    static double[] commonFactor(final double[] a, final double[] b) {
        final double[] one = {1.0};
        double[] x = a;
        double[] y = b;
        while (y.length > 1) {
            final double[] remainder = divide(x, y)[1];
            x = y;
            y = negligible(remainder, x) ? new double[0] : trimmed(remainder);
        }
        if (y.length == 1) {
            return one;
        }
        final double[] monic = new double[x.length];
        for (int i = 0; i < x.length; i++) {
            monic[i] = x[i] / x[x.length - 1];
        }
        for (final double[] c : new double[][]{a, b}) {
            if (!negligible(divide(c, monic)[1], c)) {
                return one;
            }
        }
        return monic;
    }

    /** {@return whether every coefficient of remainder is below 1e-9 of the largest one of scale} */
    private static boolean negligible(final double[] remainder, final double[] scale) {
        double largest = 0;
        for (final double c : scale) {
            largest = Math.max(largest, Math.abs(c));
        }
        for (final double c : remainder) {
            if (Math.abs(c) > TOLERANCE * largest) {
                return false;
            }
        }
        return true;
    }

    /**
     * {@return the coefficients, indexed by exponent and without zero leading ones, of a constant, a
     * polynomial, or a product of only those such as 2·x·(x + 1); null for any other function}
     */
    static double[] coefficients(final UnivariateFunction function) {
        if (function instanceof ConstantFunction) {
            return trimmed(new double[]{function.evaluate(0.0)});
        }
        if (function instanceof PolynomialFunction polynomial) {
            final int degree = polynomial.getTerms().stream().mapToInt(PolynomialTerm::getExponent).max().orElse(0);
            final double[] coefficients = new double[degree + 1];
            for (final PolynomialTerm term : polynomial.getTerms()) {
                coefficients[term.getExponent()] += term.getCoefficient();
            }
            return trimmed(coefficients);
        }
        if (!(function instanceof CompositeFunction product)
                || !product.getRadicalFactors().isEmpty() || !product.getExponentialFunctions().isEmpty()
                || !product.getRationalFunctions().isEmpty() || !product.getTrigonometricFunctions().isEmpty()
                || !product.getOthers().isEmpty()) {
            return null;
        }
        double[] coefficients = {1.0};
        for (final UnivariateFunction factor : product.getPolynomialFactors()) {
            coefficients = multiply(coefficients, coefficients(factor));
        }
        for (final UnivariateFunction factor : product.getConstantFunctions()) {
            coefficients = multiply(coefficients, coefficients(factor));
        }
        return trimmed(coefficients);
    }

    private static double[] derivative(final double[] c) {
        final double[] derivative = new double[Math.max(c.length - 1, 0)];
        for (int i = 1; i < c.length; i++) {
            derivative[i - 1] = i * c[i];
        }
        return derivative;
    }

    /** {@return the product a·b; b is never the zero polynomial here} */
    private static double[] multiply(final double[] a, final double[] b) {
        if (a.length == 0) {
            return a;
        }
        final double[] product = new double[a.length + b.length - 1];
        for (int i = 0; i < a.length; i++) {
            for (int j = 0; j < b.length; j++) {
                product[i + j] += a[i] * b[j];
            }
        }
        return product;
    }

    private static double[] subtract(final double[] a, final double[] b) {
        final double[] difference = Arrays.copyOf(a, Math.max(a.length, b.length));
        for (int i = 0; i < b.length; i++) {
            difference[i] -= b[i];
        }
        return trimmed(difference);
    }

    /** {@return {quotient, remainder} of long division, with deg remainder &lt; deg divisor} */
    private static double[][] divide(final double[] dividend, final double[] divisor) {
        final int divisorDegree = divisor.length - 1;
        final double[] remainder = Arrays.copyOf(dividend, Math.max(dividend.length, divisor.length));
        final double[] quotient = new double[Math.max(dividend.length - divisorDegree, 0)];
        for (int k = quotient.length - 1; k >= 0; k--) {
            final double factor = remainder[k + divisorDegree] / divisor[divisorDegree];
            quotient[k] = factor;
            for (int i = 0; i <= divisorDegree; i++) {
                remainder[k + i] -= factor * divisor[i];
            }
            remainder[k + divisorDegree] = 0;
        }
        return new double[][]{quotient, Arrays.copyOf(remainder, divisorDegree)};
    }

    private static double[] trimmed(final double[] c) {
        int length = c.length;
        while (length > 0 && c[length - 1] == 0) {
            length--;
        }
        return Arrays.copyOf(c, length);
    }

    private static PolynomialFunction polynomial(final double[] c, final String variable) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        for (int k = c.length - 1; k >= 0; k--) {
            if (c[k] != 0) {
                terms.add(new PolynomialTerm(c[k], variable, k));
            }
        }
        return new PolynomialFunction(terms, "p", variable);
    }
}
