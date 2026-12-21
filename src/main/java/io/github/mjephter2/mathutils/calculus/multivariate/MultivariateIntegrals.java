package io.github.mjephter2.mathutils.calculus.multivariate;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.internal.ExactPolynomials;
import io.github.mjephter2.mathutils.internal.NumericIntegration;
import io.github.mjephter2.mathutils.linalg.RealVector;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Numeric (approximate) integrals of functions of several variables over boxes, such as the
 * double integral of x·y over [0, 1] × [0, 2].
 *
 * <p>The integral is iterated: the first variable is integrated outermost and the last innermost,
 * each with adaptive Simpson's rule (as for the numeric integrals of functions of one variable).
 * For smooth functions the result is accurate to about the tolerance times the size of the box in
 * the outer variables. Each one-variable integral takes at least 33 samples, so the work grows
 * as a power of the number of variables: double and triple integrals are quick, while four or
 * more variables can take seconds. Functions that change fast or take large values need more
 * samples to reach an absolute tolerance; a larger tolerance makes those quicker. As with one
 * variable:
 * <ul>
 *   <li>equal bounds for a variable give 0, and reversed bounds give the negated integral;</li>
 *   <li>bounds must be finite: improper integrals are not supported;</li>
 *   <li>a function that is NaN (not a number) or infinite at a sample point throws an
 *   {@link ArithmeticException}, since the integral cannot be trusted there.</li>
 * </ul>
 *
 * <p>Every integral here is numeric, and each one is logged through {@code java.util.logging}
 * under the logger name {@link #LOGGER_NAME}: once at INFO per function class, and at FINE on
 * every call, as for the numeric fallbacks of functions of one variable.
 */
public final class MultivariateIntegrals {

    /** The tolerance used when none is given. */
    public static final double DEFAULT_TOLERANCE = 1e-8;

    /** Name of the logger used for the messages about numeric integrals. */
    public static final String LOGGER_NAME = MultivariateIntegrals.class.getName();

    private static final Logger LOGGER = Logger.getLogger(LOGGER_NAME);

    /** Function classes that have already had their one-time INFO message. */
    private static final Set<String> ANNOUNCED = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private MultivariateIntegrals() {
    }

    /**
     * {@return the exact double integral of the function over [x0, x1] × [y0, y1], or nothing when
     * it cannot be worked out exactly} It is worked out when the function is a polynomial in x and y
     * with coefficients that are known exactly, such as x^2 - y^2 or (x + y/3)^2 (see
     * {@link ExactPolynomials#of}), term by term: c·x^a·y^b integrates to
     * c·(x1^(a+1) - x0^(a+1))/(a+1)·(y1^(b+1) - y0^(b+1))/(b+1). It also gives nothing when the
     * answer would hold two different square roots, such as bounds √2 and √3.
     * @param function the function to integrate
     * @param x the first variable
     * @param x0 the lower bound of x
     * @param x1 the upper bound of x
     * @param y the second variable
     * @param y0 the lower bound of y
     * @param y1 the upper bound of y
     * @throws NullPointerException when an argument is null
     * @throws IllegalArgumentException when x and y are the same variable, or the function has a
     * variable other than x and y
     */
    public static Optional<ExactNumber> exactDoubleIntegral(final MultivariateFunction function,
                                                            final Variable x, final ExactNumber x0,
                                                            final ExactNumber x1, final Variable y,
                                                            final ExactNumber y0, final ExactNumber y1) {
        Objects.requireNonNull(function, "function");
        Objects.requireNonNull(x, "x");
        Objects.requireNonNull(y, "y");
        Objects.requireNonNull(x0, "x0");
        Objects.requireNonNull(x1, "x1");
        Objects.requireNonNull(y0, "y0");
        Objects.requireNonNull(y1, "y1");
        if (x.equals(y)) {
            throw new IllegalArgumentException("The variable " + x.getName() + " is listed twice");
        }
        for (final Variable variable : function.getVariables()) {
            if (!variable.equals(x) && !variable.equals(y)) {
                throw new IllegalArgumentException(function.getFuncName() + " depends on " + variable.getName()
                        + ", which is not integrated over");
            }
        }
        final Optional<Map<Map<Variable, Integer>, ExactNumber>> polynomial = ExactPolynomials.of(function);
        if (polynomial.isEmpty()) {
            return Optional.empty();
        }
        try {
            ExactNumber sum = ExactNumber.ZERO;
            for (final Map.Entry<Map<Variable, Integer>, ExactNumber> term : polynomial.get().entrySet()) {
                sum = sum.add(term.getValue()
                        .multiply(powerIntegral(x0, x1, term.getKey().getOrDefault(x, 0)))
                        .multiply(powerIntegral(y0, y1, term.getKey().getOrDefault(y, 0))));
            }
            return Optional.of(sum);
        } catch (ArithmeticException e) {
            // Two different square roots, such as from bounds √2 and √3.
            return Optional.empty();
        }
    }

    /** {@return the integral of t^a from t0 to t1: (t1^(a+1) - t0^(a+1))/(a+1)} */
    private static ExactNumber powerIntegral(final ExactNumber t0, final ExactNumber t1, final int a) {
        return power(t1, a + 1).subtract(power(t0, a + 1)).divide(ExactNumber.of(a + 1));
    }

    private static ExactNumber power(final ExactNumber base, final int n) {
        ExactNumber result = ExactNumber.ONE;
        for (int k = 0; k < n; k++) {
            result = result.multiply(base);
        }
        return result;
    }

    /**
     * {@return the double integral of the function over [x0, x1] × [y0, y1], with x integrated outermost,
     * to the default tolerance}
     * @param function the function to integrate
     * @param x the first variable
     * @param x0 the lower bound of x
     * @param x1 the upper bound of x
     * @param y the second variable
     * @param y0 the lower bound of y
     * @param y1 the upper bound of y
     * @throws NullPointerException when the function or a variable is null
     * @throws IllegalArgumentException when x and y are the same variable, the function has a
     * variable other than x and y, or a bound is not finite
     * @throws ArithmeticException when the function is not finite at a sample point
     */
    public static double doubleIntegral(final MultivariateFunction function,
                                        final Variable x, final double x0, final double x1,
                                        final Variable y, final double y0, final double y1) {
        return integrate(function, List.of(x, y), RealVector.of(x0, y0), RealVector.of(x1, y1));
    }

    /**
     * {@return the triple integral of the function over [x0, x1] × [y0, y1] × [z0, z1], with x integrated
     * outermost and z innermost, to the default tolerance}
     * @param function the function to integrate
     * @param x the first variable
     * @param x0 the lower bound of x
     * @param x1 the upper bound of x
     * @param y the second variable
     * @param y0 the lower bound of y
     * @param y1 the upper bound of y
     * @param z the third variable
     * @param z0 the lower bound of z
     * @param z1 the upper bound of z
     * @throws NullPointerException when the function or a variable is null
     * @throws IllegalArgumentException when two of the variables are the same, the function has a
     * variable other than x, y and z, or a bound is not finite
     * @throws ArithmeticException when the function is not finite at a sample point
     */
    public static double tripleIntegral(final MultivariateFunction function,
                                        final Variable x, final double x0, final double x1,
                                        final Variable y, final double y0, final double y1,
                                        final Variable z, final double z0, final double z1) {
        return integrate(function, List.of(x, y, z), RealVector.of(x0, y0, z0), RealVector.of(x1, y1, z1));
    }

    /**
     * {@return the integral of the function over the box where each variable runs from its lower bound to
     * its upper bound, to the default tolerance}
     * @param function the function to integrate
     * @param variables the variables, in order
     * @param lower the lower bounds, one per variable
     * @param upper the upper bounds, one per variable
     * @see #integrate(MultivariateFunction, List, RealVector, RealVector, double)
     */
    public static double integrate(final MultivariateFunction function, final List<Variable> variables,
                                   final RealVector lower, final RealVector upper) {
        return integrate(function, variables, lower, upper, DEFAULT_TOLERANCE);
    }

    /**
     * {@return the integral of the function over the box where each variable runs from its lower bound to
     * its upper bound} The first variable is integrated outermost. A listed variable the function
     * does not have is allowed, and multiplies the result by the length of its interval.
     * @param variables the variables to integrate over, outermost first
     * @param lower the lower bound of each variable, in the order of the variables
     * @param upper the upper bound of each variable, in the order of the variables
     * @param tolerance the target absolute error of each one-variable integral; finite and above 0
     * @param function the function to integrate
     * @throws NullPointerException when an argument or a variable is null
     * @throws IllegalArgumentException when there are no variables, a variable is listed twice,
     * the function has a variable that is not listed, a bound vector has a different number of
     * entries than there are variables, an interval is too wide to represent, or the tolerance is
     * not a finite number above 0
     * @throws ArithmeticException when the function is not finite at a sample point
     */
    public static double integrate(final MultivariateFunction function, final List<Variable> variables,
                                   final RealVector lower, final RealVector upper, final double tolerance) {
        Objects.requireNonNull(function, "function");
        Objects.requireNonNull(variables, "variables");
        Objects.requireNonNull(lower, "lower");
        Objects.requireNonNull(upper, "upper");
        if (variables.isEmpty()) {
            throw new IllegalArgumentException("At least one variable is needed");
        }
        final Set<Variable> seen = new HashSet<>();
        for (final Variable variable : variables) {
            Objects.requireNonNull(variable, "variable");
            if (!seen.add(variable)) {
                throw new IllegalArgumentException("The variable " + variable.getName() + " is listed twice");
            }
        }
        for (final Variable variable : function.getVariables()) {
            if (!seen.contains(variable)) {
                throw new IllegalArgumentException(function.getFuncName() + " depends on " + variable.getName()
                        + ", which is not integrated over");
            }
        }
        if (lower.dimension() != variables.size() || upper.dimension() != variables.size()) {
            throw new IllegalArgumentException("Each bound needs one entry per variable (" + variables.size() + ")");
        }
        if (!Double.isFinite(tolerance) || tolerance <= 0) {
            throw new IllegalArgumentException("Tolerance must be a finite positive number, got " + tolerance);
        }
        log(function, variables, lower, upper);
        return integrate(function, variables, lower, upper, tolerance, 0, new HashMap<>());
    }

    private static double integrate(final MultivariateFunction function, final List<Variable> variables,
                                    final RealVector lower, final RealVector upper, final double tolerance,
                                    final int level, final Map<Variable, Double> values) {
        if (level == variables.size()) {
            return function.evaluate(values);
        }
        final Variable variable = variables.get(level);
        return NumericIntegration.integrate(value -> {
            values.put(variable, value);
            return integrate(function, variables, lower, upper, tolerance, level + 1, values);
        }, lower.get(level), upper.get(level), tolerance, NumericIntegration.DEFAULT_MAX_DEPTH);
    }

    private static void log(final MultivariateFunction function, final List<Variable> variables,
                            final RealVector lower, final RealVector upper) {
        final Class<?> type = function.getClass();
        if (ANNOUNCED.add(type.getName())) {
            LOGGER.log(Level.INFO, () -> "Integrals of " + type.getSimpleName()
                    + " over a box are numeric (iterated adaptive Simpson's rule). "
                    + "This message is shown once per function type.");
        }
        LOGGER.log(Level.FINE, () -> "Numeric integral of " + function.getFuncName() + " over "
                + variables.stream().map(Variable::getName).toList() + " from " + lower + " to " + upper);
    }

    /** Forgets which classes were announced. For tests only. */
    static void reset() {
        ANNOUNCED.clear();
    }
}
