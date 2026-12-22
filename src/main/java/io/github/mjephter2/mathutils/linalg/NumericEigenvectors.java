package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.internal.NumberUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Works out eigenvectors with doubles: solves (A - λI) · v = 0 by Gaussian elimination, with the
 * largest entry that is left as each pivot. Once that entry is no larger than rounding errors, the
 * rows that are left count as 0. The numbers are complex, held as separate real and imaginary parts.
 */
final class NumericEigenvectors {

    private final int size;
    private final double[][] re;
    private final double[][] im;
    /** The unknown that each column stands for. */
    private final int[] unknowns;

    private NumericEigenvectors(final Matrix matrix, final ComplexNumber eigenvalue) {
        this.size = matrix.rows();
        this.re = matrix.toArray();
        this.im = new double[this.size][this.size];
        this.unknowns = new int[this.size];
        // Scaled by a power of two so that the largest entry is between 1 and 2 and nothing overflows
        final int exponent = Math.getExponent(NumericEigenvalues.largestEntry(matrix));
        for (int i = 0; i < this.size; i++) {
            for (int j = 0; j < this.size; j++) {
                this.re[i][j] = NumberUtils.scalb(this.re[i][j], -exponent);
            }
            this.re[i][i] -= NumberUtils.scalb(eigenvalue.real(), -exponent);
            this.im[i][i] = -NumberUtils.scalb(eigenvalue.imaginary(), -exponent);
            this.unknowns[i] = i;
        }
    }

    /**
     * {@return eigenvectors of length 1, none a combination of the others, each with a positive real
     * number as its largest entry}
     * @param matrix a square matrix
     * @param eigenvalue one of its eigenvalues
     * @param most the most eigenvectors to give, 1 or more; there is always at least one
     */
    static List<List<ComplexNumber>> of(final Matrix matrix, final ComplexNumber eigenvalue, final int most) {
        final NumericEigenvectors work = new NumericEigenvectors(matrix, eigenvalue);
        final int rank = work.eliminate();
        final List<List<ComplexNumber>> basis = new ArrayList<>();
        for (int free = rank; free < Math.min(work.size, rank + most); free++) {
            basis.add(work.vector(rank, free));
        }
        return basis;
    }

    /** Brings the matrix to upper triangular form, and returns its rank, which is below its size. */
    private int eliminate() {
        final double tolerance = 10 * this.size * Math.ulp(1.0);
        for (int k = 0; k < this.size - 1; k++) {
            if (movePivotTo(k) <= tolerance) {
                return k;
            }
            final double norm = squared(this.re[k][k], this.im[k][k]);
            for (int i = k + 1; i < this.size; i++) {
                // the entry divided by the pivot
                final double x = (this.re[i][k] * this.re[k][k] + this.im[i][k] * this.im[k][k]) / norm;
                final double y = (this.im[i][k] * this.re[k][k] - this.re[i][k] * this.im[k][k]) / norm;
                for (int j = k; j < this.size; j++) {
                    this.re[i][j] -= x * this.re[k][j] - y * this.im[k][j];
                    this.im[i][j] -= x * this.im[k][j] + y * this.re[k][j];
                }
            }
        }
        return this.size - 1;
    }

    /** Swaps rows and columns to put the largest entry from row and column k on in place (k, k), and returns its size. */
    private double movePivotTo(final int k) {
        int row = k;
        int column = k;
        double largest = 0.0;
        for (int i = k; i < this.size; i++) {
            for (int j = k; j < this.size; j++) {
                final double size = squared(this.re[i][j], this.im[i][j]);
                if (size > largest) {
                    largest = size;
                    row = i;
                    column = j;
                }
            }
        }
        for (final double[][] part : List.of(this.re, this.im)) {
            final double[] swapped = part[row];
            part[row] = part[k];
            part[k] = swapped;
            for (final double[] entries : part) {
                final double entry = entries[column];
                entries[column] = entries[k];
                entries[k] = entry;
            }
        }
        final int unknown = this.unknowns[column];
        this.unknowns[column] = this.unknowns[k];
        this.unknowns[k] = unknown;
        return Math.sqrt(largest);
    }

    /** {@return the solution with 1 for one of the unknowns from the rank on and 0 for the others of them} */
    private List<ComplexNumber> vector(final int rank, final int free) {
        final double[] x = new double[this.size];
        final double[] y = new double[this.size];
        x[free] = 1.0;
        for (int i = rank - 1; i >= 0; i--) {
            double real = 0.0;
            double imaginary = 0.0;
            for (int j = i + 1; j < this.size; j++) {
                real -= this.re[i][j] * x[j] - this.im[i][j] * y[j];
                imaginary -= this.re[i][j] * y[j] + this.im[i][j] * x[j];
            }
            final double norm = squared(this.re[i][i], this.im[i][i]);
            x[i] = (real * this.re[i][i] + imaginary * this.im[i][i]) / norm;
            y[i] = (imaginary * this.re[i][i] - real * this.im[i][i]) / norm;
        }
        double length = 0.0;
        int largest = 0;
        for (int i = 0; i < this.size; i++) {
            length = Math.hypot(length, Math.hypot(x[i], y[i]));
            // clearly larger, so that rounding does not decide between entries of the same size
            if (Math.hypot(x[i], y[i]) > (1 + 1e-9) * Math.hypot(x[largest], y[largest])) {
                largest = i;
            }
        }
        // Dividing by the direction of the largest entry makes that entry positive
        final double size = Math.hypot(x[largest], y[largest]);
        final double c = x[largest] / size;
        final double s = y[largest] / size;
        final ComplexNumber[] vector = new ComplexNumber[this.size];
        for (int i = 0; i < this.size; i++) {
            vector[this.unknowns[i]] = ComplexNumber.approximate((x[i] * c + y[i] * s) / length,
                    i == largest ? 0.0 : (y[i] * c - x[i] * s) / length);
        }
        return List.of(vector);
    }

    private static double squared(final double x, final double y) {
        return x * x + y * y;
    }
}
