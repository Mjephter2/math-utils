package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CharacteristicPolynomialTests {

    private static double[] row(final double... entries) {
        return entries;
    }

    /** The polynomial in λ with the given coefficients, highest power first. */
    private static PolynomialFunction polynomial(final double... coefficients) {
        final List<PolynomialTerm> terms = new ArrayList<>();
        for (int k = 0; k < coefficients.length; k++) {
            terms.add(new PolynomialTerm(coefficients[k], "\u03bb", coefficients.length - 1 - k));
        }
        return new PolynomialFunction(terms, "p", "\u03bb");
    }

    private static List<String> rules(final List<Step> steps) {
        return steps.stream().map(Step::rule).toList();
    }

    private static Matrix randomIntegers(final int size, final int bound, final long seed) {
        final Random random = new Random(seed);
        final double[][] rows = new double[size][size];
        for (final double[] row : rows) {
            for (int j = 0; j < size; j++) {
                row[j] = random.nextInt(2 * bound + 1) - bound;
            }
        }
        return Matrix.of(rows);
    }

    @Nested
    class Polynomial {

        @Test
        void hasTheTraceAndTheDeterminantOfATwoByTwoMatrixAsCoefficients() {
            assertEquals(polynomial(1, -5, 5), Matrix.of(row(2, 1), row(1, 3)).characteristicPolynomial());
        }

        @Test
        void isWrittenInLambda() {
            final PolynomialFunction p = Matrix.of(row(2, 1), row(1, 3)).characteristicPolynomial();
            assertEquals("\u03bb", p.getVarName());
            assertEquals("\\lambda^{2} - 5\\lambda + 5", p.toLatex());
        }

        @Test
        void startsWithPlusOneForEverySize() {
            for (int n = 1; n <= 6; n++) {
                final PolynomialFunction p = randomIntegers(n, 5, n).characteristicPolynomial();
                assertEquals(n, p.getDegree());
                assertEquals(1.0, p.getTerms().get(0).getCoefficient());
            }
        }

        @Test
        void ofAOneByOneMatrixIsLambdaMinusTheEntry() {
            assertEquals(polynomial(1, -7), Matrix.of(row(7)).characteristicPolynomial());
        }

        @Test
        void ofTheZeroMatrixIsAPowerOfLambda() {
            assertEquals(polynomial(1, 0, 0, 0), Matrix.zero(3, 3).characteristicPolynomial());
        }

        @Test
        void ofTheIdentityIsAPowerOfLambdaMinusOne() {
            assertEquals(polynomial(1, -4, 6, -4, 1), Matrix.identity(4).characteristicPolynomial());
        }

        @Test
        void ofACompanionMatrixHasTheCoefficientsItWasBuiltFrom() {
            // the last column holds minus the coefficients of λ⁴ - 3λ³ + 7λ² + 2λ - 11, lowest first
            final Matrix companion = Matrix.of(row(0, 0, 0, 11), row(1, 0, 0, -2), row(0, 1, 0, -7), row(0, 0, 1, 3));
            assertEquals(polynomial(1, -3, 7, 2, -11), companion.characteristicPolynomial());
        }

        @Test
        void readsEntriesAsTheNumbersTheyAreWrittenAs() {
            // trace 3/10 and determinant 1/50 - 1/50 = 0
            assertEquals(polynomial(1, -0.3, 0), Matrix.of(row(0.1, 0.1), row(0.2, 0.2)).characteristicPolynomial());
            // trace 5/6 and determinant 1/6 - 1/7 = 1/42
            assertEquals(polynomial(1, -5.0 / 6, 1.0 / 42),
                    Matrix.of(row(1.0 / 2, 1.0 / 7), row(1, 1.0 / 3)).characteristicPolynomial());
        }

        @Test
        void isTheSameForTheTranspose() {
            final Matrix a = randomIntegers(5, 9, 3);
            assertEquals(a.characteristicPolynomial(), a.transpose().characteristicPolynomial());
        }

        @Test
        void vanishesAtTheMatrixItself() {
            // Cayley–Hamilton: p(A) = 0, worked out by Horner's rule on whole numbers small enough to be exact
            final Matrix a = randomIntegers(4, 4, 11);
            Matrix value = Matrix.zero(4, 4);
            final PolynomialFunction p = a.characteristicPolynomial();
            for (int k = 4; k >= 0; k--) {
                final int exponent = k;
                final double coefficient = p.getTerms().stream().filter(term -> term.getExponent() == exponent)
                        .mapToDouble(PolynomialTerm::getCoefficient).sum();
                value = value.multiply(a).add(Matrix.identity(4).scale(coefficient));
            }
            assertEquals(Matrix.zero(4, 4), value);
        }

        @Test
        void needsASquareMatrix() {
            final Matrix wide = Matrix.zero(2, 3);
            assertThrows(IllegalArgumentException.class, wide::characteristicPolynomial);
            assertThrows(IllegalArgumentException.class, wide::characteristicPolynomialWithSteps);
        }

        @Test
        void refusesACoefficientTooLargeForADouble() {
            final Matrix large = Matrix.diagonal(1e200, 1e200);
            assertThrows(ArithmeticException.class, large::characteristicPolynomial);
            assertThrows(ArithmeticException.class, large::characteristicPolynomialWithSteps);
        }

        @Test
        @Timeout(20)
        void handlesALargeMatrixQuickly() {
            // twice the identity plus ones above the diagonal: (λ - 2)³⁰
            final double[][] rows = new double[30][30];
            for (int i = 0; i < 30; i++) {
                rows[i][i] = 2;
                for (int j = i + 1; j < 30; j++) {
                    rows[i][j] = 1;
                }
            }
            final PolynomialFunction p = Matrix.of(rows).characteristicPolynomial();
            assertEquals(30, p.getDegree());
            assertEquals(-60.0, p.getTerms().get(1).getCoefficient());
            assertEquals(Math.pow(2, 30), p.getTerms().get(30).getCoefficient());
        }
    }

    @Nested
    class Steps {

        private Solution<PolynomialFunction> steps(final double[]... rows) {
            final Matrix matrix = Matrix.of(rows);
            final Solution<PolynomialFunction> solution = matrix.characteristicPolynomialWithSteps();
            assertEquals(matrix.characteristicPolynomial(), solution.result());
            return solution;
        }

        @Test
        void multiplyTheDiagonalsOfATwoByTwoMatrix() {
            final List<Step> steps = steps(row(2, 1), row(-1.5, 0)).steps();
            assertEquals(List.of("charpoly.matrix", "charpoly.twoByTwo", "charpoly.done"), rules(steps));
            assertEquals("\\lambda I - A = \\begin{bmatrix} \\lambda - 2 & -1 \\\\ \\frac{3}{2} & \\lambda \\end{bmatrix}",
                    steps.get(0).latex());
            assertEquals(Map.of("size", "2 \u00d7 2"), steps.get(0).values());
            assertEquals("\\det(\\lambda I - A) = \\left(\\lambda - 2\\right)\\left(\\lambda\\right)"
                    + " - \\left(-1\\right)\\left(\\frac{3}{2}\\right)", steps.get(1).latex());
            assertEquals("p(\\lambda) = \\lambda^{2} - 2\\lambda + \\frac{3}{2}", steps.get(2).latex());
        }

        @Test
        void expandAThreeByThreeMatrixAlongItsFirstRow() {
            final List<Step> steps = steps(row(1, 2, -3), row(4, 5, 6), row(7, 8, 0)).steps();
            assertEquals(List.of("charpoly.matrix", "charpoly.expandRow", "charpoly.substituteMinors", "charpoly.done"),
                    rules(steps));
            final Step expansion = steps.get(1);
            assertEquals("\\det(\\lambda I - A) = "
                    + "\\left(\\lambda - 1\\right)\\begin{vmatrix} \\lambda - 5 & -6 \\\\ -8 & \\lambda \\end{vmatrix}"
                    + " - \\left(-2\\right)\\begin{vmatrix} -4 & -6 \\\\ -7 & \\lambda \\end{vmatrix}"
                    + " + 3\\begin{vmatrix} -4 & \\lambda - 5 \\\\ -7 & -8 \\end{vmatrix}", expansion.latex());
            assertEquals(List.of("charpoly.minor", "charpoly.minor", "charpoly.minor"), rules(expansion.substeps()));
            assertEquals(List.of("1", "2", "3"),
                    expansion.substeps().stream().map(step -> step.values().get("column")).toList());
            assertEquals("\\begin{vmatrix} -4 & -6 \\\\ -7 & \\lambda \\end{vmatrix} = "
                    + "\\left(-4\\right)\\left(\\lambda\\right) - \\left(-6\\right)\\left(-7\\right) = -4\\lambda - 42",
                    expansion.substeps().get(1).latex());
            assertEquals("\\det(\\lambda I - A) = \\left(\\lambda - 1\\right)\\left(\\lambda^{2} - 5\\lambda - 48\\right)"
                    + " - \\left(-2\\right)\\left(-4\\lambda - 42\\right) + 3\\left(7\\lambda - 3\\right)",
                    steps.get(2).latex());
            assertEquals("p(\\lambda) = \\lambda^{3} - 6\\lambda^{2} - 30\\lambda - 45",
                    steps.get(3).latex());
        }

        @Test
        void leaveOutZerosInTheFirstRow() {
            final List<Step> steps = steps(row(0, 0, 2), row(1, 0, 0), row(0, 1, 0)).steps();
            final Step expansion = steps.get(1);
            assertEquals("\\det(\\lambda I - A) = \\lambda\\begin{vmatrix} \\lambda & 0 \\\\ -1 & \\lambda \\end{vmatrix}"
                    + " + \\left(-2\\right)\\begin{vmatrix} -1 & \\lambda \\\\ 0 & -1 \\end{vmatrix}", expansion.latex());
            assertEquals(List.of("1", "3"),
                    expansion.substeps().stream().map(step -> step.values().get("column")).toList());
            assertEquals("p(\\lambda) = \\lambda^{3} - 2", steps.get(3).latex());
        }

        @Test
        void writeADeterminantOfZeroAsZero() {
            final Step expansion = steps(row(1, 1, 0), row(0, 2, 1), row(0, 1, 3)).steps().get(1);
            assertTrue(expansion.substeps().get(1).latex().endsWith(" = 0"));
        }

        @Test
        void multiplyTheDiagonalOfATriangularMatrix() {
            final List<Step> upper = steps(row(2, 5, 1), row(0, -3, 4), row(0, 0, 2)).steps();
            assertEquals(List.of("charpoly.matrix", "charpoly.triangular", "charpoly.done"), rules(upper));
            assertEquals("\\det(\\lambda I - A) = \\left(\\lambda - 2\\right)^{2}\\left(\\lambda + 3\\right)",
                    upper.get(1).latex());
            assertEquals("p(\\lambda) = \\lambda^{3} - \\lambda^{2} - 8\\lambda + 12", upper.get(2).latex());

            final List<Step> lower = steps(row(0, 0), row(1, 4)).steps();
            assertEquals("\\det(\\lambda I - A) = \\lambda\\left(\\lambda - 4\\right)", lower.get(1).latex());
        }

        @Test
        void areTwoForAOneByOneMatrix() {
            final List<Step> steps = steps(row(7)).steps();
            assertEquals(List.of("charpoly.matrix", "charpoly.triangular"), rules(steps));
            assertEquals("\\det(\\lambda I - A) = \\lambda - 7", steps.get(1).latex());
        }

        @Test
        void findTheCoefficientsOfALargerMatrixOneAtATime() {
            final List<Step> steps = steps(row(0, 0, 0, 0.5), row(1, 0, 0, 0), row(0, 1, 0, 0), row(0, 0, 1, 3)).steps();
            assertEquals(List.of("charpoly.matrix", "charpoly.coefficients", "charpoly.done"), rules(steps));
            final Step method = steps.get(1);
            assertEquals("p(\\lambda) = \\lambda^{4} + c_{1}\\lambda^{3} + c_{2}\\lambda^{2} + c_{3}\\lambda + c_{4}",
                    method.latex());
            assertEquals(Map.of("size", "4"), method.values());
            assertEquals(4, method.substeps().size());
            assertEquals("M_{1} = I = \\begin{bmatrix} 1 & 0 & 0 & 0 \\\\ 0 & 1 & 0 & 0 \\\\ 0 & 0 & 1 & 0 \\\\ 0 & 0 & 0 & 1"
                    + " \\end{bmatrix}, \\quad c_{1} = -\\operatorname{tr}(A M_{1}) = -3", method.substeps().get(0).latex());
            assertEquals("M_{2} = A M_{1} + c_{1} I = \\begin{bmatrix} -3 & 0 & 0 & \\frac{1}{2} \\\\ 1 & -3 & 0 & 0"
                    + " \\\\ 0 & 1 & -3 & 0 \\\\ 0 & 0 & 1 & 0 \\end{bmatrix},"
                    + " \\quad c_{2} = -\\frac{1}{2}\\operatorname{tr}(A M_{2}) = 0", method.substeps().get(1).latex());
            assertEquals(Map.of("k", "4", "coefficient", "-1/2"), method.substeps().get(3).values());
            assertEquals("p(\\lambda) = \\lambda^{4} - 3\\lambda^{3} - \\frac{1}{2}", steps.get(2).latex());
        }

        @Test
        void areExplained() {
            for (final Matrix matrix : List.of(randomIntegers(2, 5, 1), randomIntegers(3, 5, 1),
                    randomIntegers(5, 5, 1), Matrix.identity(3))) {
                for (final Step step : matrix.characteristicPolynomialWithSteps().steps()) {
                    assertTrue(Explanations.of(step).endsWith("."));
                    step.substeps().forEach(substep -> assertTrue(Explanations.of(substep).endsWith(".")));
                }
            }
        }
    }
}
