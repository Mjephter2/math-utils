package io.github.mjephter2.mathutils.linalg;

/**
 * The LU (lower–upper) decomposition of a square matrix A with partial pivoting:
 * P · A = L · U, where P is a permutation matrix (rows of the identity, reordered),
 * L is lower triangular with 1 on its diagonal, and U is upper triangular.
 *
 * <p>Get one from {@link Matrix#lu()}. Every square matrix has one, including singular
 * matrices, whose U has a zero (or, after rounding, a tiny) entry on its diagonal. At each
 * step the row with the largest entry in the current column is swapped up, which keeps the
 * rounding errors small.</p>
 */
public final class LUDecomposition {

    private final int size;
    /** L below the diagonal (its diagonal of 1s is not stored) and U on and above it, row by row. */
    private final double[] lu;
    /** Row i of P · A is row pivot[i] of A. */
    private final int[] pivot;
    /** +1 or -1: the determinant of P, which is -1 for an odd number of row swaps. */
    private final int permutationSign;
    /** Diagonal entries of U at or below this size count as zero. */
    private final double singularTolerance;

    LUDecomposition(final Matrix matrix) {
        matrix.checkSquare("The LU decomposition");
        final int n = matrix.rows();
        final double[] a = new double[n * n];
        double largest = 0.0;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                a[i * n + j] = matrix.get(i, j);
                largest = Math.max(largest, Math.abs(a[i * n + j]));
            }
        }
        final int[] rows = new int[n];
        for (int i = 0; i < n; i++) {
            rows[i] = i;
        }
        int sign = 1;
        for (int k = 0; k < n; k++) {
            int best = k;
            for (int i = k + 1; i < n; i++) {
                if (Math.abs(a[i * n + k]) > Math.abs(a[best * n + k])) {
                    best = i;
                }
            }
            if (best != k) {
                swapRows(a, n, k, best);
                final int row = rows[k];
                rows[k] = rows[best];
                rows[best] = row;
                sign = -sign;
            }
            final double diagonal = a[k * n + k];
            if (diagonal != 0.0) {
                for (int i = k + 1; i < n; i++) {
                    final double factor = a[i * n + k] / diagonal;
                    a[i * n + k] = factor + 0.0;
                    if (factor != 0.0) {
                        for (int j = k + 1; j < n; j++) {
                            a[i * n + j] -= factor * a[k * n + j];
                        }
                    }
                }
            }
        }
        for (int k = 0; k < a.length; k++) {
            if (!Double.isFinite(a[k])) {
                throw new ArithmeticException("The LU decomposition overflows a double; scale the matrix down first");
            }
            a[k] += 0.0;
        }
        this.size = n;
        this.lu = a;
        this.pivot = rows;
        this.permutationSign = sign;
        this.singularTolerance = n * Math.ulp(1.0) * largest;
    }

    private static void swapRows(final double[] a, final int n, final int first, final int second) {
        for (int j = 0; j < n; j++) {
            final double entry = a[first * n + j];
            a[first * n + j] = a[second * n + j];
            a[second * n + j] = entry;
        }
    }

    /**
     * L: lower triangular, with 1 on its diagonal.
     */
    public Matrix lower() {
        final double[][] lower = new double[this.size][this.size];
        for (int i = 0; i < this.size; i++) {
            System.arraycopy(this.lu, i * this.size, lower[i], 0, i);
            lower[i][i] = 1.0;
        }
        return Matrix.of(lower);
    }

    /**
     * U: upper triangular.
     */
    public Matrix upper() {
        final double[][] upper = new double[this.size][this.size];
        for (int i = 0; i < this.size; i++) {
            System.arraycopy(this.lu, i * this.size + i, upper[i], i, this.size - i);
        }
        return Matrix.of(upper);
    }

    /**
     * P: the identity matrix with its rows reordered so that P · A = L · U.
     */
    public Matrix permutation() {
        final double[][] permutation = new double[this.size][this.size];
        for (int i = 0; i < this.size; i++) {
            permutation[i][this.pivot[i]] = 1.0;
        }
        return Matrix.of(permutation);
    }

    /**
     * The determinant of A: the product of U's diagonal, negated for an odd number of row swaps.
     * A result too small for a {@code double} is 0.
     * @throws ArithmeticException when the determinant is too large for a {@code double}
     */
    public double determinant() {
        // Multiply mantissas and add exponents separately, so partial products cannot overflow.
        double mantissa = this.permutationSign;
        long exponent = 0;
        for (int k = 0; k < this.size; k++) {
            final double diagonal = this.lu[k * this.size + k];
            if (diagonal == 0.0) {
                return 0.0;
            }
            final int diagonalExponent = Math.getExponent(diagonal);
            mantissa *= Math.scalb(diagonal, -diagonalExponent);
            exponent += diagonalExponent;
            final int mantissaExponent = Math.getExponent(mantissa);
            mantissa = Math.scalb(mantissa, -mantissaExponent);
            exponent += mantissaExponent;
        }
        if (exponent > Double.MAX_EXPONENT) {
            throw new ArithmeticException("The determinant overflows a double");
        }
        return Math.scalb(mantissa, (int) Math.max(exponent, Double.MIN_EXPONENT - 64)) + 0.0;
    }

    /**
     * Whether A is singular (has no inverse), up to rounding: some diagonal entry of U is at most
     * n · ε · max|aᵢⱼ| in size, where ε is the gap between 1 and the next {@code double}.
     */
    public boolean isSingular() {
        for (int k = 0; k < this.size; k++) {
            if (Math.abs(this.lu[k * this.size + k]) <= this.singularTolerance) {
                return true;
            }
        }
        return false;
    }
}
