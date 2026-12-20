package io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials;

import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import java.util.Optional;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.internal.ExactBounds;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.core.NumberTheory;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalDouble;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm.TERM_COMPARATOR;
import static io.github.mjephter2.mathutils.internal.StringUtils.trimTrailingLeadingPlus;

/**
 * This class implements a multi Term polynomial expression in one variable (for now)
 * of the form a_0 + a_1*x^1 + a_2*x^2 + ... + a_n*x^n
 * where a_i is a double value and x, the independent variable name.
 * A PolynomialFunction never changes once built: operations such as add, subtract and
 * multiplyBy return a new polynomial.
 */
public final class PolynomialFunction implements UnivariateFunction {

    /**
     * The Terms of the polynomial expression: one per exponent, none with a zero coefficient,
     * highest exponent first. The list cannot be changed, and neither can the terms in it.
     */
    private final List<PolynomialTerm> terms;

    /**
     * String representing the name of the polynomial function.
     * i.e. the 'f' in 'f(x)' or the 'h' in 'h(x)'
     */
    private final String funcName;

    /**
     * independent variable name.
     */
    private final String varName;

    /**
     * degree of the polynomial expression.
     */
    private final int degree;

    /**
     * type of the polynomial function
     */
    private final PolynomialFunctionType type;

    /**
     * maximum value of the polynomial function over all real numbers, computed once when it is built
     */
    private final double maxValue;

    /**
     * minimum value of the polynomial function over all real numbers, computed once when it is built
     */
    private final double minValue;

    /**
     * boolean representing whether the polynomial is an indefinite integral or not.
     */

    /**
     * Creates a polynomial function from a list of terms. Terms with the same exponent are
     * added together and zero terms are dropped; the list passed in is not kept or changed.
     * @param pTerms -> list of terms
     * @param funcName -> name of the polynomial function
     * @param varName -> name of the independent variable
     */
    public PolynomialFunction(final List<PolynomialTerm> pTerms, final String funcName, final String varName) {
        Objects.requireNonNull(pTerms, "pTerms");
        Objects.requireNonNull(funcName, "funcName");
        Objects.requireNonNull(varName, "varName");
        validate(pTerms, varName);

        this.terms = normalized(pTerms, varName);
        this.degree = this.terms.stream().mapToInt(PolynomialTerm::getExponent).max().orElse(0);
        this.type = typeFromDegree(this.degree);
        this.funcName = funcName;
        this.varName = varName;
        this.maxValue = this.extremeValue(true, Range.all());
        this.minValue = this.extremeValue(false, Range.all());
    }

    /**
     * New terms, one per exponent with the coefficients added, zero ones dropped, highest
     * exponent first, in a list that cannot be changed.
     */
    private static List<PolynomialTerm> normalized(final List<PolynomialTerm> pTerms, final String varName) {
        final TreeMap<Integer, Double> coefficients = new TreeMap<>();
        pTerms.forEach(term -> coefficients.merge(term.getExponent(), term.getCoefficient(), Double::sum));
        final List<PolynomialTerm> result = new ArrayList<>();
        coefficients.forEach((exponent, coefficient) -> {
            if (coefficient != 0) {
                result.add(new PolynomialTerm(coefficient, varName, exponent));
            }
        });
        result.sort(TERM_COMPARATOR);
        return Collections.unmodifiableList(result);
    }

    /**
     * {@return the terms, in a list that cannot be changed; the terms cannot be changed either}
     */
    public List<PolynomialTerm> getTerms() {
        return this.terms;
    }

    private PolynomialFunctionType typeFromDegree(final int degree) {
        if (degree > 3) {
            return PolynomialFunctionType.HIGHER_DEGREES;
        } else if (degree == 3) {
            return PolynomialFunctionType.CUBIC;
        } else if (degree == 2) {
            return PolynomialFunctionType.QUADRATIC;
        } else {
            return PolynomialFunctionType.LINEAR;
        }
    }

    /**
     * Validates that all terms have the same variable name.
     * @param pTerms -> list of terms
     * @param varName -> name of the independent variable
     */
    private void validate(final List<PolynomialTerm> pTerms, final String varName) {
        for (PolynomialTerm term: pTerms) {
            if (!term.getVarName().equals(varName)) {
                throw new IllegalArgumentException("All terms must have the same variable name!");
            }
        }
    }

    /**
     * The slope a of a linear function ax + b: a PolynomialFunction of degree at most 1,
     * or a ConstantFunction (slope 0).
     * @param function -> the function to check
     * @return the slope, or empty when the function is not linear (or is null)
     */
    public static OptionalDouble linearSlope(final UnivariateFunction function) {
        if (function instanceof ConstantFunction) {
            return OptionalDouble.of(0);
        }
        if (function instanceof PolynomialFunction && ((PolynomialFunction) function).getDegree() <= 1) {
            return OptionalDouble.of(((PolynomialFunction) function).getTerms().stream()
                    .filter(term -> term.getExponent() == 1)
                    .mapToDouble(PolynomialTerm::getCoefficient)
                    .sum());
        }
        return OptionalDouble.empty();
    }

    /**
     * The distinct real roots of a polynomial, in increasing order. Degrees 1 and 2 use the
     * exact formulas. A higher degree is solved from its derivative: between two neighbouring
     * roots of p' the polynomial is monotonic, so it has at most one root there, found by
     * bisection; a root of p' where p is also 0 (a repeated root) is kept too. The search runs
     * inside the Cauchy bound 1 + max |a_i / a_n|, which holds every real root.
     * @param polynomial -> the polynomial to solve
     * @return the real roots, each once; empty for a nonzero constant
     * @throws ArithmeticException for the zero polynomial, which is 0 everywhere
     */
    public static List<Double> realRoots(final PolynomialFunction polynomial) {
        final double[] coefficients = polynomial.coefficientArray();
        if (coefficients.length == 0) {
            throw new ArithmeticException("The zero polynomial is 0 everywhere, so it has no isolated roots.");
        }
        return realRoots(coefficients);
    }

    /**
     * {@return the coefficients indexed by exponent, with terms of the same exponent added and no zero
     * leading coefficient} The zero polynomial gives an empty array.
     */
    private double[] coefficientArray() {
        final double[] coefficients = new double[this.terms.stream()
                .mapToInt(PolynomialTerm::getExponent).max().orElse(0) + 1];
        this.terms.forEach(term -> coefficients[term.getExponent()] += term.getCoefficient());
        int degree = coefficients.length - 1;
        while (degree >= 0 && coefficients[degree] == 0) {
            degree--;
        }
        final double[] trimmed = new double[degree + 1];
        System.arraycopy(coefficients, 0, trimmed, 0, degree + 1);
        return trimmed;
    }

    /**
     * {@return the largest (or smallest) value of the polynomial on a range: the values at the bounds and
     * at the roots of the derivative inside the range} At an open bound that is the value the
     * polynomial approaches there; at an infinite bound it is ±∞, by the sign of the leading
     * coefficient and the parity of the degree.
     */
    private double extremeValue(final boolean largest, final Range range) {
        final double[] c = this.coefficientArray();
        if (c.length == 0) {
            return 0.0;
        }
        for (final double coefficient : c) {
            if (!Double.isFinite(coefficient)) {
                return Double.NaN;
            }
        }
        if (c.length == 1) {
            return c[0];
        }
        final List<Double> candidates = new ArrayList<>();
        candidates.add(valueAtBound(c, range.getLowerBound()));
        candidates.add(valueAtBound(c, range.getUpperBound()));
        final double[] derivative = new double[c.length - 1];
        for (int i = 1; i < c.length; i++) {
            derivative[i - 1] = i * c[i];
        }
        for (final double criticalPoint : realRoots(derivative)) {
            if (criticalPoint > range.getLowerBound() && criticalPoint < range.getUpperBound()) {
                candidates.add(evaluate(c, criticalPoint));
            }
        }
        return largest
                ? candidates.stream().mapToDouble(Double::doubleValue).max().orElseThrow()
                : candidates.stream().mapToDouble(Double::doubleValue).min().orElseThrow();
    }

    /** p at a bound, or its limit at ±∞ for an infinite bound. */
    private static double valueAtBound(final double[] c, final double bound) {
        if (Double.isInfinite(bound)) {
            final int degree = c.length - 1;
            final boolean towardsPlusInfinity = bound > 0;
            final boolean positive = (c[degree] > 0) == (towardsPlusInfinity || degree % 2 == 0);
            return positive ? Double.POSITIVE_INFINITY : Double.NEGATIVE_INFINITY;
        }
        return evaluate(c, bound);
    }

    /**
     * realRoots on coefficients indexed by exponent, with a nonzero leading coefficient. The roots
     * of each derivative bound the monotonic pieces of the one before it, so the derivatives are
     * solved from the quadratic one up, in a loop rather than by recursion, which would overflow
     * the stack for a polynomial of high degree. Each derivative is scaled so its largest
     * coefficient is 1, which keeps its roots and stops the coefficients from growing past the
     * range of a double. A polynomial with no constant term is xᵐ·q(x): 0 is a root, exactly, and
     * the others are the roots of q.
     */
    private static List<Double> realRoots(final double[] c) {
        if (c[0] == 0) {
            int lowest = 0;
            while (c[lowest] == 0) {
                lowest++;
            }
            final double[] quotient = new double[c.length - lowest];
            System.arraycopy(c, lowest, quotient, 0, quotient.length);
            final List<Double> roots = new ArrayList<>(realRoots(quotient));
            roots.add(0.0);
            roots.sort(Double::compare);
            return roots;
        }
        final int degree = c.length - 1;
        if (degree <= 2) {
            return lowDegreeRoots(c);
        }
        // derivatives[k] is the k-th derivative, of degree degree - k
        final double[][] derivatives = new double[degree - 1][];
        derivatives[0] = c;
        for (int k = 1; k < degree - 1; k++) {
            derivatives[k] = scaledDerivative(derivatives[k - 1]);
        }
        List<Double> roots = lowDegreeRoots(derivatives[degree - 2]);
        for (int k = degree - 3; k >= 0; k--) {
            roots = rootsBetween(derivatives[k], roots);
        }
        return roots;
    }

    /** {@return the derivative, scaled so its largest coefficient in size is 1} */
    private static double[] scaledDerivative(final double[] c) {
        final double[] derivative = new double[c.length - 1];
        double largest = 0;
        for (int i = 1; i < c.length; i++) {
            derivative[i - 1] = i * c[i];
            largest = Math.max(largest, Math.abs(derivative[i - 1]));
        }
        for (int i = 0; i < derivative.length; i++) {
            derivative[i] /= largest;
        }
        return derivative;
    }

    /** {@return the roots of a polynomial of degree 0, 1 or 2, by the exact formulas} */
    private static List<Double> lowDegreeRoots(final double[] c) {
        final int degree = c.length - 1;
        final List<Double> roots = new ArrayList<>();
        if (degree == 1) {
            roots.add(-c[0] / c[1] + 0.0);
        } else if (degree == 2) {
            final double discriminant = c[1] * c[1] - 4 * c[2] * c[0];
            if (discriminant == 0) {
                roots.add(-c[1] / (2 * c[2]) + 0.0);
            } else if (discriminant > 0) {
                // The stable form, which avoids subtracting two close numbers
                final double q = -0.5 * (c[1] + Math.copySign(Math.sqrt(discriminant), c[1]));
                roots.add(q / c[2] + 0.0);
                // q is not 0: the square root is positive and has the sign of c₁
                roots.add(c[0] / q + 0.0);
            }
            roots.sort(Double::compare);
        }
        return roots;
    }

    /**
     * {@return the roots of a polynomial of degree 3 or more, given the roots of its derivative:
     * at most one in each piece between neighbouring critical points, found by bisection, plus
     * the critical points where the polynomial is also 0}
     */
    private static List<Double> rootsBetween(final double[] c, final List<Double> criticalPoints) {
        final int degree = c.length - 1;
        // Every root is within 2·max |cᵢ / cₙ|^(1/(n - i)) of 0 (Fujiwara's bound), which, unlike
        // 1 + max |cᵢ / cₙ|, is about the size of the roots: x³ + 10¹²⁰ gives 2·10⁴⁰, not 10¹²⁰,
        // whose cube would overflow
        double bound = 0;
        for (int i = 0; i < degree; i++) {
            bound = Math.max(bound, 2 * Math.pow(Math.abs(c[i] / c[degree]), 1.0 / (degree - i)));
        }
        if (bound == 0) {
            // only xⁿ, whose one root is 0
            bound = 1;
        }

        final List<Double> roots = new ArrayList<>();
        final List<Double> points = new ArrayList<>();
        points.add(-bound);
        points.addAll(criticalPoints);
        points.add(bound);
        for (int i = 0; i < points.size(); i++) {
            final double point = points.get(i);
            if (i > 0 && i < points.size() - 1 && isRoot(c, point)) {
                roots.add(point + 0.0);
            }
            if (i < points.size() - 1) {
                final double next = points.get(i + 1);
                final double left = evaluate(c, point);
                final double right = evaluate(c, next);
                // A sign change with no root at either end: exactly one root inside
                if (left * right < 0 && !isRoot(c, point) && !isRoot(c, next)) {
                    roots.add(bisect(c, point, next, left) + 0.0);
                }
            }
        }
        roots.sort(Double::compare);
        return roots;
    }

    /** {@return whether p(x) is 0 up to rounding: within 1e-9 of the size of the terms at x} */
    private static boolean isRoot(final double[] c, final double x) {
        double scale = 0;
        for (int i = 0; i < c.length; i++) {
            scale += Math.abs(c[i] * Math.pow(x, i));
        }
        return Math.abs(evaluate(c, x)) <= 1e-9 * scale;
    }

    private static double evaluate(final double[] c, final double x) {
        double value = 0;
        for (int i = c.length - 1; i >= 0; i--) {
            value = value * x + c[i];
        }
        return value;
    }

    /** Bisects [low, high], where p changes sign, down to the precision of a double. */
    private static double bisect(final double[] c, double low, double high, final double lowValue) {
        final boolean lowIsNegative = lowValue < 0;
        while (true) {
            final double middle = low + (high - low) / 2;
            if (middle <= low || middle >= high) {
                return middle;
            }
            final double value = evaluate(c, middle);
            if (value == 0) {
                return middle;
            }
            if ((value < 0) == lowIsNegative) {
                low = middle;
            } else {
                high = middle;
            }
        }
    }

    /**
     * Creates the constant polynomial p(varName) = value, a single term of degree 0.
     * A value of 0 gives the zero polynomial, which has no terms.
     * @param value -> the constant value
     * @param funcName -> name of the polynomial function
     * @param varName -> name of the independent variable
     * @return the constant PolynomialFunction
     */
    public static PolynomialFunction constant(final double value, final String funcName, final String varName) {
        final List<PolynomialTerm> terms = new LinkedList<>();
        terms.add(new PolynomialTerm(value, varName, 0));
        return new PolynomialFunction(terms, funcName, varName);
    }

    /**
     * Create a PolynomialFunction from a String representation.
     * @param polynomialString -> String representation of the PolynomialFunction
     * @param funcName -> name of the polynomial function
     * @param varName -> name of the independent variable
     * @return the PolynomialFunction
     */
    public static PolynomialFunction from(final String polynomialString, final String funcName, final String varName)  {
        final String[] terms = polynomialString.split("[+-]");
        int latestIndex = 0;
        final List<PolynomialTerm> parsedTerms = new ArrayList<>();
        for (String part: terms) {
            final String cleaned = part.trim();
            int index = polynomialString.indexOf(part, latestIndex);
            latestIndex = index;
            final String sign = index == 0 ? "+" : polynomialString.substring(latestIndex - 1, latestIndex);
            if (!cleaned.isEmpty()) {
                parsedTerms.add(PolynomialTerm.from(sign + " " + cleaned, varName));
            }
        }
        return new PolynomialFunction(parsedTerms, funcName, varName);
    }

    /**
     * Adds a Term to the current polynomial.
     * @param t : Term to add
     * @return a new polynomial, the sum; the current one is unchanged
     */
    public PolynomialFunction addTerm(final PolynomialTerm t) {
        final List<PolynomialTerm> sum = new ArrayList<>(this.terms);
        sum.add(new PolynomialTerm(t.getCoefficient(), this.varName, t.getExponent()));
        return new PolynomialFunction(sum, this.funcName, this.varName);
    }

    /**
     * Adds a Polynomial to the current Polynomial.
     * @param other : Polynomial to add
     * @return a new polynomial, the sum; neither polynomial is changed
     */
    public PolynomialFunction add(final PolynomialFunction other) {
        if (!this.varName.equals(other.varName)) {
            throw new IllegalArgumentException("This operation is not implemented for terms with different variable names!");
        }
        final List<PolynomialTerm> sum = new ArrayList<>(this.terms);
        sum.addAll(other.terms);
        return new PolynomialFunction(sum, this.funcName, this.varName);
    }

    /**
     * Subtracts a Polynomial from the current Polynomial.
     * @param other : Polynomial to subtract
     * @return a new polynomial, the difference; neither polynomial is changed
     */
    public PolynomialFunction subtract(final PolynomialFunction other) {
        if (!this.varName.equals(other.varName)) {
            throw new IllegalArgumentException("This operation is not implemented for terms with different variable names!");
        }
        return this.add(other.negate());
    }

    /**
     * Returns the negation of the current Polynomial.
     * @return the negation of the current Polynomial
     */
    public PolynomialFunction negate() {
        return new PolynomialFunction(this.terms.stream().map(PolynomialTerm::negate).collect(Collectors.toList()),
                this.funcName, this.varName);
    }

    /**
     * Multiply the current Polynomial by the given Term.
     * @param other : Term to multiply the current polynomial by
     * @return a new polynomial, the product; the current one is unchanged
     */
    public PolynomialFunction multiplyByTerm(final PolynomialTerm other) {
        return new PolynomialFunction(this.terms.stream()
                .map(term -> new PolynomialTerm(term.getCoefficient() * other.getCoefficient(), this.varName,
                        term.getExponent() + other.getExponent()))
                .collect(Collectors.toList()), this.funcName, this.varName);
    }

    /**
     * Multiply the current Polynomial by the given Polynomial.
     * @param other  : Polynomial to multiply the current Polynomial by
     * @return the resulting Polynomial (product)
     */
    public PolynomialFunction multiplyBy(final PolynomialFunction other) {
        final List<PolynomialTerm> products = new ArrayList<>();
        for (PolynomialTerm t : other.terms) {
            for (PolynomialTerm term : this.terms) {
                products.add(new PolynomialTerm(term.getCoefficient() * t.getCoefficient(), this.varName,
                        term.getExponent() + t.getExponent()));
            }
        }
        return new PolynomialFunction(products, this.funcName, this.varName);
    }

    /**
     * Divides this polynomial by another one (polynomial long division).
     * @param divider the divisor
     * @return the quotient and the remainder
     */
    public PolynomialDivision divideBy(final PolynomialFunction divider) {
        PolynomialFunction quotient = new PolynomialFunction(new LinkedList<>(), this.funcName, this.varName);
        PolynomialFunction remainder = new PolynomialFunction(this.terms, this.funcName, this.varName);
        while (!remainder.terms.isEmpty() && remainder.degree >= divider.degree) {
            final PolynomialTerm term = PolynomialTerm.builder()
                    .coefficient(remainder.terms.get(0).getCoefficient() / divider.terms.get(0).getCoefficient())
                    .varName(this.varName)
                    .exponent(remainder.terms.get(0).getExponent() - divider.terms.get(0).getExponent())
                    .build();
            quotient = quotient.addTerm(term);
            remainder = remainder.subtract(divider.multiplyByTerm(term));
        }
        return new PolynomialDivision(quotient, remainder);
    }

    /**
     * Factor the current Polynomial.
     * A product of the factors should be equal to the current Polynomial
     * @return the factors of the current Polynomial, each with its multiplicity; the map cannot be
     * changed
     */
    public Map<PolynomialFunction, Integer> factor() {
        if (this.degree <= 1) {
            return Map.of(withName(funcName + "_factor_0"), 1);
        }

        final PolynomialFunction gcd = this.termsGcd();

        final List<PolynomialTerm> reducedTerms = this.getTerms().stream().map(term -> PolynomialTerm.builder()
                .coefficient(term.getCoefficient() / gcd.getTerms().get(0).getCoefficient())
                .varName(term.getVarName())
                .exponent(term.getExponent() - gcd.getTerms().get(0).getExponent())
                .build()).collect(Collectors.toList());
        final PolynomialFunction reducedFunc = new PolynomialFunction(reducedTerms, "reducedFunc", "x");

        final HashMap<PolynomialFunction, Integer> result = new HashMap<>();

        final double maxValue = reducedFunc.terms.stream().mapToDouble(PolynomialTerm::getCoefficient).max().orElse(0);
        PolynomialFunction funcCopy = reducedFunc.withName("reducedFunc");
        result.put(new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(gcd.getTerms().get(0).getCoefficient())
                    .varName(varName)
                    .exponent(1)
                    .build());
        }}, funcName + "_terms_gcd", varName), gcd.degree);

        for (int i = (int) -maxValue; i <= maxValue; i++) {
            if (result.values().stream().reduce((a, b) -> a + b).orElse(0) == this.degree) {
                break;
            }
            for (int j = (int) -maxValue; j <= maxValue; j++) {
                final double candidateSolution = (double) j / (double) i;
                if (funcCopy.evaluate(candidateSolution) == 0) {
                    int multiplicity = 1;

                    final PolynomialFunction factor = new PolynomialFunction(new LinkedList<>(){{
                        add(PolynomialTerm.builder()
                                .coefficient(1)
                                .varName(varName)
                                .exponent(1)
                                .build());
                        add(PolynomialTerm.builder()
                                .coefficient(-candidateSolution)
                                .varName(varName)
                                .exponent(0)
                                .build());
                    }}, funcName + "_factor_" + result.size(), varName);
                    funcCopy = funcCopy.divideBy(factor).quotient();

                    while (funcCopy.evaluate(candidateSolution) == 0) {
                        funcCopy = funcCopy.divideBy(factor).quotient();
                        multiplicity++;
                    }
                    result.put(factor, multiplicity);
                }
            }
        }

        if (funcCopy.degree > 0) {
            result.put(funcCopy.withName(funcName + "_factor_" + (result.size())), 1);
        }
        return Collections.unmodifiableMap(result);
    }

    /**
     * Compute the greatest common divisor Term of the current Polynomial terms: the lowest
     * power of the variable times the gcd of the coefficients when they are all whole numbers,
     * or times 1 otherwise.
     * @return the greatest common divisor Term, as a polynomial
     */
    private PolynomialFunction termsGcd() {
        final int lowestExponent = this.getTerms().stream().map(PolynomialTerm::getExponent).min(Integer::compareTo).orElse(0);
        final double[] coefficients = this.getTerms().stream().mapToDouble(PolynomialTerm::getCoefficient).toArray();
        final double coefficientGcd = Arrays.stream(coefficients).allMatch(NumberTheory::isWhole) ? NumberTheory.gcd(coefficients) : 1.0;
        return new PolynomialFunction(new LinkedList<>(){{
            add(PolynomialTerm.builder()
                    .coefficient(coefficientGcd)
                    .varName(varName)
                    .exponent(lowestExponent)
                    .build());
        }}, funcName + "_gcd", varName);
    };

    /**
     * Compose the current Polynomial with the given Polynomial.
     * @param other : Polynomial to compose the current Polynomial with
     * @return the resulting Polynomial (composition)
     */
    public PolynomialFunction composeWith(final PolynomialFunction other) {
        PolynomialFunction result = new PolynomialFunction(new LinkedList<>(), this.funcName, this.varName);
        for (PolynomialTerm term : this.terms) {
            result = result.add(other.power(term.getExponent())
                    .multiplyByTerm(new PolynomialTerm(term.getCoefficient(), this.varName, 0)));
        }
        return result;
    }

    /**
     * Raise the current Polynomial to the given power.
     * @param p : power to raise the current Polynomial to
     * @return the resulting Polynomial (power)
     */
    public PolynomialFunction power(final int p) {
        if (p < 0) {
            throw new IllegalArgumentException("This operation is not implemented for negative powers!");
        }
        if (p == 0) {
            return new PolynomialFunction(new LinkedList<>() { {
                add(new PolynomialTerm(1.0, varName, 0));
            } }, this.funcName, this.varName);
        }
        PolynomialFunction result = new PolynomialFunction(this.terms, this.funcName, this.varName);
        for (int i = 1; i < p; i++) {
            result = result.multiplyBy(this);
        }
        return result;
    }

    /**
     * Checks if the current Polynomial is a zero function.
     * @return true if the Polynomial is a zero function, false otherwise
     */
    public boolean isZeroFunction() {
        // zero terms are dropped when the polynomial is built
        return this.terms.isEmpty();
    }

    @Override
    public FunctionType getFuncType() {
        return FunctionType.POLYNOMIAL;
    }

    @Override
    public RealSet getDomain() {
        return RealSet.of(Range.all());
    }

    /**
     * {@return the exact set of values: a single value for a constant, every real number for an odd
     * degree, and for an even degree everything from the lowest value up (positive leading
     * coefficient) or up to the highest value (negative leading coefficient)}
     */
    @Override
    public RealSet getRange() {
        final double[] c = this.coefficientArray();
        if (c.length <= 1) {
            return RealSet.of(Range.singleton(c.length == 0 ? 0.0 : c[0] + 0.0));
        }
        if ((c.length - 1) % 2 == 1) {
            return RealSet.of(Range.all());
        }
        return c[c.length - 1] > 0
                ? RealSet.of(Range.atLeast(this.getMinValue()))
                : RealSet.of(Range.atMost(this.getMaxValue()));
    }

    /**
     * {@inheritDoc} The values at the turning points (the roots of the derivative) are worked out
     * exactly when those roots and the coefficients are known exactly, so a quadratic such as
     * 3x² - 2x has the range [-1/3, ∞).
     */
    @Override
    public Map<Double, ExactValue> exactRangeValues() {
        final RealSet range = getRange();
        final boolean exactCoefficients = this.terms.stream()
                .allMatch(term -> ExactNumber.recognize(term.getCoefficient()).isPresent());
        final List<ExactNumber> known = exactCoefficients
                ? ExactBounds.rootsOf(derivative()).stream().map(this::evaluateExactly).toList()
                : List.of();
        return ExactBounds.valuesOf(range, known);
    }

    /**
     * The exact values the polynomial takes for x in a range: from the smallest to the largest
     * of its values at the range's bounds and at the roots of its derivative inside the range.
     * A value is included when the polynomial reaches it, at an included bound or a turning
     * point: x² over (-1, 2) gives [0, 4), and x³ over (-∞, 1] gives (-∞, 1].
     * @param range - the values of x
     * @return the values of the polynomial there, a single interval
     */
    public RealSet getRange(final Range range) {
        final double[] c = this.coefficientArray();
        if (c.length <= 1) {
            return RealSet.of(Range.singleton(c.length == 0 ? 0.0 : c[0] + 0.0));
        }
        final double lower = range.getLowerBound();
        final double upper = range.getUpperBound();
        if (lower == upper) {
            return RealSet.of(Range.singleton(evaluate(c, lower) + 0.0));
        }
        // each candidate: {value, 1 if reached}
        final List<double[]> candidates = new ArrayList<>();
        candidates.add(new double[] {valueAtBound(c, lower), range.isIncludeLowerBound() ? 1 : 0});
        candidates.add(new double[] {valueAtBound(c, upper), range.isIncludeUpperBound() ? 1 : 0});
        final double[] derivative = new double[c.length - 1];
        for (int i = 1; i < c.length; i++) {
            derivative[i - 1] = i * c[i];
        }
        for (final double criticalPoint : realRoots(derivative)) {
            if (criticalPoint > lower && criticalPoint < upper) {
                candidates.add(new double[] {evaluate(c, criticalPoint), 1});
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
            includeMin |= candidate[1] == 1 && candidate[0] == min;
            includeMax |= candidate[1] == 1 && candidate[0] == max;
        }
        // only finite values are reached: included bounds are finite, and so are critical points
        return RealSet.of(new Range(min + 0.0, max + 0.0, includeMin, includeMax));
    }

    /** {@return the value at x worked out exactly, when every coefficient is known exactly} */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactNumber x) {
        ExactArithmetic.checked(x);
        ExactNumber value = ExactNumber.ZERO;
        for (final PolynomialTerm term : this.terms) {
            final Optional<ExactNumber> coefficient = ExactNumber.recognize(term.getCoefficient());
            if (coefficient.isEmpty()) {
                return Optional.empty();
            }
            ExactNumber power = coefficient.get();
            for (int i = 0; i < term.getExponent(); i++) {
                // Powers of x stay within x's own square root, so they always combine
                power = power.multiply(x);
            }
            value = value.add(power);
        }
        return Optional.of(value);
    }

    /**
     * {@return the value at x worked out exactly, when every coefficient is known exactly and the
     * terms can be added exactly: 2x² + 1 at e gives 2e² + 1, while x² + x at e gives nothing}
     */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactValue x) {
        if (ExactArithmetic.checked(x) instanceof ExactNumber number) {
            return exactValueAt(number);
        }
        Optional<ExactValue> sum = Optional.of(ExactNumber.ZERO);
        for (final PolynomialTerm term : this.terms) {
            Optional<ExactValue> value = ExactNumber.recognize(term.getCoefficient()).map(ExactValue.class::cast);
            for (int i = 0; i < term.getExponent(); i++) {
                value = value.flatMap(so -> ExactArithmetic.multiply(so, x));
            }
            final Optional<ExactValue> termValue = value;
            sum = sum.flatMap(so -> termValue.flatMap(t -> ExactArithmetic.add(so, t)));
        }
        return sum;
    }

    @Override
    public double evaluate(final double x) {
        double value = 0.0;
        for (final PolynomialTerm term : this.terms) {
            value += term.evaluate(x);
        }
        return value;
    }

    /**
     * {@return the value of the polynomial at an exact number, worked out exactly, with each
     * coefficient read as the exact number it stands for (see {@link ExactNumber#of(double)}),
     * so that x² - 2 at √2 is exactly 0}
     * @param x the exact number; never null
     * @throws IllegalArgumentException when x is null or a coefficient is NaN (not a number) or infinite
     */
    public ExactNumber evaluateExactly(final ExactNumber x) {
        if (x == null) {
            throw new IllegalArgumentException("An exact number is needed");
        }
        ExactNumber value = ExactNumber.ZERO;
        for (final PolynomialTerm term : this.terms) {
            ExactNumber power = ExactNumber.ONE;
            for (int i = 0; i < term.getExponent(); i++) {
                power = power.multiply(x);
            }
            value = value.add(ExactNumber.of(term.getCoefficient()).multiply(power));
        }
        return value;
    }

    @Override
    public UnivariateFunction simplify() {
        if (this.terms.size() == 1 && this.terms.get(0).getExponent() == 0) {
            return ConstantFunction.builder()
                    .funcName(this.funcName)
                    .value(this.terms.get(0).getCoefficient())
                    .build();
        }
        return this;
    }

    /**
     * Computes the derivative of the current Polynomial.
     * @return the derivative of the Polynomial
     */
    @Override
    public UnivariateFunction derivative() {
        return new PolynomialFunction(new LinkedList<>() { {
            for (PolynomialTerm term : terms) {
                add(term.derivative());
            }
        } }, this.funcName + "'", this.varName);
    }

    /**
     * Computes the derivative of the current Polynomial.
     * @return the derivative of the Polynomial
     */
    @Override
    public UnivariateFunction integral() {
        return new PolynomialFunction(
                new LinkedList<>() {{
                    for (PolynomialTerm term : terms) {
                        add(term.integral());
                    }
                }},
                "∫" + this.funcName,
                this.varName);
    }

    /**
     * Computes the exact integral of the current Polynomial in the given bounds,
     * as F(upperBound) - F(lowerBound) where F is the antiderivative.
     * Reversed bounds give the negated value. The result is not rounded.
     * @param lowerBound : lower bound of the integral
     * @param upperBound : upper bound of the integral
     * @return the value of the integral
     */
    @Override
    public double integral(final double lowerBound, final double upperBound) {
        final UnivariateFunction integral = this.integral();
        return integral.evaluate(upperBound) - integral.evaluate(lowerBound);
    }

    @Override
    public double limit(final double value) {
        return this.evaluate(value);
    }

    @Override
    public PolynomialFunction withName(final String newFuncName) {
        return new PolynomialFunction(this.terms, newFuncName, this.varName);
    }

    /**
     * @return the polynomial written as name(variable) = body, such as {@code f(x) = x² + 1}
     */
    public String toString() {
        return this.getFuncName() + "(" + this.getVarName() + ") = " + this.formula();
    }

    /**
     * {@return the polynomial's expression written as LaTeX, highest power first, such as
     * {@code 2x^{2} + 3x - 2}} A coefficient of 1 or -1 is written only on the constant term, and
     * the zero polynomial is {@code 0}. Numbers and the variable are written as {@link Latex}
     * writes them.
     */
    public String toLatex() {
        if (this.terms.isEmpty()) {
            return "0";
        }
        final String variable = Latex.variable(this.varName);
        final StringBuilder text = new StringBuilder();
        for (final PolynomialTerm term : this.terms) {
            final double coefficient = term.getCoefficient();
            final int exponent = term.getExponent();
            if (text.isEmpty()) {
                text.append(coefficient < 0 ? "-" : "");
            } else {
                text.append(coefficient < 0 ? " - " : " + ");
            }
            if (Math.abs(coefficient) != 1 || exponent == 0) {
                text.append(Latex.number(Math.abs(coefficient)));
            }
            if (exponent > 0) {
                text.append(variable);
            }
            if (exponent > 1) {
                text.append("^{").append(exponent).append('}');
            }
        }
        return text.toString();
    }

    @Override
    public String formula() {
        if (isZeroFunction()) {
            return "0.0";
        }

        if (this.terms.size() == 1) {
            return this.terms.get(0).toString(true);
        }

        final StringBuilder rep = new StringBuilder();

        for (PolynomialTerm term : this.terms) {
            rep.append(term.toString(false)).append(" ");
        }

        return (trimTrailingLeadingPlus(rep.toString())).trim();
    }

    /**
     * Two polynomials are equal when they have the same variable name and the same coefficient
     * for every exponent.
     * The function name is ignored, as are terms with a zero coefficient, the order of
     * the terms, and terms with the same exponent that were not combined (x + x equals 2x).
     */
    @Override
    public boolean equals(final Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof PolynomialFunction)) {
            return false;
        }
        final PolynomialFunction otherPolynomial = (PolynomialFunction) other;
        return this.varName.equals(otherPolynomial.varName)
                && this.coefficientsByExponent().equals(otherPolynomial.coefficientsByExponent());
    }

    /** {@return the largest value over all real numbers: +∞ unless the degree is even and the leading coefficient negative} */
    @Override
    public double getMaxValue() {
        return this.maxValue;
    }

    /** {@return the largest value on the range (at an open or infinite bound, the value approached there)} */
    @Override
    public double getMaxValue(final Range range) {
        return this.extremeValue(true, range);
    }

    /** {@return the smallest value over all real numbers: -∞ unless the degree is even and the leading coefficient positive} */
    @Override
    public double getMinValue() {
        return this.minValue;
    }

    /** {@return the smallest value on the range (at an open or infinite bound, the value approached there)} */
    @Override
    public double getMinValue(final Range range) {
        return this.extremeValue(false, range);
    }

    /** Consistent with {@link #equals(Object)}: built from the same values it compares. */
    @Override
    public int hashCode() {
        return Objects.hash(this.varName, this.coefficientsByExponent());
    }

    /**
     * {@return the coefficient of each exponent} The terms already have one exponent each and no zero
     * coefficient (see the constructor), so equal polynomials give equal maps.
     */
    private Map<Integer, Double> coefficientsByExponent() {
        final Map<Integer, Double> coefficients = new TreeMap<>();
        for (final PolynomialTerm term : this.terms) {
            coefficients.put(term.getExponent(), term.getCoefficient());
        }
        return coefficients;
    }

    /**
     * Apply Descartes's rule of signs to the current Polynomial.
     * @return the maximum number of positive and negative roots
     */
    public int[] descartesSignChanges() {
        int numberOfPositiveRoots = 0;
        int numberOfNegativeRoots = 0;

        for (int i = 0; i < this.terms.size() - 1; i++) {
            if (this.terms.get(i).getCoefficient() * this.terms.get(i + 1).getCoefficient() < 0.0) {
                numberOfPositiveRoots++;
            }
        }

        // Compute terms for f(-x)
        final List<PolynomialTerm> negatedTerms = this.terms.stream().map(term -> PolynomialTerm.builder()
                .coefficient(term.getCoefficient() * Math.pow(-1, term.getExponent()))
                .varName(term.getVarName())
                .exponent(term.getExponent())
                .build()
                .negate()).collect(Collectors.toList());
        for (int i = 0; i < negatedTerms.size() - 1; i++) {
            if (negatedTerms.get(i).getCoefficient() * negatedTerms.get(i + 1).getCoefficient() < 0.0) {
                numberOfNegativeRoots++;
            }
        }

        return new int[]{numberOfPositiveRoots, numberOfNegativeRoots};
    }

    /**
     * String representing the name of the polynomial function.
     * i.e. the 'f' in 'f(x)' or the 'h' in 'h(x)'
     */
    public String getFuncName() {
        return this.funcName;
    }

    /**
     * {@return the independent variable name}
     */
    public String getVarName() {
        return this.varName;
    }

    /**
     * {@return the degree of the polynomial expression}
     */
    public int getDegree() {
        return this.degree;
    }

    /**
     * {@return the type of the polynomial function}
     */
    public PolynomialFunctionType getType() {
        return this.type;
    }
}
