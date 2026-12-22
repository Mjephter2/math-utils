package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EigenvaluesTests {

    private static double[] row(final double... entries) {
        return entries;
    }

    /** The eigenvalues in order, written as text, each followed by its multiplicity when above 1. */
    private static String eigenvalues(final double[]... rows) {
        final Map<ComplexNumber, Integer> eigenvalues = Matrix.of(rows).eigenvalues();
        assertTrue(eigenvalues.keySet().stream().allMatch(ComplexNumber::isExact));
        final List<String> texts = new ArrayList<>();
        eigenvalues.forEach((value, count) -> texts.add(value + (count == 1 ? "" : " x" + count)));
        return String.join(", ", texts);
    }

    private static int count(final Map<ComplexNumber, Integer> eigenvalues) {
        return eigenvalues.values().stream().mapToInt(Integer::intValue).sum();
    }

    private static Matrix random(final int size, final boolean symmetric, final long seed) {
        final Random random = new Random(seed);
        final double[][] rows = new double[size][size];
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                rows[i][j] = symmetric && j < i ? rows[j][i] : random.nextInt(19) - 9;
            }
        }
        return Matrix.of(rows);
    }

    /** The matrix of size n that moves every entry of a vector one place on, in a circle. */
    private static Matrix cycle(final int n) {
        final double[][] rows = new double[n][n];
        for (int i = 0; i < n; i++) {
            rows[i][(i + 1) % n] = 1;
        }
        return Matrix.of(rows);
    }

    /** Checks that the eigenvalues have the sum tr(A) and the sum of squares tr(A²). */
    private static void assertMatchesTraces(final Matrix a, final Map<ComplexNumber, Integer> eigenvalues,
                                            final double tolerance) {
        double sum = 0;
        double squares = 0;
        for (final Map.Entry<ComplexNumber, Integer> entry : eigenvalues.entrySet()) {
            final double re = entry.getKey().real();
            final double im = entry.getKey().imaginary();
            sum += re * entry.getValue();
            squares += (re * re - im * im) * entry.getValue();
        }
        assertEquals(a.rows(), count(eigenvalues));
        assertEquals(a.trace(), sum, tolerance);
        assertEquals(a.multiply(a).trace(), squares, tolerance * a.rows() * 10);
    }

    @Nested
    class Exact {

        @Test
        void wholeNumbersComeInOrder() {
            assertEquals("1, 3", eigenvalues(row(2, 1), row(1, 2)));
            assertEquals("-3, 2, 5", eigenvalues(row(5, 1, 4), row(0, -3, 7), row(0, 0, 2)));
        }

        @Test
        void aOneByOneMatrixHasItsEntry() {
            assertEquals("-7", eigenvalues(row(-7)));
        }

        @Test
        void fractionsAndDecimalsAreExact() {
            assertEquals("1/3, 1/2", eigenvalues(row(1.0 / 2, 0), row(5, 1.0 / 3)));
            assertEquals("0, 3/10", eigenvalues(row(0.1, 0.1), row(0.2, 0.2)));
            // 1/17 has a denominator far above the ones that are guessed
            assertEquals("1/17, 2", eigenvalues(row(1.0 / 17, 1), row(0, 2)));
        }

        @Test
        void squareRootsStayRoots() {
            assertEquals("1 - \u221A2, 1 + \u221A2", eigenvalues(row(1, 2), row(1, 1)));
            assertEquals("(1 - \u221A5)/2, (1 + \u221A5)/2", eigenvalues(row(1, 1), row(1, 0)));
        }

        @Test
        void aRotationHasComplexEigenvalues() {
            assertEquals("-i, i", eigenvalues(row(0, -1), row(1, 0)));
            assertEquals("2 - 3i, 2 + 3i", eigenvalues(row(2, -3), row(3, 2)));
        }

        @Test
        void realAndComplexEigenvaluesMix() {
            assertEquals("-1/2 - i\u221A3/2, -1/2 + i\u221A3/2, 1", eigenvalues(row(0, 1, 0), row(0, 0, 1), row(1, 0, 0)));
        }

        @Test
        void repeatedEigenvaluesAreCounted() {
            assertEquals("0 x3", eigenvalues(row(0, 0, 0), row(0, 0, 0), row(0, 0, 0)));
            assertEquals("1 x2", eigenvalues(row(1, 0), row(1, 1)));
            assertEquals("1 x2, 4", eigenvalues(row(2, 1, 1), row(1, 2, 1), row(1, 1, 2)));
            assertEquals("-i x2, i x2", eigenvalues(row(0, -1, 1, 0), row(1, 0, 0, 1), row(0, 0, 0, -1), row(0, 0, 1, 0)));
        }

        @Test
        void aRepeatedEigenvalueWithOneEigenvectorIsExact() {
            // 3 on the diagonal and 1 above it, seen from another basis: rounding moves such eigenvalues a lot
            final int n = 6;
            final double[][] rows = new double[n][n];
            for (int i = 0; i < n; i++) {
                rows[i][i] = 3;
                if (i > 0) {
                    rows[i - 1][i] = 1;
                }
            }
            final double[][] basis = Matrix.identity(n).toArray();
            for (int i = 1; i < n; i++) {
                basis[i][i - 1] = 1;
            }
            final Matrix p = Matrix.of(basis);
            assertEquals("3 x6", eigenvalues(p.multiply(Matrix.of(rows)).multiply(p.inverse()).toArray()));
        }

        @Test
        void aProjectionHasOnlyZeroAndOne() {
            assertEquals("0 x2, 1", eigenvalues(row(1.0 / 3, 1.0 / 3, 1.0 / 3), row(1.0 / 3, 1.0 / 3, 1.0 / 3),
                    row(1.0 / 3, 1.0 / 3, 1.0 / 3)));
        }

        @Test
        void aMatrixOfTheLargestExactSizeIsExact() {
            final int n = Eigenvalues.LARGEST_EXACT_SIZE;
            final double[][] ones = new double[n][n];
            for (final double[] row : ones) {
                Arrays.fill(row, 1);
            }
            assertEquals("0 x" + (n - 1) + ", " + n, eigenvalues(ones));
        }
    }

    @Nested
    class Approximate {

        @Test
        void aCubicWithNoSimpleRootsGivesTheNearestDoubles() {
            // the real root of x³ = x + 1, and the complex ones, to 17 digits
            final Map<ComplexNumber, Integer> eigenvalues =
                    Matrix.of(row(0, 1, 0), row(0, 0, 1), row(1, 1, 0)).eigenvalues();
            final List<ComplexNumber> values = List.copyOf(eigenvalues.keySet());
            assertEquals(-0.66235897862237301, values.get(0).real(), 1e-15);
            assertEquals(-0.56227951206230124, values.get(0).imaginary(), 1e-15);
            assertEquals(values.get(0).conjugate(), values.get(1));
            assertEquals(1.3247179572447460, values.get(2).real(), 1e-15);
            assertTrue(values.get(2).isReal());
            assertFalse(values.get(2).isExact());
        }

        @Test
        void eigenvaluesAreFoundWhenTheCoefficientsDoNotFitInDoubles() {
            // eigenvalues 123456789 ± 987654321i, whose product has 18 digits, next to 5
            final Map<ComplexNumber, Integer> eigenvalues = Matrix.of(row(123456789, -987654321, 0),
                    row(987654321, 123456789, 0), row(0, 0, 5)).eigenvalues();
            final List<ComplexNumber> values = List.copyOf(eigenvalues.keySet());
            assertEquals(3, values.size());
            assertEquals(ComplexNumber.of(5, 0), values.get(0));
            assertTrue(values.get(0).isExact());
            assertEquals(123456789, values.get(1).real(), 1e-7);
            assertEquals(-987654321, values.get(1).imaginary(), 1e-6);
            assertEquals(987654321, values.get(2).imaginary(), 1e-6);
        }

        @Test
        void badlyScaledEntriesKeepTheSmallEigenvaluePrecise() {
            // λ² - (10¹² + 1)λ + 10¹² - 2 has a root close to 1 - 1/10¹²·2
            final List<ComplexNumber> values =
                    List.copyOf(Matrix.of(row(1e12, 2), row(1, 1)).eigenvalues().keySet());
            assertEquals(1 - 2e-12, values.get(0).real(), 1e-15);
            assertEquals(1e12, values.get(1).real(), 1e-3);
        }

        @Test
        void randomMatricesMatchTheirTraces() {
            for (int n = 2; n <= 12; n++) {
                for (final boolean symmetric : new boolean[] {false, true}) {
                    final Matrix a = random(n, symmetric, n);
                    final Map<ComplexNumber, Integer> eigenvalues = a.eigenvalues();
                    assertMatchesTraces(a, eigenvalues, 1e-10);
                    if (symmetric) {
                        assertTrue(eigenvalues.keySet().stream().allMatch(ComplexNumber::isReal));
                    }
                }
            }
        }
    }

    @Nested
    class Large {

        @Test
        @Timeout(20)
        void aLargeMatrixIsSolvedQuickly() {
            for (final boolean symmetric : new boolean[] {false, true}) {
                final Matrix a = random(150, symmetric, 4);
                final Map<ComplexNumber, Integer> eigenvalues = a.eigenvalues();
                assertMatchesTraces(a, eigenvalues, 1e-8);
                if (symmetric) {
                    assertTrue(eigenvalues.keySet().stream().allMatch(ComplexNumber::isReal));
                } else {
                    // each complex eigenvalue comes with its conjugate
                    eigenvalues.keySet().forEach(z -> assertTrue(eigenvalues.containsKey(z.conjugate())));
                }
            }
        }

        @Test
        void aLargeDiagonalMatrixHasItsEntries() {
            final double[] diagonal = new double[40];
            for (int i = 0; i < 40; i++) {
                diagonal[i] = i / 2;
            }
            final Map<ComplexNumber, Integer> eigenvalues = Matrix.diagonal(diagonal).eigenvalues();
            assertEquals(20, eigenvalues.size());
            assertEquals(2, eigenvalues.get(ComplexNumber.of(7, 0)));
        }

        @Test
        void aLargeCycleHasTheRootsOfOne() {
            // the 30 eigenvalues are spread evenly over the unit circle, where plain QR steps make no progress
            for (final Matrix a : List.of(cycle(30), cycle(30).transpose())) {
                final Map<ComplexNumber, Integer> eigenvalues = a.eigenvalues();
                assertEquals(30, count(eigenvalues));
                for (final ComplexNumber z : eigenvalues.keySet()) {
                    assertEquals(1, z.modulus(), 1e-13);
                    final double turns = z.argument() / (2 * Math.PI) * 30;
                    assertEquals(Math.rint(turns), turns, 1e-12);
                }
            }
        }

        @Test
        void aLargeMatrixOfOnesHasOneEigenvalueThatIsNotZero() {
            final double[][] ones = new double[80][80];
            for (final double[] row : ones) {
                Arrays.fill(row, 1);
            }
            final Map<ComplexNumber, Integer> eigenvalues = Matrix.of(ones).eigenvalues();
            assertEquals(80, count(eigenvalues));
            assertEquals(1, eigenvalues.keySet().stream().filter(z -> z.modulus() > 1e-12).count());
            assertTrue(eigenvalues.keySet().stream().anyMatch(z -> Math.abs(z.real() - 80) < 1e-12));
        }
    }

    @Nested
    class Limits {

        @Test
        void aMatrixThatIsNotSquareHasNone() {
            assertThrows(IllegalArgumentException.class, Matrix.zero(2, 3)::eigenvalues);
        }

        @Test
        void veryLargeAndVerySmallEntriesWork() {
            assertEquals("0, 2" + "0".repeat(300), eigenvalues(row(1e300, 1e300), row(1e300, 1e300)));
            final List<ComplexNumber> small =
                    List.copyOf(Matrix.of(row(1e-300, 1e-300), row(1e-300, 1e-300)).eigenvalues().keySet());
            assertEquals(2e-300, small.get(1).real());
        }

        @Test
        void anEigenvalueTooLargeForADoubleIsRefused() {
            final Matrix large = Matrix.of(row(1.5e308, 1.5e308), row(1.5e308, 1.5e308));
            assertThrows(ArithmeticException.class, large::eigenvalues);
        }

        @Test
        void theMapCannotBeChanged() {
            final Map<ComplexNumber, Integer> eigenvalues = Matrix.identity(2).eigenvalues();
            assertThrows(UnsupportedOperationException.class, eigenvalues::clear);
        }
    }

    @Nested
    class Steps {

        private List<Step> steps(final Matrix matrix) {
            final Solution<Map<ComplexNumber, Integer>> solution = matrix.eigenvaluesWithSteps();
            assertEquals(matrix.eigenvalues(), solution.result());
            solution.steps().forEach(step -> assertTrue(Explanations.of(step).endsWith(".")));
            return solution.steps();
        }

        private List<String> rules(final List<Step> steps) {
            return steps.stream().map(Step::rule).toList();
        }

        @Test
        void factorAPolynomialWithFractionsAsRoots() {
            final Matrix a = Matrix.of(row(2, 1, 1), row(1, 2, 1), row(1, 1, 2));
            final List<Step> steps = steps(a);
            assertEquals(List.of("eigenvalues.polynomial", "eigenvalues.factor", "eigenvalues.done"), rules(steps));
            assertEquals("p(\\lambda) = \\lambda^{3} - 6\\lambda^{2} + 9\\lambda - 4", steps.get(0).latex());
            assertEquals(a.characteristicPolynomialWithSteps().steps(), steps.get(0).substeps());
            assertEquals("p(\\lambda) = \\left(\\lambda - 1\\right)^{2}\\left(\\lambda - 4\\right)", steps.get(1).latex());
            assertEquals("\\lambda = 1\\ (\\times 2), \\quad \\lambda = 4", steps.get(2).latex());
            assertEquals(Map.of("size", "3"), steps.get(2).values());
        }

        @Test
        void useTheQuadraticFormulaForWhatIsLeft() {
            final List<Step> steps = steps(Matrix.of(row(0, -1, 0), row(1, 0, 0), row(0, 0, 0.5)));
            assertEquals(List.of("eigenvalues.polynomial", "eigenvalues.factor", "eigenvalues.quadratic", "eigenvalues.done"),
                    rules(steps));
            assertEquals("p(\\lambda) = \\left(\\lambda - \\frac{1}{2}\\right)\\left(\\lambda^{2} + 1\\right)",
                    steps.get(1).latex());
            assertEquals("\\lambda^{2} + 1 = 0", steps.get(2).latex());
            assertEquals("quadratic.coefficients", steps.get(2).substeps().get(0).rule());
            assertEquals("quadratic.complexRoots", steps.get(2).substeps().get(steps.get(2).substeps().size() - 1).rule());
            assertEquals("\\lambda = -i, \\quad \\lambda = i, \\quad \\lambda = \\frac{1}{2}", steps.get(3).latex());
        }

        @Test
        void leaveOutTheFactorsWhenNoRootIsAFraction() {
            assertEquals(List.of("eigenvalues.polynomial", "eigenvalues.quadratic", "eigenvalues.done"),
                    rules(steps(Matrix.of(row(1, 2), row(1, 1)))));
        }

        @Test
        void ofAOneByOneMatrixNeedNoFactoring() {
            assertEquals(List.of("eigenvalues.polynomial", "eigenvalues.done"), rules(steps(Matrix.of(row(7)))));
        }

        @Test
        void tellExactRootsFromApproximateOnes() {
            assertEquals("eigenvalues.otherRoots", steps(Matrix.of(row(0, 0, 2), row(1, 0, 0), row(0, 1, 0))).get(1).rule());
            assertEquals("eigenvalues.approximateRoots",
                    steps(Matrix.of(row(0, 1, 0), row(0, 0, 1), row(1, 1, 0))).get(1).rule());
        }

        @Test
        void skipTheQuadraticFormulaWhenACoefficientDoesNotFitInADouble() {
            final List<Step> steps = steps(Matrix.of(row(123456789, -987654321), row(987654321, 123456789)));
            assertEquals("eigenvalues.approximateRoots", steps.get(1).rule());
        }

        @Test
        void ofALargeMatrixOnlyNameTheMethod() {
            final List<Step> steps = steps(Matrix.identity(30));
            assertEquals(List.of("eigenvalues.numeric", "eigenvalues.done"), rules(steps));
            assertEquals("\\lambda = 1\\ (\\times 30)", steps.get(1).latex());
        }

        @Test
        void needASquareMatrix() {
            assertThrows(IllegalArgumentException.class, Matrix.zero(2, 3)::eigenvaluesWithSteps);
        }
    }
}
