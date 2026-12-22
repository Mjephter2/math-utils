package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiagonalizationTests {

    private static double[] row(final double... entries) {
        return entries;
    }

    private static Diagonalization diagonalize(final double[]... rows) {
        return Matrix.of(rows).diagonalization().orElseThrow();
    }

    /** Checks that P · D · P⁻¹ gives A back, up to a tolerance relative to the largest entry of A. */
    private static void assertProductIs(final Matrix a, final Diagonalization result, final double tolerance) {
        final int n = a.rows();
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                double re = 0;
                double im = 0;
                for (int k = 0; k < n; k++) {
                    final ComplexNumber left = result.p().get(i).get(k);
                    final ComplexNumber middle = result.eigenvalues().get(k);
                    final ComplexNumber right = result.inverse().get(k).get(j);
                    final double x = left.real() * middle.real() - left.imaginary() * middle.imaginary();
                    final double y = left.real() * middle.imaginary() + left.imaginary() * middle.real();
                    re += x * right.real() - y * right.imaginary();
                    im += x * right.imaginary() + y * right.real();
                }
                assertEquals(0, Math.hypot(re - a.get(i, j), im) / NumericEigenvalues.largestEntry(a), tolerance);
            }
        }
    }

    private static Matrix random(final int size, final long seed) {
        final Random random = new Random(seed);
        final double[][] rows = new double[size][size];
        for (final double[] row : rows) {
            for (int j = 0; j < size; j++) {
                row[j] = random.nextInt(19) - 9;
            }
        }
        return Matrix.of(rows);
    }

    /** Two copies of the matrix whose eigenvalues are the roots of λ³ = λ + 1, with the entry c linking them. */
    private static Matrix twice(final double c) {
        return Matrix.of(row(0, 1, 0, c, 0, 0), row(0, 0, 1, 0, c, 0), row(1, 1, 0, 0, 0, c),
                row(0, 0, 0, 0, 1, 0), row(0, 0, 0, 0, 0, 1), row(0, 0, 0, 1, 1, 0));
    }

    @Nested
    class Exact {

        @Test
        void theThreeMatricesHaveFractions() {
            final Diagonalization result = diagonalize(row(3, 1), row(2, 2));
            assertEquals("[1, 4]", result.eigenvalues().toString());
            assertEquals("[[-1, 1], [2, 1]]", result.p().toString());
            assertEquals("[[-1/3, 1/3], [2/3, 1/3]]", result.inverse().toString());
        }

        @Test
        void rootsAndComplexNumbersStayExact() {
            final Diagonalization root = diagonalize(row(1, 2), row(1, 1));
            assertEquals("[[-\u221A2, \u221A2], [1, 1]]", root.p().toString());
            assertEquals("[[-\u221A2/4, 1/2], [\u221A2/4, 1/2]]", root.inverse().toString());
            final Diagonalization complex = diagonalize(row(0, -1), row(1, 0));
            assertEquals("[-i, i]", complex.eigenvalues().toString());
            assertEquals("[[-i, i], [1, 1]]", complex.p().toString());
            assertTrue(complex.inverse().stream().flatMap(List::stream).allMatch(ComplexNumber::isExact));
            assertProductIs(Matrix.of(row(0, -1), row(1, 0)), complex, 0);
        }

        @Test
        void aRepeatedEigenvalueIsOnTheDiagonalAsOftenAsItRepeats() {
            final Matrix a = Matrix.of(row(2, 1, 1), row(1, 2, 1), row(1, 1, 2));
            final Diagonalization result = a.diagonalization().orElseThrow();
            assertEquals("[1, 1, 4]", result.eigenvalues().toString());
            assertProductIs(a, result, 1e-15);
        }

        @Test
        void aOneByOneMatrixIsItsOwnDiagonal() {
            assertEquals("Diagonalization[eigenvalues=[7], p=[[1]], inverse=[[1]]]", diagonalize(row(7)).toString());
        }

        @Test
        void anEigenvalueWithTooFewEigenvectorsLeavesNoDiagonalization() {
            assertEquals(Optional.empty(), Matrix.of(row(3, 1), row(0, 3)).diagonalization());
            // 1 and 2 have the eigenvectors they need, but 5 has one instead of two
            assertEquals(Optional.empty(), Matrix.of(row(1, 0, 0, 0), row(0, 2, 0, 0), row(0, 0, 5, 1),
                    row(0, 0, 0, 5)).diagonalization());
        }

        @Test
        @Timeout(20)
        void aMatrixOfTheLargestExactSizeIsDiagonalizedExactly() {
            final double[][] rows = new double[Eigenvalues.LARGEST_EXACT_SIZE][Eigenvalues.LARGEST_EXACT_SIZE];
            for (final double[] row : rows) {
                Arrays.fill(row, 1);
            }
            final Diagonalization result = diagonalize(rows);
            assertTrue(result.inverse().stream().flatMap(List::stream).allMatch(ComplexNumber::isExact));
            assertProductIs(Matrix.of(rows), result, 1e-14);
        }
    }

    @Nested
    class Approximate {

        @Test
        void eigenvaluesWithDifferentRootsHaveADecimalInverse() {
            // the eigenvalues are ±√2 and ±√3: P is exact, but its inverse would mix the two roots
            final Matrix a = Matrix.of(row(0, 2, 0, 0), row(1, 0, 0, 0), row(0, 0, 0, 3), row(0, 0, 1, 0));
            final Diagonalization result = a.diagonalization().orElseThrow();
            assertTrue(result.p().stream().flatMap(List::stream).allMatch(ComplexNumber::isExact));
            assertProductIs(a, result, 1e-15);
        }

        @Test
        void randomMatricesAreTheProductOfTheThree() {
            for (int n = 2; n <= 12; n++) {
                final Matrix a = random(n, n);
                assertProductIs(a, a.diagonalization().orElseThrow(), 1e-12);
            }
        }

        @Test
        void aRepeatedDecimalEigenvalueIsCheckedForEnoughEigenvectors() {
            final Diagonalization result = twice(0).diagonalization().orElseThrow();
            assertEquals(3, result.eigenvalues().stream().distinct().count());
            assertProductIs(twice(0), result, 1e-14);
            assertEquals(Optional.empty(), twice(1).diagonalization());
        }

        @Test
        @Timeout(20)
        void aLargeMatrixIsDiagonalizedQuickly() {
            final Matrix a = random(80, 6);
            assertProductIs(a, a.diagonalization().orElseThrow(), 1e-10);
        }
    }

    @Nested
    class Steps {

        private static List<String> rules(final List<Step> steps) {
            return steps.stream().map(Step::rule).toList();
        }

        @Test
        void theStepsBuildPAndDThenInvertP() {
            final Matrix a = Matrix.of(row(3, 1), row(2, 2));
            final Solution<Optional<Diagonalization>> solution = a.diagonalizationWithSteps();
            assertEquals(a.diagonalization(), solution.result());
            final List<Step> steps = solution.steps();
            assertEquals(List.of("diagonalization.eigenvectors", "diagonalization.matrices", "diagonalization.inverse",
                    "diagonalization.done"), rules(steps));
            assertEquals("\\lambda = 1: \\quad \\begin{bmatrix} -1 \\\\ 2 \\end{bmatrix}, \\qquad "
                    + "\\lambda = 4: \\quad \\begin{bmatrix} 1 \\\\ 1 \\end{bmatrix}", steps.get(0).latex());
            assertEquals(a.eigenspacesWithSteps().steps(), steps.get(0).substeps());
            final String p = "\\begin{bmatrix} -1 & 1 \\\\ 2 & 1 \\end{bmatrix}";
            final String d = "\\begin{bmatrix} 1 & 0 \\\\ 0 & 4 \\end{bmatrix}";
            final String inverse = "\\begin{bmatrix} -\\frac{1}{3} & \\frac{1}{3} \\\\ \\frac{2}{3} & \\frac{1}{3} \\end{bmatrix}";
            assertEquals("P = " + p + ", \\quad D = " + d, steps.get(1).latex());
            assertEquals(Map.of("size", "2"), steps.get(1).values());
            assertEquals("P^{-1} = " + inverse, steps.get(2).latex());
            assertEquals("A = P D P^{-1} = " + p + " " + d + " " + inverse, steps.get(3).latex());
        }

        @Test
        void theInverseIsFoundWithTheIdentityMatrixBesideP() {
            final Step inverse = Matrix.of(row(3, 1), row(2, 2)).diagonalizationWithSteps().steps().get(2);
            assertEquals(List.of("diagonalization.beside", "rref.pivot", "rref.pivot"), rules(inverse.substeps()));
            assertEquals("\\begin{bmatrix} -1 & 1 & 1 & 0 \\\\ 2 & 1 & 0 & 1 \\end{bmatrix}",
                    inverse.substeps().get(0).latex());
            assertEquals("\\begin{bmatrix} 1 & 0 & -\\frac{1}{3} & \\frac{1}{3} \\\\ 0 & 1 & \\frac{2}{3} & \\frac{1}{3} "
                    + "\\end{bmatrix}", inverse.substeps().get(2).latex());
        }

        @Test
        void theEigenvalueWithTooFewEigenvectorsIsNamed() {
            final Solution<Optional<Diagonalization>> solution =
                    Matrix.of(row(3, 1), row(0, 3)).diagonalizationWithSteps();
            assertEquals(Optional.empty(), solution.result());
            assertEquals(List.of("diagonalization.eigenvectors", "diagonalization.tooFew"), rules(solution.steps()));
            assertEquals(Map.of("eigenvalue", "3", "multiplicity", "2", "count", "1"),
                    solution.steps().get(1).values());
        }

        @Test
        void aDecimalInverseHasNoSubsteps() {
            final Step inverse = Matrix.of(row(0, 1, 0), row(0, 0, 1), row(1, 1, 0)).diagonalizationWithSteps()
                    .steps().get(2);
            assertEquals("diagonalization.numericInverse", inverse.rule());
            assertEquals(List.of(), inverse.substeps());
        }
    }

    @Nested
    class Limits {

        @Test
        void aMatrixThatIsNotSquareHasNone() {
            assertThrows(IllegalArgumentException.class, Matrix.zero(2, 3)::diagonalization);
            assertThrows(IllegalArgumentException.class, Matrix.zero(2, 3)::diagonalizationWithSteps);
        }

        @Test
        void aDiagonalizationChecksItsParts() {
            final List<ComplexNumber> one = List.of(ComplexNumber.ONE);
            final List<List<ComplexNumber>> p = List.of(one);
            assertThrows(IllegalArgumentException.class, () -> new Diagonalization(null, p, p));
            assertThrows(IllegalArgumentException.class, () -> new Diagonalization(one, null, p));
            assertThrows(IllegalArgumentException.class, () -> new Diagonalization(one, p, null));
            assertThrows(IllegalArgumentException.class, () -> new Diagonalization(one, List.of(), p));
            assertThrows(IllegalArgumentException.class, () -> new Diagonalization(one, p, List.of(List.of())));
        }

        @Test
        void aDiagonalizationKeepsItsOwnCopies() {
            final List<ComplexNumber> values = new ArrayList<>(List.of(ComplexNumber.ONE));
            final Diagonalization result = new Diagonalization(values, List.of(values), List.of(values));
            values.clear();
            assertFalse(result.eigenvalues().isEmpty());
            assertEquals("[[1]]", result.p().toString());
            assertEquals("[[1]]", result.inverse().toString());
        }
    }
}
