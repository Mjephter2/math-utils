package io.github.mjephter2.mathutils.calculus.univariate;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.Domains;
import io.github.mjephter2.mathutils.internal.ExponentialSums;
import io.github.mjephter2.mathutils.internal.NumericLimit;
import io.github.mjephter2.mathutils.internal.Steps;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.function.DoubleUnaryOperator;
import java.util.function.ToDoubleFunction;

/**
 * Limits of functions of one variable from one side of a point, and as x goes to -∞ or +∞. For
 * the limit from both sides of a point, see {@link UnivariateFunction#limit(double)} and
 * {@link UnivariateFunction#exactLimit(io.github.mjephter2.mathutils.core.ExactNumber)}.
 *
 * <p>Limits are worked out numerically, so they are accurate to about 1e-9, and a limit closer to
 * a whole number than that is that number. A quotient whose numerator has a finite limit and whose denominator grows
 * without bound has the limit 0, even where it gets there too slowly to see numerically, as
 * 1/ln(x) does at 0 and at +∞, and as x goes to -∞ or +∞ a sum or product that settles as slowly
 * has the sum or product of the limits of its parts, so 1/ln(x) + 1 has the limit 1. At a point where both parts of a quotient go to 0, the limit is
 * that of the quotient of their slopes (l'Hôpital's rule), so x/√x has the limit 0 at 0 exactly. A limit may be {@code Double.POSITIVE_INFINITY} or
 * {@code Double.NEGATIVE_INFINITY} when f(x) grows without bound one way.
 */
public final class Limits {

    /** Limits closer to a whole number than this are that number: the numeric limits are only accurate to about this much. */
    static final double ZERO = 1e-9;

    private Limits() {
    }

    /**
     * {@return the limit of f(x) as x approaches a point from below} 1/x gives -∞ at 0, and
     * |x|/x gives -1 there.
     * @param function the function
     * @param point the point a, finite
     * @throws NullPointerException when the function is null
     * @throws IllegalArgumentException when the point is not finite
     * @throws ArithmeticException when the limit does not exist: f is not defined just below the
     *                             point, or its values swing without settling
     */
    public static double left(final UnivariateFunction function, final double point) {
        return oneSided(function, point, true);
    }

    /**
     * {@return the limit of f(x) as x approaches a point from above} 1/x gives +∞ at 0, |x|/x
     * gives 1 and √x gives 0.
     * @param function the function
     * @param point the point a, finite
     * @throws NullPointerException when the function is null
     * @throws IllegalArgumentException when the point is not finite
     * @throws ArithmeticException when the limit does not exist: f is not defined just above the
     *                             point, or its values swing without settling
     */
    public static double right(final UnivariateFunction function, final double point) {
        return oneSided(function, point, false);
    }

    /**
     * {@return the limit of f(x) as x goes to -∞ ({@link Asymptotes.End#LEFT}) or +∞
     * ({@link Asymptotes.End#RIGHT})} (2x + 1)/(x - 3) gives 2 at both ends; eˣ gives 0 at -∞
     * and +∞ at +∞.
     * @param function the function
     * @param end which way x goes
     * @throws NullPointerException when the function or end is null
     * @throws ArithmeticException when the limit does not exist: the domain does not reach that
     *                             far (as for ln(x) at -∞), or f swings without settling (as
     *                             sin(x) does)
     */
    public static double atInfinity(final UnivariateFunction function, final Asymptotes.End end) {
        Objects.requireNonNull(function, "function");
        Objects.requireNonNull(end, "end");
        final boolean right = end == Asymptotes.End.RIGHT;
        if (!reaches(function, end)) {
            throw new ArithmeticException("The function is not defined as x goes to " + (right ? "+∞" : "-∞"));
        }
        if (right && slowerOverFaster(function)) {
            return 0.0;
        }
        // x = 1/t, so x → +∞ as t → 0 from above and x → -∞ as t → 0 from below.
        final DoubleUnaryOperator g = defined(function, t -> 1 / t);
        try {
            final double limit = rounded(right ? NumericLimit.rightLimit(g, 0) : NumericLimit.leftLimit(g, 0));
            checkSteps(function, defined(function, t -> right ? t : -t), limit);
            return limit;
        } catch (ArithmeticException e) {
            OptionalDouble limit = overflow(function, right);
            if (limit.isEmpty()) {
                limit = ExponentialSums.limitAtInfinity(function, right);
            }
            if (limit.isEmpty()) {
                limit = ofQuotient(function, part -> atInfinity(part, end));
            }
            return limit.isPresent() ? limit.getAsDouble()
                    : ofParts(function, part -> atInfinity(part, end)).orElseThrow(() -> e);
        }
    }

    /**
     * {@return 0 for the limit of a quotient p/q whose numerator has a finite limit and whose
     * denominator grows without bound, as 1/ln(x) does at 0 and at +∞, where the numeric limit of
     * the whole cannot settle because it creeps along as slowly as a logarithm} Nothing is known
     * for any other function.
     * @param function the function, which is used only when it is a quotient
     * @param partLimit the same limit, taken of one part
     */
    private static OptionalDouble ofQuotient(final UnivariateFunction function,
            final ToDoubleFunction<UnivariateFunction> partLimit) {
        if (!(function instanceof RationalFunction quotient)) {
            return OptionalDouble.empty();
        }
        try {
            return Double.isInfinite(partLimit.applyAsDouble(quotient.getDenominator()))
                    && Double.isFinite(partLimit.applyAsDouble(quotient.getNumerator()))
                    ? OptionalDouble.of(0.0) : OptionalDouble.empty();
        } catch (ArithmeticException e) {
            return OptionalDouble.empty();
        }
    }

    /**
     * {@return the sum of the limits of the terms of a sum, or the product of the limits of the
     * factors of a product, when each has one and they are not ∞ - ∞ or 0·∞} So 1/ln(x) + 1 has the
     * limit 1 at +∞, where the numeric limit of the whole creeps along too slowly to settle.
     * Nothing is known for any other function.
     * @param function the function, which is used only when it is a sum or product
     * @param partLimit the same limit, taken of one part
     */
    private static OptionalDouble ofParts(final UnivariateFunction function,
            final ToDoubleFunction<UnivariateFunction> partLimit) {
        final double limit;
        try {
            if (function instanceof ComplexFunction sum) {
                limit = sum.getFunctions().stream().mapToDouble(partLimit).reduce(0, Double::sum);
            } else if (function instanceof CompositeFunction product) {
                limit = Domains.factorsOf(product).stream().mapToDouble(partLimit).reduce(1, (a, b) -> a * b);
            } else {
                return OptionalDouble.empty();
            }
        } catch (ArithmeticException e) {
            return OptionalDouble.empty();
        }
        return Double.isNaN(limit) ? OptionalDouble.empty() : OptionalDouble.of(limit + 0.0);
    }

    /** Far-out points where a function that grows without bound, such as eˣ, has run past the largest double. */
    private static final double[] FAR = {1e4, 1e6, 1e9, 1e12};

    /**
     * {@return +∞ or -∞ when f(x) is already that infinity in doubles at every one of the far-out
     * points towards an end, as eˣ is from x = 710 on and 2ˣ from x = 1024 on, so the limit is that infinity}
     */
    private static OptionalDouble overflow(final UnivariateFunction function, final boolean right) {
        double sign = 0;
        for (final double far : FAR) {
            final double value;
            try {
                value = function.evaluate(right ? far : -far);
            } catch (RuntimeException e) {
                return OptionalDouble.empty();
            }
            if (!Double.isInfinite(value) || (sign != 0 && Math.signum(value) != sign)) {
                return OptionalDouble.empty();
            }
            sign = Math.signum(value);
        }
        return OptionalDouble.of(sign * Double.POSITIVE_INFINITY);
    }

    private static double oneSided(final UnivariateFunction function, final double point, final boolean left) {
        return oneSided(function, point, left, 0);
    }

    /** How many times l'Hôpital's rule is applied in a row before the numeric limit is used as it is. */
    private static final int MAX_HOPITAL = 3;

    private static double oneSided(final UnivariateFunction function, final double point, final boolean left,
            final int hopital) {
        Objects.requireNonNull(function, "function");
        if (!Double.isFinite(point)) {
            throw new IllegalArgumentException("The point must be finite, got " + point);
        }
        // from the left, x^p·ln(x)^k is only defined without logarithms, and then at a real odd root
        final Optional<PowerAndLogs> product = point == 0 ? powerTimesLogs(function) : Optional.empty();
        if (product.filter(found -> found.power() > 0 && !(left && found.logs())).isPresent()
                && (!left || Double.isFinite(function.evaluate(-Double.MIN_NORMAL)))) {
            return 0.0;
        }
        if (hopital < MAX_HOPITAL) {
            final OptionalDouble rule = byHopital(function, point, left, hopital);
            if (rule.isPresent()) {
                return rule.getAsDouble();
            }
        }
        final DoubleUnaryOperator f = defined(function, x -> x);
        final double limit = left ? NumericLimit.leftLimit(f, point) : NumericLimit.rightLimit(f, point);
        checkSteps(function, defined(function, t -> left ? point - 1 / t : point + 1 / t), limit);
        // Where f is defined at the point and the numeric limit is within its accuracy of f(a), f
        // is continuous from that side and f(a) is the limit itself; this removes the error the
        // numeric method leaves for a root such as √x at 0.
        final double value = f.applyAsDouble(point);
        if (Double.isFinite(value) && Math.abs(limit - value) <= CONTINUOUS * Math.max(1, Math.abs(value))) {
            return Math.abs(value) < ZERO ? 0.0 : value;
        }
        return rounded(limit);
    }

    /**
     * {@return the limit of a quotient p/q at a point where p and q both have the limit 0, as the
     * limit of p'/q' (l'Hôpital's rule), when that limit is found; nothing otherwise} For x/√x at
     * 0 this gives the limit of 2√x, which is 0 exactly, where the numeric limit of x/√x itself is
     * only near 0.
     */
    private static OptionalDouble byHopital(final UnivariateFunction function, final double point, final boolean left,
            final int hopital) {
        if (!(function instanceof RationalFunction quotient)) {
            return OptionalDouble.empty();
        }
        try {
            final double top = oneSided(quotient.getNumerator(), point, left, MAX_HOPITAL);
            final double bottom = oneSided(quotient.getDenominator(), point, left, MAX_HOPITAL);
            if (Double.isFinite(top) && Double.isInfinite(bottom)) {
                return OptionalDouble.of(0.0);
            }
            if (top != 0 || bottom != 0) {
                return OptionalDouble.empty();
            }
            final RationalFunction slopes = new RationalFunction(quotient.getNumerator().derivative(),
                    quotient.getDenominator().derivative(), quotient.getFuncName(), quotient.getVarName());
            return OptionalDouble.of(oneSided(slopes, point, left, hopital + 1));
        } catch (ArithmeticException | UnsupportedOperationException e) {
            return OptionalDouble.empty();
        }
    }

    /** The power p of x and whether there are logarithms of x in a product x^p·ln(x)^k. */
    record PowerAndLogs(double power, boolean logs) {
    }

    /**
     * {@return the power of x in a product of numbers, powers of x (such as 2x³), roots of powers of x
     * (such as ∛(x²)) and logarithms of x, when the function is such a product: x^p·ln(x)^k} With p
     * above 0 its limit at 0 is 0, as a power of x shrinks faster than any power of ln(x) grows,
     * which the numeric limit is too slow to show for ∛x·ln(x), or even for ∛x.
     */
    static Optional<PowerAndLogs> powerTimesLogs(final UnivariateFunction function) {
        if (function instanceof ConstantFunction) {
            return Optional.of(new PowerAndLogs(0, false));
        } else if (function instanceof PolynomialFunction polynomial) {
            return monomial(polynomial).map(term -> new PowerAndLogs(term.getExponent(), false));
        } else if (function instanceof RadicalFunction root) {
            return root.getBody() instanceof PolynomialFunction body
                    ? monomial(body).filter(term -> term.getCoefficient() > 0)
                    .map(term -> new PowerAndLogs(term.getExponent() / root.getRootIndex(), false))
                    : Optional.empty();
        } else if (function instanceof LogFunction log) {
            return log.getBody() instanceof PolynomialFunction body
                    ? monomial(body).filter(term -> term.getExponent() == 1 && term.getCoefficient() > 0)
                    .map(term -> new PowerAndLogs(0, true))
                    : Optional.empty();
        } else if (function instanceof CompositeFunction product) {
            final List<UnivariateFunction> factors = factorsOf(product);
            double total = 0;
            boolean logs = false;
            for (final UnivariateFunction factor : factors) {
                final Optional<PowerAndLogs> part = powerTimesLogs(factor);
                if (part.isEmpty()) {
                    return Optional.empty();
                }
                total += part.get().power();
                logs |= part.get().logs();
            }
            return Optional.of(new PowerAndLogs(total, logs));
        }
        return Optional.empty();
    }

    /**
     * {@return whether the function is a quotient p/q of products x^a·ln(x)^j and x^b·ln(x)^k whose
     * denominator grows faster as x goes to +∞: b above a, or b = a and k above j} Its limit there
     * is then 0, which the numeric limit is too slow to reach for ln(x)/√x, as a power of x
     * outgrows any power of ln(x) only far out.
     */
    static boolean slowerOverFaster(final UnivariateFunction function) {
        if (!(function instanceof RationalFunction quotient)) {
            return false;
        }
        final Optional<double[]> top = growth(quotient.getNumerator());
        final Optional<double[]> bottom = growth(quotient.getDenominator());
        if (top.isEmpty() || bottom.isEmpty()) {
            return false;
        }
        final double power = bottom.get()[0] - top.get()[0];
        return power > 0 || power == 0 && bottom.get()[1] > top.get()[1];
    }

    /**
     * {@return the power of x and the number of logarithms of x in a product of numbers, powers of
     * x, roots of powers of x and logarithms of a multiple of a power of x, such as 1 and 2
     * for x·ln(x)²; nothing for any other function}
     */
    private static Optional<double[]> growth(final UnivariateFunction function) {
        if (function instanceof LogFunction log) {
            return log.getBody() instanceof PolynomialFunction body
                    && monomial(body).filter(term -> term.getExponent() > 0).isPresent()
                    ? Optional.of(new double[] {0, 1}) : Optional.empty();
        }
        if (function instanceof CompositeFunction product) {
            final double[] total = {0, 0};
            for (final UnivariateFunction factor : factorsOf(product)) {
                final Optional<double[]> part = growth(factor);
                if (part.isEmpty()) {
                    return Optional.empty();
                }
                total[0] += part.get()[0];
                total[1] += part.get()[1];
            }
            return Optional.of(total);
        }
        // what is left is a number, a power of x or a root of one, without logarithms
        return powerTimesLogs(function).map(found -> new double[] {found.power(), 0});
    }

    /** {@return every factor of a product} */
    private static List<UnivariateFunction> factorsOf(final CompositeFunction product) {
        final List<UnivariateFunction> factors = new ArrayList<>();
        factors.addAll(product.getConstantFunctions());
        factors.addAll(product.getPolynomialFactors());
        factors.addAll(product.getRadicalFactors());
        factors.addAll(product.getRationalFunctions());
        factors.addAll(product.getExponentialFunctions());
        factors.addAll(product.getTrigonometricFunctions());
        factors.addAll(product.getOthers());
        return factors;
    }

    /** {@return the polynomial's one term, when it has exactly one} */
    private static Optional<PolynomialTerm> monomial(final PolynomialFunction polynomial) {
        return polynomial.getTerms().size() == 1 ? Optional.of(polynomial.getTerms().get(0)) : Optional.empty();
    }

    /**
     * How close, relative to f(a), the numeric limit must come to f(a) to be read as f(a). It is
     * far below any jump worth the name and above the error the numeric method leaves for √x at 0.
     */
    static final double CONTINUOUS = 1e-5;

    /**
     * {@return f(x(t)) as an operator that gives NaN where f cannot be worked out, so the numeric
     * limit reports the limit as not existing rather than passing on f's own exception}
     */
    private static DoubleUnaryOperator defined(final UnivariateFunction function, final DoubleUnaryOperator x) {
        return t -> {
            try {
                return function.evaluate(x.applyAsDouble(t));
            } catch (RuntimeException e) {
                return Double.NaN;
            }
        };
    }

    /**
     * Checks the numeric limit of a function with a step function in it at points all over the steps, since x - ⌊x⌋
     * is 0 at every whole number but does not settle as x goes to +∞.
     * @param values the function's values as they near the limit, for t going to +∞
     * @throws ArithmeticException when the values do not stay near the limit
     */
    private static void checkSteps(final UnivariateFunction function, final DoubleUnaryOperator values, final double limit) {
        if (Steps.in(function) && !Steps.settles(values, limit)) {
            throw new ArithmeticException("The limit does not exist: the values do not settle");
        }
    }

    /** {@return a numeric limit, or the whole number that it is as near to as the numeric limits are accurate} */
    private static double rounded(final double limit) {
        final double whole = Math.rint(limit);
        return Math.abs(limit - whole) < ZERO ? whole + 0.0 : limit;
    }

    /** {@return whether the function's domain goes on to -∞ or +∞, or it cannot tell} */
    static boolean reaches(final UnivariateFunction function, final Asymptotes.End end) {
        final RealSet domain;
        try {
            domain = function.getDomain();
        } catch (UnsupportedOperationException e) {
            return true;
        }
        final List<Range> pieces = domain.getIntervals();
        if (pieces.isEmpty()) {
            return false;
        }
        return end == Asymptotes.End.RIGHT
                ? pieces.get(pieces.size() - 1).getUpperBound() == Double.POSITIVE_INFINITY
                : pieces.get(0).getLowerBound() == Double.NEGATIVE_INFINITY;
    }
}
