package io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.utils.DerivativeUtils;

import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;

/**
 * Class implementing a Rational function
 */
@Getter
@AllArgsConstructor
@Builder
public class RationalFunction implements Function {

    final Function numerator;
    final Function denominator;
    final String funcName;
    final String varName;
    private boolean isIndefiniteIntegral;

    public static Function defaultFunc() {
        return RationalFunction.builder()
                .funcName("DefaultRationalFunction")
                .numerator(ConstantFunction.defaultFunc())
                .denominator(PolynomialFunction.defaultFunc())
                .varName("x")
                .build();
    }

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
     * Where both the numerator and the denominator are defined, minus the zeros of the
     * denominator. Those zeros are found for a polynomial or constant denominator (see
     * {@link PolynomialFunction#realRoots}); a denominator that is 0 everywhere leaves an empty
     * domain.
     * @throws UnsupportedOperationException when the denominator is any other kind of function
     */
    public List<Range> getDomain() {
        final List<Double> zeros;
        if (this.denominator instanceof ConstantFunction) {
            if (((ConstantFunction) this.denominator).getValue() == 0) {
                return List.of();
            }
            zeros = List.of();
        } else if (this.denominator instanceof PolynomialFunction) {
            if (((PolynomialFunction) this.denominator).isZeroFunction()) {
                return List.of();
            }
            zeros = PolynomialFunction.realRoots((PolynomialFunction) this.denominator);
        } else {
            throw new UnsupportedOperationException("getDomain needs the zeros of the denominator, which are only found"
                    + " for polynomial and constant denominators, not " + this.denominator.getFuncType());
        }

        List<Range> domain = Range.intersection(this.numerator.getDomain(), this.denominator.getDomain());
        for (final double zero : zeros) {
            domain = domain.stream()
                    .flatMap(range -> Range.rangeExcept(zero, range).stream())
                    .filter(range -> range.getLowerBound() < range.getUpperBound()
                            || (range.isIncludeLowerBound() && range.isIncludeUpperBound()))
                    .toList();
        }
        return domain;
    }

    /**
     * The exact set of values of p / q for a polynomial or constant numerator and denominator.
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
    public List<Range> getRange() {
        final double[] p = polynomialCoefficients(this.numerator);
        final double[] q = polynomialCoefficients(this.denominator);
        if (p == null || q == null) {
            throw new UnsupportedOperationException("getRange is only implemented for polynomial and constant"
                    + " numerators and denominators, not " + this.numerator.getFuncType()
                    + " / " + this.denominator.getFuncType());
        }
        if (q.length == 0) {
            return List.of();
        }
        if (p.length == 0) {
            return List.of(Range.singleton(0.0));
        }
        // p'q - pq', whose roots are the turning points
        final double[] slopeNumerator = subtract(multiply(derivative(p), q), multiply(p, derivative(q)));
        final List<Double> turningPoints = slopeNumerator.length == 0
                ? List.of() : PolynomialFunction.realRoots(polynomial(slopeNumerator));

        final List<Range> values = new ArrayList<>();
        for (final Range part : this.getDomain()) {
            values.add(valuesOn(part, p, q, turningPoints));
        }
        return Range.union(values);
    }

    /** The values of p / q on one part of the domain, where q has no zero. */
    private static Range valuesOn(final Range part, final double[] p, final double[] q, final List<Double> turningPoints) {
        final double lower = part.getLowerBound();
        final double upper = part.getUpperBound();
        if (lower == upper) {
            return Range.singleton(evaluate(p, lower) / evaluate(q, lower) + 0.0);
        }
        // each candidate: {value, 1 if reached}
        final List<double[]> candidates = new ArrayList<>();
        candidates.add(new double[] {limitAt(p, q, lower, 1), part.isIncludeLowerBound() ? 1 : 0});
        candidates.add(new double[] {limitAt(p, q, upper, -1), part.isIncludeUpperBound() ? 1 : 0});
        for (final double point : turningPoints) {
            if (point > lower && point < upper) {
                candidates.add(new double[] {evaluate(p, point) / evaluate(q, point), 1});
            }
        }
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (final double[] candidate : candidates) {
            min = Math.min(min, candidate[0]);
            max = Math.max(max, candidate[0]);
        }
        if (min == max) {
            // constant on this part, such as (2x + 2)/(x + 1)
            return Range.singleton(min + 0.0);
        }
        boolean includeMin = false;
        boolean includeMax = false;
        for (final double[] candidate : candidates) {
            final boolean reached = candidate[1] == 1;
            includeMin |= reached && sameValue(candidate[0], min);
            includeMax |= reached && sameValue(candidate[0], max);
        }
        return new Range(min + 0.0, max + 0.0, includeMin && Double.isFinite(min), includeMax && Double.isFinite(max));
    }

    /**
     * The limit of p / q at a bound, approached from the right (side 1) or the left (side -1).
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

    /** Whether two values are equal up to rounding (exactly equal when either is infinite). */
    private static boolean sameValue(final double first, final double second) {
        if (Double.isInfinite(first) || Double.isInfinite(second)) {
            return first == second;
        }
        return Math.abs(first - second) <= 1e-12 * Math.max(1, Math.max(Math.abs(first), Math.abs(second)));
    }

    /** Whether a is a root of the polynomial, up to rounding relative to the size of its terms. */
    private static boolean isRoot(final double[] c, final double a) {
        double scale = 0;
        double power = 1;
        for (final double coefficient : c) {
            scale += Math.abs(coefficient * power);
            power *= a;
        }
        return Math.abs(evaluate(c, a)) <= 1e-9 * scale;
    }

    /** The quotient of the polynomial by (x - a), dropping the (near zero) remainder. */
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

    /** The coefficients without zero leading ones; empty for the zero polynomial. */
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

    @Override
    public double evaluate(Double... values) {
        return numerator.evaluate(values) / denominator.evaluate(values);
    }

    @Override
    /**
     * Simplifies the numerator and the denominator. When both are constants the result is the
     * ConstantFunction of their quotient (±∞ or NaN for a zero denominator, as evaluate gives);
     * when only the denominator is the constant 1 the result is the numerator. Otherwise the
     * result is the quotient of the simplified parts. Common factors are not cancelled, since
     * that would change the domain.
     */
    public Function simplify() {
        final Function simplifiedNumerator = this.numerator.simplify();
        final Function simplifiedDenominator = this.denominator.simplify();
        if (simplifiedDenominator instanceof ConstantFunction) {
            final double denominatorValue = simplifiedDenominator.evaluate();
            if (simplifiedNumerator instanceof ConstantFunction) {
                return ConstantFunction.builder()
                        .funcName(this.funcName)
                        .value(simplifiedNumerator.evaluate() / denominatorValue)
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
    public Function derivative() {
        return DerivativeUtils.quotientRule(this.numerator, this.denominator);
    }

    /**
     * Antiderivative of P / (ax + b) for a polynomial (or constant) numerator P and a linear
     * (or constant) denominator, the constant of integration left out.
     * <ul>
     *   <li>a ≠ 0: dividing P by x - r, where r = -b/a is the root of the denominator, gives
     *   P = (x - r)·Q + P(r), so P / (ax + b) = Q / a + P(r) / (ax + b) and
     *   ∫ = (1/a)·∫Q + (P(r) / a)·ln|ax + b|. The log term is left out when P(r) = 0.</li>
     *   <li>a = 0: the denominator is the constant b, and ∫ = (1/b)·∫P.</li>
     * </ul>
     * Other numerators and denominators (such as 1 / (x² + 1)) throw; their definite integrals
     * still use the numeric fallback.
     * @throws UnsupportedOperationException when the numerator is not a polynomial or the
     * denominator is not linear
     * @throws ArithmeticException when the denominator is the constant 0
     */
    @Override
    public Function integral() {
        final double slope = PolynomialFunction.linearSlope(this.denominator).orElseThrow(() -> new UnsupportedOperationException(
                "Indefinite integral of a rational function is only implemented for a linear denominator (ax + b)"));
        final double[] numeratorCoefficients = coefficientsLowToHigh(this.numerator);
        final String name = "∫" + this.funcName;
        final double intercept = this.denominator.evaluate(0.0);
        if (slope == 0) {
            if (intercept == 0) {
                throw new ArithmeticException("The denominator is the constant 0: " + this.printFunc());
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
        final double remainder = numeratorCoefficients.length == 0 ? 0 : numeratorCoefficients[0] + carry * root;
        final PolynomialFunction polynomialPart = integralOf(quotient, 1 / slope, name);
        if (remainder == 0) {
            return polynomialPart;
        }
        final CompositeFunction logPart = new CompositeFunction(name, List.of(
                PolynomialFunction.constant(remainder / slope, name, this.varName),
                NaturalLogFunction.lnOfAbs(this.denominator.deepCopy(this.denominator.getFuncName()), this.varName)));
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
     * The coefficients of a polynomial or constant numerator, indexed by exponent.
     * @throws UnsupportedOperationException for any other numerator
     */
    private static double[] coefficientsLowToHigh(final Function numerator) {
        final double[] coefficients = polynomialCoefficients(numerator);
        if (coefficients == null) {
            throw new UnsupportedOperationException(
                    "Indefinite integral of a rational function is only implemented for a polynomial numerator");
        }
        return coefficients.length == 0 ? new double[]{0.0} : coefficients;
    }

    /**
     * The coefficients of a polynomial or constant, indexed by exponent, without zero leading
     * ones (empty for 0); null for any other function, or a polynomial with a negative exponent.
     */
    private static double[] polynomialCoefficients(final Function function) {
        if (function instanceof ConstantFunction) {
            return trimmed(new double[]{function.evaluate()});
        }
        if (!(function instanceof PolynomialFunction polynomial)) {
            return null;
        }
        final int degree = polynomial.getTerms().stream().mapToInt(PolynomialTerm::getExponent).max().orElse(0);
        final double[] coefficients = new double[Math.max(degree, 0) + 1];
        for (final PolynomialTerm term : polynomial.getTerms()) {
            if (term.getExponent() < 0) {
                return null;
            }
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
        return new PolynomialFunction(terms, name, this.varName, true);
    }


    public String toString() {
        return this.printFunc();
    }

    @Override
    public String printBody() {
        return "( " + this.numerator.printBody() + " ) / ( " + this.denominator.printBody() + " )";
    }

    @Override
    public Function deepCopy(final String newFuncName) {
        return new RationalFunction(
                this.numerator.deepCopy(this.numerator.getFuncName()),
                this.denominator.deepCopy(this.denominator.getFuncName()),
                newFuncName,
                this.varName,
                this.isIndefiniteIntegral);
    }

    @Override
    public boolean equals(final Object other) {
        if (other instanceof RationalFunction) {
            final RationalFunction otherRationalFunction = (RationalFunction) other;
            return this.numerator.equals(otherRationalFunction.numerator) && this.denominator.equals(otherRationalFunction.denominator);
        }
        return false;
    }

    @Override
    public double getMaxValue() {
        // TODO: Implement getMaxValue for RationalFunction
        throw new UnsupportedOperationException("Unimplemented function 'getMaxValue'");
    }

    @Override
    public double getMaxValue(Range range) {
        // Sampled every 0.01 over each part of the range inside the domain, skipping excluded points
        double maxValue = Double.NEGATIVE_INFINITY;
        for (final Range part : Range.intersection(List.of(range), this.getDomain())) {
            for (double i = part.getLowerBound(); i <= part.getUpperBound(); i += 0.01) {
                if (!part.includes(i)) {
                    continue;
                }
                final double value = this.evaluate(i);
                if (value > maxValue) {
                    maxValue = value;
                }
            }
        }
        return maxValue;
    }

    @Override
    public double getMinValue() {
        // TODO: Implement getMinValue for RationalFunction
        throw new UnsupportedOperationException("Unimplemented function 'getMinValue'");
    }

    @Override
    public double getMinValue(Range range) {
        // Sampled every 0.01 over each part of the range inside the domain, skipping excluded points
        double minValue = Double.POSITIVE_INFINITY;
        for (final Range part : Range.intersection(List.of(range), this.getDomain())) {
            for (double i = part.getLowerBound(); i <= part.getUpperBound(); i += 0.01) {
                if (!part.includes(i)) {
                    continue;
                }
                final double value = this.evaluate(i);
                if (value < minValue) {
                    minValue = value;
                }
            }
        }
        return minValue;
    }
}
