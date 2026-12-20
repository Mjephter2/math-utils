package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.internal.NumberUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * An immutable system of m linear equations in n unknowns, A · x = b, of any shape: square,
 * with more equations than unknowns, or with fewer.
 *
 * <p>Build it from equations written as multivariate polynomials, each set equal to 0, such
 * as 2x + 3y - 5 = 0 and x - y - 1 = 0, or from a coefficient matrix and a right-hand side.
 * {@link #solve()} tells whether there is exactly one solution, none, or infinitely many.</p>
 */
public final class LinearSystem {

    /** How many solutions a system has. */
    public enum SolutionKind {
        /** Exactly one solution. */
        UNIQUE,
        /** No solution: the equations contradict each other. */
        NONE,
        /** Infinitely many solutions: some unknowns can take any value. */
        INFINITELY_MANY
    }

    private final List<Variable> variables;
    private final Matrix coefficients;
    private final RealVector constants;

    private LinearSystem(final List<Variable> variables, final Matrix coefficients, final RealVector constants) {
        this.variables = variables;
        this.coefficients = coefficients;
        this.constants = constants;
    }

    /**
     * {@return the system whose equations are p = 0 for each polynomial p} Every term must be a constant
     * or a number times a single variable to the power 1; terms with a coefficient of 0 are
     * ignored. The unknowns are every variable of the polynomials (including ones declared but
     * not used in any term), sorted by name.
     * @param equations the equations, each a polynomial of degree at most 1
     * @throws IllegalArgumentException when there are no equations, a polynomial is not linear,
     *         or the equations have no unknowns at all
     */
    public static LinearSystem of(final List<MultivariatePolynomial> equations) {
        if (equations.isEmpty()) {
            throw new IllegalArgumentException("A linear system needs at least one equation");
        }
        final List<MultivariatePolynomial> simplified = new ArrayList<>();
        final TreeSet<Variable> unknowns = new TreeSet<>();
        for (final MultivariatePolynomial equation : equations) {
            final MultivariatePolynomial p = equation.simplify();
            for (final MultivariatePolynomialTerm term : p.getTerms()) {
                checkLinear(term, equation);
                unknowns.addAll(term.getVariableToExponentMap().keySet());
            }
            unknowns.addAll(p.getVariables());
            simplified.add(p);
        }
        if (unknowns.isEmpty()) {
            throw new IllegalArgumentException("A linear system needs at least one unknown");
        }
        final List<Variable> variables = List.copyOf(unknowns);
        final Map<Variable, Integer> columns = new HashMap<>();
        for (int j = 0; j < variables.size(); j++) {
            columns.put(variables.get(j), j);
        }
        final double[][] a = new double[simplified.size()][variables.size()];
        final double[] b = new double[simplified.size()];
        for (int i = 0; i < simplified.size(); i++) {
            for (final MultivariatePolynomialTerm term : simplified.get(i).getTerms()) {
                if (term.isConstant()) {
                    b[i] = -term.getCoefficient();
                } else {
                    final Variable variable = term.getVariableToExponentMap().keySet().iterator().next();
                    a[i][columns.get(variable)] = term.getCoefficient();
                }
            }
        }
        return new LinearSystem(variables, Matrix.of(a), RealVector.of(b));
    }

    /**
     * {@return the system A · x = b, with unknowns named x1, x2, …, xn after the columns of A}
     * @param coefficients the coefficient matrix, one row per equation
     * @param constants the right-hand side, one value per equation
     * @throws IllegalArgumentException when b's dimension differs from A's row count
     */
    public static LinearSystem of(final Matrix coefficients, final RealVector constants) {
        if (constants.dimension() != coefficients.rows()) {
            throw new IllegalArgumentException("The right-hand side needs " + coefficients.rows()
                    + " entries, one per equation, got " + constants.dimension());
        }
        final List<Variable> variables = new ArrayList<>();
        for (int j = 1; j <= coefficients.columns(); j++) {
            variables.add(new Variable("x" + j));
        }
        return new LinearSystem(List.copyOf(variables), coefficients, constants);
    }

    private static void checkLinear(final MultivariatePolynomialTerm term, final MultivariatePolynomial equation) {
        final Map<Variable, Double> exponents = term.getVariableToExponentMap();
        if (exponents.size() > 1 || exponents.size() == 1 && exponents.values().iterator().next() != 1.0) {
            throw new IllegalArgumentException("Not a linear equation: " + equation
                    + " (every term must be a constant or a number times one variable)");
        }
    }

    /**
     * {@return the unknowns, in the order of the columns of {@link #coefficients()}}
     */
    public List<Variable> variables() {
        return this.variables;
    }

    /**
     * {@return the coefficient matrix A: row i holds the coefficients of equation i}
     */
    public Matrix coefficients() {
        return this.coefficients;
    }

    /**
     * {@return the right-hand side b: entry i is the constant of equation i, moved to the other side}
     */
    public RealVector constants() {
        return this.constants;
    }

    /**
     * Solves the system by Gauss–Jordan elimination of the augmented matrix [A | b]. Entries that
     * rounding leaves tiny count as zero, with the tolerance of
     * {@link Matrix#reducedRowEchelonForm()}; b is first scaled by a power of two to the size of A,
     * so its size does not change which equations count as contradictory.
     * @return whether there is no solution, one or infinitely many, with a solution when there is one
     * @throws ArithmeticException when a value of the solution overflows a {@code double}
     */
    public Solution solve() {
        final int m = this.coefficients.rows();
        final int n = this.coefficients.columns();
        final int shift = scaleShift();
        final double[][] augmented = new double[m][n + 1];
        for (int i = 0; i < m; i++) {
            for (int j = 0; j < n; j++) {
                augmented[i][j] = this.coefficients.get(i, j);
            }
            augmented[i][n] = NumberUtils.scalb(this.constants.get(i), shift);
        }
        final RowReduction reduction = new RowReduction(Matrix.of(augmented));
        final int rank = reduction.rank();
        if (rank > 0 && reduction.pivotColumn(rank - 1) == n) {
            return new Solution(SolutionKind.NONE, Map.of(), List.of());
        }
        final double[] values = new double[n];
        final boolean[] isPivot = new boolean[n];
        for (int r = 0; r < rank; r++) {
            final int column = reduction.pivotColumn(r);
            isPivot[column] = true;
            values[column] = NumberUtils.scalb(reduction.entry(r, n), -shift) + 0.0;
            if (!Double.isFinite(values[column])) {
                throw new ArithmeticException("The solution overflows a double");
            }
        }
        final Map<Variable, Double> solution = new LinkedHashMap<>();
        final List<Variable> free = new ArrayList<>();
        for (int j = 0; j < n; j++) {
            solution.put(this.variables.get(j), values[j]);
            if (!isPivot[j]) {
                free.add(this.variables.get(j));
            }
        }
        final SolutionKind kind = free.isEmpty() ? SolutionKind.UNIQUE : SolutionKind.INFINITELY_MANY;
        return new Solution(kind, Collections.unmodifiableMap(solution), List.copyOf(free));
    }

    /** {@return the power of two that brings the largest entry of b to the size of the largest entry of A} */
    private int scaleShift() {
        double largestCoefficient = 0.0;
        for (int i = 0; i < this.coefficients.rows(); i++) {
            for (int j = 0; j < this.coefficients.columns(); j++) {
                largestCoefficient = Math.max(largestCoefficient, Math.abs(this.coefficients.get(i, j)));
            }
        }
        double largestConstant = 0.0;
        for (int i = 0; i < this.constants.dimension(); i++) {
            largestConstant = Math.max(largestConstant, Math.abs(this.constants.get(i)));
        }
        if (largestCoefficient == 0.0 || largestConstant == 0.0) {
            return 0;
        }
        return Math.getExponent(largestCoefficient) - Math.getExponent(largestConstant);
    }

    /**
     * {@return the system as text, one equation per line, such as "2.0·x - 3.0·y = 5.0"}
     */
    @Override
    public String toString() {
        final StringBuilder text = new StringBuilder();
        for (int i = 0; i < this.coefficients.rows(); i++) {
            if (i > 0) {
                text.append('\n');
            }
            final StringBuilder left = new StringBuilder();
            for (int j = 0; j < this.variables.size(); j++) {
                final double coefficient = this.coefficients.get(i, j);
                if (coefficient != 0.0) {
                    if (left.length() == 0) {
                        left.append(coefficient);
                    } else {
                        left.append(coefficient < 0 ? " - " : " + ").append(Math.abs(coefficient));
                    }
                    left.append('·').append(this.variables.get(j).getName());
                }
            }
            text.append(left.length() == 0 ? "0.0" : left).append(" = ").append(this.constants.get(i));
        }
        return text.toString();
    }

    /**
     * The result of {@link LinearSystem#solve()}: how many solutions there are and, when there is
     * at least one, a solution.
     */
    public static final class Solution {

        private final SolutionKind kind;
        private final Map<Variable, Double> values;
        private final List<Variable> freeVariables;

        private Solution(final SolutionKind kind, final Map<Variable, Double> values,
                         final List<Variable> freeVariables) {
            this.kind = kind;
            this.values = values;
            this.freeVariables = freeVariables;
        }

        /**
         * {@return whether there is exactly one solution, none, or infinitely many}
         */
        public SolutionKind kind() {
            return this.kind;
        }

        /**
         * {@return whether the system has at least one solution}
         */
        public boolean exists() {
            return this.kind != SolutionKind.NONE;
        }

        /**
         * {@return a solution: the value of each unknown, in the order of {@link LinearSystem#variables()}}
         * With infinitely many solutions, this is the one where every free variable is 0. The map
         * cannot be changed.
         * @throws IllegalStateException when the system has no solution
         */
        public Map<Variable, Double> values() {
            if (!exists()) {
                throw new IllegalStateException("The system has no solution");
            }
            return this.values;
        }

        /**
         * {@return the unknowns that can take any value, with the others then fixed by them; empty unless
         * there are infinitely many solutions}
         */
        public List<Variable> freeVariables() {
            return this.freeVariables;
        }

        /**
         * {@return the kind of solution and the values, such as "UNIQUE {x=1.0, y=2.0}"}
         */
        @Override
        public String toString() {
            if (!exists()) {
                return this.kind.toString();
            }
            final StringBuilder text = new StringBuilder(this.kind.toString()).append(" {");
            String separator = "";
            for (final Map.Entry<Variable, Double> entry : this.values.entrySet()) {
                text.append(separator).append(entry.getKey().getName()).append('=').append(entry.getValue());
                separator = ", ";
            }
            text.append('}');
            if (!this.freeVariables.isEmpty()) {
                final List<String> names = new ArrayList<>();
                for (final Variable variable : this.freeVariables) {
                    names.add(variable.getName());
                }
                text.append(", free: ").append(String.join(", ", names));
            }
            return text.toString();
        }
    }
}
