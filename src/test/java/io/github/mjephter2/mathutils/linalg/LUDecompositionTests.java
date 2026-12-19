package io.github.mjephter2.mathutils.linalg;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LUDecompositionTests {

    private static double[] row(final double... entries) {
        return entries;
    }

    /** Checks that P · A = L · U, L is unit lower triangular, U is upper triangular and P permutes rows. */
    private static void assertValidDecomposition(final Matrix a, final double tolerance) {
        final LUDecomposition lu = a.lu();
        final Matrix l = lu.lower();
        final Matrix u = lu.upper();
        final Matrix p = lu.permutation();
        final int n = a.rows();
        for (int i = 0; i < n; i++) {
            assertEquals(1.0, l.get(i, i));
            for (int j = i + 1; j < n; j++) {
                assertEquals(0.0, l.get(i, j));
                assertEquals(0.0, u.get(j, i));
            }
            for (int j = 0; j < i; j++) {
                assertTrue(Math.abs(l.get(i, j)) <= 1.0, "pivoting keeps multipliers at most 1");
            }
        }
        assertEquals(Matrix.identity(n), p.multiply(p.transpose()));
        assertTrue(p.multiply(a).equalsWithin(l.multiply(u), tolerance));
    }

    @Nested
    class Decomposition {

        @Test
        void factorsAMatrixThatNeedsNoRowSwaps() {
            final Matrix a = Matrix.of(row(4, 3), row(6, 3)).transpose();
            final LUDecomposition lu = a.lu();
            assertEquals(Matrix.identity(2), lu.permutation());
            assertEquals(Matrix.of(row(1, 0), row(0.75, 1)), lu.lower());
            assertEquals(Matrix.of(row(4, 6), row(0, -1.5)), lu.upper());
        }

        @Test
        void swapsUpTheRowWithTheLargestEntry() {
            final Matrix a = Matrix.of(row(1, 2), row(4, 2));
            final LUDecomposition lu = a.lu();
            assertEquals(Matrix.of(row(0, 1), row(1, 0)), lu.permutation());
            assertEquals(Matrix.of(row(1, 0), row(0.25, 1)), lu.lower());
            assertEquals(Matrix.of(row(4, 2), row(0, 1.5)), lu.upper());
        }

        @Test
        void needsARowSwapWhenTheFirstEntryIsZero() {
            assertValidDecomposition(Matrix.of(row(0, 1), row(1, 0)), 0);
            assertValidDecomposition(Matrix.of(row(0, 2, 1), row(0, 1, 3), row(5, 0, 0)), 1e-15);
        }

        @Test
        void factorsLargerMatrices() {
            assertValidDecomposition(Matrix.of(row(2, -1, 0, 3), row(4, 1, -2, 0), row(-6, 3, 5, 1), row(1, 1, 1, 1)), 1e-14);
            assertValidDecomposition(Matrix.of(row(1e-12, 1), row(1, 1)), 0);
        }

        @Test
        void factorsSingularMatrices() {
            assertValidDecomposition(Matrix.of(row(1, 2), row(2, 4)), 0);
            assertValidDecomposition(Matrix.of(row(0, 1), row(0, 1)), 0);
            assertValidDecomposition(Matrix.zero(3, 3), 0);
        }

        @Test
        void oneByOneMatrix() {
            final LUDecomposition lu = Matrix.of(row(-7)).lu();
            assertEquals(Matrix.identity(1), lu.lower());
            assertEquals(Matrix.of(row(-7)), lu.upper());
            assertEquals(Matrix.identity(1), lu.permutation());
        }

        @Test
        void needsASquareMatrix() {
            assertThrows(IllegalArgumentException.class, () -> Matrix.zero(2, 3).lu());
            assertThrows(IllegalArgumentException.class, () -> Matrix.zero(3, 2).determinant());
        }

        @Test
        void eliminationThatOverflowsThrows() {
            final double max = Double.MAX_VALUE;
            assertThrows(ArithmeticException.class, () -> Matrix.of(row(max, -max), row(max, max)).lu());
        }
    }

    @Nested
    class Determinant {

        @Test
        void smallMatrices() {
            assertEquals(-7.0, Matrix.of(row(-7)).determinant());
            assertEquals(-2.0, Matrix.of(row(1, 2), row(3, 4)).determinant(), 1e-15);
            assertEquals(-306.0, Matrix.of(row(6, 1, 1), row(4, -2, 5), row(2, 8, 7)).determinant(), 1e-12);
        }

        @Test
        void triangularAndDiagonalMatrices() {
            assertEquals(24.0, Matrix.of(row(2, 7, -1), row(0, 3, 5), row(0, 0, 4)).determinant());
            assertEquals(-30.0, Matrix.diagonal(2, -3, 5).determinant());
            assertEquals(1.0, Matrix.identity(5).determinant());
        }

        @Test
        void eachRowSwapFlipsTheSign() {
            assertEquals(-1.0, Matrix.of(row(0, 1), row(1, 0)).determinant());
            assertEquals(1.0, Matrix.of(row(0, 1, 0), row(0, 0, 1), row(1, 0, 0)).determinant());
            assertEquals(-1.0, Matrix.of(row(0, 0, 1), row(0, 1, 0), row(1, 0, 0)).determinant());
        }

        @Test
        void singularMatricesHaveDeterminantZero() {
            final double singular = Matrix.of(row(1, 2), row(2, 4)).determinant();
            assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(singular));
            assertEquals(0.0, Matrix.zero(3, 3).determinant());
            assertEquals(0.0, Matrix.of(row(0, 1), row(0, 1)).determinant());
        }

        @Test
        void determinantOfAProductIsTheProductOfDeterminants() {
            final Matrix a = Matrix.of(row(2, -1, 0), row(1, 3, 2), row(0, 1, 4));
            final Matrix b = Matrix.of(row(1, 0, 5), row(-2, 1, 1), row(3, 3, 0));
            assertEquals(a.determinant() * b.determinant(), a.multiply(b).determinant(), 1e-10);
            assertEquals(a.determinant(), a.transpose().determinant(), 1e-12);
        }

        @Test
        void scalingAnNByNMatrixScalesTheDeterminantByTheNthPower() {
            final Matrix a = Matrix.of(row(2, -1, 0), row(1, 3, 2), row(0, 1, 4));
            assertEquals(8 * a.determinant(), a.scale(2).determinant(), 1e-10);
        }

        @Test
        void hugeDeterminantsThatFitAreKept() {
            assertEquals(1e300, Matrix.diagonal(1e150, 1e150).determinant(), 1e286);
            assertEquals(1e300, Matrix.diagonal(1e200, 1e200, 1e-100).determinant(), 1e286);
        }

        @Test
        void tinyPartialProductsDoNotLoseTheResult() {
            assertEquals(1.0, Matrix.diagonal(1e-200, 1e-200, 1e200, 1e200).determinant(), 1e-14);
            assertEquals(Double.MIN_VALUE * 1e24, Matrix.diagonal(Double.MIN_VALUE, 1e24).determinant(), 1e-312);
        }

        @Test
        void determinantTooSmallForADoubleIsZero() {
            assertEquals(0.0, Matrix.diagonal(1e-200, 1e-200).determinant());
            assertEquals(0.0, Matrix.diagonal(-1e-200, 1e-200).determinant());
        }

        @Test
        void determinantTooLargeForADoubleThrows() {
            assertThrows(ArithmeticException.class, () -> Matrix.diagonal(1e200, 1e200).determinant());
        }
    }

    @Nested
    class Singularity {

        @Test
        void invertibleMatricesAreNotSingular() {
            assertFalse(Matrix.identity(3).lu().isSingular());
            assertFalse(Matrix.of(row(1, 2), row(3, 4)).lu().isSingular());
            assertFalse(Matrix.diagonal(1e-300, 1e-300).lu().isSingular());
        }

        @Test
        void exactlySingularMatrices() {
            assertTrue(Matrix.of(row(1, 2), row(2, 4)).lu().isSingular());
            assertTrue(Matrix.zero(2, 2).lu().isSingular());
            assertTrue(Matrix.of(row(0, 1), row(0, 1)).lu().isSingular());
        }

        @Test
        void singularUpToRounding() {
            final Matrix a = Matrix.of(row(1, 2, 3), row(4, 5, 6), row(7, 8, 9));
            assertTrue(a.lu().isSingular());
            assertEquals(0.0, a.determinant(), 1e-12);
        }

        @Test
        void nearlySingularButInvertible() {
            assertFalse(Matrix.of(row(1, 1), row(1, 1 + 1e-10)).lu().isSingular());
        }
    }

    @Nested
    @Timeout(10)
    class LargeMatrices {

        private static final int SIZE = 500;

        @Test
        void decomposesAFiveHundredByFiveHundredMatrix() {
            final double[][] entries = new double[SIZE][SIZE];
            for (int i = 0; i < SIZE; i++) {
                for (int j = 0; j < SIZE; j++) {
                    entries[i][j] = Math.sin(i * 0.7 + j * 1.3) + (i == j ? SIZE : 0);
                }
            }
            final Matrix a = Matrix.of(entries);
            assertValidDecomposition(a, 1e-9);
            assertFalse(a.lu().isSingular());
        }

        @Test
        void determinantOfAFiveHundredByFiveHundredMatrix() {
            final double[] diagonal = new double[SIZE];
            final double[][] entries = new double[SIZE][SIZE];
            for (int i = 0; i < SIZE; i++) {
                diagonal[i] = 3.0;
                for (int j = i; j < SIZE; j++) {
                    entries[i][j] = i == j ? 3.0 : 1.0;
                }
            }
            final Matrix upper = Matrix.of(entries);
            final double expected = Math.pow(3, SIZE);
            assertEquals(expected, upper.determinant(), expected * 1e-12);
            assertEquals(expected, upper.transpose().determinant(), expected * 1e-9);
            assertThrows(ArithmeticException.class, () -> Matrix.diagonal(diagonal).scale(10).determinant());
        }

        @Test
        void largeSingularMatrix() {
            final double[][] entries = new double[SIZE][SIZE];
            for (int i = 0; i < SIZE; i++) {
                for (int j = 0; j < SIZE; j++) {
                    entries[i][j] = (i + 1) * (j + 1) % 13;
                }
            }
            entries[SIZE - 1] = entries[0].clone();
            assertTrue(Matrix.of(entries).lu().isSingular());
        }
    }
}
