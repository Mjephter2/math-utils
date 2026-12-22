package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The characteristic polynomial det(λI - A) of a square matrix, worked out in exact fractions.
 *
 * <p>Each entry is read as the number it is written as ({@link ExactNumber#of(double)}). The
 * coefficients come from the Faddeev–LeVerrier method: with M₁ = I, the coefficient of λⁿ⁻ᵏ is
 * -tr(A·Mₖ)/k, and Mₖ₊₁ is A·Mₖ plus that coefficient times I. The work is done on D·A, whose
 * entries are whole numbers when D is a common denominator, so that no fraction has to be reduced
 * on the way.</p>
 *
 * <p>A polynomial is an array with c[k] the coefficient of λᵏ.</p>
 */
final class CharacteristicPolynomial {

    /** The variable of the polynomial, λ. */
    static final String VARIABLE = "\u03bb";

    private final int size;
    private final ExactNumber[][] a;
    /** The common denominator D. */
    private final BigInteger denominator;
    /** D·A. */
    private final BigInteger[][] scaled;
    /** The coefficients of the polynomial of D·A, which are whole numbers; the last is 1. */
    private final BigInteger[] scaledCoefficients;
    /** The exact coefficients; the last is 1. */
    private final ExactNumber[] coefficients;
    /** The steps of the Faddeev–LeVerrier method, one for each coefficient after the first. */
    private final List<Step> coefficientSteps = new ArrayList<>();

    /**
     * Works out the polynomial.
     * @param matrix the matrix A
     * @param withSteps whether to write down each coefficient as a step
     * @throws IllegalArgumentException when the matrix is not square
     */
    CharacteristicPolynomial(final Matrix matrix, final boolean withSteps) {
        matrix.checkSquare("The characteristic polynomial");
        this.size = matrix.rows();
        this.a = new ExactNumber[this.size][this.size];
        BigInteger common = BigInteger.ONE;
        for (int i = 0; i < this.size; i++) {
            for (int j = 0; j < this.size; j++) {
                this.a[i][j] = ExactNumber.of(matrix.get(i, j));
                final BigInteger d = this.a[i][j].denominator();
                common = common.divide(common.gcd(d)).multiply(d);
            }
        }
        this.denominator = common;
        this.scaled = new BigInteger[this.size][this.size];
        for (int i = 0; i < this.size; i++) {
            for (int j = 0; j < this.size; j++) {
                this.scaled[i][j] = this.a[i][j].wholePart().multiply(common.divide(this.a[i][j].denominator()));
            }
        }
        this.scaledCoefficients = faddeevLeVerrier(withSteps);
        this.coefficients = unscaled(this.scaledCoefficients, common);
    }

    /** {@return D, the least common denominator of the entries} */
    BigInteger denominator() {
        return this.denominator;
    }

    /** {@return the polynomial as LaTeX, with exact coefficients} */
    String latex() {
        return latex(this.coefficients);
    }

    /** {@return the coefficients of the characteristic polynomial of D·A, whose roots are D times those of A} */
    BigInteger[] scaledCoefficients() {
        return this.scaledCoefficients.clone();
    }

    /**
     * {@return the coefficients of the polynomial with leading coefficient 1 whose roots are 1/D times those of
     * the polynomial with coefficients c}
     */
    static ExactNumber[] unscaled(final BigInteger[] c, final BigInteger denominator) {
        final ExactNumber[] unscaled = new ExactNumber[c.length];
        for (int k = 0; k < c.length; k++) {
            unscaled[k] = fraction(c[k], denominator.pow(c.length - 1 - k));
        }
        return unscaled;
    }

    /**
     * {@return the polynomial with its coefficients rounded to doubles}
     * @throws ArithmeticException when a coefficient is too large for a double
     */
    PolynomialFunction polynomial() {
        final List<PolynomialTerm> terms = new ArrayList<>();
        for (int k = this.size; k >= 0; k--) {
            final double coefficient = this.coefficients[k].doubleValue();
            if (!Double.isFinite(coefficient)) {
                throw new ArithmeticException("The characteristic polynomial overflows a double");
            }
            terms.add(new PolynomialTerm(coefficient, VARIABLE, k));
        }
        return new PolynomialFunction(terms, "p", VARIABLE);
    }

    /** {@return the coefficients of the characteristic polynomial of D·A} */
    private BigInteger[] faddeevLeVerrier(final boolean withSteps) {
        final int n = this.size;
        final BigInteger[] c = new BigInteger[n + 1];
        c[n] = BigInteger.ONE;
        BigInteger[][] m = new BigInteger[n][n];
        for (int i = 0; i < n; i++) {
            Arrays.fill(m[i], BigInteger.ZERO);
            m[i][i] = BigInteger.ONE;
        }
        for (int k = 1; k <= n; k++) {
            final BigInteger[][] product = multiply(this.scaled, m);
            BigInteger trace = BigInteger.ZERO;
            for (int i = 0; i < n; i++) {
                trace = trace.add(product[i][i]);
            }
            // The division leaves no remainder, since the polynomial of a whole-number matrix has whole coefficients
            c[n - k] = trace.negate().divide(BigInteger.valueOf(k));
            if (withSteps) {
                // Mₖ and the k-th coefficient of D·A are Dᵏ⁻¹ and Dᵏ times those of A
                this.coefficientSteps.add(coefficientStep(k, m, this.denominator.pow(k - 1),
                        fraction(c[n - k], this.denominator.pow(k))));
            }
            for (int i = 0; i < n; i++) {
                product[i][i] = product[i][i].add(c[n - k]);
            }
            m = product;
        }
        return c;
    }

    private static BigInteger[][] multiply(final BigInteger[][] x, final BigInteger[][] y) {
        final int n = x.length;
        final BigInteger[][] product = new BigInteger[n][n];
        for (int i = 0; i < n; i++) {
            Arrays.fill(product[i], BigInteger.ZERO);
            for (int k = 0; k < n; k++) {
                if (x[i][k].signum() != 0) {
                    for (int j = 0; j < n; j++) {
                        product[i][j] = product[i][j].add(x[i][k].multiply(y[k][j]));
                    }
                }
            }
        }
        return product;
    }

    /** {@return top/bottom in lowest terms} */
    static ExactNumber fraction(final BigInteger top, final BigInteger bottom) {
        return ExactNumber.of(new BigDecimal(top)).divide(ExactNumber.of(new BigDecimal(bottom)));
    }

    // ---- steps ----

    /**
     * {@return the polynomial with the steps of working it out by hand (see
     * {@link Matrix#characteristicPolynomialWithSteps()})}
     */
    Solution<PolynomialFunction> withSteps() {
        final List<Step> steps = new ArrayList<>();
        final ExactNumber[][][] matrix = lambdaMinusA();
        steps.add(Step.of("charpoly.matrix", "\\lambda I - A = " + latex(matrix, "bmatrix"),
                Map.of("size", this.size + " \u00d7 " + this.size)));
        if (isTriangular()) {
            steps.add(Step.of("charpoly.triangular", "\\det(\\lambda I - A) = " + diagonalProduct()));
        } else if (this.size == 2) {
            steps.add(Step.of("charpoly.twoByTwo", "\\det(\\lambda I - A) = " + crossProducts(matrix)));
        } else if (this.size == 3) {
            addExpansion(matrix, steps);
        } else {
            steps.add(new Step("charpoly.coefficients", "p(\\lambda) = " + unknownPolynomial(),
                    Map.of("size", Integer.toString(this.size)), this.coefficientSteps));
        }
        if (this.size > 1) {
            steps.add(Step.of("charpoly.done", "p(\\lambda) = " + latex(this.coefficients)));
        }
        return new Solution<>(polynomial(), steps);
    }

    /** {@return the entries of λI - A, each a polynomial in λ} */
    private ExactNumber[][][] lambdaMinusA() {
        final ExactNumber[][][] matrix = new ExactNumber[this.size][this.size][];
        for (int i = 0; i < this.size; i++) {
            for (int j = 0; j < this.size; j++) {
                final ExactNumber entry = this.a[i][j].negate();
                matrix[i][j] = i == j ? new ExactNumber[] {entry, ExactNumber.ONE} : new ExactNumber[] {entry};
            }
        }
        return matrix;
    }

    private boolean isTriangular() {
        boolean upper = true;
        boolean lower = true;
        for (int i = 0; i < this.size; i++) {
            for (int j = 0; j < i; j++) {
                upper &= this.a[i][j].signum() == 0;
                lower &= this.a[j][i].signum() == 0;
            }
        }
        return upper || lower;
    }

    /** {@return the product of the diagonal entries λ - aᵢᵢ, equal ones written as a power} */
    private String diagonalProduct() {
        final Map<ExactNumber, Integer> counts = new LinkedHashMap<>();
        for (int i = 0; i < this.size; i++) {
            counts.merge(this.a[i][i], 1, Integer::sum);
        }
        if (this.size == 1) {
            return latex(this.coefficients);
        }
        final StringBuilder latex = new StringBuilder();
        counts.forEach((entry, count) -> latex.append(power(entry, count)));
        return latex.toString();
    }

    /** {@return (λ - r)ᵐ as LaTeX, such as \left(\lambda - 2\right)^{3}} */
    static String power(final ExactNumber r, final int m) {
        return factor(latex(new ExactNumber[] {r.negate(), ExactNumber.ONE})) + (m == 1 ? "" : "^{" + m + "}");
    }

    /** {@return ad - bc for a 2 × 2 matrix, written out} */
    private static String crossProducts(final ExactNumber[][][] m) {
        return product(m[0][0], m[1][1]) + " - " + product(m[0][1], m[1][0]);
    }

    private static String product(final ExactNumber[] p, final ExactNumber[] q) {
        return "\\left(" + latex(p) + "\\right)\\left(" + latex(q) + "\\right)";
    }

    /** Adds the expansion of a 3 × 3 determinant along its first row, with each 2 × 2 determinant as a substep. */
    private static void addExpansion(final ExactNumber[][][] m, final List<Step> steps) {
        final StringBuilder expansion = new StringBuilder();
        final StringBuilder workedOut = new StringBuilder();
        final List<Step> minors = new ArrayList<>();
        for (int j = 0; j < 3; j++) {
            if (isZero(m[0][j])) {
                continue;
            }
            final ExactNumber[][][] minor = new ExactNumber[2][2][];
            for (int i = 0; i < 2; i++) {
                minor[i][0] = m[i + 1][j == 0 ? 1 : 0];
                minor[i][1] = m[i + 1][j == 2 ? 1 : 2];
            }
            final String determinant = latex(minor, "vmatrix");
            final String value = latex(determinant(minor));
            // the diagonal entry comes first and is never 0, so the sign always stands between two terms
            final String sign = j == 0 ? "" : j == 1 ? " - " : " + ";
            final String entry = factor(latex(m[0][j]));
            expansion.append(sign).append(entry).append(determinant);
            workedOut.append(sign).append(entry).append("\\left(").append(value).append("\\right)");
            minors.add(Step.of("charpoly.minor", determinant + " = " + crossProducts(minor) + " = " + value,
                    Map.of("column", Integer.toString(j + 1))));
        }
        steps.add(new Step("charpoly.expandRow", "\\det(\\lambda I - A) = " + expansion, Map.of(), minors));
        steps.add(Step.of("charpoly.substituteMinors", "\\det(\\lambda I - A) = " + workedOut));
    }

    private static boolean isZero(final ExactNumber[] p) {
        return p.length == 1 && p[0].signum() == 0;
    }

    /** {@return ad - bc for a 2 × 2 matrix of polynomials of degree 0 or 1} */
    private static ExactNumber[] determinant(final ExactNumber[][][] m) {
        final ExactNumber[] value = new ExactNumber[3];
        Arrays.fill(value, ExactNumber.ZERO);
        addProduct(value, m[0][0], m[1][1], ExactNumber.ONE);
        addProduct(value, m[0][1], m[1][0], ExactNumber.ONE.negate());
        return value;
    }

    private static void addProduct(final ExactNumber[] sum, final ExactNumber[] p, final ExactNumber[] q,
                                   final ExactNumber sign) {
        for (int i = 0; i < p.length; i++) {
            for (int j = 0; j < q.length; j++) {
                sum[i + j] = sum[i + j].add(sign.multiply(p[i]).multiply(q[j]));
            }
        }
    }

    /** {@return λⁿ + c₁λⁿ⁻¹ + .. + cₙ, with the coefficients still unknown} */
    private String unknownPolynomial() {
        final StringBuilder latex = new StringBuilder(power(this.size));
        for (int k = 1; k <= this.size; k++) {
            latex.append(" + c_{").append(k).append('}').append(power(this.size - k));
        }
        return latex.toString();
    }

    /** The step that finds cₖ from Mₖ, given as Dᵏ⁻¹·Mₖ and Dᵏ⁻¹. */
    private static Step coefficientStep(final int k, final BigInteger[][] m, final BigInteger power,
                                        final ExactNumber coefficient) {
        final ExactNumber[][][] entries = new ExactNumber[m.length][m.length][];
        for (int i = 0; i < m.length; i++) {
            for (int j = 0; j < m.length; j++) {
                entries[i][j] = new ExactNumber[] {fraction(m[i][j], power)};
            }
        }
        final String matrix = "M_{" + k + "}";
        final String from = k == 1 ? "I" : "A M_{" + (k - 1) + "} + c_{" + (k - 1) + "} I";
        final String latex = matrix + " = " + from + " = " + latex(entries, "bmatrix") + ", \\quad c_{" + k + "} = -"
                + (k == 1 ? "" : "\\frac{1}{" + k + "}") + "\\operatorname{tr}(A " + matrix + ") = "
                + coefficient.toLatex();
        return Step.of("charpoly.coefficient", latex,
                Map.of("k", Integer.toString(k), "coefficient", coefficient.toString()));
    }

    private static String latex(final ExactNumber[][][] matrix, final String environment) {
        final StringBuilder latex = new StringBuilder("\\begin{" + environment + "}");
        for (int i = 0; i < matrix.length; i++) {
            latex.append(i == 0 ? " " : " \\\\ ");
            for (int j = 0; j < matrix.length; j++) {
                latex.append(j == 0 ? "" : " & ").append(latex(matrix[i][j]));
            }
        }
        return latex.append(" \\end{" + environment + "}").toString();
    }

    /** {@return a polynomial in λ as LaTeX, highest power first, with exact coefficients} */
    static String latex(final ExactNumber[] c) {
        final StringBuilder latex = new StringBuilder();
        for (int k = c.length - 1; k >= 0; k--) {
            if (c[k].signum() == 0) {
                continue;
            }
            final boolean negative = c[k].signum() < 0;
            if (latex.isEmpty()) {
                latex.append(negative ? "-" : "");
            } else {
                latex.append(negative ? " - " : " + ");
            }
            final ExactNumber size = negative ? c[k].negate() : c[k];
            latex.append(k > 0 && size.equals(ExactNumber.ONE) ? "" : size.toLatex()).append(power(k));
        }
        return latex.isEmpty() ? "0" : latex.toString();
    }

    /** {@return λᵏ as LaTeX, and nothing for k = 0} */
    private static String power(final int k) {
        return k == 0 ? "" : k == 1 ? "\\lambda" : "\\lambda^{" + k + "}";
    }

    /** {@return an expression in parentheses, left out around a single term with no minus sign} */
    private static String factor(final String latex) {
        return latex.contains(" ") || latex.startsWith("-") ? "\\left(" + latex + "\\right)" : latex;
    }
}
