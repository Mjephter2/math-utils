package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.core.ComplexNumber;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EigenspacesTests {

    private static double[] row(final double... entries) {
        return entries;
    }

    /** The eigenvalues with their bases as text, such as "1: [[-1, 1]]". */
    private static List<String> spaces(final double[]... rows) {
        return Matrix.of(rows).eigenspaces().stream().map(space -> space.eigenvalue() + ": " + space.basis()).toList();
    }

    /** Checks that A · v = λv for every eigenvector, up to a tolerance relative to the size of A and v. */
    private static void assertEigenvectors(final Matrix a, final List<Eigenspace> spaces, final double tolerance) {
        final int n = a.rows();
        final double scale = NumericEigenvalues.largestEntry(a);
        for (final Eigenspace space : spaces) {
            final double l = space.eigenvalue().real();
            final double m = space.eigenvalue().imaginary();
            for (final List<ComplexNumber> v : space.basis()) {
                assertEquals(n, v.size());
                final double size = v.stream().mapToDouble(ComplexNumber::modulus).max().orElseThrow();
                assertTrue(size > 0);
                for (int i = 0; i < n; i++) {
                    double re = m * v.get(i).imaginary() - l * v.get(i).real();
                    double im = -m * v.get(i).real() - l * v.get(i).imaginary();
                    for (int j = 0; j < n; j++) {
                        re += a.get(i, j) * v.get(j).real();
                        im += a.get(i, j) * v.get(j).imaginary();
                    }
                    assertEquals(0, Math.hypot(re, im) / size / scale, tolerance);
                }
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

    @Nested
    class Exact {

        @Test
        void eigenvectorsAreWholeNumbersWhereTheyCanBe() {
            assertEquals(List.of("1: [[-1, 1]]", "3: [[1, 1]]"), spaces(row(2, 1), row(1, 2)));
            // row reduction gives (-1/2, 1) for the eigenvalue 1
            assertEquals(List.of("1: [[-1, 2]]", "4: [[1, 1]]"), spaces(row(3, 1), row(2, 2)));
        }

        @Test
        void aOneByOneMatrixHasTheEigenvectorOne() {
            assertEquals(List.of("7: [[1]]"), spaces(row(7)));
        }

        @Test
        void squareRootsStayRoots() {
            assertEquals(List.of("1 - \u221A2: [[-\u221A2, 1]]", "1 + \u221A2: [[\u221A2, 1]]"), spaces(row(1, 2), row(1, 1)));
        }

        @Test
        void complexEigenvaluesHaveComplexEigenvectors() {
            assertEquals(List.of("-i: [[-i, 1]]", "i: [[i, 1]]"), spaces(row(0, -1), row(1, 0)));
            // the parts 1/2 and √3/2 have different forms, and their combinations stay exact
            final List<Eigenspace> cycle = Matrix.of(row(0, 1, 0), row(0, 0, 1), row(1, 0, 0)).eigenspaces();
            assertTrue(cycle.stream().allMatch(space -> space.basis().get(0).stream().allMatch(ComplexNumber::isExact)));
            assertEigenvectors(Matrix.of(row(0, 1, 0), row(0, 0, 1), row(1, 0, 0)), cycle, 1e-15);
        }

        @Test
        void aRepeatedEigenvalueCanHaveSeveralEigenvectors() {
            assertEquals(List.of("1: [[-1, 1, 0], [-1, 0, 1]]", "4: [[1, 1, 1]]"),
                    spaces(row(2, 1, 1), row(1, 2, 1), row(1, 1, 2)));
            assertEquals(List.of("0: [[1, 0], [0, 1]]"), spaces(row(0, 0), row(0, 0)));
        }

        @Test
        void aRepeatedEigenvalueCanHaveTooFewEigenvectors() {
            final Eigenspace space = Matrix.of(row(3, 1), row(0, 3)).eigenspaces().get(0);
            assertEquals(2, space.multiplicity());
            assertEquals(1, space.dimension());
            assertEquals("[[1, 0]]", space.basis().toString());
        }

        @Test
        @Timeout(20)
        void aMatrixOfTheLargestExactSizeHasExactEigenvectors() {
            final double[][] rows = new double[Eigenvalues.LARGEST_EXACT_SIZE][Eigenvalues.LARGEST_EXACT_SIZE];
            for (final double[] row : rows) {
                Arrays.fill(row, 1);
            }
            final List<Eigenspace> spaces = Matrix.of(rows).eigenspaces();
            assertEquals(List.of(24, 1), spaces.stream().map(Eigenspace::dimension).toList());
            assertEigenvectors(Matrix.of(rows), spaces, 0);
        }
    }

    @Nested
    class Approximate {

        @Test
        void eigenvectorsHaveLengthOneAndAPositiveLargestEntry() {
            // the eigenvalues are the roots of λ³ = λ + 1
            final Matrix a = Matrix.of(row(0, 1, 0), row(0, 0, 1), row(1, 1, 0));
            final List<Eigenspace> spaces = a.eigenspaces();
            assertEquals(3, spaces.size());
            assertEigenvectors(a, spaces, 1e-15);
            for (final Eigenspace space : spaces) {
                final List<ComplexNumber> v = space.basis().get(0);
                assertEquals(1, v.stream().mapToDouble(z -> z.modulus() * z.modulus()).sum(), 1e-15);
                final ComplexNumber largest = v.stream()
                        .max(Comparator.comparingDouble(ComplexNumber::modulus)).orElseThrow();
                assertTrue(largest.isReal() && largest.real() > 0);
            }
            assertTrue(spaces.get(2).basis().get(0).stream().allMatch(ComplexNumber::isReal));
        }

        @Test
        void eigenvaluesWithRootsOfDifferentKindsUseDoubles() {
            // the cube root of 2 cannot be combined exactly with √3, and √2 cannot with i√3
            final Matrix cubeRoot = Matrix.of(row(0, 0, 2), row(1, 0, 0), row(0, 1, 0));
            assertTrue(cubeRoot.eigenvalues().keySet().stream().allMatch(ComplexNumber::isExact));
            assertEigenvectors(cubeRoot, cubeRoot.eigenspaces(), 1e-15);
            final Matrix sixth = Matrix.of(row(0, 0, 0, -4), row(1, 0, 0, 0), row(0, 1, 0, 2), row(0, 0, 1, 0));
            assertTrue(sixth.eigenvalues().keySet().stream().allMatch(ComplexNumber::isExact));
            assertEigenvectors(sixth, sixth.eigenspaces(), 1e-15);
            assertFalse(sixth.eigenspaces().get(0).basis().get(0).stream().allMatch(ComplexNumber::isExact));
        }

        @Test
        void randomMatricesHaveOneEigenvectorForEachEigenvalue() {
            for (int n = 2; n <= 12; n++) {
                final Matrix a = random(n, n);
                final List<Eigenspace> spaces = a.eigenspaces();
                assertEquals(new ArrayList<>(a.eigenvalues().keySet()), spaces.stream().map(Eigenspace::eigenvalue).toList());
                assertEigenvectors(a, spaces, 1e-12);
            }
        }

        @Test
        void verySmallAndVeryLargeEntriesWork() {
            for (final double scale : new double[] {1e-200, 1e200}) {
                final Matrix a = Matrix.of(row(0, scale, 0), row(0, 0, scale), row(scale, scale, 0));
                assertEigenvectors(a, a.eigenspaces(), 1e-14);
            }
        }
    }

    @Nested
    class Large {

        @Test
        @Timeout(20)
        void aLargeRandomMatrixIsSolvedQuickly() {
            final Matrix a = random(80, 6);
            final List<Eigenspace> spaces = a.eigenspaces();
            assertEquals(80, spaces.stream().mapToInt(Eigenspace::dimension).sum());
            assertEigenvectors(a, spaces, 1e-10);
        }

        @Test
        void aRepeatedEigenvalueHasAllItsEigenvectors() {
            // 1 everywhere and 3 more on the diagonal: 3 repeats 39 times, and 43 comes once
            final double[][] rows = new double[40][40];
            for (int i = 0; i < 40; i++) {
                Arrays.fill(rows[i], 1);
                rows[i][i] = 4;
            }
            final List<Eigenspace> spaces = Matrix.of(rows).eigenspaces();
            assertEquals(List.of(39, 1), spaces.stream().map(Eigenspace::dimension).toList());
            assertEquals(List.of(39, 1), spaces.stream().map(Eigenspace::multiplicity).toList());
            assertEigenvectors(Matrix.of(rows), spaces, 1e-12);
        }
    }

    @Nested
    class Limits {

        @Test
        void aMatrixThatIsNotSquareHasNone() {
            assertThrows(IllegalArgumentException.class, Matrix.zero(2, 3)::eigenspaces);
        }

        @Test
        void anEigenspaceChecksItsParts() {
            final List<ComplexNumber> vector = List.of(ComplexNumber.ONE);
            assertThrows(IllegalArgumentException.class, () -> new Eigenspace(null, 1, List.of(vector)));
            assertThrows(IllegalArgumentException.class, () -> new Eigenspace(ComplexNumber.ONE, 1, null));
            assertThrows(IllegalArgumentException.class, () -> new Eigenspace(ComplexNumber.ONE, 1, List.of()));
            assertThrows(IllegalArgumentException.class, () -> new Eigenspace(ComplexNumber.ONE, 1, List.of(vector, vector)));
        }

        @Test
        void anEigenspaceKeepsItsOwnCopyOfTheVectors() {
            final List<ComplexNumber> vector = new ArrayList<>(List.of(ComplexNumber.ONE));
            final Eigenspace space = new Eigenspace(ComplexNumber.ONE, 1, List.of(vector));
            vector.clear();
            assertEquals("[[1]]", space.basis().toString());
        }
    }
}
