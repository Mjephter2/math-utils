package io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric;

import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import io.github.mjephter2.mathutils.internal.ExactBounds;
import io.github.mjephter2.mathutils.core.ExactPower;
import java.util.Map;
import java.util.Optional;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;

import java.math.BigInteger;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.TreeMap;

import static io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType.COSECANT;
import static io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType.COSINE;
import static io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType.COTANGENT;
import static io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType.SECANT;
import static io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType.SINE;
import static io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType.TANGENT;

/**
 * Represents a trigonometric function
 */
public final class TrigonometricFunction implements UnivariateFunction {

    /** π/2, the spacing of the angles where sin and cos are 0 or ±1. */
    private static final double HALF_PI = Math.PI / 2;

    /** The most asymptotes {@link #getDomain(Range)} takes out of one window. */
    private static final int MAX_ASYMPTOTES = 100_000;

    /** Angles at least this large are never treated as exact multiples of π/2. */
    private static final double LARGEST_SNAPPED_ANGLE = 1e9;

    /** How a cut in a range of angles behaves, in {@link #tangentLikeValues}. */
    private static final double ASYMPTOTE = 0;
    private static final double INCLUDED = 1;
    private static final double EXCLUDED = 2;

    private final String funcName;
    private final String varName;
    private final TrigonometricFunctionType trigonometricFunctionType;
    private final UnivariateFunction innerFunction;

    @Override
    public FunctionType getFuncType() {
        return FunctionType.TRIGONOMETRIC;
    }

    /**
     * {@return the inner function's domain} For tan and sec (asymptotes where cos g(x) = 0) and for
     * cot and csc (where sin g(x) = 0) the asymptote points are not removed: there can be
     * infinitely many of them, which a RealSet cannot hold, and {@link #evaluate}
     * returns the limit from the right (±∞) at those points instead of failing.
     */
    @Override
    public RealSet getDomain() {
        return this.innerFunction.getDomain();
    }

    /**
     * {@return the x in the window where this function is defined: where the inner function is, less
     * the x where tan or sec meets an asymptote (the angle is π/2 plus a whole number of π) or cot
     * or csc does (the angle is a whole number of π)} So tan x over [0, 4] gives
     * [0, π/2) ∪ (π/2, 4], and cot(2x) over [-1, 1] gives [-1, 0) ∪ (0, 1]. The asymptotes are found
     * for an inner function that is a polynomial; any other inner function only gives its own gaps.
     * @throws IllegalArgumentException when the window holds more than 100,000 asymptotes
     */
    @Override
    public RealSet getDomain(final Range window) {
        final RealSet defined = this.innerFunction.getDomain(window);
        if (this.trigonometricFunctionType == SINE || this.trigonometricFunctionType == COSINE
                || !(this.innerFunction instanceof PolynomialFunction polynomial) || polynomial.getDegree() < 1) {
            return defined;
        }
        // tan and sec are undefined where cos is 0, at π/2 + kπ; cot and csc where sin is 0, at kπ.
        final double offset = this.trigonometricFunctionType == TANGENT || this.trigonometricFunctionType == SECANT
                ? HALF_PI : 0;
        return defined.difference(anglePoints(polynomial, window, offset, defined, "asymptotes"));
    }

    /**
     * {@return the x in the window where this function is 0, when they can all be found} sin and tan
     * are 0 where the angle is a whole number of π, and cos and cot where it is π/2 plus a whole
     * number of π; sec and csc are never 0. They are found for an inner function that is a
     * polynomial of degree 1 or more, so sin x over [-4, 4] gives {-π, 0, π}; for any other
     * inner function the result is empty, as the zeros are not known.
     * @param window the values of the variable to look at
     * @throws IllegalArgumentException when the window holds more than 100,000 zeros
     */
    public Optional<RealSet> zerosIn(final Range window) {
        if (this.trigonometricFunctionType == SECANT || this.trigonometricFunctionType == COSECANT) {
            return Optional.of(RealSet.of());
        }
        if (!(this.innerFunction instanceof PolynomialFunction polynomial) || polynomial.getDegree() < 1) {
            return Optional.empty();
        }
        final double offset = this.trigonometricFunctionType == COSINE || this.trigonometricFunctionType == COTANGENT
                ? HALF_PI : 0;
        return Optional.of(anglePoints(polynomial, window, offset, getDomain(window), "zeros"));
    }

    /**
     * {@return the x in a set where the polynomial angle is offset plus a whole number of π}
     * @throws IllegalArgumentException when the window holds more than 100,000 of them
     */
    private RealSet anglePoints(final PolynomialFunction polynomial, final Range window, final double offset,
                                final RealSet keep, final String what) {
        final RealSet angles = polynomial.getRange(window);
        final double first = Math.ceil((angles.infimum() - offset) / Math.PI);
        final double last = Math.floor((angles.supremum() - offset) / Math.PI);
        if (last - first + 1 > MAX_ASYMPTOTES) {
            throw new IllegalArgumentException(this + " has more than " + MAX_ASYMPTOTES
                    + " " + what + " in " + window);
        }
        final List<Double> points = new ArrayList<>();
        for (double k = first; k <= last; k++) {
            final PolynomialFunction shifted = polynomial.subtract(
                    PolynomialFunction.constant(offset + k * Math.PI, this.funcName, polynomial.getVarName()));
            for (final double x : PolynomialFunction.realRoots(shifted)) {
                if (keep.contains(x)) {
                    points.add(x);
                }
            }
        }
        return RealSet.ofValues(points.stream().mapToDouble(Double::doubleValue).toArray());
    }

    /**
     * {@inheritDoc} A gap of tan, sec, cot or csc of a linear a·x + b with a and b known exactly is
     * given exactly, such as π/2 for tan x, or (π - 2)/4 for tan(2x + 1).
     */
    @Override
    public Map<Double, ExactValue> exactDomainValues(final Range window) {
        final RealSet domain = getDomain(window);
        final List<ExactValue> known = new ArrayList<>(this.innerFunction.exactDomainValues(window).values());
        if (this.trigonometricFunctionType != SINE && this.trigonometricFunctionType != COSINE
                && this.innerFunction instanceof PolynomialFunction polynomial && polynomial.getDegree() == 1) {
            final boolean half = this.trigonometricFunctionType == TANGENT || this.trigonometricFunctionType == SECANT;
            known.addAll(exactAngles(polynomial, window, half));
        }
        return ExactBounds.valuesOf(domain, known);
    }

    /**
     * {@inheritDoc} sin and tan are 0 where the angle is a multiple of π, and cos and cot where it is
     * an odd multiple of π/2; for a linear angle a·x + b with a and b known exactly these are given
     * exactly, such as π for sin x or π/4 for cos(2x). sec and csc are never 0.
     */
    @Override
    public Map<Double, ExactValue> exactZerosIn(final Range window) {
        final Map<Double, ExactValue> zeros = new TreeMap<>();
        if (this.trigonometricFunctionType != SECANT && this.trigonometricFunctionType != COSECANT
                && this.innerFunction instanceof PolynomialFunction polynomial && polynomial.getDegree() == 1) {
            final boolean half = this.trigonometricFunctionType == COSINE || this.trigonometricFunctionType == COTANGENT;
            exactAngles(polynomial, window, half).forEach(x -> zeros.put(x.doubleValue(), x));
        }
        return zeros;
    }

    /**
     * {@return each x in the window where the linear a·x + b is an odd multiple of π/2 (when half is
     * set) or a multiple of π, when a and b are known exactly}
     * @throws IllegalArgumentException when there are more than {@value #MAX_ASYMPTOTES} of them
     */
    private List<ExactValue> exactAngles(final PolynomialFunction linear, final Range window, final boolean half) {
        double slope = 0;
        double intercept = 0;
        for (final PolynomialTerm term : linear.getTerms()) {
            if (term.getExponent() == 1) {
                slope += term.getCoefficient();
            } else {
                intercept += term.getCoefficient();
            }
        }
        final Optional<ExactNumber> a = ExactNumber.recognize(slope);
        final Optional<ExactNumber> b = ExactNumber.recognize(intercept);
        if (a.isEmpty() || b.isEmpty()) {
            return List.of();
        }
        final RealSet angles = linear.getRange(window);
        final long first = (long) Math.ceil((angles.infimum() - (half ? HALF_PI : 0)) / Math.PI);
        final long last = (long) Math.floor((angles.supremum() - (half ? HALF_PI : 0)) / Math.PI);
        if (last - first + 1 > MAX_ASYMPTOTES) {
            throw new IllegalArgumentException(this + " has more than " + MAX_ASYMPTOTES + " special points in " + window);
        }
        final List<ExactValue> gaps = new ArrayList<>();
        for (long k = first; k <= last; k++) {
            // the angle is (2k + 1)π/2 or kπ
            final ExactNumber multiple = half ? ExactNumber.fraction(2 * k + 1, 2) : ExactNumber.of(k);
            final ExactValue angle = multiple.signum() == 0 ? ExactNumber.ZERO : ExactPower.pi().multiply(multiple);
            ExactArithmetic.add(angle, b.get().negate()).flatMap(top -> ExactArithmetic.divide(top, a.get()))
                    .ifPresent(gaps::add);
        }
        return gaps;
    }

    /**
     * {@return the values this function takes over the inner function's range of angles}
     * An angle range longer than one period (2π, or π for tan and cot), or an unbounded one,
     * gives the whole range of the function: [-1, 1] for sin and cos, all reals for tan and
     * cot, (-∞, -1] ∪ [1, ∞) for sec and csc. A shorter one gives exactly what the function
     * reaches there, so sin x over [0, π/2] gives [0, 1] and tan x over (-π/4, π/4) gives (-1, 1).
     * The ±∞ that {@link #evaluate} returns at an asymptote is not a real value, so it is left out.
     */
    @Override
    public RealSet getRange() {
        final List<Range> values = new ArrayList<>();
        for (final Range angles : this.innerFunction.getRange().getIntervals()) {
            values.addAll(this.valuesOver(angles));
        }
        return RealSet.of(values);
    }

    /** {@return the values this function takes for the angles in one range} */
    private List<Range> valuesOver(final Range angles) {
        final double period = this.isTangentLike() ? Math.PI : 2 * Math.PI;
        final double lower = angles.getLowerBound();
        final double upper = angles.getUpperBound();
        if (!Double.isFinite(lower) || !Double.isFinite(upper) || upper - lower > period) {
            return this.wholeRange();
        }
        return switch (this.trigonometricFunctionType) {
            case SINE -> List.of(sineOrCosineValues(true, angles));
            case COSINE -> List.of(sineOrCosineValues(false, angles));
            case COSECANT -> reciprocals(sineOrCosineValues(true, angles));
            case SECANT -> reciprocals(sineOrCosineValues(false, angles));
            case TANGENT, COTANGENT -> this.tangentLikeValues(angles);
        };
    }

    private boolean isTangentLike() {
        return this.trigonometricFunctionType == TANGENT || this.trigonometricFunctionType == COTANGENT;
    }

    /** {@return every value the function takes over a full period} */
    private List<Range> wholeRange() {
        return switch (this.trigonometricFunctionType) {
            case SINE, COSINE -> List.of(Range.closed(-1, 1));
            case SECANT, COSECANT -> List.of(Range.atMost(-1), Range.atLeast(1));
            case TANGENT, COTANGENT -> List.of(Range.all());
        };
    }

    /**
     * {@return the values of sin or cos over a bounded range of angles} Both are continuous, so the
     * values form one range from the smallest to the largest value found at the bounds and at
     * the turning points inside (π/2 + kπ for sin, kπ for cos). A value at a bound the angle
     * range leaves out is included only if the function also reaches it elsewhere.
     */
    private static Range sineOrCosineValues(final boolean sine, final Range angles) {
        final double lower = angles.getLowerBound();
        final double upper = angles.getUpperBound();
        final List<double[]> candidates = new ArrayList<>();
        candidates.add(new double[] {sineOrCosine(sine, lower), angles.isIncludeLowerBound() ? 1 : 0});
        candidates.add(new double[] {sineOrCosine(sine, upper), angles.isIncludeUpperBound() ? 1 : 0});
        final double offset = sine ? HALF_PI : 0;
        for (long k = (long) Math.ceil((lower - offset) / Math.PI); ; k++) {
            final double turningPoint = offset + k * Math.PI;
            if (turningPoint > upper || sameAngle(turningPoint, upper)) {
                break;
            }
            if (turningPoint > lower && !sameAngle(turningPoint, lower)) {
                candidates.add(new double[] {sineOrCosine(sine, turningPoint), 1});
            }
        }
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (final double[] candidate : candidates) {
            min = Math.min(min, candidate[0]);
            max = Math.max(max, candidate[0]);
        }
        boolean includeMin = false;
        boolean includeMax = false;
        for (final double[] candidate : candidates) {
            final boolean reached = candidate[1] == 1;
            includeMin |= reached && candidate[0] == min;
            includeMax |= reached && candidate[0] == max;
        }
        return new Range(min, max, includeMin, includeMax);
    }

    /**
     * {@return the reciprocals 1/y of the values y in a range inside [-1, 1], as sec = 1/cos and
     * csc = 1/sin} 1/y decreases on each side of 0, and y = 0 (an asymptote) has none.
     */
    private static List<Range> reciprocals(final Range values) {
        final double min = values.getLowerBound();
        final double max = values.getUpperBound();
        final boolean includeMin = values.isIncludeLowerBound();
        final boolean includeMax = values.isIncludeUpperBound();
        if (min > 0 || max < 0) {
            return List.of(new Range(1 / max, 1 / min, includeMax, includeMin));
        }
        final List<Range> reciprocals = new ArrayList<>();
        if (min < 0) {
            reciprocals.add(new Range(Double.NEGATIVE_INFINITY, 1 / min, false, includeMin));
        }
        if (max > 0) {
            reciprocals.add(new Range(1 / max, Double.POSITIVE_INFINITY, includeMax, false));
        }
        return reciprocals;
    }

    /**
     * {@return the values of tan or cot over a bounded range of angles, at most one period plus its end}
     * The range is cut at the asymptotes inside it (π/2 + kπ for tan, kπ for cot); between two
     * cuts the function is monotone (tan increasing, cot decreasing) and runs off to ±∞ at each
     * asymptote: tan to +∞ on the asymptote's left and -∞ on its right, cot the other way round.
     */
    private List<Range> tangentLikeValues(final Range angles) {
        final boolean tangent = this.trigonometricFunctionType == TANGENT;
        final double lower = angles.getLowerBound();
        final double upper = angles.getUpperBound();
        final double offset = tangent ? HALF_PI : 0;
        if (sameAngle(lower, upper)) {
            final boolean asymptote = sameAngle(lower, offset + Math.rint((lower - offset) / Math.PI) * Math.PI);
            return asymptote ? List.of() : List.of(Range.singleton(tangentLike(tangent, lower)));
        }
        // the angles where the range is cut, each an asymptote or a bound of the range
        final List<double[]> cuts = new ArrayList<>();
        boolean lowerIsAsymptote = false;
        boolean upperIsAsymptote = false;
        for (long k = (long) Math.ceil((lower - offset) / Math.PI) - 1; ; k++) {
            final double asymptote = offset + k * Math.PI;
            if (sameAngle(asymptote, lower)) {
                lowerIsAsymptote = true;
            } else if (sameAngle(asymptote, upper)) {
                upperIsAsymptote = true;
            } else if (asymptote > upper) {
                break;
            } else if (asymptote > lower) {
                cuts.add(new double[] {asymptote, ASYMPTOTE});
            }
        }
        cuts.add(0, new double[] {lower, lowerIsAsymptote ? ASYMPTOTE : angles.isIncludeLowerBound() ? INCLUDED : EXCLUDED});
        cuts.add(new double[] {upper, upperIsAsymptote ? ASYMPTOTE : angles.isIncludeUpperBound() ? INCLUDED : EXCLUDED});
        final List<Range> values = new ArrayList<>();
        for (int i = 0; i + 1 < cuts.size(); i++) {
            final double[] left = cuts.get(i);
            final double[] right = cuts.get(i + 1);
            // tan runs to -∞ just right of an asymptote and +∞ just left of one; cot the other way round
            final double afterAsymptote = tangent ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
            final double atLeft = left[1] == ASYMPTOTE ? afterAsymptote : tangentLike(tangent, left[0]);
            final double atRight = right[1] == ASYMPTOTE ? -afterAsymptote : tangentLike(tangent, right[0]);
            final boolean includeLeft = left[1] == INCLUDED;
            final boolean includeRight = right[1] == INCLUDED;
            values.add(tangent
                    ? new Range(atLeft, atRight, includeLeft, includeRight)
                    : new Range(atRight, atLeft, includeRight, includeLeft));
        }
        return values;
    }

    /** {@return whether two angles are the same up to rounding} */
    private static boolean sameAngle(final double first, final double second) {
        return Math.abs(first - second) <= 2 * Math.ulp(Math.max(Math.abs(first), Math.abs(second)));
    }

    /** sin or cos of an angle, exact (0 or ±1, never -0.0) at multiples of π/2. */
    private static double sineOrCosine(final boolean sine, final double angle) {
        final int quarterTurn = quarterTurn(angle);
        if (quarterTurn >= 0) {
            final double[] sines = {0, 1, 0, -1};
            final double[] cosines = {1, 0, -1, 0};
            return sine ? sines[quarterTurn] : cosines[quarterTurn];
        }
        return (sine ? Math.sin(angle) : Math.cos(angle)) + 0.0;
    }

    /** tan or cot of an angle that is not an asymptote; exactly 0 at multiples of π/2. */
    private static double tangentLike(final boolean tangent, final double angle) {
        if (quarterTurn(angle) >= 0) {
            return 0;
        }
        return (tangent ? Math.tan(angle) : 1 / Math.tan(angle)) + 0.0;
    }

    /** {@return the exact value at x, as {@link #exactValueAt(ExactValue)} gives it} */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactNumber x) {
        return exactValueAt((ExactValue) ExactArithmetic.checked(x));
    }

    /**
     * {@return the exact value where the angle is exactly r·π for a fraction r whose denominator
     * is 1, 2, 3, 4 or 6, such as 1/2 for sin x at π/6, √3 for tan x at π/3 or -√2/2 for cos x at
     * 3π/4; nothing at other angles, or where the function is not defined, such as tan x at π/2}
     */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactValue x) {
        final Optional<ExactValue> angle = this.innerFunction.exactValueAt(ExactArithmetic.checked(x));
        final Optional<ExactNumber> multiple = angle.flatMap(value -> value instanceof ExactPower power
                ? power.piMultiple() : value.signum() == 0 ? Optional.of(ExactNumber.ZERO) : Optional.empty());
        if (multiple.isEmpty()) {
            return Optional.empty();
        }
        final Optional<ExactNumber> sine = sineOfPiTimes(multiple.get());
        if (sine.isEmpty()) {
            return Optional.empty();
        }
        final ExactNumber sin = sine.get();
        // cos(rπ) = sin((r + 1/2)π), and r + 1/2 has a denominator of 1, 2, 3, 4 or 6 whenever r has
        final ExactNumber cos = sineOfPiTimes(multiple.get().add(ExactNumber.fraction(1, 2))).orElseThrow();
        return switch (this.trigonometricFunctionType) {
            case SINE -> Optional.of(sin);
            case COSINE -> Optional.of(cos);
            case TANGENT -> ExactArithmetic.divide(sin, cos);
            case SECANT -> ExactArithmetic.divide(ExactNumber.ONE, cos);
            case COSECANT -> ExactArithmetic.divide(ExactNumber.ONE, sin);
            case COTANGENT -> ExactArithmetic.divide(cos, sin);
        };
    }

    /**
     * {@return sin(r·π) exactly, when the fraction r has a denominator of 1, 2, 3, 4 or 6}
     * The angle is brought into [0, 2) turns of π, then to its reference angle in [0, 1/2].
     */
    private static Optional<ExactNumber> sineOfPiTimes(final ExactNumber r) {
        final ExactNumber half = ExactNumber.fraction(1, 2);
        // taking away the even part of r's whole number (rounded toward 0) leaves r mod 2 in (-2, 2)
        final BigInteger turns = r.wholePart().divide(r.denominator());
        ExactNumber reduced = r.subtract(ExactNumber.of(new BigDecimal(turns.subtract(turns.mod(BigInteger.TWO)))));
        if (reduced.signum() < 0) {
            reduced = reduced.add(ExactNumber.of(2));
        }
        final boolean negative = reduced.subtract(ExactNumber.ONE).signum() >= 0;
        if (negative) {
            reduced = reduced.subtract(ExactNumber.ONE);
        }
        final ExactNumber reference = reduced.subtract(half).signum() > 0 ? ExactNumber.ONE.subtract(reduced) : reduced;
        final Optional<ExactNumber> value = firstQuadrantSine(reference);
        return negative ? value.map(ExactNumber::negate) : value;
    }

    /** {@return sin(t·π) for t of 0, 1/6, 1/4, 1/3 or 1/2} */
    private static Optional<ExactNumber> firstQuadrantSine(final ExactNumber t) {
        final ExactNumber half = ExactNumber.fraction(1, 2);
        if (t.signum() == 0) {
            return Optional.of(ExactNumber.ZERO);
        } else if (t.equals(ExactNumber.fraction(1, 6))) {
            return Optional.of(half);
        } else if (t.equals(ExactNumber.fraction(1, 4))) {
            return ExactNumber.of(2).sqrt().map(root -> root.multiply(half));
        } else if (t.equals(ExactNumber.fraction(1, 3))) {
            return ExactNumber.of(3).sqrt().map(root -> root.multiply(half));
        }
        return t.equals(half) ? Optional.of(ExactNumber.ONE) : Optional.empty();
    }

    @Override
    public double evaluate(final double x) {
        final double angle = this.innerFunction.evaluate(x);
        final int quarterTurn = quarterTurn(angle);
        if (quarterTurn >= 0) {
            return evaluateAtQuarterTurn(quarterTurn);
        }
        return switch (this.trigonometricFunctionType) {
            case COSINE -> Math.cos(angle);
            case SINE -> Math.sin(angle);
            case TANGENT -> Math.tan(angle);
            case SECANT -> 1 / Math.cos(angle);
            case COSECANT -> 1 / Math.sin(angle);
            case COTANGENT -> 1 / Math.tan(angle);
        };
    }

    /**
     * Returns which multiple of π/2 the angle is, as 0, 1, 2 or 3 (k mod 4 for kπ/2),
     * or -1 when the angle is not a multiple of π/2.
     * An angle counts as kπ/2 when it is within one unit in the last place (ulp) of it,
     * which covers the rounding in values such as Math.PI / 2 or 3 * Math.PI / 2.
     * Angles of size 1e9 or more are left to Math: there one ulp is no longer small next to π/2.
     */
    private static int quarterTurn(final double angle) {
        if (!(Math.abs(angle) < LARGEST_SNAPPED_ANGLE)) {
            return -1;
        }
        final double turns = Math.rint(angle / HALF_PI);
        if (!(Math.abs(angle - turns * HALF_PI) <= Math.ulp(angle))) {
            return -1;
        }
        return (int) Math.floorMod((long) turns, 4L);
    }

    /**
     * Exact value at kπ/2, where sin and cos are 0 or ±1.
     * Where the function has a vertical asymptote (tan and sec at π/2 + kπ, csc and cot at kπ)
     * the value is the one-sided limit from the right, +∞ or -∞: csc(0) = +∞, csc(π) = -∞,
     * tan(π/2) = -∞. The zeros below carry the sign that sin and cos have just to the right
     * of each angle, so dividing by them gives that infinity.
     */
    private double evaluateAtQuarterTurn(final int quarterTurn) {
        final double[] sines = {0.0, 1, -0.0, -1};
        final double[] cosines = {1, -0.0, -1, 0.0};
        final double sin = sines[quarterTurn];
        final double cos = cosines[quarterTurn];
        final double value = switch (this.trigonometricFunctionType) {
            case SINE -> sin;
            case COSINE -> cos;
            case TANGENT -> sin / cos;
            case SECANT -> 1 / cos;
            case COSECANT -> 1 / sin;
            case COTANGENT -> cos / sin;
        };
        // Adding 0.0 turns a -0.0 result into 0.0 and leaves every other value unchanged
        return value + 0.0;
    }

    @Override
    public UnivariateFunction simplify() {
        if (this.innerFunction.getFuncType() == FunctionType.CONSTANT) {
            return ConstantFunction.builder()
                    .funcName(this.funcName)
                    .value(this.evaluate(0.0))
                    .build();
        }
        return TrigonometricFunction.builder()
                .funcName(this.funcName)
                .varName(this.varName)
                .trigonometricFunctionType(this.trigonometricFunctionType)
                .innerFunction(this.innerFunction.simplify())
                .build();
    }

    /**
     * Returns the derivative using the chain rule, where u is the inner function:
     * <ul>
     *     <li>sin(u)' = u' · cos(u)</li>
     *     <li>cos(u)' = -1 · u' · sin(u)</li>
     *     <li>tan(u)' = u' · sec(u) · sec(u)</li>
     *     <li>sec(u)' = u' · sec(u) · tan(u)</li>
     *     <li>csc(u)' = -1 · u' · csc(u) · cot(u)</li>
     *     <li>cot(u)' = -1 · u' · csc(u) · csc(u)</li>
     * </ul>
     * The result is a {@link CompositeFunction} (a product of factors).
     */
    @Override
    public UnivariateFunction derivative() {
        final UnivariateFunction innerDerivative = innerFunction.derivative();
        final PolynomialFunction minusOne = PolynomialFunction.constant(-1, this.funcName, this.varName);
        return switch (this.trigonometricFunctionType) {
            case SINE -> product(innerDerivative, withType(COSINE));
            case COSINE -> product(minusOne, innerDerivative, withType(SINE));
            case TANGENT -> product(innerDerivative, withType(SECANT), withType(SECANT));
            case SECANT -> product(innerDerivative, withType(SECANT), withType(TANGENT));
            case COSECANT -> product(minusOne, innerDerivative, withType(COSECANT), withType(COTANGENT));
            case COTANGENT -> product(minusOne, innerDerivative, withType(COSECANT), withType(COSECANT));
        };
    }

    /** {@return the product of the given factors, named after this function's derivative} */
    private CompositeFunction product(final UnivariateFunction... factors) {
        return new CompositeFunction(this.funcName + "'", List.of(factors));
    }

    /** {@return a trigonometric function of the given type with a copy of this function's inner function} */
    private TrigonometricFunction withType(final TrigonometricFunctionType type) {
        return new TrigonometricFunction(this.funcName, this.varName, type,
                innerFunction);
    }

    /**
     * Antiderivative when the inner function is linear, u = ax + b (a PolynomialFunction of degree
     * at most 1, or a ConstantFunction). With a ≠ 0, the constant of integration left out:
     * <ul>
     *     <li>∫sin(u) = -cos(u) / a</li>
     *     <li>∫cos(u) = sin(u) / a</li>
     *     <li>∫tan(u) = -ln|cos(u)| / a</li>
     *     <li>∫sec(u) = ln|sec(u) + tan(u)| / a</li>
     *     <li>∫csc(u) = -ln|csc(u) + cot(u)| / a</li>
     *     <li>∫cot(u) = ln|sin(u)| / a</li>
     * </ul>
     * With a = 0 the function is the constant k = f(b), and the antiderivative is k·x.
     * Other inner functions (such as sin(x²)) generally have no antiderivative in terms of
     * these functions, so they throw; their definite integrals still work through the
     * numeric fallback of {@link #integral(double, double)}.
     * @throws UnsupportedOperationException when the inner function is not linear
     */
    @Override
    public UnivariateFunction integral() {
        final double slope = PolynomialFunction.linearSlope(this.innerFunction).orElseThrow(() -> new UnsupportedOperationException(
                "Indefinite integral of a trigonometric function is only implemented for a linear inner function (ax + b)"));
        final String name = "∫" + this.funcName;
        if (slope == 0) {
            final List<PolynomialTerm> terms = new LinkedList<>();
            terms.add(new PolynomialTerm(this.evaluate(0.0), this.varName, 1));
            return new PolynomialFunction(terms, name, this.varName);
        }
        final PolynomialFunction oneOverSlope = PolynomialFunction.constant(1 / slope, name, this.varName);
        final PolynomialFunction minusOneOverSlope = PolynomialFunction.constant(-1 / slope, name, this.varName);
        return switch (this.trigonometricFunctionType) {
            case SINE -> new CompositeFunction(name, List.of(minusOneOverSlope, withType(COSINE)));
            case COSINE -> new CompositeFunction(name, List.of(oneOverSlope, withType(SINE)));
            case TANGENT -> new CompositeFunction(name, List.of(minusOneOverSlope, lnOfAbs(withType(COSINE))));
            case SECANT -> new CompositeFunction(name, List.of(oneOverSlope, lnOfAbs(sum(withType(SECANT), withType(TANGENT)))));
            case COSECANT -> new CompositeFunction(name, List.of(minusOneOverSlope, lnOfAbs(sum(withType(COSECANT), withType(COTANGENT)))));
            case COTANGENT -> new CompositeFunction(name, List.of(oneOverSlope, lnOfAbs(withType(SINE))));
        };
    }

    /** ln|g| for the given function g. */
    private NaturalLogFunction lnOfAbs(final UnivariateFunction g) {
        return NaturalLogFunction.lnOfAbs(g, this.varName);
    }

    /** f + g for two trigonometric functions. */
    private ComplexFunction sum(final TrigonometricFunction f, final TrigonometricFunction g) {
        return ComplexFunction.builder()
                .funcName("sum")
                .varName(this.varName)
                .functions(List.of(new CompositeFunction("f", List.of(f)), new CompositeFunction("g", List.of(g))))
                .build();
    }

    @Override
    public String formula() {
        return TrigonometricFunctionType.toShortName(trigonometricFunctionType) + "(" + innerFunction.formula() + ")";
    }

    @Override
    public String toString() {
        return this.getFuncName() + "(" + this.getVarName() + ") = " + this.formula();
    }

    @Override
    public UnivariateFunction withName(final String newFuncName) {
        return TrigonometricFunction.builder()
                .funcName(newFuncName)
                .varName(this.varName)
                .trigonometricFunctionType(this.trigonometricFunctionType)
                .innerFunction(this.innerFunction)
                .build();
    }

    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (other instanceof TrigonometricFunction) {
            final TrigonometricFunction otherTrigonometricFunction = (TrigonometricFunction) other;
            return this.trigonometricFunctionType.equals(otherTrigonometricFunction.trigonometricFunctionType) && this.innerFunction.equals(otherTrigonometricFunction.innerFunction);
        }
        return false;
    }

    /** Consistent with {@link #equals(Object)}: equal functions have the same type. */
    @Override
    public int hashCode() {
        return this.trigonometricFunctionType.hashCode();
    }

    /**
     * {@return the largest value over the whole domain: the top of {@link #getRange()}, so 1 for sin x and
     * +∞ for tan x or sec x} When the function only gets close to its top value without reaching
     * it, this is that value anyway (the supremum): sin x for x in (0, π/2) gives 1.
     * @throws ArithmeticException when the function takes no value at all
     */
    @Override
    public double getMaxValue() {
        return highest(this.getRange().getIntervals());
    }

    /**
     * {@return the largest value for x in a range, exact (the supremum, as in {@link #getMaxValue()}):
     * sin x over [0, π/4] gives √2/2, and tan x over [0, π/2] gives +∞}
     * @throws UnsupportedOperationException when the inner function is not a polynomial or a
     * constant, since only those give exact angles over a range of x
     * @throws ArithmeticException when the function takes no value for x in the range
     */
    @Override
    public double getMaxValue(final Range range) {
        return highest(this.valuesFor(range));
    }

    /**
     * {@return the smallest value over the whole domain: the bottom of {@link #getRange()}, so -1 for
     * sin x and -∞ for tan x or sec x (the infimum when it is not reached)}
     * @throws ArithmeticException when the function takes no value at all
     */
    @Override
    public double getMinValue() {
        return lowest(this.getRange().getIntervals());
    }

    /**
     * {@return the smallest value for x in a range, exact (the infimum, as in {@link #getMinValue()}):
     * cos x over [0, 2π/3] gives -1/2}
     * @throws UnsupportedOperationException when the inner function is not a polynomial or a
     * constant, since only those give exact angles over a range of x
     * @throws ArithmeticException when the function takes no value for x in the range
     */
    @Override
    public double getMinValue(final Range range) {
        return lowest(this.valuesFor(range));
    }

    /** {@return the values this function takes for x in a range, through the exact angles there} */
    private List<Range> valuesFor(final Range range) {
        final List<Range> angles;
        if (this.innerFunction instanceof ConstantFunction) {
            angles = List.of(Range.singleton(this.innerFunction.evaluate(0.0)));
        } else if (this.innerFunction instanceof PolynomialFunction polynomial) {
            angles = polynomial.getRange(range).getIntervals();
        } else {
            throw new UnsupportedOperationException("The maximum and minimum of a trigonometric function over a range "
                    + "are only implemented for a polynomial or constant inner function: " + this.toString());
        }
        final List<Range> values = new ArrayList<>();
        for (final Range angleRange : angles) {
            values.addAll(this.valuesOver(angleRange));
        }
        return RealSet.of(values).getIntervals();
    }

    private double highest(final List<Range> values) {
        if (values.isEmpty()) {
            throw new ArithmeticException(this.toString() + " takes no value there");
        }
        return RealSet.of(values).supremum();
    }

    private double lowest(final List<Range> values) {
        if (values.isEmpty()) {
            throw new ArithmeticException(this.toString() + " takes no value there");
        }
        return RealSet.of(values).infimum();
    }

    TrigonometricFunction(final String funcName, final String varName, final TrigonometricFunctionType trigonometricFunctionType, final UnivariateFunction innerFunction) {
        this.funcName = funcName;
        this.varName = varName;
        this.trigonometricFunctionType = trigonometricFunctionType;
        this.innerFunction = innerFunction;
    }

    /**
     * Builds a {@link TrigonometricFunction} one value at a time; see {@link TrigonometricFunction#builder()}.
     */
    public static class TrigonometricFunctionBuilder {
        private String funcName;
        private String varName;
        private TrigonometricFunctionType trigonometricFunctionType;
        private UnivariateFunction innerFunction;

        TrigonometricFunctionBuilder() {
        }

        /**
         * Sets the name of the function.
         * @param funcName the name of the function
         * @return this builder
         */
        public TrigonometricFunctionBuilder funcName(final String funcName) {
            this.funcName = funcName;
            return this;
        }

        /**
         * Sets the name of the variable.
         * @param varName the name of the variable
         * @return this builder
         */
        public TrigonometricFunctionBuilder varName(final String varName) {
            this.varName = varName;
            return this;
        }

        /**
         * Sets the kind of trigonometric function.
         * @param trigonometricFunctionType the kind of trigonometric function
         * @return this builder
         */
        public TrigonometricFunctionBuilder trigonometricFunctionType(final TrigonometricFunctionType trigonometricFunctionType) {
            this.trigonometricFunctionType = trigonometricFunctionType;
            return this;
        }

        /**
         * Sets the inner function.
         * @param innerFunction the inner function
         * @return this builder
         */
        public TrigonometricFunctionBuilder innerFunction(final UnivariateFunction innerFunction) {
            this.innerFunction = innerFunction;
            return this;
        }

        /**
         * {@return a new {@link TrigonometricFunction} with the values set on this builder}
         */
        public TrigonometricFunction build() {
            return new TrigonometricFunction(this.funcName, this.varName, this.trigonometricFunctionType, this.innerFunction);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static TrigonometricFunctionBuilder builder() {
        return new TrigonometricFunctionBuilder();
    }

    /**
     * {@return the name of the function}
     */
    public String getFuncName() {
        return this.funcName;
    }

    /**
     * {@return the name of the variable}
     */
    public String getVarName() {
        return this.varName;
    }

    /**
     * {@return the kind of trigonometric function}
     */
    public TrigonometricFunctionType getTrigonometricFunctionType() {
        return this.trigonometricFunctionType;
    }

    /**
     * {@return the inner function}
     */
    public UnivariateFunction getInnerFunction() {
        return this.innerFunction;
    }
}
