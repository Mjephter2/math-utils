package io.github.mjephter2.mathutils.linalg;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InverseAndSolveTests {

    private static double[] row(final double... entries) {
        return entries;
    }

    /** [[2, 1, -1], [-3, -1, 2], [-2, 1, 2]], whose system with b = (8, -11, -3) has x = (2, 3, -1). */
    private static final Matrix A = Matrix.of(row(2, 1, -1), row(-3, -1, 2), row(-2, 1, 2));

    @Nested
    class Solving {

        @Test
        void solvesASystemWithAUniqueSolution() {
            final Vector x = A.solve(Vector.of(8, -11, -3));
            assertTrue(x.equalsWithin(Vector.of(2, 3, -1), 1e-14));
        }

        @Test
        void solutionSatisfiesTheSystem() {
            final Matrix m = Matrix.of(row(4, -2, 1, 0), row(3, 6, -4, 2), row(2, 1, 8, -5), row(0, 1, 1, 3));
            final Vector b = Vector.of(1, -2, 3, 4);
            assertTrue(m.multiply(m.solve(b)).equalsWithin(b, 1e-13));
        }

        @Test
        void solvesSystemsThatNeedRowSwaps() {
            final Matrix swap = Matrix.of(row(0, 1), row(1, 0));
            assertEquals(Vector.of(7, 5), swap.solve(Vector.of(5, 7)));
            final Matrix m = Matrix.of(row(0, 2, 1), row(0, 1, 3), row(5, 0, 0));
            assertTrue(m.solve(Vector.of(4, 7, 10)).equalsWithin(Vector.of(2, 1, 2), 1e-15));
        }

        @Test
        void oneByOneSystem() {
            assertEquals(Vector.of(-2.5), Matrix.of(row(4)).solve(Vector.of(-10)));
        }

        @Test
        void zeroRightHandSideHasTheZeroSolution() {
            final Vector x = A.solve(Vector.zero(3));
            assertEquals(Vector.zero(3), x);
            assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(x.get(0)));
        }

        @Test
        void identityGivesBackTheRightHandSide() {
            assertEquals(Vector.of(1, -2, 3), Matrix.identity(3).solve(Vector.of(1, -2, 3)));
        }

        @Test
        void solvesForSeveralRightHandSidesAtOnce() {
            final Matrix b = Matrix.ofColumns(Vector.of(8, -11, -3), Vector.of(1, 0, 0));
            final Matrix x = A.lu().solve(b);
            assertTrue(x.column(0).equalsWithin(Vector.of(2, 3, -1), 1e-14));
            assertTrue(A.multiply(x).equalsWithin(b, 1e-14));
        }

        @Test
        void reusesOneDecompositionForManyRightHandSides() {
            final LUDecomposition lu = A.lu();
            for (int k = 0; k < 3; k++) {
                final Vector e = Vector.unit(3, k);
                assertTrue(A.multiply(lu.solve(e)).equalsWithin(e, 1e-14));
            }
        }

        @Test
        void rightHandSideMustFit() {
            assertThrows(IllegalArgumentException.class, () -> A.solve(Vector.of(1, 2)));
            assertThrows(IllegalArgumentException.class, () -> A.lu().solve(Matrix.zero(2, 1)));
            assertThrows(IllegalArgumentException.class, () -> Matrix.zero(2, 3).solve(Vector.of(1, 2)));
        }

        @Test
        void singularSystemsThrow() {
            final Matrix singular = Matrix.of(row(1, 2), row(2, 4));
            assertThrows(ArithmeticException.class, () -> singular.solve(Vector.of(3, 6)));
            assertThrows(ArithmeticException.class, () -> singular.solve(Vector.of(3, 7)));
            assertThrows(ArithmeticException.class, () -> singular.lu().solve(Matrix.identity(2)));
            assertThrows(ArithmeticException.class, () -> Matrix.of(row(1, 2, 3), row(4, 5, 6), row(7, 8, 9))
                    .solve(Vector.of(1, 1, 1)));
        }

        @Test
        void nearlySingularButInvertibleSystemsAreSolved() {
            final Matrix m = Matrix.of(row(1, 1), row(1, 1 + 1e-10));
            final Vector x = m.solve(Vector.of(2, 2 + 1e-10));
            assertTrue(x.equalsWithin(Vector.of(1, 1), 1e-5));
        }

        @Test
        void solutionThatOverflowsThrows() {
            final Matrix tiny = Matrix.diagonal(1e-10, 1);
            assertThrows(ArithmeticException.class, () -> tiny.solve(Vector.of(1e300, 1)));
            assertThrows(ArithmeticException.class, () -> tiny.lu().solve(Matrix.of(row(1e300), row(1))));
        }

        @Test
        void tinyEntriesAreSolved() {
            final Vector x = Matrix.diagonal(1e-300, 2e-300).solve(Vector.of(1, 1));
            assertEquals(1e300, x.get(0), 1e285);
            assertEquals(5e299, x.get(1), 1e285);
        }

        @Test
        void pivotsTinyNextToTheLargestEntryCountAsZero() {
            assertThrows(ArithmeticException.class, () -> Matrix.diagonal(1e-20, 1).solve(Vector.of(1, 1)));
        }
    }

    @Nested
    class Inverse {

        @Test
        void inverseOfATwoByTwoMatrix() {
            final Matrix inverse = Matrix.of(row(4, 7), row(2, 6)).inverse();
            assertTrue(inverse.equalsWithin(Matrix.of(row(0.6, -0.7), row(-0.2, 0.4)), 1e-15));
        }

        @Test
        void inverseOfAThreeByThreeMatrix() {
            final Matrix inverse = A.inverse();
            assertTrue(inverse.equalsWithin(Matrix.of(row(4, 3, -1), row(-2, -2, 1), row(5, 4, -1)), 1e-14));
            assertTrue(A.multiply(inverse).equalsWithin(Matrix.identity(3), 1e-14));
            assertTrue(inverse.multiply(A).equalsWithin(Matrix.identity(3), 1e-14));
        }

        @Test
        void inverseOfSimpleMatrices() {
            assertEquals(Matrix.identity(4), Matrix.identity(4).inverse());
            assertEquals(Matrix.diagonal(0.5, -0.25, 2), Matrix.diagonal(2, -4, 0.5).inverse());
            assertEquals(Matrix.of(row(0, 1), row(1, 0)), Matrix.of(row(0, 1), row(1, 0)).inverse());
            assertEquals(Matrix.of(row(0.2)), Matrix.of(row(5)).inverse());
        }

        @Test
        void inverseOfTheInverseIsTheMatrix() {
            assertTrue(A.inverse().inverse().equalsWithin(A, 1e-13));
        }

        @Test
        void inverseOfAProductIsTheProductOfInversesReversed() {
            final Matrix b = Matrix.of(row(1, 0, 5), row(-2, 1, 1), row(3, 3, 0));
            assertTrue(A.multiply(b).inverse().equalsWithin(b.inverse().multiply(A.inverse()), 1e-13));
        }

        @Test
        void determinantOfTheInverseIsTheReciprocal() {
            assertEquals(1 / A.determinant(), A.inverse().determinant(), 1e-13);
        }

        @Test
        void singularMatricesHaveNoInverse() {
            assertThrows(ArithmeticException.class, () -> Matrix.of(row(1, 2), row(2, 4)).inverse());
            assertThrows(ArithmeticException.class, () -> Matrix.zero(3, 3).inverse());
            assertThrows(ArithmeticException.class, () -> Matrix.of(row(1, 2, 3), row(4, 5, 6), row(7, 8, 9)).inverse());
        }

        @Test
        void needsASquareMatrix() {
            assertThrows(IllegalArgumentException.class, () -> Matrix.zero(2, 3).inverse());
        }

        @Test
        void inverseThatOverflowsThrows() {
            assertThrows(ArithmeticException.class, () -> Matrix.diagonal(1e-310, 1).inverse());
        }
    }

    @Nested
    @Timeout(10)
    class LargeSystems {

        private Matrix diagonallyDominant(final int size) {
            final double[][] entries = new double[size][size];
            for (int i = 0; i < size; i++) {
                for (int j = 0; j < size; j++) {
                    entries[i][j] = Math.cos(i * 1.1 + j * 0.3) + (i == j ? size : 0);
                }
            }
            return Matrix.of(entries);
        }

        @Test
        void solvesAThousandByThousandSystem() {
            final int size = 1000;
            final Matrix m = diagonallyDominant(size);
            final double[] expected = new double[size];
            for (int i = 0; i < size; i++) {
                expected[i] = i % 5 - 2;
            }
            final Vector x = Vector.of(expected);
            final Vector b = m.multiply(x);
            assertTrue(m.solve(b).equalsWithin(x, 1e-10));
        }

        @Test
        void invertsAFourHundredByFourHundredMatrix() {
            final Matrix m = diagonallyDominant(400);
            assertTrue(m.multiply(m.inverse()).equalsWithin(Matrix.identity(400), 1e-12));
        }
    }
}
