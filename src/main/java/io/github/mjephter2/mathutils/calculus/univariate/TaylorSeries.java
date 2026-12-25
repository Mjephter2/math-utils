package io.github.mjephter2.mathutils.calculus.univariate;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.internal.RepeatedDerivatives;
import io.github.mjephter2.mathutils.internal.Steps;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Taylor polynomials of functions of one variable: the polynomial of a given degree that matches
 * a function and its derivatives at a point, such as 1 + x + x²/2 for eˣ around 0 to degree 2.
 *
 * <p>The polynomial is Σ f⁽ᵏ⁾(a) / k! · (x - a)ᵏ for k up to the degree. The derivatives are
 * exact (taken symbolically, then evaluated at the point), and the result is written out in
 * powers of x, so (x - 1)² becomes x² - 2x + 1. For functions of several variables, see
 * {@link io.github.mjephter2.mathutils.calculus.multivariate.MultivariateTaylorSeries}.
 */
public final class TaylorSeries {

    private TaylorSeries() {
    }

    /**
     * {@return the Taylor polynomial of a function of one variable around a point, as a polynomial in the
     * function's variable (x for a constant)}
     * @param center the point a the polynomial is built around
     * @param degree the highest power, 0 or more
     * @param function the function to expand
     * @throws NullPointerException when the function is null
     * @throws IllegalArgumentException when the center is not finite or the degree is below 0
     * @throws ArithmeticException when the function or one of its derivatives is not a finite
     * number at the center, or the function jumps there, as ⌊x⌋ does at every whole number
     * Any exception thrown when taking a derivative is passed on unchanged.
     */
    public static PolynomialFunction taylorPolynomial(final UnivariateFunction function, final double center, final int degree) {
        Objects.requireNonNull(function, "function");
        if (!Double.isFinite(center)) {
            throw new IllegalArgumentException("The center must be finite, got " + center);
        }
        checkDegree(degree);
        if (Steps.in(function) && jumpsAt(function, center)) {
            throw new ArithmeticException("The function jumps at the center, so it has no derivatives there");
        }
        // coefficients in powers of (x - center)
        final double[] coefficients = new double[degree + 1];
        UnivariateFunction derivative = function;
        double factorial = 1;
        for (int k = 0; k <= degree; k++) {
            if (k > 0) {
                derivative = RepeatedDerivatives.next(derivative);
                factorial *= k;
            }
            coefficients[k] = finite(derivative.evaluate(center), k) / factorial;
        }
        // rewrite p(x - center) in powers of x (Taylor shift)
        for (int i = 0; i < degree; i++) {
            for (int j = degree - 1; j >= i; j--) {
                coefficients[j] -= center * coefficients[j + 1];
            }
        }
        final String variable = function.getVarName() == null ? "x" : function.getVarName();
        final List<PolynomialTerm> terms = new ArrayList<>();
        for (int k = 0; k <= degree; k++) {
            if (coefficients[k] != 0) {
                terms.add(new PolynomialTerm(coefficients[k], variable, k));
            }
        }
        return new PolynomialFunction(terms, "T" + degree + "_" + function.getFuncName(), variable);
    }

    /**
     * {@return f, f', f'', ... up to the given order, as the Taylor polynomials use them} Each one is
     * kept small: a polynomial over a polynomial stays one, with common factors of the denominator
     * and its derivative divided out (the k-th derivative of 1/(1 - x) is k!/(1 - x)^(k+1)), and
     * every other derivative is simplified. Plain repeated {@link UnivariateFunction#derivative()}
     * calls can double in size each time.
     * @param function the function to differentiate
     * @param order the highest derivative, from 0
     * @throws NullPointerException when the function is null
     * @throws IllegalArgumentException when the order is below 0
     * Any exception thrown when taking a derivative is passed on unchanged.
     */
    public static List<UnivariateFunction> derivatives(final UnivariateFunction function, final int order) {
        Objects.requireNonNull(function, "function");
        checkDegree(order);
        final List<UnivariateFunction> derivatives = new ArrayList<>(order + 1);
        derivatives.add(function);
        for (int k = 1; k <= order; k++) {
            derivatives.add(RepeatedDerivatives.next(derivatives.get(k - 1)));
        }
        return List.copyOf(derivatives);
    }

    private static boolean jumpsAt(final UnivariateFunction function, final double center) {
        final double size = Math.max(1, Math.abs(center));
        return Jumps.in(function, center - 1e-10 * size, center + 1e-10 * size).stream()
                .anyMatch(jump -> Math.abs(jump.x() - center) <= 1e-12 * size);
    }

    private static void checkDegree(final int degree) {
        if (degree < 0) {
            throw new IllegalArgumentException("The degree must be 0 or more, got " + degree);
        }
    }

    private static double finite(final double value, final int order) {
        if (!Double.isFinite(value)) {
            throw new ArithmeticException("Derivative " + order + " is not finite at the center (value: " + value + ")");
        }
        return value;
    }
}
