package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.internal.NumberUtils;

/**
 * Gauss–Jordan elimination of a matrix to reduced row echelon form, with partial pivoting.
 *
 * <p>The matrix is first scaled by a power of two so its largest entry is between 1 and 2. A
 * candidate pivot then counts as zero when its size is at most max(m, n) · ε · ‖A‖∞, where ε is
 * the gap between 1 and the next {@code double} and ‖A‖∞ is the largest sum of absolute values
 * in a row. This is the usual tolerance for rank decisions in floating point.</p>
 */
final class RowReduction {

    private final int rows;
    private final int columns;
    private final double[] entries;
    private final int rank;
    /** pivotColumns[r] is the column of the leading 1 in row r, for r below the rank. */
    private final int[] pivotColumns;

    RowReduction(final Matrix matrix) {
        this.rows = matrix.rows();
        this.columns = matrix.columns();
        // Scaling the whole matrix leaves its reduced row echelon form unchanged. Scaling by a
        // power of two so that the largest entry is between 1 and 2 keeps row sums from overflowing.
        double largest = 0.0;
        for (int i = 0; i < this.rows; i++) {
            for (int j = 0; j < this.columns; j++) {
                largest = Math.max(largest, Math.abs(matrix.get(i, j)));
            }
        }
        final int exponent = Math.getExponent(largest);
        final double[] a = new double[this.rows * this.columns];
        double largestRowSum = 0.0;
        for (int i = 0; i < this.rows; i++) {
            double rowSum = 0.0;
            for (int j = 0; j < this.columns; j++) {
                a[i * this.columns + j] = NumberUtils.scalb(matrix.get(i, j), -exponent);
                rowSum += Math.abs(a[i * this.columns + j]);
            }
            largestRowSum = Math.max(largestRowSum, rowSum);
        }
        final double tolerance = Math.max(this.rows, this.columns) * Math.ulp(1.0) * largestRowSum;
        final int[] pivots = new int[Math.min(this.rows, this.columns)];
        int r = 0;
        for (int c = 0; c < this.columns && r < this.rows; c++) {
            int best = r;
            for (int i = r + 1; i < this.rows; i++) {
                if (Math.abs(a[i * this.columns + c]) > Math.abs(a[best * this.columns + c])) {
                    best = i;
                }
            }
            if (Math.abs(a[best * this.columns + c]) <= tolerance) {
                // No pivot in this column: what is left of it is rounding noise.
                for (int i = r; i < this.rows; i++) {
                    a[i * this.columns + c] = 0.0;
                }
                continue;
            }
            swapRows(a, r, best);
            final double pivot = a[r * this.columns + c];
            for (int j = c; j < this.columns; j++) {
                a[r * this.columns + j] /= pivot;
            }
            a[r * this.columns + c] = 1.0;
            for (int i = 0; i < this.rows; i++) {
                final double factor = a[i * this.columns + c];
                if (i != r && factor != 0.0) {
                    for (int j = c; j < this.columns; j++) {
                        a[i * this.columns + j] -= factor * a[r * this.columns + j];
                    }
                    a[i * this.columns + c] = 0.0;
                }
            }
            pivots[r] = c;
            r++;
        }
        this.entries = a;
        this.rank = r;
        this.pivotColumns = pivots;
    }

    private void swapRows(final double[] a, final int first, final int second) {
        for (int j = 0; j < this.columns; j++) {
            final double entry = a[first * this.columns + j];
            a[first * this.columns + j] = a[second * this.columns + j];
            a[second * this.columns + j] = entry;
        }
    }

    /** {@return the number of pivots: the rank of the matrix} */
    int rank() {
        return this.rank;
    }

    /** {@return the column of the leading 1 in a row below the rank} */
    int pivotColumn(final int row) {
        return this.pivotColumns[row];
    }

    /** {@return an entry of the reduced row echelon form, before any check for overflow} */
    double entry(final int row, final int column) {
        return this.entries[row * this.columns + column];
    }

    /**
     * {@return the reduced row echelon form as a matrix}
     * @throws ArithmeticException when an entry overflows a {@code double}
     */
    Matrix result() {
        return Matrix.result(this.rows, this.columns, this.entries.clone(), "The reduced row echelon form");
    }
}
