package io.github.mjephter2.mathutils.linalg;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatrixTests {

    private static final double MAX = Double.MAX_VALUE;

    private static double[] row(final double... entries) {
        return entries;
    }

    /** [[1, 2, 3], [4, 5, 6]] */
    private static final Matrix A = Matrix.of(row(1, 2, 3), row(4, 5, 6));

    @Nested
    class Building {

        @Test
        void holdsItsEntriesByRowAndColumn() {
            assertEquals(2, A.rows());
            assertEquals(3, A.columns());
            assertEquals(1.0, A.get(0, 0));
            assertEquals(3.0, A.get(0, 2));
            assertEquals(4.0, A.get(1, 0));
            assertEquals(6.0, A.get(1, 2));
            assertArrayEquals(new double[][] {{1, 2, 3}, {4, 5, 6}}, A.toArray());
        }

        @Test
        void rowsAndColumnsAsVectors() {
            assertEquals(RealVector.of(4, 5, 6), A.row(1));
            assertEquals(RealVector.of(2, 5), A.column(1));
        }

        @Test
        void buildsFromRowVectorsAndColumnVectors() {
            assertEquals(A, Matrix.ofRows(RealVector.of(1, 2, 3), RealVector.of(4, 5, 6)));
            assertEquals(A, Matrix.ofColumns(RealVector.of(1, 4), RealVector.of(2, 5), RealVector.of(3, 6)));
        }

        @Test
        void needsAtLeastOneRowAndOneColumn() {
            assertThrows(IllegalArgumentException.class, () -> Matrix.of());
            assertThrows(IllegalArgumentException.class, () -> Matrix.of(new double[0]));
            assertThrows(IllegalArgumentException.class, Matrix::ofRows);
            assertThrows(IllegalArgumentException.class, Matrix::ofColumns);
            assertThrows(IllegalArgumentException.class, () -> Matrix.zero(0, 1));
            assertThrows(IllegalArgumentException.class, () -> Matrix.zero(1, 0));
            assertThrows(IllegalArgumentException.class, () -> Matrix.identity(0));
            assertThrows(IllegalArgumentException.class, Matrix::diagonal);
        }

        @Test
        void rowsMustHaveTheSameLength() {
            assertThrows(IllegalArgumentException.class, () -> Matrix.of(row(1, 2), row(3)));
            assertThrows(IllegalArgumentException.class, () -> Matrix.ofRows(RealVector.of(1, 2), RealVector.of(3)));
            assertThrows(IllegalArgumentException.class, () -> Matrix.ofColumns(RealVector.of(1, 2), RealVector.of(3)));
        }

        @Test
        void rejectsNonFiniteEntries() {
            assertThrows(IllegalArgumentException.class, () -> Matrix.of(row(1, Double.NaN)));
            assertThrows(IllegalArgumentException.class, () -> Matrix.of(row(1), row(Double.POSITIVE_INFINITY)));
            assertThrows(IllegalArgumentException.class, () -> Matrix.diagonal(1, Double.NEGATIVE_INFINITY));
        }

        @Test
        void zeroIdentityAndDiagonalMatrices() {
            assertEquals(Matrix.of(row(0, 0, 0), row(0, 0, 0)), Matrix.zero(2, 3));
            assertEquals(Matrix.of(row(1, 0), row(0, 1)), Matrix.identity(2));
            assertEquals(Matrix.of(row(2, 0, 0), row(0, -1, 0), row(0, 0, 5)), Matrix.diagonal(2, -1, 5));
            assertEquals(Matrix.identity(1), Matrix.diagonal(1));
        }

        @Test
        void positionOutsideTheMatrixThrows() {
            assertThrows(IndexOutOfBoundsException.class, () -> A.get(2, 0));
            assertThrows(IndexOutOfBoundsException.class, () -> A.get(-1, 0));
            assertThrows(IndexOutOfBoundsException.class, () -> A.get(0, 3));
            assertThrows(IndexOutOfBoundsException.class, () -> A.get(0, -1));
            assertThrows(IndexOutOfBoundsException.class, () -> A.row(2));
            assertThrows(IndexOutOfBoundsException.class, () -> A.column(3));
        }

        @Test
        void cannotBeChangedThroughArrays() {
            final double[] first = {1, 2};
            final Matrix m = Matrix.of(first, row(3, 4));
            first[0] = 9;
            m.toArray()[1][1] = 9;
            assertEquals(Matrix.of(row(1, 2), row(3, 4)), m);
        }

        @Test
        void negativeZeroIsStoredAsZero() {
            final Matrix m = Matrix.of(row(-0.0, 1));
            assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(m.get(0, 0)));
            assertEquals(Matrix.of(row(0, 1)), m);
            assertEquals(Matrix.of(row(0, 1)).hashCode(), m.hashCode());
        }

        @Test
        void squareMatrices() {
            assertTrue(Matrix.identity(3).isSquare());
            assertFalse(A.isSquare());
        }
    }

    @Nested
    class Arithmetic {

        @Test
        void addsAndSubtractsEntryByEntry() {
            final Matrix b = Matrix.of(row(6, 5, 4), row(3, 2, 1));
            assertEquals(Matrix.of(row(7, 7, 7), row(7, 7, 7)), A.add(b));
            assertEquals(Matrix.of(row(-5, -3, -1), row(1, 3, 5)), A.subtract(b));
            assertEquals(Matrix.zero(2, 3), A.subtract(A));
        }

        @Test
        void scalesAndNegatesEveryEntry() {
            assertEquals(Matrix.of(row(2, 4, 6), row(8, 10, 12)), A.scale(2));
            assertEquals(Matrix.zero(2, 3), A.scale(-0.0));
            assertEquals(Matrix.of(row(-1, -2, -3), row(-4, -5, -6)), A.negate());
            assertEquals(Matrix.zero(2, 2), Matrix.zero(2, 2).negate());
        }

        @Test
        void scaleRejectsNonFiniteFactors() {
            assertThrows(IllegalArgumentException.class, () -> A.scale(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> A.scale(Double.NEGATIVE_INFINITY));
        }

        @Test
        void differentSizesThrow() {
            assertThrows(IllegalArgumentException.class, () -> A.add(A.transpose()));
            assertThrows(IllegalArgumentException.class, () -> A.subtract(Matrix.zero(2, 2)));
        }

        @Test
        void overflowThrows() {
            final Matrix big = Matrix.of(row(MAX, 1));
            assertThrows(ArithmeticException.class, () -> big.add(big));
            assertThrows(ArithmeticException.class, () -> big.subtract(big.negate()));
            assertThrows(ArithmeticException.class, () -> big.scale(2));
        }

        @Test
        void transpose() {
            assertEquals(Matrix.of(row(1, 4), row(2, 5), row(3, 6)), A.transpose());
            assertEquals(A, A.transpose().transpose());
            assertEquals(Matrix.of(row(1), row(2)), Matrix.of(row(1, 2)).transpose());
        }

        @Test
        void trace() {
            assertEquals(15.0, Matrix.of(row(1, 2, 3), row(4, 5, 6), row(7, 8, 9)).trace());
            assertEquals(4.0, Matrix.identity(4).trace());
            assertThrows(IllegalArgumentException.class, A::trace);
            assertThrows(ArithmeticException.class, () -> Matrix.diagonal(MAX, MAX).trace());
        }
    }

    @Nested
    class Products {

        @Test
        void matrixTimesMatrix() {
            final Matrix b = Matrix.of(row(7, 8), row(9, 10), row(11, 12));
            assertEquals(Matrix.of(row(58, 64), row(139, 154)), A.multiply(b));
            assertEquals(Matrix.of(row(39, 54, 69), row(49, 68, 87), row(59, 82, 105)), b.multiply(A));
        }

        @Test
        void identityChangesNothing() {
            assertEquals(A, Matrix.identity(2).multiply(A));
            assertEquals(A, A.multiply(Matrix.identity(3)));
        }

        @Test
        void productIsNotCommutative() {
            final Matrix p = Matrix.of(row(0, 1), row(0, 0));
            final Matrix q = Matrix.of(row(0, 0), row(1, 0));
            assertEquals(Matrix.of(row(1, 0), row(0, 0)), p.multiply(q));
            assertEquals(Matrix.of(row(0, 0), row(0, 1)), q.multiply(p));
        }

        @Test
        void transposeOfAProductIsTheProductOfTransposesReversed() {
            final Matrix b = Matrix.of(row(2, -1), row(0, 3), row(1, 1));
            assertEquals(A.multiply(b).transpose(), b.transpose().multiply(A.transpose()));
        }

        @Test
        void rowTimesColumnAndColumnTimesRow() {
            final Matrix rowMatrix = Matrix.of(row(1, 2, 3));
            assertEquals(Matrix.of(row(14)), rowMatrix.multiply(rowMatrix.transpose()));
            assertEquals(Matrix.of(row(1, 2, 3), row(2, 4, 6), row(3, 6, 9)), rowMatrix.transpose().multiply(rowMatrix));
        }

        @Test
        void sizesMustFit() {
            assertThrows(IllegalArgumentException.class, () -> A.multiply(A));
            assertThrows(IllegalArgumentException.class, () -> A.multiply(RealVector.of(1, 2)));
        }

        @Test
        void productEntryIsExactWhenPartialSumsOverflowButTheEntryDoesNot() {
            final Matrix p = Matrix.of(row(1e200, 1e200));
            final Matrix q = Matrix.of(row(1e200), row(-1e200));
            assertEquals(Matrix.of(row(0)), p.multiply(q));
        }

        @Test
        void productThatOverflowsThrows() {
            final Matrix big = Matrix.of(row(1e200, 1e200));
            assertThrows(ArithmeticException.class, () -> big.multiply(big.transpose()));
            assertThrows(ArithmeticException.class, () -> big.multiply(RealVector.of(1e200, 1e200)));
        }

        @Test
        void matrixTimesVector() {
            assertEquals(RealVector.of(14, 32), A.multiply(RealVector.of(1, 2, 3)));
            assertEquals(RealVector.of(0, 0), A.multiply(RealVector.zero(3)));
            assertEquals(RealVector.of(5, -7), Matrix.identity(2).multiply(RealVector.of(5, -7)));
        }

        @Test
        void matrixTimesVectorMatchesMatrixTimesColumnMatrix() {
            final RealVector v = RealVector.of(0.5, -2, 4);
            assertEquals(A.multiply(Matrix.ofColumns(v)).column(0), A.multiply(v));
        }
    }

    @Nested
    class Comparison {

        @Test
        void equalWithinATolerance() {
            final Matrix close = Matrix.of(row(1 + 1e-10, 2, 3), row(4, 5, 6 - 1e-10));
            assertTrue(A.equalsWithin(close, 1e-9));
            assertFalse(A.equalsWithin(close, 1e-11));
            assertTrue(A.equalsWithin(A, 0));
        }

        @Test
        void differentSizesAreNeverEqualWithinATolerance() {
            assertFalse(Matrix.zero(2, 3).equalsWithin(Matrix.zero(3, 2), 1));
            assertFalse(Matrix.zero(2, 3).equalsWithin(Matrix.zero(2, 2), 1));
        }

        @Test
        void hugeDifferencesAreNotEqualWithinAnyFiniteTolerance() {
            assertFalse(Matrix.of(row(MAX)).equalsWithin(Matrix.of(row(-MAX)), MAX));
        }

        @Test
        void toleranceMustBeZeroOrMore() {
            assertThrows(IllegalArgumentException.class, () -> A.equalsWithin(A, -1));
            assertThrows(IllegalArgumentException.class, () -> A.equalsWithin(A, Double.NaN));
        }

        @Test
        void exactEquality() {
            assertEquals(Matrix.of(row(1, 2), row(3, 4)), Matrix.of(row(1, 2), row(3, 4)));
            assertEquals(Matrix.of(row(1, 2), row(3, 4)).hashCode(), Matrix.of(row(1, 2), row(3, 4)).hashCode());
            assertNotEquals(Matrix.of(row(1, 2), row(3, 4)), Matrix.of(row(1, 2), row(3, 5)));
            assertNotEquals(Matrix.of(row(1, 2, 3, 4)), Matrix.of(row(1, 2), row(3, 4)));
            assertNotEquals(Matrix.of(row(1, 2), row(3, 4)), Matrix.of(row(1, 2, 3, 4)));
            assertNotEquals(Matrix.of(row(1, 2, 3, 4)).hashCode(), Matrix.of(row(1, 2), row(3, 4)).hashCode());
        }

        @Test
        void aMatrixIsNotEqualToOtherTypes() {
            assertNotEquals(Matrix.of(row(1, 2)), RealVector.of(1, 2));
            assertNotEquals(Matrix.of(row(1, 2)), null);
        }

        @Test
        void text() {
            assertEquals("[[1.0, 2.0, 3.0], [4.0, 5.0, 6.0]]", A.toString());
            assertEquals("[[0.0]]", Matrix.of(row(-0.0)).toString());
        }
    }

    @Nested
    @Timeout(10)
    class LargeMatrices {

        private static final int SIZE = 600;

        private Matrix filled(final int seed) {
            final double[][] entries = new double[SIZE][SIZE];
            for (int i = 0; i < SIZE; i++) {
                for (int j = 0; j < SIZE; j++) {
                    entries[i][j] = (i * 31 + j * 17 + seed) % 11 - 5;
                }
            }
            return Matrix.of(entries);
        }

        @Test
        void multiplyingSixHundredBySixHundredMatrices() {
            final Matrix p = filled(1);
            final Matrix q = filled(2);
            final Matrix product = p.multiply(q);
            assertEquals(SIZE, product.rows());
            assertEquals(SIZE, product.columns());
            assertEquals(p.row(7).dot(q.column(13)), product.get(7, 13));
            assertEquals(p.row(599).dot(q.column(0)), product.get(599, 0));
            assertEquals(product.transpose(), q.transpose().multiply(p.transpose()));
            assertEquals(p, p.multiply(Matrix.identity(SIZE)));
        }

        @Test
        void arithmeticAndTransposeOnSixHundredBySixHundredMatrices() {
            final Matrix p = filled(3);
            assertEquals(Matrix.zero(SIZE, SIZE), p.add(p.negate()));
            assertEquals(p.scale(2), p.add(p));
            assertEquals(p, p.transpose().transpose());
            assertEquals(RealVector.of(p.multiply(Matrix.ofColumns(RealVector.unit(SIZE, 5))).column(0).toArray()),
                    p.multiply(RealVector.unit(SIZE, 5)));
        }

        @Test
        void tallMatrixTimesWideMatrix() {
            final double[][] tall = new double[100_000][3];
            for (int i = 0; i < tall.length; i++) {
                tall[i] = new double[] {i % 7, 1, -(i % 3)};
            }
            final Matrix t = Matrix.of(tall);
            final Matrix gram = t.transpose().multiply(t);
            assertEquals(3, gram.rows());
            assertEquals(gram, gram.transpose());
            assertEquals(100_000.0, gram.get(1, 1));
        }
    }
}
