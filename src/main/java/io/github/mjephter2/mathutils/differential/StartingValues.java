package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.CharacteristicRoots.Root;
import io.github.mjephter2.mathutils.differential.SolutionText.WrittenTerm;
import io.github.mjephter2.mathutils.internal.ExactComplex;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Finds the solution of a linear differential equation with constant coefficients that has given starting
 * values at a point x₀.
 *
 * <p>The solution is written as c_1·φ_1(x - x₀) + … + c_n·φ_n(x - x₀) + p(x), where the φ solve the equation
 * without its right side and p is one solution of the full equation. The derivatives of φ at 0 are known, so
 * the constants solve a system of n linear equations. They are exact, such as 1 - e²/3, when the roots
 * of the characteristic equation are.
 */
final class StartingValues {

    /** Below this, next to the largest constant, a constant worked out in decimals is 0. */
    private static final double ZERO = 1e-12;

    private StartingValues() {
    }

    /**
     * {@return the text of the solution}
     * @param roots the roots of the characteristic equation
     * @param particular p
     * @param conditions as many starting values as there are constants
     * @param variable the name of the variable
     */
    static String solution(final List<Root> roots, final ExponentialPolynomial particular,
                           final InitialConditions conditions, final String variable) {
        final ExactNumber point = conditions.point();
        final String shifted = point.signum() == 0 ? variable
                : "(" + variable + SolutionText.plus("", ExponentialPolynomial.constant(point.negate()), variable) + ")";
        final List<String> products = SolutionText.products(roots, shifted);
        final List<ExponentialPolynomial> right = new ArrayList<>();
        ExponentialPolynomial derivative = particular;
        for (final ExactNumber value : conditions.values()) {
            right.add(ExponentialPolynomial.constant(value).plus(derivative.at(point).negate()));
            derivative = derivative.derivative();
        }
        final List<WrittenTerm> terms = new ArrayList<>(constants(roots, right, products));
        terms.addAll(SolutionText.terms(particular, variable));
        return SolutionText.sum(terms);
    }

    /** {@return the terms c_i·φ_i, exact when they can be} */
    private static List<WrittenTerm> constants(final List<Root> roots, final List<ExponentialPolynomial> right,
                                               final List<String> products) {
        if (roots.stream().allMatch(root -> CharacteristicRoots.exact(root).isPresent())) {
            try {
                return exact(roots, right, products);
            } catch (ArithmeticException e) {
                // two different square roots meet, such as √2 and √3
                return decimal(roots, right, products);
            }
        }
        return decimal(roots, right, products);
    }

    private static List<WrittenTerm> exact(final List<Root> roots, final List<ExponentialPolynomial> right,
                                           final List<String> products) {
        final int size = right.size();
        final ExactNumber[][] matrix = new ExactNumber[size][size];
        int column = 0;
        for (final Root root : roots) {
            final ExactComplex rate = CharacteristicRoots.exact(root).orElseThrow();
            for (int power = 0; power < root.multiplicity(); power++) {
                // the k-th derivative of xⁿ·e^(rx) at 0 is k!/(k - n)!·r^(k-n)
                ExactComplex entry = ExactComplex.ONE;
                for (int i = 2; i <= power; i++) {
                    entry = entry.multiply(ExactComplex.real(ExactNumber.of(i)));
                }
                for (int k = 0; k < size; k++) {
                    final ExactComplex value = k < power ? ExactComplex.ZERO : entry;
                    matrix[k][column] = value.re();
                    if (!root.value().isReal()) {
                        matrix[k][column + root.multiplicity()] = value.im();
                    }
                    if (k >= power) {
                        entry = entry.multiply(rate).multiply(ExactComplex.real(ExactNumber.fraction(k + 1, k + 1 - power)));
                    }
                }
                column++;
            }
            column += root.value().isReal() ? 0 : root.multiplicity();
        }
        final List<ExponentialPolynomial> constants = eliminate(matrix, new ArrayList<>(right));
        final List<WrittenTerm> terms = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            terms.addAll(SolutionText.multiplied(constants.get(i), products.get(i)));
        }
        return terms;
    }

    /** {@return the solution of the system, whose matrix always has an inverse} */
    private static List<ExponentialPolynomial> eliminate(final ExactNumber[][] matrix,
                                                         final List<ExponentialPolynomial> right) {
        final int size = matrix.length;
        for (int column = 0; column < size; column++) {
            int pivot = column;
            while (matrix[pivot][column].signum() == 0) {
                pivot++;
            }
            final ExactNumber[] row = matrix[pivot];
            matrix[pivot] = matrix[column];
            matrix[column] = row;
            final ExponentialPolynomial value = right.set(pivot, right.get(column));
            final ExactNumber inverse = ExactNumber.ONE.divide(row[column]);
            right.set(column, value.times(ExponentialPolynomial.constant(inverse)));
            for (int j = column; j < size; j++) {
                row[j] = row[j].multiply(inverse);
            }
            for (int i = 0; i < size; i++) {
                final ExactNumber factor = matrix[i][column].negate();
                if (i != column && factor.signum() != 0) {
                    for (int j = column; j < size; j++) {
                        matrix[i][j] = matrix[i][j].add(row[j].multiply(factor));
                    }
                    right.set(i, right.get(i).plus(right.get(column).times(ExponentialPolynomial.constant(factor))));
                }
            }
        }
        return right;
    }

    private static List<WrittenTerm> decimal(final List<Root> roots, final List<ExponentialPolynomial> right,
                                             final List<String> products) {
        final int size = right.size();
        final double[][] matrix = new double[size][size + 1];
        int column = 0;
        for (final Root root : roots) {
            final double modulus = root.value().modulus();
            final double angle = Math.atan2(root.value().imaginary(), root.value().real());
            for (int power = 0; power < root.multiplicity(); power++) {
                for (int k = power; k < size; k++) {
                    double factor = Math.pow(modulus, k - power);
                    for (int i = k - power + 1; i <= k; i++) {
                        factor *= i;
                    }
                    matrix[k][column] = factor * Math.cos((k - power) * angle);
                    if (!root.value().isReal()) {
                        matrix[k][column + root.multiplicity()] = factor * Math.sin((k - power) * angle);
                    }
                }
                column++;
            }
            column += root.value().isReal() ? 0 : root.multiplicity();
        }
        for (int i = 0; i < size; i++) {
            matrix[i][size] = right.get(i).valueAtOne();
        }
        eliminate(matrix);
        final double largest = Stream.of(matrix).mapToDouble(row -> Math.abs(row[size])).max().orElseThrow();
        final List<WrittenTerm> terms = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            if (Math.abs(matrix[i][size]) > ZERO * largest) {
                terms.add(SolutionText.decimal(matrix[i][size], products.get(i)));
            }
        }
        return terms;
    }

    /** Brings the matrix, whose last column is the right side, to the identity with the solution beside it. */
    private static void eliminate(final double[][] matrix) {
        for (int column = 0; column < matrix.length; column++) {
            int pivot = column;
            for (int i = column + 1; i < matrix.length; i++) {
                pivot = Math.abs(matrix[i][column]) > Math.abs(matrix[pivot][column]) ? i : pivot;
            }
            final double[] row = matrix[pivot];
            matrix[pivot] = matrix[column];
            matrix[column] = row;
            for (int j = matrix.length; j >= column; j--) {
                row[j] /= row[column];
            }
            for (int i = 0; i < matrix.length; i++) {
                if (i != column) {
                    final double factor = matrix[i][column];
                    for (int j = column; j <= matrix.length; j++) {
                        matrix[i][j] -= factor * row[j];
                    }
                }
            }
        }
    }
}
