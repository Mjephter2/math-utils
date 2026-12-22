package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.internal.NumberUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Works out the eigenvalues of a square matrix with doubles, by the QR algorithm.
 *
 * <p>The matrix is first brought to Hessenberg form, with zeros below the entries just under the
 * diagonal, by reflections H·A·H, which keep the eigenvalues. Francis double-shift steps then drive
 * those entries to 0, one at a time from the bottom, until only blocks of size 1 and 2 are left on
 * the diagonal. The work stays in real numbers, so a complex eigenvalue comes with its conjugate.</p>
 */
final class NumericEigenvalues {

    /** The rounding error of one operation on doubles, 2^(-52). */
    private static final double EPSILON = Math.ulp(1.0);

    /** The size below which an entry counts as 0 whatever its neighbours are; the largest entry is 1 or more. */
    private static final double TINY = 1e-280;

    /** Every so many steps without an eigenvalue, the shift is changed, in case the steps go in circles. */
    private static final int STEPS_PER_SHIFT = 10;

    /** The steps after which an entry counts as 0 at twice the size with each further step, so that the work ends. */
    private static final int STEPS_AT_FULL_PRECISION = 60;

    /**
     * An eigenvalue re + im·i.
     * @param re the real part
     * @param im the imaginary part
     */
    record Point(double re, double im) { }

    private final int size;
    private final double[][] h;
    private final List<Point> eigenvalues = new ArrayList<>();

    private NumericEigenvalues(final double[][] h) {
        this.size = h.length;
        this.h = h;
    }

    /**
     * {@return the eigenvalues, as many as the matrix has rows} The eigenvalues of a symmetric matrix
     * are real. A part can be infinite when it is too large for a double.
     * @param matrix a square matrix
     */
    static List<Point> of(final Matrix matrix) {
        final int n = matrix.rows();
        final double[][] h = matrix.toArray();
        boolean symmetric = true;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                symmetric &= h[i][j] == h[j][i];
            }
        }
        // Scaled by a power of two so that the largest entry is between 1 and 2 and nothing overflows
        final int exponent = Math.getExponent(largestEntry(matrix));
        for (final double[] row : h) {
            for (int j = 0; j < n; j++) {
                row[j] = NumberUtils.scalb(row[j], -exponent);
            }
        }
        final NumericEigenvalues work = new NumericEigenvalues(h);
        work.toHessenbergForm();
        work.iterate();
        final boolean real = symmetric;
        return work.eigenvalues.stream().map(z -> new Point(NumberUtils.scalb(z.re, exponent),
                real ? 0.0 : NumberUtils.scalb(z.im, exponent))).toList();
    }

    /** {@return the largest absolute value of an entry} */
    static double largestEntry(final Matrix matrix) {
        double largest = 0.0;
        for (int i = 0; i < matrix.rows(); i++) {
            for (int j = 0; j < matrix.columns(); j++) {
                largest = Math.max(largest, Math.abs(matrix.get(i, j)));
            }
        }
        return largest;
    }

    private void toHessenbergForm() {
        for (int k = 0; k < this.size - 2; k++) {
            final double[] column = new double[this.size - k - 1];
            for (int i = 0; i < column.length; i++) {
                column[i] = this.h[k + 1 + i][k];
            }
            reflect(column, k + 1, 0, this.size - 1);
            for (int i = k + 2; i < this.size; i++) {
                this.h[i][k] = 0.0;
            }
        }
    }

    /**
     * Replaces the block of rows and columns from first to last by P·H·P, where P is the reflection
     * that turns the given vector, which stands in the rows from the given one on, into a multiple of
     * (1, 0, .., 0).
     */
    private void reflect(final double[] x, final int row, final int first, final int last) {
        double norm = 0.0;
        for (final double entry : x) {
            norm = Math.hypot(norm, entry);
        }
        if (norm == 0.0) {
            return;
        }
        // P = I - v·vᵀ/|v₀|, with v = x/norm ± e₁ and the sign that adds sizes
        final double[] v = new double[x.length];
        for (int i = 0; i < v.length; i++) {
            v[i] = x[i] / norm;
        }
        v[0] += Math.copySign(1.0, x[0]);
        final double divisor = Math.abs(v[0]);
        for (int j = first; j <= last; j++) {
            double sum = 0.0;
            for (int i = 0; i < v.length; i++) {
                sum += v[i] * this.h[row + i][j];
            }
            for (int i = 0; i < v.length; i++) {
                this.h[row + i][j] -= sum / divisor * v[i];
            }
        }
        for (int i = first; i <= last; i++) {
            double sum = 0.0;
            for (int j = 0; j < v.length; j++) {
                sum += v[j] * this.h[i][row + j];
            }
            for (int j = 0; j < v.length; j++) {
                this.h[i][row + j] -= sum / divisor * v[j];
            }
        }
    }

    private void iterate() {
        int last = this.size - 1;
        int steps = 0;
        while (last >= 0) {
            final double tolerance = EPSILON * Math.pow(2, Math.max(0, steps - STEPS_AT_FULL_PRECISION));
            int first = last;
            while (first > 0 && Math.abs(this.h[first][first - 1]) > Math.max(TINY, tolerance * neighbours(first))) {
                first--;
            }
            if (last - first > 1) {
                steps++;
                francisStep(first, last, steps % STEPS_PER_SHIFT == 0);
                continue;
            }
            if (first == last) {
                this.eigenvalues.add(new Point(this.h[last][last], 0.0));
            } else {
                addBlock(this.h[first][first], this.h[first][last], this.h[last][first], this.h[last][last]);
            }
            last = first - 1;
            steps = 0;
        }
    }

    /** {@return the size that the entry left of the diagonal in a row is measured against} */
    private double neighbours(final int row) {
        final double sum = Math.abs(this.h[row - 1][row - 1]) + Math.abs(this.h[row][row]);
        return sum == 0.0 ? 1.0 : sum;
    }

    /** Adds the eigenvalues of the matrix [[a, b], [c, d]]. */
    private void addBlock(final double a, final double b, final double c, final double d) {
        final double half = (a - d) / 2;
        final double square = half * half + b * c;
        if (square < 0) {
            final double imaginary = Math.sqrt(-square);
            this.eigenvalues.add(new Point(d + half, -imaginary));
            this.eigenvalues.add(new Point(d + half, imaginary));
            return;
        }
        // The larger of the two distances from d, so that no digits cancel; the product of both is -bc
        final double distance = half + Math.copySign(Math.sqrt(square), half);
        this.eigenvalues.add(new Point(d + distance, 0.0));
        this.eigenvalues.add(new Point(distance == 0.0 ? d : d - b * c / distance, 0.0));
    }

    /** One double-shift QR step on the block from first to last, which has at least 3 rows. */
    private void francisStep(final int first, final int last, final boolean otherShift) {
        final double[][] m = this.h;
        // The shifts are the eigenvalues of the last 2 × 2 block, given by their sum and product
        double sum = m[last - 1][last - 1] + m[last][last];
        double product = m[last - 1][last - 1] * m[last][last] - m[last - 1][last] * m[last][last - 1];
        if (otherShift) {
            final double size = Math.abs(m[last][last - 1]) + Math.abs(m[last - 1][last - 2]);
            sum = 1.5 * size;
            product = size * size;
        }
        final double corner = m[first][first];
        double[] bulge = {
            corner * corner + m[first][first + 1] * m[first + 1][first] - sum * corner + product,
            m[first + 1][first] * (corner + m[first + 1][first + 1] - sum),
            m[first + 1][first] * m[first + 2][first + 1]};
        for (int k = first; k < last; k++) {
            reflect(bulge, k, first, last);
            for (int i = k + 1; k > first && i < k + bulge.length; i++) {
                m[i][k - 1] = 0.0;
            }
            bulge = new double[Math.min(3, last - k)];
            for (int i = 0; i < bulge.length; i++) {
                bulge[i] = m[k + 1 + i][k];
            }
        }
    }
}
