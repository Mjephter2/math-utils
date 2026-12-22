package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.calculus.univariate.equations.ComplexSolution;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.internal.StringUtils;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Works out the eigenvalues of a square matrix, exactly where it can.
 *
 * <p>For a matrix A of up to {@value #LARGEST_EXACT_SIZE} rows, the {@link CharacteristicPolynomial}
 * is known exactly. Its rational roots are found first: when D is a common denominator of the
 * entries, D times such a root is a whole number, which the {@linkplain NumericEigenvalues numeric}
 * eigenvalues point to and exact division confirms. What is left of the polynomial is solved as an
 * equation, which finds roots such as 1 ± √2 and 2 ± 3i, and a root with no simple exact form is
 * improved with Newton's method on the exact polynomial until its doubles are as close as they get.
 * The eigenvalues of a larger matrix are the numeric ones.</p>
 */
final class Eigenvalues {

    /** The most rows a matrix can have for its characteristic polynomial to be used. */
    static final int LARGEST_EXACT_SIZE = 25;

    /** The largest denominator of the fractions a numeric eigenvalue is taken to stand for, besides D. */
    private static final int LARGEST_GUESSED_DENOMINATOR = 12;

    /** The largest step, relative to the root, that an improvement of a numeric root starts with. */
    private static final double LARGEST_STEP = 1e-2;

    private final Matrix matrix;
    private final boolean withSteps;
    private final Map<ComplexNumber, Integer> eigenvalues = new HashMap<>();
    private final List<Step> steps = new ArrayList<>();

    /**
     * Works out the eigenvalues.
     * @param matrix the matrix
     * @param withSteps whether to write down the steps
     * @throws IllegalArgumentException when the matrix is not square
     * @throws ArithmeticException when an eigenvalue is too large for a double, or, with steps, a
     *     coefficient of the characteristic polynomial is
     */
    Eigenvalues(final Matrix matrix, final boolean withSteps) {
        matrix.checkSquare("Finding eigenvalues");
        this.matrix = matrix;
        this.withSteps = withSteps;
        final List<NumericEigenvalues.Point> numeric = new ArrayList<>(NumericEigenvalues.of(matrix));
        if (matrix.rows() <= LARGEST_EXACT_SIZE) {
            addFromPolynomial(new CharacteristicPolynomial(matrix, withSteps), numeric);
        } else {
            this.eigenvalues.putAll(counted(merged(numeric, matrix)));
            this.steps.add(Step.of("eigenvalues.numeric", "", Map.of("size", Integer.toString(matrix.rows()))));
        }
    }

    /**
     * {@return the eigenvalues, each mapped to its multiplicity, by increasing real part and then
     * by increasing imaginary part}
     */
    Map<ComplexNumber, Integer> values() {
        return ComplexSolution.ofRoots(this.eigenvalues).roots();
    }

    /** {@return the eigenvalues with the steps that find them (see {@link Matrix#eigenvaluesWithSteps()})} */
    Solution<Map<ComplexNumber, Integer>> solution() {
        final Map<ComplexNumber, Integer> values = values();
        final List<Step> all = new ArrayList<>(this.steps);
        final List<String> texts = new ArrayList<>();
        values.forEach((value, multiplicity) -> texts.add(
                "\\lambda = " + value.toLatex() + (multiplicity == 1 ? "" : "\\ (\\times " + multiplicity + ")")));
        all.add(Step.of("eigenvalues.done", StringUtils.join(texts, ", \\quad ", "", ""),
                Map.of("size", Integer.toString(this.matrix.rows()))));
        return new Solution<>(values, all);
    }

    /** Adds the eigenvalues found from the characteristic polynomial, with the numeric ones as a guide. */
    private void addFromPolynomial(final CharacteristicPolynomial polynomial,
                                   final List<NumericEigenvalues.Point> numeric) {
        final BigInteger denominator = polynomial.denominator();
        BigInteger[] rest = polynomial.scaledCoefficients();
        // The factors λ - r, by increasing r
        final SortedMap<Double, String> factors = new TreeMap<>();
        for (final BigInteger candidate : candidates(numeric, denominator)) {
            final ExactNumber exact = checked(CharacteristicPolynomial.fraction(candidate, denominator));
            final ComplexNumber root = ComplexNumber.of(exact, ExactNumber.ZERO);
            int multiplicity = 0;
            BigInteger[] divided = divide(rest, candidate);
            while (divided[0].signum() == 0) {
                rest = Arrays.copyOfRange(divided, 1, divided.length);
                multiplicity++;
                numeric.remove(numeric.stream().min(Comparator.comparingDouble(
                        z -> Math.hypot(z.re() - root.real(), z.im()))).orElseThrow());
                divided = divide(rest, candidate);
            }
            if (multiplicity > 0) {
                this.eigenvalues.put(root, multiplicity);
                factors.put(root.real(), CharacteristicPolynomial.power(exact, multiplicity));
            }
        }
        final ExactNumber[] c = CharacteristicPolynomial.unscaled(rest, denominator);
        if (this.withSteps) {
            this.steps.add(new Step("eigenvalues.polynomial", "p(\\lambda) = " + polynomial.latex(), Map.of(),
                    polynomial.withSteps().steps()));
            if (!factors.isEmpty() && this.matrix.rows() > 1) {
                this.steps.add(Step.of("eigenvalues.factor", "p(\\lambda) = " + String.join("", factors.values())
                        + (c.length == 1 ? "" : "\\left(" + CharacteristicPolynomial.latex(c) + "\\right)")));
            }
        }
        if (c.length > 1) {
            addRest(c, numeric);
        }
    }

    /**
     * Adds the roots of the factor of the characteristic polynomial that has no rational roots.
     * @param c its coefficients
     * @param numeric the numeric eigenvalues that are left
     */
    private void addRest(final ExactNumber[] c, final List<NumericEigenvalues.Point> numeric) {
        final Optional<PolynomialFunction> polynomial = withDoubles(c);
        final PolynomialFunction zero = PolynomialFunction.constant(0, "z", CharacteristicPolynomial.VARIABLE);
        final Map<ComplexNumber, Integer> roots = new HashMap<>();
        polynomial.map(p -> new PolynomialEquation(p, zero).solveComplex().roots()).orElseGet(() -> counted(numeric))
                .forEach((root, multiplicity) -> roots.merge(root.isExact() ? root : improved(root, c), multiplicity,
                        Integer::sum));
        this.eigenvalues.putAll(roots);
        if (!this.withSteps) {
            return;
        }
        final String equation = CharacteristicPolynomial.latex(c) + " = 0";
        if (c.length == 3 && polynomial.isPresent()) {
            this.steps.add(new Step("eigenvalues.quadratic", equation, Map.of(),
                    new QuadraticEquation(polynomial.get(), zero).solveComplexWithSteps().steps()));
        } else {
            final boolean exact = roots.keySet().stream().allMatch(ComplexNumber::isExact);
            this.steps.add(Step.of(exact ? "eigenvalues.otherRoots" : "eigenvalues.approximateRoots", equation));
        }
    }

    /**
     * {@return the whole numbers D times a rational eigenvalue may be: those nearest to D times the real
     * part of a numeric eigenvalue, and to D times a fraction near it with a small denominator, since
     * a repeated eigenvalue is found less precisely}
     */
    private static Set<BigInteger> candidates(final List<NumericEigenvalues.Point> numeric,
                                              final BigInteger denominator) {
        final Set<BigInteger> candidates = new LinkedHashSet<>();
        for (final NumericEigenvalues.Point z : numeric) {
            final BigDecimal value = new BigDecimal(checked(z.re()));
            candidates.add(rounded(value.multiply(new BigDecimal(denominator))));
            for (int q = 1; q <= LARGEST_GUESSED_DENOMINATOR; q++) {
                final BigInteger top = rounded(value.multiply(BigDecimal.valueOf(q))).multiply(denominator);
                candidates.add(top.divide(BigInteger.valueOf(q)));
            }
        }
        return candidates;
    }

    private static BigInteger rounded(final BigDecimal value) {
        return value.setScale(0, RoundingMode.HALF_EVEN).toBigInteger();
    }

    /** {@return the value p(r) in place 0, then the coefficients of the quotient of p by x - r (synthetic division)} */
    private static BigInteger[] divide(final BigInteger[] c, final BigInteger r) {
        final BigInteger[] divided = c.clone();
        for (int k = c.length - 2; k >= 0; k--) {
            divided[k] = divided[k + 1].multiply(r).add(c[k]);
        }
        return divided;
    }

    /**
     * {@return the polynomial with coefficients c, or nothing when a coefficient is not the number its
     * double stands for}
     */
    private static Optional<PolynomialFunction> withDoubles(final ExactNumber[] c) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        for (int k = 0; k < c.length; k++) {
            final double coefficient = c[k].doubleValue();
            if (!ExactNumber.recognize(coefficient).equals(Optional.of(c[k]))) {
                return Optional.empty();
            }
            terms.add(new PolynomialTerm(coefficient, CharacteristicPolynomial.VARIABLE, k));
        }
        return Optional.of(new PolynomialFunction(terms, "p", CharacteristicPolynomial.VARIABLE));
    }

    /**
     * {@return the numeric eigenvalues of a large matrix, with the same doubles for those that rounding errors of the
     * usual size can have moved apart, and real when they can have moved off the real axis}
     */
    private static List<NumericEigenvalues.Point> merged(final List<NumericEigenvalues.Point> numeric,
                                                         final Matrix matrix) {
        final double tolerance = 4 * matrix.rows() * Math.ulp(1.0) * NumericEigenvalues.largestEntry(matrix);
        final List<NumericEigenvalues.Point> merged = new ArrayList<>();
        for (final NumericEigenvalues.Point z : numeric) {
            final double im = Math.abs(z.im()) <= tolerance ? 0.0 : z.im();
            merged.add(merged.stream().filter(w -> Math.hypot(w.re() - z.re(), w.im() - im) <= tolerance).findFirst()
                    .orElse(new NumericEigenvalues.Point(z.re(), im)));
        }
        return merged;
    }

    private static Map<ComplexNumber, Integer> counted(final List<NumericEigenvalues.Point> numeric) {
        final Map<ComplexNumber, Integer> counts = new HashMap<>();
        numeric.forEach(z -> counts.merge(ComplexNumber.approximate(checked(z.re()), checked(z.im())), 1, Integer::sum));
        return counts;
    }

    /**
     * {@return a numeric root of the polynomial with coefficients c, improved by Newton steps z - p(z)/p'(z)
     * for as long as they get shorter} The values p(z) and p'(z) are worked out exactly.
     */
    private static ComplexNumber improved(final ComplexNumber root, final ExactNumber[] c) {
        ComplexNumber z = root;
        double previous = LARGEST_STEP * root.modulus();
        while (true) {
            final ExactNumber x = ExactNumber.of(new BigDecimal(z.real()));
            final ExactNumber y = ExactNumber.of(new BigDecimal(z.imaginary()));
            ExactNumber[] value = {ExactNumber.ZERO, ExactNumber.ZERO};
            ExactNumber[] slope = value;
            for (int k = c.length - 1; k >= 0; k--) {
                slope = multiplyAdd(slope, x, y, value[0], value[1]);
                value = multiplyAdd(value, x, y, c[k], ExactNumber.ZERO);
            }
            final double a = value[0].doubleValue();
            final double b = value[1].doubleValue();
            final double s = slope[0].doubleValue();
            final double t = slope[1].doubleValue();
            final double size = Math.hypot(s, t);
            final double re = (a * (s / size) + b * (t / size)) / size;
            final double im = (b * (s / size) - a * (t / size)) / size;
            final double step = Math.hypot(re, im);
            // false, too, when the step is not a number
            if (!(step < previous)) {
                return z;
            }
            z = ComplexNumber.approximate(z.real() - re, z.imaginary() - im);
            previous = step;
        }
    }

    /** {@return u·(x + yi) + (re + im·i), for u given by its two parts} */
    private static ExactNumber[] multiplyAdd(final ExactNumber[] u, final ExactNumber x, final ExactNumber y,
                                             final ExactNumber re, final ExactNumber im) {
        return new ExactNumber[] {
            u[0].multiply(x).subtract(u[1].multiply(y)).add(re),
            u[0].multiply(y).add(u[1].multiply(x)).add(im)};
    }

    private static ExactNumber checked(final ExactNumber value) {
        checked(value.doubleValue());
        return value;
    }

    private static double checked(final double value) {
        if (!Double.isFinite(value)) {
            throw new ArithmeticException("An eigenvalue is too large for a double");
        }
        return value;
    }
}
