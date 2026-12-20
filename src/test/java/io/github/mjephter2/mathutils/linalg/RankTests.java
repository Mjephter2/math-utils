package io.github.mjephter2.mathutils.linalg;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RankTests {

    private static double[] row(final double... entries) {
        return entries;
    }

    @Nested
    class ReducedRowEchelonForm {

        @Test
        void invertibleMatrixReducesToTheIdentity() {
            final Matrix a = Matrix.of(row(2, 1, -1), row(-3, -1, 2), row(-2, 1, 2));
            assertTrue(a.reducedRowEchelonForm().equalsWithin(Matrix.identity(3), 1e-15));
        }

        @Test
        void augmentedMatrixGivesTheSolutionInTheLastColumn() {
            final Matrix augmented = Matrix.of(row(2, 1, -1, 8), row(-3, -1, 2, -11), row(-2, 1, 2, -3));
            final Matrix expected = Matrix.of(row(1, 0, 0, 2), row(0, 1, 0, 3), row(0, 0, 1, -1));
            assertTrue(augmented.reducedRowEchelonForm().equalsWithin(expected, 1e-14));
        }

        @Test
        void dependentRowsBecomeZeroRowsAtTheBottom() {
            final Matrix a = Matrix.of(row(1, 2, 3), row(4, 5, 6), row(7, 8, 9));
            final Matrix expected = Matrix.of(row(1, 0, -1), row(0, 1, 2), row(0, 0, 0));
            final Matrix rref = a.reducedRowEchelonForm();
            assertTrue(rref.equalsWithin(expected, 1e-14));
            assertEquals(Matrix.zero(1, 3), Matrix.ofRows(rref.row(2)));
        }

        @Test
        void columnsWithoutAPivotAreSkipped() {
            final Matrix a = Matrix.of(row(0, 2, 4, 2), row(0, 1, 2, 3));
            final Matrix expected = Matrix.of(row(0, 1, 2, 0), row(0, 0, 0, 1));
            assertTrue(a.reducedRowEchelonForm().equalsWithin(expected, 1e-15));
        }

        @Test
        void wideAndTallMatrices() {
            final Matrix wide = Matrix.of(row(1, 2, 3, 4), row(2, 4, 7, 9));
            assertTrue(wide.reducedRowEchelonForm().equalsWithin(Matrix.of(row(1, 2, 0, 1), row(0, 0, 1, 1)), 1e-14));
            final Matrix tall = Matrix.of(row(1, 2), row(3, 4), row(5, 6));
            assertTrue(tall.reducedRowEchelonForm().equalsWithin(Matrix.of(row(1, 0), row(0, 1), row(0, 0)), 1e-14));
        }

        @Test
        void zeroMatrixStaysZero() {
            assertEquals(Matrix.zero(2, 3), Matrix.zero(2, 3).reducedRowEchelonForm());
        }

        @Test
        void reducingTwiceChangesNothing() {
            final Matrix rref = Matrix.of(row(3, 6, -9, 1), row(1, 2, 0, 5)).reducedRowEchelonForm();
            assertTrue(rref.reducedRowEchelonForm().equalsWithin(rref, 1e-15));
        }

        @Test
        void hugeAndTinyEntriesReduceLikeOrdinaryOnes() {
            final Matrix ordinary = Matrix.of(row(1, 2), row(2, 4));
            final Matrix expected = Matrix.of(row(1, 2), row(0, 0));
            assertEquals(expected, ordinary.scale(Double.MAX_VALUE / 4).reducedRowEchelonForm());
            assertEquals(expected, ordinary.scale(Double.MIN_NORMAL).reducedRowEchelonForm());
        }

        @Test
        void hasNoNegativeZeros() {
            final Matrix rref = Matrix.of(row(1, -1), row(-1, 1)).reducedRowEchelonForm();
            assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(rref.get(1, 0)));
            assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(rref.get(1, 1)));
        }
    }

    @Nested
    class Rank {

        @Test
        void fullRank() {
            assertEquals(3, Matrix.identity(3).rank());
            assertEquals(2, Matrix.of(row(1, 2), row(3, 4)).rank());
            assertEquals(1, Matrix.of(row(5)).rank());
        }

        @Test
        void rankDeficient() {
            assertEquals(1, Matrix.of(row(1, 2), row(2, 4)).rank());
            assertEquals(2, Matrix.of(row(1, 2, 3), row(4, 5, 6), row(7, 8, 9)).rank());
            assertEquals(1, Matrix.of(row(1, 1, 1), row(1, 1, 1), row(1, 1, 1)).rank());
        }

        @Test
        void tinyMatrixWithZeroEntriesKeepsThem() {
            // the largest entry is far below 1, so the reduction scales every entry up by a large power of two
            final Matrix tiny = Matrix.of(new double[][] {{1e-200, 0.0}, {0.0, 0.0}});
            assertEquals(1, tiny.rank());
            assertEquals(Matrix.of(new double[][] {{1.0, 0.0}, {0.0, 0.0}}), tiny.reducedRowEchelonForm());
        }

        @Test
        void zeroMatrixHasRankZero() {
            assertEquals(0, Matrix.zero(3, 4).rank());
            assertEquals(0, Matrix.zero(1, 1).rank());
        }

        @Test
        void rankIsAtMostTheSmallerSize() {
            assertEquals(2, Matrix.of(row(1, 0, 3, 4), row(0, 1, 5, 6)).rank());
            assertEquals(2, Matrix.of(row(1, 0), row(0, 1), row(1, 1), row(2, 3)).rank());
            assertEquals(1, Matrix.of(row(0, 0, 7)).rank());
        }

        @Test
        void rankOfTheTransposeIsTheSame() {
            final Matrix a = Matrix.of(row(1, 2, 3, 4), row(2, 4, 6, 8), row(0, 1, 0, 1));
            assertEquals(2, a.rank());
            assertEquals(2, a.transpose().rank());
        }

        @Test
        void roundingNoiseDoesNotCountAsRank() {
            final Matrix a = Matrix.of(row(0.1, 0.2, 0.3), row(0.4, 0.5, 0.6), row(0.5, 0.7, 0.9));
            assertEquals(2, a.rank());
        }

        @Test
        void smallButRealDifferencesCount() {
            assertEquals(2, Matrix.of(row(1, 1), row(1, 1 + 1e-10)).rank());
        }

        @Test
        void entriesTinyNextToTheLargestCountAsZero() {
            assertEquals(1, Matrix.diagonal(1, 1e-20).rank());
        }

        @Test
        void rankOfHugeAndTinyMatrices() {
            assertEquals(2, Matrix.of(row(Double.MAX_VALUE, Double.MAX_VALUE), row(Double.MAX_VALUE, -Double.MAX_VALUE)).rank());
            assertEquals(2, Matrix.diagonal(Double.MIN_VALUE, Double.MIN_VALUE).rank());
        }

        @Test
        void rankMatchesInvertibility() {
            final Matrix invertible = Matrix.of(row(4, 7), row(2, 6));
            assertEquals(2, invertible.rank());
            assertEquals(2, invertible.inverse().rank());
        }
    }

    @Nested
    @Timeout(10)
    class LargeMatrices {

        @Test
        void rankOfAFiveHundredByFiveHundredMatrixBuiltFromFewColumns() {
            final int size = 500;
            final int independent = 37;
            final double[][] entries = new double[size][size];
            for (int i = 0; i < size; i++) {
                for (int j = 0; j < size; j++) {
                    entries[i][j] = Math.sin((i + 1) * (j % independent + 1) * 0.37);
                }
            }
            assertEquals(independent, Matrix.of(entries).rank());
        }

        @Test
        void rankOfAFullRankEightHundredByEightHundredMatrix() {
            final int size = 800;
            final double[][] entries = new double[size][size];
            for (int i = 0; i < size; i++) {
                for (int j = 0; j < size; j++) {
                    entries[i][j] = Math.cos(i * 0.9 + j * 0.4) + (i == j ? size : 0);
                }
            }
            final Matrix a = Matrix.of(entries);
            assertEquals(size, a.rank());
            assertTrue(a.reducedRowEchelonForm().equalsWithin(Matrix.identity(size), 1e-12));
        }

        @Test
        void rankOfAWideMatrix() {
            final double[][] entries = new double[3][200_000];
            for (int j = 0; j < 200_000; j++) {
                entries[0][j] = j % 3;
                entries[1][j] = 2 * (j % 3);
                entries[2][j] = j % 5;
            }
            assertEquals(2, Matrix.of(entries).rank());
        }
    }
}
