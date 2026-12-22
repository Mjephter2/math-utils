package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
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
    class Steps {

        private static List<Step> steps(final double[]... rows) {
            return Matrix.of(rows).eigenspacesWithSteps().steps();
        }

        private static List<String> rules(final List<Step> steps) {
            return steps.stream().map(Step::rule).toList();
        }

        private static Step substep(final Step step, final String rule) {
            return step.substeps().stream().filter(part -> part.rule().equals(rule)).findFirst().orElseThrow();
        }

        @Test
        void theResultIsThatOfEigenspaces() {
            for (int n = 1; n <= 6; n++) {
                final Matrix a = random(n, n);
                assertEquals(a.eigenspaces(), a.eigenspacesWithSteps().result());
            }
        }

        @Test
        void theEigenvaluesComeFirstWithTheirOwnSteps() {
            final Matrix a = Matrix.of(row(2, 1), row(1, 2));
            final Step first = a.eigenspacesWithSteps().steps().get(0);
            assertEquals("eigenspaces.eigenvalues", first.rule());
            assertEquals("\\lambda = 1, \\quad \\lambda = 3", first.latex());
            assertEquals(a.eigenvaluesWithSteps().steps(), first.substeps());
        }

        @Test
        void eachEigenvalueHasItsSystemSolved() {
            final List<Step> steps = steps(row(3, 1), row(2, 2));
            assertEquals(List.of("eigenspaces.eigenvalues", "eigenspaces.solve", "eigenspaces.solve"), rules(steps));
            final Step solve = steps.get(1);
            assertEquals("\\lambda = 1: \\quad \\begin{bmatrix} -1 \\\\ 2 \\end{bmatrix}", solve.latex());
            assertEquals(Map.of("eigenvalue", "1"), solve.values());
            assertEquals(List.of("eigenspaces.subtract", "rref.pivot", "rref.noPivot", "eigenspaces.free",
                    "eigenspaces.vector"), rules(solve.substeps()));
            assertEquals("A - \\lambda I = \\begin{bmatrix} 2 & 1 \\\\ 2 & 1 \\end{bmatrix}",
                    solve.substeps().get(0).latex());
            assertEquals("v_{1} = -\\frac{1}{2}v_{2}", substep(solve, "eigenspaces.free").latex());
            assertEquals(Map.of("free", "v\u2082"), substep(solve, "eigenspaces.free").values());
            assertEquals("\\begin{bmatrix} -1 \\\\ 2 \\end{bmatrix}", substep(solve, "eigenspaces.vector").latex());
        }

        @Test
        void severalEigenvectorsAreListedTogether() {
            final Step solve = steps(row(2, 1, 1), row(1, 2, 1), row(1, 1, 2)).get(1);
            assertEquals("v_{1} = -v_{2} - v_{3}", substep(solve, "eigenspaces.free").latex());
            assertEquals(Map.of("free", "v\u2082, v\u2083"), substep(solve, "eigenspaces.free").values());
            final Step vectors = substep(solve, "eigenspaces.vectors");
            assertEquals("\\begin{bmatrix} -1 \\\\ 1 \\\\ 0 \\end{bmatrix}, \\quad "
                    + "\\begin{bmatrix} -1 \\\\ 0 \\\\ 1 \\end{bmatrix}", vectors.latex());
            assertEquals(Map.of("count", "2"), vectors.values());
        }

        @Test
        void theUnknownsAreAddedOrSubtractedByTheirSign() {
            // A = A - 0I has the rows (1, -2, 3) and 0, so v₁ = 2v₂ - 3v₃; with -3 it is 2v₂ + 3v₃
            assertEquals("v_{1} = 2v_{2} - 3v_{3}",
                    substep(steps(row(1, -2, 3), row(0, 0, 0), row(0, 0, 0)).get(1), "eigenspaces.free").latex());
            assertEquals("v_{1} = 2v_{2} + 3v_{3}",
                    substep(steps(row(1, -2, -3), row(0, 0, 0), row(0, 0, 0)).get(1), "eigenspaces.free").latex());
        }

        @Test
        void anUnknownThatMustBeZeroIsSaidToBeZero() {
            final Step free = substep(steps(row(3, 1), row(0, 3)).get(1), "eigenspaces.free");
            assertEquals("v_{2} = 0", free.latex());
            assertEquals(Map.of("free", "v\u2081"), free.values());
        }

        @Test
        void rootsAndComplexNumbersStayExactInEveryStep() {
            final Step root = steps(row(1, 2), row(1, 1)).get(1);
            assertEquals("A - \\lambda I = \\begin{bmatrix} \\sqrt{2} & 2 \\\\ 1 & \\sqrt{2} \\end{bmatrix}",
                    root.substeps().get(0).latex());
            assertEquals("v_{1} = -\\sqrt{2}v_{2}", substep(root, "eigenspaces.free").latex());
            final Step complex = steps(row(2, -3), row(3, 2)).get(2);
            assertEquals("\\lambda = 2 + 3i: \\quad \\begin{bmatrix} i \\\\ 1 \\end{bmatrix}", complex.latex());
            assertEquals("A - \\lambda I = \\begin{bmatrix} -3i & -3 \\\\ 3 & -3i \\end{bmatrix}",
                    complex.substeps().get(0).latex());
            assertEquals("R_{1} \\to \\frac{i}{3}R_{1}", complex.substeps().get(1).substeps().get(0).latex());
            assertEquals("v_{1} = iv_{2}", substep(complex, "eigenspaces.free").latex());
        }

        @Test
        void aFactorWithTwoPartsIsPutInParentheses() {
            // the eigenvalues are 1 ± i, and the rows of A - λI are multiples of each other by 1 ± i
            final List<Step> steps = steps(row(0, -2), row(1, 2));
            assertEquals("v_{1} = -\\left(1 + i\\right)v_{2}", substep(steps.get(1), "eigenspaces.free").latex());
        }

        @Test
        void decimalEigenvectorsHaveOneStep() {
            for (final Step solve : steps(row(0, 1, 0), row(0, 0, 1), row(1, 1, 0)).subList(1, 4)) {
                assertEquals(List.of("eigenspaces.numeric"), rules(solve.substeps()));
                assertTrue(solve.latex().endsWith(": \\quad " + solve.substeps().get(0).latex()));
            }
        }

        @Test
        @Timeout(20)
        void aMatrixOfTheLargestExactSizeHasSteps() {
            final double[][] rows = new double[Eigenvalues.LARGEST_EXACT_SIZE][Eigenvalues.LARGEST_EXACT_SIZE];
            for (final double[] row : rows) {
                Arrays.fill(row, 1);
            }
            final Step solve = steps(rows).get(1);
            assertEquals(Map.of("count", "24"), substep(solve, "eigenspaces.vectors").values());
            assertTrue(substep(solve, "eigenspaces.free").values().get("free").endsWith("v\u2082\u2085"));
        }

        @Test
        void aMatrixThatIsNotSquareHasNone() {
            assertThrows(IllegalArgumentException.class, Matrix.zero(2, 3)::eigenspacesWithSteps);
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
        void anEntryTooLargeForADoubleIsRejected() {
            // the eigenvector for 1e-300 is (1e600, 1)
            final Matrix a = Matrix.of(row(0, 1e300), row(0, 1e-300));
            assertEquals(2, a.eigenvalues().size());
            assertThrows(ArithmeticException.class, a::eigenspaces);
            assertThrows(ArithmeticException.class, a::eigenspacesWithSteps);
        }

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
