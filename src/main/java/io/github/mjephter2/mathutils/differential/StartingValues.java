package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.CharacteristicRoots.Root;
import io.github.mjephter2.mathutils.differential.SolutionText.WrittenTerm;
import io.github.mjephter2.mathutils.internal.ExactComplex;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
     * The solution and the system of equations that gives its constants.
     * @param shifted the text of x - x₀, or of x when x₀ is 0
     * @param matrix the derivatives of the φ at 0, a row for each starting value; empty when they are only
     * known as decimals
     * @param right the starting values without the part of p in them
     * @param constants c_1 to c_n, each as its terms, none for 0
     * @param formula the text of the solution
     */
    record Found(String shifted, List<List<ExactNumber>> matrix, List<ExponentialPolynomial> right,
                 List<List<WrittenTerm>> constants, String formula) {
    }

    /**
     * {@return the solution}
     * @param roots the roots of the characteristic equation
     * @param particular p
     * @param conditions as many starting values as there are constants
     * @param variable the name of the variable
     */
    static Found find(final List<Root> roots, final ExponentialPolynomial particular,
                      final InitialConditions conditions, final String variable) {
        final ExactNumber point = conditions.point();
        final String shifted = point.signum() == 0 ? variable
                : "(" + variable + SolutionText.plus("", ExponentialPolynomial.constant(point.negate()), variable) + ")";
        final List<ExponentialPolynomial> right = new ArrayList<>();
        ExponentialPolynomial derivative = particular;
        for (final ExactNumber value : conditions.values()) {
            right.add(ExponentialPolynomial.constant(value).plus(derivative.at(point).negate()));
            derivative = derivative.derivative();
        }
        final Optional<ExactNumber[][]> matrix = matrix(roots, right.size());
        List<List<WrittenTerm>> constants = matrix.flatMap(rows -> exact(rows, right)).orElse(null);
        final boolean isExact = constants != null;
        if (!isExact) {
            constants = decimal(roots, right);
        }
        final List<WrittenTerm> terms = new ArrayList<>();
        final List<String> products = SolutionText.products(roots, shifted);
        for (int i = 0; i < products.size(); i++) {
            terms.addAll(SolutionText.multiplied(constants.get(i), products.get(i)));
        }
        terms.addAll(SolutionText.terms(particular, variable));
        return new Found(shifted, isExact ? Stream.of(matrix.get()).map(List::of).toList() : List.of(), right, constants,
                SolutionText.sum(terms));
    }

    /** {@return the derivatives of the φ at 0, when the roots are exact} */
    private static Optional<ExactNumber[][]> matrix(final List<Root> roots, final int size) {
        if (!roots.stream().allMatch(root -> CharacteristicRoots.exact(root).isPresent())) {
            return Optional.empty();
        }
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
        return Optional.of(matrix);
    }

    /** {@return the constants, when no two different square roots meet, such as √2 and √3} */
    private static Optional<List<List<WrittenTerm>>> exact(final ExactNumber[][] matrix,
                                                           final List<ExponentialPolynomial> right) {
        try {
            final ExactNumber[][] rows = Stream.of(matrix).map(ExactNumber[]::clone).toArray(ExactNumber[][]::new);
            return Optional.of(eliminate(rows, new ArrayList<>(right)).stream()
                    .map(constant -> SolutionText.terms(constant, "")).toList());
        } catch (ArithmeticException e) {
            return Optional.empty();
        }
    }

    /** {@return the solution of the system, whose matrix always has an inverse} */
    static List<ExponentialPolynomial> eliminate(final ExactNumber[][] matrix,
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

    private static List<List<WrittenTerm>> decimal(final List<Root> roots, final List<ExponentialPolynomial> right) {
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
        return Stream.of(matrix).map(row -> Math.abs(row[size]) > ZERO * largest
                ? List.of(SolutionText.decimal(row[size])) : List.<WrittenTerm>of()).toList();
    }

    /** Brings the matrix, whose last column is the right side, to the identity with the solution beside it. */
    static void eliminate(final double[][] matrix) {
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
                final double factor = matrix[i][column];
                // 0 times an infinite right side is not a number
                if (i != column && factor != 0) {
                    for (int j = column; j <= matrix.length; j++) {
                        matrix[i][j] -= factor * row[j];
                    }
                }
            }
        }
    }
}
