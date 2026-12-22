package io.github.mjephter2.mathutils.calculus.univariate.functions.combinations;

import io.github.mjephter2.mathutils.internal.RootPowerIntegrals;

import io.github.mjephter2.mathutils.internal.CalculusRange;
import io.github.mjephter2.mathutils.internal.Domains;
import io.github.mjephter2.mathutils.internal.Zeros;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import io.github.mjephter2.mathutils.internal.ExactLimits;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;
import java.util.Optional;
import io.github.mjephter2.mathutils.core.ExactValue;
import java.util.Map;
import io.github.mjephter2.mathutils.internal.ExactBounds;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.ArcTangentFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.DerivativeUtils;
import io.github.mjephter2.mathutils.internal.NumericExtremes;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalDouble;

/**
 * Class implementing a Rational function
 */
public final class RationalFunction implements UnivariateFunction {

    private final UnivariateFunction numerator;
    private final UnivariateFunction denominator;
    private final String funcName;
    private final String varName;

    @Override
    public String getFuncName() {
        return this.funcName;
    }

    @Override
    public String getVarName() {
        return this.varName;
    }

    @Override
    public FunctionType getFuncType() {
        return FunctionType.RATIONAL;
    }

    @Override
    /**
     * {@return where both the numerator and the denominator are defined, minus the zeros of the
     * denominator} Those zeros are found for a polynomial or constant denominator (see
     * {@link PolynomialFunction#realRoots}), and for any other denominator whose equation
     * denominator = 0 can be solved exactly, so e^x as a denominator takes nothing out
     * and ln(x) takes out x = 1. A denominator that is 0 everywhere leaves an empty domain.
     * @throws UnsupportedOperationException when the zeros of the denominator cannot be found
     */
    public RealSet getDomain() {
        final RealSet zeros;
        if (this.denominator instanceof ConstantFunction) {
            if (((ConstantFunction) this.denominator).getValue() == 0) {
                return RealSet.of();
            }
            zeros = RealSet.of();
        } else if (this.denominator instanceof PolynomialFunction) {
            if (((PolynomialFunction) this.denominator).isZeroFunction()) {
                return RealSet.of();
            }
            zeros = RealSet.of(PolynomialFunction.realRoots((PolynomialFunction) this.denominator).stream()
                    .map(Range::singleton).toList());
        } else {
            zeros = Domains.zerosOf(this.denominator).orElseThrow(() -> new UnsupportedOperationException(
                    "getDomain needs the zeros of the denominator, which are only found for polynomial and constant"
                    + " denominators, or when denominator = 0 can be solved exactly, not "
                    + this.denominator.getFuncType()));
        }

        return this.numerator.getDomain()
                .intersection(this.denominator.getDomain())
                .difference(zeros);
    }

    /**
     * {@inheritDoc} The gaps the numerator or the denominator has in the window are taken out too.
     * When the zeros of the denominator over all reals are not known, its zeros in the window are
     * used where they can all be found, so 1/sin x over [-4, 4] leaves out -π, 0 and π.
     * @throws UnsupportedOperationException when the zeros of the denominator in the window cannot
     *     be found
     */
    @Override
    public RealSet getDomain(final Range window) {
        try {
            return Domains.within(this, window, List.of(this.numerator, this.denominator));
        } catch (UnsupportedOperationException e) {
            final RealSet zeros = Domains.zerosIn(this.denominator, window).orElseThrow(() -> e);
            return Domains.ofParts(window, List.of(this.numerator, this.denominator)).difference(zeros);
        }
    }

    /** {@inheritDoc} The exact values of its parts' gaps in the window are kept too. */
    @Override
    public Map<Double, ExactValue> exactDomainValues(final Range window) {
        return Domains.exactWithin(this, window, List.of(this.numerator, this.denominator));
    }

    /** {@inheritDoc} These are the exact zeros of its parts where the whole is 0. */
    @Override
    public Map<Double, ExactValue> exactZerosIn(final Range window) {
        return Zeros.ofParts(this, window, List.of(this.numerator));
    }

    /**
     * {@return the exact set of values of p / q for a polynomial or constant numerator and denominator}
     * On each part of the domain (between two zeros of q) the function is continuous, and it
     * only turns where the numerator of its derivative, p'q - pq', is 0. So each part's values
     * run from the smallest to the largest of: the values at those turning points (reached), and
     * the limits at the ends of the part (not reached), which are ±∞ at a pole, the value of the
     * reduced fraction at a hole such as x = 1 in (x² - 1)/(x - 1), and the ratio of the leading
     * terms at ±∞. For example, 1/x gives (-∞, 0) ∪ (0, ∞) and x²/(x² + 1) gives [0, 1).
     * @throws UnsupportedOperationException when the numerator or the denominator is not a
     *     polynomial or a constant
     */
    @Override
    public RealSet getRange() {
        final double[] p = polynomialCoefficients(this.numerator);
        final double[] q = polynomialCoefficients(this.denominator);
        if (p == null || q == null) {
            return CalculusRange.of(this).map(CalculusRange.Result::range).orElseThrow(() ->
                    new UnsupportedOperationException("getRange is only implemented for polynomial and constant"
                    + " numerators and denominators, or when the slope's zeros can be solved exactly, not "
                    + this.numerator.getFuncType() + " / " + this.denominator.getFuncType()));
        }
        if (q.length == 0) {
            return RealSet.of();
        }
        if (p.length == 0) {
            return RealSet.of(Range.singleton(0.0));
        }
        // p'q - pq', whose roots are the turning points
        final double[] slopeNumerator = subtract(multiply(derivative(p), q), multiply(p, derivative(q)));
        final List<Double> turningPoints = slopeNumerator.length == 0
                ? List.of() : PolynomialFunction.realRoots(polynomial(slopeNumerator));

        final List<Range> values = new ArrayList<>();
        for (final Range part : this.getDomain().getIntervals()) {
            values.add(valuesOn(part, p, q, turningPoints));
        }
        return RealSet.of(values);
    }

    /**
     * {@inheritDoc} When the numerator or denominator is not a polynomial, the range is worked out
     * from the turning points, whose exact values are kept: ln(x)/x has the range (-∞, e^(-1)].
     */
    @Override
    public Map<Double, ExactValue> exactRangeValues() {
        if (polynomialCoefficients(this.numerator) == null || polynomialCoefficients(this.denominator) == null) {
            return CalculusRange.of(this).map(CalculusRange.Result::exactValues).orElseThrow(() ->
                    new UnsupportedOperationException("getRange is not known for " + this));
        }
        return ExactBounds.valuesOf(getRange(), List.of());
    }

    /**
     * {@inheritDoc} The roots of a polynomial denominator are given exactly, so 1/(x² - 2) has the
     * domain (-∞, -√2) ∪ (-√2, √2) ∪ (√2, ∞).
     */
    @Override
    public Map<Double, ExactNumber> exactDomainValues() {
        final List<ExactNumber> known = new ArrayList<>(ExactBounds.rootsOf(this.denominator));
        known.addAll(ExactBounds.domainValuesOf(List.of(this.numerator, this.denominator)));
        return ExactBounds.of(getDomain(), known);
    }

    /**
     * {@return the values of p / q on one part of the domain, where q has no zero} With a polynomial or
     * constant numerator and denominator, the domain is every real number but the zeros of q, so
     * each part is an open interval whose ends (zeros of q, or ±∞) are never reached: only the
     * values at turning points are.
     */
    private static Range valuesOn(final Range part, final double[] p, final double[] q, final List<Double> turningPoints) {
        final double lower = part.getLowerBound();
        final double upper = part.getUpperBound();
        final double atLower = limitAt(p, q, lower, 1);
        final double atUpper = limitAt(p, q, upper, -1);
        final List<Double> reached = new ArrayList<>();
        for (final double point : turningPoints) {
            if (point > lower && point < upper) {
                reached.add(evaluate(p, point) / evaluate(q, point));
            }
        }
        double min = Math.min(atLower, atUpper);
        double max = Math.max(atLower, atUpper);
        for (final double value : reached) {
            min = Math.min(min, value);
            max = Math.max(max, value);
        }
        if (min == max) {
            // constant on this part, such as (2x + 2)/(x + 1)
            return Range.singleton(min + 0.0);
        }
        final double lowest = min;
        final double highest = max;
        final boolean includeMin = reached.stream().anyMatch(value -> sameValue(value, lowest));
        final boolean includeMax = reached.stream().anyMatch(value -> sameValue(value, highest));
        return new Range(min + 0.0, max + 0.0, includeMin, includeMax);
    }

    /**
     * {@return the limit of p / q at a bound, approached from the right (side 1) or the left (side -1)}
     * At ±∞ it is the limit of the ratio of the leading terms. At a finite point a it divides
     * (x - a) out of p and q as many times as each has it as a root, so p / q is
     * (p₁(a) / q₁(a)) · (x - a)^k there: 0 for k > 0, p₁(a) / q₁(a) for k = 0, and ±∞ for k < 0.
     */
    private static double limitAt(final double[] p, final double[] q, final double bound, final int side) {
        if (Double.isInfinite(bound)) {
            final int power = (p.length - 1) - (q.length - 1);
            final double ratio = p[p.length - 1] / q[q.length - 1];
            if (power < 0) {
                return 0.0;
            }
            if (power == 0) {
                return ratio;
            }
            final boolean flips = bound < 0 && power % 2 == 1;
            return (ratio > 0) != flips ? Double.POSITIVE_INFINITY : Double.NEGATIVE_INFINITY;
        }
        double[] reducedP = p;
        double[] reducedQ = q;
        int power = 0;
        while (reducedP.length > 1 && isRoot(reducedP, bound)) {
            reducedP = divideByRoot(reducedP, bound);
            power++;
        }
        while (reducedQ.length > 1 && isRoot(reducedQ, bound)) {
            reducedQ = divideByRoot(reducedQ, bound);
            power--;
        }
        final double ratio = evaluate(reducedP, bound) / evaluate(reducedQ, bound);
        if (power > 0) {
            return 0.0;
        }
        if (power == 0) {
            return ratio;
        }
        // (x - a)^power is negative just left of a when the power is odd
        final boolean flips = side < 0 && power % 2 != 0;
        return (ratio > 0) != flips ? Double.POSITIVE_INFINITY : Double.NEGATIVE_INFINITY;
    }

    /** {@return whether a value reached at a turning point (always finite) equals a bound up to rounding} */
    private static boolean sameValue(final double reached, final double bound) {
        if (Double.isInfinite(bound)) {
            return false;
        }
        return Math.abs(reached - bound) <= 1e-12 * Math.max(1, Math.max(Math.abs(reached), Math.abs(bound)));
    }

    /** {@return whether a is a root of the polynomial, up to rounding relative to the size of its terms} */
    private static boolean isRoot(final double[] c, final double a) {
        double scale = 0;
        double power = 1;
        for (final double coefficient : c) {
            scale += Math.abs(coefficient * power);
            power *= a;
        }
        return Math.abs(evaluate(c, a)) <= 1e-9 * scale;
    }

    /** {@return the quotient of the polynomial by (x - a), dropping the (near zero) remainder} */
    private static double[] divideByRoot(final double[] c, final double a) {
        final double[] quotient = new double[c.length - 1];
        double carry = 0;
        for (int i = c.length - 1; i >= 1; i--) {
            carry = c[i] + carry * a;
            quotient[i - 1] = carry;
        }
        return quotient;
    }

    private static double evaluate(final double[] c, final double x) {
        double value = 0;
        for (int i = c.length - 1; i >= 0; i--) {
            value = value * x + c[i];
        }
        return value;
    }

    private static double[] derivative(final double[] c) {
        if (c.length <= 1) {
            return new double[0];
        }
        final double[] derivative = new double[c.length - 1];
        for (int i = 1; i < c.length; i++) {
            derivative[i - 1] = i * c[i];
        }
        return derivative;
    }

    private static double[] multiply(final double[] a, final double[] b) {
        if (a.length == 0 || b.length == 0) {
            return new double[0];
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
        final double[] difference = new double[Math.max(a.length, b.length)];
        for (int i = 0; i < difference.length; i++) {
            difference[i] = (i < a.length ? a[i] : 0) - (i < b.length ? b[i] : 0);
        }
        return trimmed(difference);
    }

    /** {@return the coefficients without zero leading ones; empty for the zero polynomial} */
    private static double[] trimmed(final double[] c) {
        int length = c.length;
        while (length > 0 && c[length - 1] == 0) {
            length--;
        }
        return Arrays.copyOf(c, length);
    }

    private PolynomialFunction polynomial(final double[] c) {
        return polynomial(c, this.varName);
    }

    private static PolynomialFunction polynomial(final double[] c, final String varName) {
        final List<PolynomialTerm> terms = new LinkedList<>();
        for (int k = c.length - 1; k >= 0; k--) {
            if (c[k] != 0) {
                terms.add(new PolynomialTerm(c[k], varName, k));
            }
        }
        return new PolynomialFunction(terms, "p", varName);
    }

    /** {@return the numerator's exact value over the denominator's, when the denominator is not 0} */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactNumber x) {
        return exactValueAt((ExactValue) ExactArithmetic.checked(x));
    }

    /** {@return the numerator's exact value at x over the denominator's, when the denominator is a nonzero number} */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactValue x) {
        ExactArithmetic.checked(x);
        final Optional<ExactValue> top = this.numerator.exactValueAt(x);
        final Optional<ExactValue> bottom = this.denominator.exactValueAt(x);
        return top.isPresent() && bottom.isPresent() ? ExactArithmetic.divide(top.get(), bottom.get()) : Optional.empty();
    }

    /**
     * {@return the exact limit at the point: the numerator's value over the denominator's, or, while
     * both are 0 there, the same for their derivatives (L'Hôpital's rule), such as 2 for
     * (x² - 1)/(x - 1) at 1 or 1 for sin(x)/x at 0}
     */
    @Override
    public Optional<ExactValue> exactLimit(final ExactNumber point) {
        return ExactLimits.agreeing(this, point, () -> ExactLimits.quotient(this.numerator, this.denominator, point));
    }

    @Override
    public double evaluate(final double x) {
        return numerator.evaluate(x) / denominator.evaluate(x);
    }

    @Override
    /**
     * Simplifies the numerator and the denominator. When both are constants the result is the
     * ConstantFunction of their quotient (±∞ or NaN for a zero denominator, as evaluate gives);
     * when only the denominator is the constant 1 the result is the numerator. Otherwise the
     * result is the quotient of the simplified parts. Common factors are not cancelled, since
     * that would change the domain.
     */
    public UnivariateFunction simplify() {
        final UnivariateFunction simplifiedNumerator = this.numerator.simplify();
        final UnivariateFunction simplifiedDenominator = this.denominator.simplify();
        if (simplifiedDenominator instanceof ConstantFunction) {
            final double denominatorValue = simplifiedDenominator.evaluate(0.0);
            if (simplifiedNumerator instanceof ConstantFunction) {
                return ConstantFunction.builder()
                        .funcName(this.funcName)
                        .value(simplifiedNumerator.evaluate(0.0) / denominatorValue)
                        .build();
            }
            if (denominatorValue == 1) {
                return simplifiedNumerator;
            }
        }
        return RationalFunction.builder()
                .funcName(this.funcName)
                .varName(this.varName)
                .numerator(simplifiedNumerator)
                .denominator(simplifiedDenominator)
                .build();
    }

    @Override
    public UnivariateFunction derivative() {
        return DerivativeUtils.quotientRule(this.numerator, this.denominator);
    }

    /**
     * Antiderivative of P / D for a polynomial (or constant) numerator P and denominator D, the
     * constant of integration left out.
     * <ul>
     *   <li>D = ax + b with a ≠ 0: dividing P by x - r, where r = -b/a is the root of the
     *   denominator, gives P = (x - r)·Q + P(r), so P / (ax + b) = Q / a + P(r) / (ax + b) and
     *   ∫ = (1/a)·∫Q + (P(r) / a)·ln|ax + b|. The log term is left out when P(r) = 0.</li>
     *   <li>D = b, a constant: ∫ = (1/b)·∫P.</li>
     *   <li>D of degree 2 or more: partial fractions over its real linear and quadratic factors,
     *   see {@link #partialFractionsIntegral()}.</li>
     *   <li>D a root of one term c·x^m, R = ⁿ√(c·x^m), and P a polynomial: each term a·x^k of P
     *   gives a·x^(k + 1) / ((k + 1 - m/n)·R), so ∫1/∛x = (3/2)·x/∛x; a term whose antiderivative
     *   is a logarithm, such as x^(-1) left over, throws.</li>
     * </ul>
     * Other numerators and denominators (such as sin x / x) throw; their definite integrals
     * still use the numeric fallback.
     * @throws UnsupportedOperationException when the numerator or denominator is not a polynomial
     * @throws ArithmeticException when the denominator is the constant 0
     */
    @Override
    public UnivariateFunction integral() {
        if (this.denominator instanceof RadicalFunction root && this.numerator instanceof PolynomialFunction polynomial) {
            final Optional<UnivariateFunction> rootPower = RootPowerIntegrals.ofQuotient(polynomial, root, "∫" + this.funcName);
            if (rootPower.isPresent()) {
                return rootPower.get();
            }
        }
        final OptionalDouble linearSlope = PolynomialFunction.linearSlope(this.denominator);
        if (linearSlope.isEmpty()) {
            return this.partialFractionsIntegral();
        }
        final double slope = linearSlope.getAsDouble();
        final double[] numeratorCoefficients = coefficientsLowToHigh(this.numerator);
        final String name = "∫" + this.funcName;
        final double intercept = this.denominator.evaluate(0.0);
        if (slope == 0) {
            if (intercept == 0) {
                throw new ArithmeticException("The denominator is the constant 0: " + this.toString());
            }
            return integralOf(numeratorCoefficients, 1 / intercept, name);
        }
        final double root = -intercept / slope;
        // Synthetic division of P by (x - root): quotient[k] is the coefficient of x^k in Q.
        final int degree = numeratorCoefficients.length - 1;
        final double[] quotient = new double[Math.max(degree, 0)];
        double carry = 0;
        for (int k = degree; k >= 1; k--) {
            carry = numeratorCoefficients[k] + carry * root;
            quotient[k - 1] = carry;
        }
        // numeratorCoefficients is never empty: a 0 numerator gives {0}
        final double remainder = numeratorCoefficients[0] + carry * root;
        final PolynomialFunction polynomialPart = integralOf(quotient, 1 / slope, name);
        if (remainder == 0) {
            return polynomialPart;
        }
        final CompositeFunction logPart = new CompositeFunction(name, List.of(
                PolynomialFunction.constant(remainder / slope, name, this.varName),
                NaturalLogFunction.lnOfAbs(this.denominator, this.varName)));
        if (polynomialPart.getTerms().isEmpty()) {
            return logPart;
        }
        return ComplexFunction.builder()
                .funcName(name)
                .varName(this.varName)
                .functions(List.of(new CompositeFunction(name, List.of(polynomialPart)), logPart))
                .build();
    }

    /**
     * Antiderivative of P / D by partial fractions, for a polynomial D of degree 2 or more. D is
     * split into real factors: D = c·(x - r₁)^m₁ ··· (x² + p₁x + q₁)^n₁ ···, where each quadratic
     * has no real roots.
     * <ol>
     *   <li>Long division gives P = Q·D + R with deg R &lt; deg D, so P / D = Q + R / D.</li>
     *   <li>R / D = Σ A_ij / (x - rᵢ)^j + Σ (B_ij·x + C_ij) / (x² + pᵢx + qᵢ)^j. The coefficients
     *   come from matching the coefficients of R, a square linear system.</li>
     *   <li>∫A / (x - r) = A·ln|x - r|, and ∫A / (x - r)^j = A / ((1 - j)·(x - r)^(j - 1)) for
     *   j ≥ 2.</li>
     *   <li>For a quadratic Q = x² + px + q = t² + k² with t = x + p/2 and k² = q - p²/4, write
     *   Bx + C = (B/2)·Q' + E with E = C - Bp/2. Then ∫(B/2)·Q'/Q = (B/2)·ln Q, and
     *   ∫(B/2)·Q'/Q^j = (B/2)·Q^(1-j)/(1 - j) for j ≥ 2. For E, ∫1/Q = (1/k)·arctan(t/k), and
     *   each higher power reduces to the one below: ∫1/Q^j = t / (2k²(j - 1)·Q^(j-1)) +
     *   (2j - 3) / (2k²(j - 1))·∫1/Q^(j-1).</li>
     * </ol>
     * For example, ∫1 / (x² - 1) = ½·ln|x - 1| - ½·ln|x + 1|, ∫1 / (x - 1)² = -1 / (x - 1),
     * ∫1 / (x² + 1) = arctan x, and ∫1 / (x² + 1)² = x / (2(x² + 1)) + ½·arctan x.
     * @throws UnsupportedOperationException when the numerator or denominator is not a polynomial
     */
    private UnivariateFunction partialFractionsIntegral() {
        final double[] denominatorCoefficients = polynomialCoefficients(this.denominator);
        if (denominatorCoefficients == null) {
            throw new UnsupportedOperationException(
                    "Indefinite integral of a rational function is only implemented for a polynomial denominator");
        }
        final double[] numeratorCoefficients = coefficientsLowToHigh(this.numerator);
        final String name = "∫" + this.funcName;

        final double[][] quotientAndRemainder = divide(numeratorCoefficients, denominatorCoefficients);
        final double[] quotient = quotientAndRemainder[0];
        final double[] remainder = quotientAndRemainder[1];

        final List<Factor> factors = realFactors(denominatorCoefficients, this.varName);
        final double leading = denominatorCoefficients[denominatorCoefficients.length - 1];
        final double[] fractionCoefficients = fractionCoefficients(remainder, factors, leading);

        final List<CompositeFunction> parts = new ArrayList<>();
        if (trimmed(quotient).length > 0) {
            parts.add(new CompositeFunction(name, List.of(integralOf(quotient, 1, name))));
        }
        int unknown = 0;
        for (final Factor factor : factors) {
            for (int power = 1; power <= factor.multiplicity(); power++) {
                if (factor.isLinear()) {
                    this.addLinearFractionIntegral(parts, factor, power, fractionCoefficients[unknown++], name);
                } else {
                    final double constantCoefficient = fractionCoefficients[unknown++];
                    final double linearCoefficient = fractionCoefficients[unknown++];
                    this.addQuadraticFractionIntegral(parts, factor, power, linearCoefficient, constantCoefficient, name);
                }
            }
        }
        if (parts.isEmpty()) {
            return new PolynomialFunction(new LinkedList<>(), name, this.varName);
        }
        if (parts.size() == 1) {
            return parts.get(0);
        }
        return ComplexFunction.builder()
                .funcName(name)
                .varName(this.varName)
                .functions(parts)
                .build();
    }

    /** ∫A / (x - r)^j: A·ln|x - r| for j = 1, else A / ((1 - j)·(x - r)^(j - 1)). */
    private void addLinearFractionIntegral(final List<CompositeFunction> parts, final Factor factor, final int power,
                                           final double coefficient, final String name) {
        if (coefficient == 0) {
            return;
        }
        if (power == 1) {
            parts.add(new CompositeFunction(name, List.of(
                    PolynomialFunction.constant(coefficient, name, this.varName),
                    NaturalLogFunction.lnOfAbs(polynomial(factor.base()), this.varName))));
        } else {
            parts.add(new CompositeFunction(name, List.of(RationalFunction.builder()
                    .funcName(name)
                    .varName(this.varName)
                    .numerator(PolynomialFunction.constant(coefficient / (1 - power), name, this.varName))
                    .denominator(polynomial(power(factor.base(), power - 1)))
                    .build())));
        }
    }

    /**
     * ∫(Bx + C) / Q^j for Q = x² + px + q with no real roots, as described in
     * {@link #partialFractionsIntegral()}: a log or power term for (B/2)·Q', then rational terms
     * t / Q^i and one arctan term for E = C - Bp/2.
     */
    private void addQuadraticFractionIntegral(final List<CompositeFunction> parts, final Factor factor, final int power,
                                              final double linearCoefficient, final double constantCoefficient,
                                              final String name) {
        final double q = factor.base()[0];
        final double p = factor.base()[1];
        final double half = linearCoefficient / 2;
        if (half != 0) {
            if (power == 1) {
                parts.add(new CompositeFunction(name, List.of(
                        PolynomialFunction.constant(half, name, this.varName),
                        new NaturalLogFunction("ln", this.varName, polynomial(factor.base())))));
            } else {
                parts.add(new CompositeFunction(name, List.of(RationalFunction.builder()
                        .funcName(name)
                        .varName(this.varName)
                        .numerator(PolynomialFunction.constant(half / (1 - power), name, this.varName))
                        .denominator(polynomial(power(factor.base(), power - 1)))
                        .build())));
            }
        }
        final double e = constantCoefficient - linearCoefficient * p / 2;
        if (e == 0) {
            return;
        }
        final double kSquared = q - p * p / 4;
        final double k = Math.sqrt(kSquared);
        // ∫1/Q^j = Σ tCoefficients[i]·t/Q^i (i = 1..j-1) + arctanCoefficient·arctan(t/k)
        final double[] tCoefficients = new double[power];
        double arctanCoefficient = 1 / k;
        for (int j = 2; j <= power; j++) {
            final double carried = (2.0 * j - 3) / (2 * kSquared * (j - 1));
            for (int i = 1; i < j - 1; i++) {
                tCoefficients[i] *= carried;
            }
            arctanCoefficient *= carried;
            tCoefficients[j - 1] = 1 / (2 * kSquared * (j - 1));
        }
        for (int i = 1; i < power; i++) {
            parts.add(new CompositeFunction(name, List.of(RationalFunction.builder()
                    .funcName(name)
                    .varName(this.varName)
                    .numerator(polynomial(new double[]{e * tCoefficients[i] * p / 2, e * tCoefficients[i]}))
                    .denominator(polynomial(power(factor.base(), i)))
                    .build())));
        }
        parts.add(new CompositeFunction(name, List.of(
                PolynomialFunction.constant(e * arctanCoefficient, name, this.varName),
                ArcTangentFunction.builder()
                        .funcName("arctan")
                        .varName(this.varName)
                        .innerFunction(polynomial(new double[]{p / (2 * k), 1 / k}))
                        .build())));
    }

    /**
     * {@return a real factor of a polynomial raised to a multiplicity: base is monic, either x - r, given
     * as {-r, 1}, or x² + px + q with no real roots, given as {q, p, 1}}
     */
    private record Factor(double[] base, int multiplicity) {
        boolean isLinear() {
            return base.length == 2;
        }
    }

    /**
     * Long division of polynomials given by coefficients indexed by exponent.
     * @return {quotient, remainder}, with deg remainder &lt; deg divisor
     */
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

    /**
     * {@return the real factors of a polynomial with their multiplicities: first the linear ones, in
     * increasing order of root, then the quadratics with no real roots} Each real root found by
     * {@link PolynomialFunction#realRoots} is divided out once, then again while the rest is
     * still 0 there (up to rounding). What is left has no real roots; its complex roots come in
     * conjugate pairs z, z̄, each giving the factor x² - 2·Re(z)·x + |z|².
     */
    private static List<Factor> realFactors(final double[] coefficients, final String varName) {
        double[] rest = coefficients;
        final List<Factor> factors = new ArrayList<>();
        for (final double root : PolynomialFunction.realRoots(polynomial(coefficients, varName))) {
            int multiplicity = 0;
            do {
                rest = divideByRoot(rest, root);
                multiplicity++;
            } while (rest.length > 1 && isRoot(rest, root));
            factors.add(new Factor(new double[]{-root + 0.0, 1}, multiplicity));
        }
        if (rest.length > 1) {
            factors.addAll(quadraticFactors(rest));
        }
        return factors;
    }

    /**
     * {@return the quadratic factors of a polynomial with no real roots (so of even degree)} Its roots are
     * found with the Durand-Kerner iteration; roots closer than a small tolerance are one root
     * repeated, which is then refined by Newton's method on the derivative where it is a simple
     * root (the (m - 1)th derivative for multiplicity m). Each root z above the real axis gives
     * x² - 2·Re(z)·x + |z|² with the multiplicity of z. The roots are found for x = s·y, with
     * s = |c₀ / cₙ|^(1/n) the geometric mean of their sizes, so that the y roots have sizes
     * around 1; this keeps x² + 10²⁰⁰ and x² + 10⁻⁴⁰ as accurate as x² + 1.
     * @throws ArithmeticException when the roots are too far apart in size to be found with
     *     doubles, such as for x⁴ + 10³⁰⁰x² + 1
     */
    private static List<Factor> quadraticFactors(final double[] coefficients) {
        final int degree = coefficients.length - 1;
        // c₀ is not 0, since 0 would be a real root
        final double scale = Math.pow(Math.abs(coefficients[0] / coefficients[degree]), 1.0 / degree);
        final double[] monic = new double[coefficients.length];
        for (int i = 0; i <= degree; i++) {
            monic[i] = coefficients[i] / coefficients[degree] / Math.pow(scale, degree - i);
        }
        final double[][] roots = complexRoots(monic);
        final List<Factor> factors = new ArrayList<>();
        final boolean[] used = new boolean[degree];
        for (int i = 0; i < degree; i++) {
            if (used[i] || roots[i][1] <= 0) {
                continue;
            }
            double re = 0;
            double im = 0;
            int multiplicity = 0;
            for (int j = 0; j < degree; j++) {
                if (!used[j] && roots[j][1] > 0 && Math.hypot(roots[j][0] - roots[i][0], roots[j][1] - roots[i][1])
                        <= 1e-4 * Math.max(1, Math.hypot(roots[i][0], roots[i][1]))) {
                    used[j] = true;
                    re += roots[j][0];
                    im += roots[j][1];
                    multiplicity++;
                }
            }
            double[] simple = monic;
            for (int d = 1; d < multiplicity; d++) {
                simple = derivative(simple);
            }
            final double[] scaledRoot = newton(simple, re / multiplicity, im / multiplicity);
            final double[] root = {scale * scaledRoot[0], scale * scaledRoot[1]};
            final double squaredModulus = root[0] * root[0] + root[1] * root[1];
            factors.add(new Factor(new double[]{squaredModulus, -2 * root[0] + 0.0, 1}, multiplicity));
        }
        return factors;
    }

    /** {@return the complex roots of a monic polynomial, as {re, im} pairs, by the Durand-Kerner iteration} */
    private static double[][] complexRoots(final double[] monic) {
        final int degree = monic.length - 1;
        final double[][] roots = new double[degree][];
        // Start on a circle that holds every root (the Cauchy bound), at angles that avoid symmetry
        double bound = 0;
        for (int i = 0; i < degree; i++) {
            bound = Math.max(bound, Math.abs(monic[i]));
        }
        bound += 1;
        for (int i = 0; i < degree; i++) {
            final double angle = 2 * Math.PI * i / degree + 0.4;
            roots[i] = new double[]{bound * Math.cos(angle), bound * Math.sin(angle)};
        }
        for (int iteration = 0; iteration < 5000; iteration++) {
            double largestStep = 0;
            for (int i = 0; i < degree; i++) {
                double[] denominator = {1, 0};
                for (int j = 0; j < degree; j++) {
                    if (j != i) {
                        denominator = complexMultiply(denominator,
                                new double[]{roots[i][0] - roots[j][0], roots[i][1] - roots[j][1]});
                    }
                }
                final double[] step = complexDivide(complexEvaluate(monic, roots[i][0], roots[i][1]), denominator);
                if (!Double.isFinite(step[0] + step[1])) { // NaN or ±∞ in either part
                    throw new ArithmeticException("The complex roots of the denominator are too far apart in size to"
                            + " be found with doubles");
                }
                roots[i][0] -= step[0];
                roots[i][1] -= step[1];
                largestStep = Math.max(largestStep, Math.hypot(step[0], step[1]));
            }
            if (largestStep < 1e-15) {
                break;
            }
        }
        return roots;
    }

    /**
     * Newton's method for a simple complex root of a polynomial, from a close start. The
     * polynomial's coefficients are listed from the constant up. When a step is not finite (the
     * slope is 0 where the iteration stands), the point reached so far is returned.
     * Package-private so tests can start it where the slope is 0.
     */
    static double[] newton(final double[] c, final double re, final double im) {
        final double[] slope = derivative(c);
        double[] z = {re, im};
        for (int i = 0; i < 50; i++) {
            final double[] step = complexDivide(complexEvaluate(c, z[0], z[1]), complexEvaluate(slope, z[0], z[1]));
            if (!Double.isFinite(step[0] + step[1])) { // NaN or ±∞ in either part
                break;
            }
            z = new double[]{z[0] - step[0], z[1] - step[1]};
            if (Math.hypot(step[0], step[1]) <= 1e-16 * Math.max(1, Math.hypot(z[0], z[1]))) {
                break;
            }
        }
        return z;
    }

    private static double[] complexEvaluate(final double[] c, final double re, final double im) {
        double[] value = {0, 0};
        for (int i = c.length - 1; i >= 0; i--) {
            value = complexMultiply(value, new double[]{re, im});
            value[0] += c[i];
        }
        return value;
    }

    private static double[] complexMultiply(final double[] a, final double[] b) {
        return new double[]{a[0] * b[0] - a[1] * b[1], a[0] * b[1] + a[1] * b[0]};
    }

    private static double[] complexDivide(final double[] a, final double[] b) {
        final double denominator = b[0] * b[0] + b[1] * b[1];
        return new double[]{(a[0] * b[0] + a[1] * b[1]) / denominator, (a[1] * b[0] - a[0] * b[1]) / denominator};
    }

    /** {@return the polynomial p raised to a whole power, by coefficients} */
    private static double[] power(final double[] p, final int exponent) {
        double[] result = {1};
        for (int i = 0; i < exponent; i++) {
            result = multiply(result, p);
        }
        return result;
    }

    /**
     * {@return the coefficients of the partial fractions of R / D, in the order of the factors, then of
     * the power j, then (for a quadratic) the constant C before the x coefficient B} They come
     * from matching the coefficients of R = Σ (numerator) · D / base^j, solved with Gaussian
     * elimination (partial pivoting).
     */
    private static double[] fractionCoefficients(final double[] remainder, final List<Factor> factors,
                                                 final double leading) {
        final List<double[]> columns = new ArrayList<>();
        for (int i = 0; i < factors.size(); i++) {
            final Factor factor = factors.get(i);
            for (int power = 1; power <= factor.multiplicity(); power++) {
                double[] cofactor = {leading};
                for (int s = 0; s < factors.size(); s++) {
                    final int exponent = s == i ? factor.multiplicity() - power : factors.get(s).multiplicity();
                    cofactor = multiply(cofactor, power(factors.get(s).base(), exponent));
                }
                columns.add(cofactor);
                if (!factor.isLinear()) {
                    columns.add(multiply(cofactor, new double[]{0, 1}));
                }
            }
        }
        final int n = columns.size();
        final double[][] system = new double[n][n + 1];
        for (int row = 0; row < n; row++) {
            for (int col = 0; col < n; col++) {
                system[row][col] = row < columns.get(col).length ? columns.get(col)[row] : 0;
            }
            system[row][n] = remainder[row]; // the remainder has exactly n coefficients
        }
        for (int pivot = 0; pivot < n; pivot++) {
            int best = pivot;
            for (int row = pivot + 1; row < n; row++) {
                if (Math.abs(system[row][pivot]) > Math.abs(system[best][pivot])) {
                    best = row;
                }
            }
            final double[] swap = system[pivot];
            system[pivot] = system[best];
            system[best] = swap;
            for (int row = 0; row < n; row++) {
                if (row != pivot) {
                    final double factor = system[row][pivot] / system[pivot][pivot];
                    for (int col = pivot; col <= n; col++) {
                        system[row][col] -= factor * system[pivot][col];
                    }
                }
            }
        }
        final double[] solution = new double[n];
        for (int i = 0; i < n; i++) {
            solution[i] = system[i][n] / system[i][i] + 0.0;
        }
        return solution;
    }

    /**
     * {@return the coefficients of a polynomial or constant numerator, indexed by exponent}
     * @throws UnsupportedOperationException for any other numerator
     */
    private static double[] coefficientsLowToHigh(final UnivariateFunction numerator) {
        final double[] coefficients = polynomialCoefficients(numerator);
        if (coefficients == null) {
            throw new UnsupportedOperationException(
                    "Indefinite integral of a rational function is only implemented for a polynomial numerator");
        }
        return coefficients.length == 0 ? new double[]{0.0} : coefficients;
    }

    /**
     * {@return the coefficients of a polynomial or constant, indexed by exponent, without zero leading
     * ones (empty for 0); null for any other function}
     */
    private static double[] polynomialCoefficients(final UnivariateFunction function) {
        if (function instanceof ConstantFunction) {
            return trimmed(new double[]{function.evaluate(0.0)});
        }
        if (!(function instanceof PolynomialFunction polynomial)) {
            return null;
        }
        final int degree = polynomial.getTerms().stream().mapToInt(PolynomialTerm::getExponent).max().orElse(0);
        final double[] coefficients = new double[Math.max(degree, 0) + 1];
        for (final PolynomialTerm term : polynomial.getTerms()) {
            coefficients[term.getExponent()] += term.getCoefficient();
        }
        return trimmed(coefficients);
    }

    /** scale · ∫ of the polynomial with the given coefficients (indexed by exponent). */
    private PolynomialFunction integralOf(final double[] coefficients, final double scale, final String name) {
        final List<PolynomialTerm> terms = new LinkedList<>();
        for (int k = coefficients.length - 1; k >= 0; k--) {
            if (coefficients[k] != 0) {
                terms.add(new PolynomialTerm(scale * coefficients[k] / (k + 1), this.varName, k + 1));
            }
        }
        return new PolynomialFunction(terms, name, this.varName);
    }

    public String toString() {
        return this.getFuncName() + "(" + this.getVarName() + ") = " + this.formula();
    }

    @Override
    public String formula() {
        return "( " + this.numerator.formula() + " ) / ( " + this.denominator.formula() + " )";
    }

    @Override
    public UnivariateFunction withName(final String newFuncName) {
        return new RationalFunction(
                this.numerator,
                this.denominator,
                newFuncName,
                this.varName);
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof RationalFunction that
                && this.numerator.equals(that.numerator) && this.denominator.equals(that.denominator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.numerator, this.denominator);
    }

    /**
     * {@return the largest value of the fraction over its whole domain: the top of {@link #getRange()}, so
     * x²/(x² + 1) gives 1 (approached, never reached) and 1/x gives +∞} When the fraction only gets close to its top value
     * without reaching it, this is that value anyway (the supremum).
     * @throws UnsupportedOperationException when {@link #getRange()} is not exact for this fraction
     */
    @Override
    public double getMaxValue() {
        return this.getRange().supremum();
    }

    /**
     * {@return the highest value of the fraction over a range, found numerically by
     * {@link NumericExtremes#max(UnivariateFunction, Range)}: every piece of the range inside the domain is sampled}
     * @throws ArithmeticException if the range and the domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    @Override
    public double getMaxValue(final Range range) {
        return NumericExtremes.max(this, range);
    }

    /**
     * {@return the smallest value of the fraction over its whole domain: the bottom of {@link #getRange()}, so
     * x²/(x² + 1) gives 0 and 1/x gives -∞} When the fraction only gets close to its bottom value
     * without reaching it, this is that value anyway (the infimum).
     * @throws UnsupportedOperationException when {@link #getRange()} is not exact for this fraction
     */
    @Override
    public double getMinValue() {
        return this.getRange().infimum();
    }

    /**
     * {@return the lowest value of the fraction over a range, found numerically by
     * {@link NumericExtremes#min(UnivariateFunction, Range)}: every piece of the range inside the domain is sampled}
     * @throws ArithmeticException if the range and the domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    @Override
    public double getMinValue(final Range range) {
        return NumericExtremes.min(this, range);
    }

    /**
     * Builds a {@link RationalFunction} one value at a time; see {@link RationalFunction#builder()}.
     */
    public static class RationalFunctionBuilder {
        private UnivariateFunction numerator;
        private UnivariateFunction denominator;
        private String funcName;
        private String varName;

        RationalFunctionBuilder() {
        }

        /**
         * Sets the numerator.
         * @param numerator the numerator
         * @return this builder
         */
        public RationalFunctionBuilder numerator(final UnivariateFunction numerator) {
            this.numerator = numerator;
            return this;
        }

        /**
         * Sets the denominator.
         * @param denominator the denominator
         * @return this builder
         */
        public RationalFunctionBuilder denominator(final UnivariateFunction denominator) {
            this.denominator = denominator;
            return this;
        }

        /**
         * Sets the name of the function.
         * @param funcName the name of the function
         * @return this builder
         */
        public RationalFunctionBuilder funcName(final String funcName) {
            this.funcName = funcName;
            return this;
        }

        /**
         * Sets the name of the variable.
         * @param varName the name of the variable
         * @return this builder
         */
        public RationalFunctionBuilder varName(final String varName) {
            this.varName = varName;
            return this;
        }

        /**
         * {@return a new {@link RationalFunction} with the values set on this builder}
         */
        public RationalFunction build() {
            return new RationalFunction(this.numerator, this.denominator, this.funcName, this.varName);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static RationalFunctionBuilder builder() {
        return new RationalFunctionBuilder();
    }

    /**
     * {@return the numerator}
     */
    public UnivariateFunction getNumerator() {
        return this.numerator;
    }

    /**
     * {@return the denominator}
     */
    public UnivariateFunction getDenominator() {
        return this.denominator;
    }

    /**
     * The quotient numerator(x) / denominator(x).
     * @param numerator the numerator
     * @param denominator the denominator
     * @param funcName the name of the function
     * @param varName the name of the variable
     */
    public RationalFunction(final UnivariateFunction numerator, final UnivariateFunction denominator, final String funcName, final String varName) {
        this.numerator = numerator;
        this.denominator = denominator;
        this.funcName = funcName;
        this.varName = varName;
    }
}
