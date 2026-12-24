package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.internal.ExactComplex;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Exact row operations on matrices of complex numbers, given as their rows. */
final class ExactElimination {

    private ExactElimination() {
    }

    /**
     * Brings a matrix to its reduced row echelon form, in place.
     * @param rows the matrix
     * @param columns how many of its columns, from the left, may hold a leading 1
     * @return the column of the leading 1 of each row that has one, from the top
     * @throws ArithmeticException when two different square roots meet
     */
    static List<Integer> reduce(final ExactComplex[][] rows, final int columns) {
        final List<Integer> pivots = new ArrayList<>();
        for (int column = 0; column < columns && pivots.size() < rows.length; column++) {
            final int row = pivots.size();
            int found = row;
            while (found < rows.length && rows[found][column].isZero()) {
                found++;
            }
            if (found == rows.length) {
                continue;
            }
            final ExactComplex[] pivot = rows[found];
            rows[found] = rows[row];
            rows[row] = pivot;
            final ExactComplex inverse = pivot[column].inverse();
            for (int j = column; j < pivot.length; j++) {
                pivot[j] = pivot[j].multiply(inverse);
            }
            for (int i = 0; i < rows.length; i++) {
                final ExactComplex factor = rows[i][column];
                if (i != row && !factor.isZero()) {
                    for (int j = column; j < pivot.length; j++) {
                        rows[i][j] = rows[i][j].subtract(factor.multiply(pivot[j]));
                    }
                }
            }
            pivots.add(column);
        }
        return pivots;
    }

    /** {@return vectors that every solution v of matrix·v = 0 is one sum of; the matrix keeps its entries} */
    static List<ExactComplex[]> kernel(final ExactComplex[][] matrix) {
        final ExactComplex[][] rows = copy(matrix);
        final int size = matrix[0].length;
        final List<Integer> pivots = reduce(rows, size);
        final List<ExactComplex[]> kernel = new ArrayList<>();
        for (int free = 0; free < size; free++) {
            if (!pivots.contains(free)) {
                final ExactComplex[] vector = new ExactComplex[size];
                Arrays.fill(vector, ExactComplex.ZERO);
                vector[free] = ExactComplex.ONE;
                for (int row = 0; row < pivots.size(); row++) {
                    vector[pivots.get(row)] = rows[row][free].negate();
                }
                kernel.add(vector);
            }
        }
        return kernel;
    }

    /** {@return the indices of the vectors that are not sums of multiples of the ones before them} */
    static List<Integer> independent(final List<ExactComplex[]> vectors) {
        final ExactComplex[][] rows = new ExactComplex[vectors.get(0).length][vectors.size()];
        for (int i = 0; i < rows.length; i++) {
            for (int j = 0; j < vectors.size(); j++) {
                rows[i][j] = vectors.get(j)[i];
            }
        }
        return reduce(rows, vectors.size());
    }

    static ExactComplex[] times(final ExactComplex[][] matrix, final ExactComplex[] vector) {
        return Arrays.stream(matrix).map(row -> {
            ExactComplex sum = ExactComplex.ZERO;
            for (int j = 0; j < vector.length; j++) {
                sum = sum.add(row[j].multiply(vector[j]));
            }
            return sum;
        }).toArray(ExactComplex[]::new);
    }

    static ExactComplex[][] times(final ExactComplex[][] left, final ExactComplex[][] right) {
        final ExactComplex[][] product = new ExactComplex[left.length][right[0].length];
        for (int j = 0; j < right[0].length; j++) {
            final int column = j;
            final ExactComplex[] result = times(left, Arrays.stream(right).map(row -> row[column])
                    .toArray(ExactComplex[]::new));
            for (int i = 0; i < left.length; i++) {
                product[i][j] = result[i];
            }
        }
        return product;
    }

    static ExactComplex[][] copy(final ExactComplex[][] matrix) {
        return Arrays.stream(matrix).map(ExactComplex[]::clone).toArray(ExactComplex[][]::new);
    }
}
