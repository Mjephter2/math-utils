package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.ParseException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.IntStream;

import static java.util.stream.Collectors.joining;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DifferentialSystemTests {

    private static final String NAMES = "xyzuvwabcd";

    private static String name(final int index) {
        return NAMES.substring(index, index + 1);
    }

    /** {@return the system x' = A·x as text} */
    private static String text(final int[][] matrix) {
        return IntStream.range(0, matrix.length).mapToObj(i -> name(i) + "' = " + IntStream.range(0, matrix.length)
                .mapToObj(j -> "(" + matrix[i][j] + ")*" + name(j)).collect(joining(" + "))).collect(joining(", "));
    }

    /** Checks that the general solution solves x' = A·x and that its constants reach every starting point. */
    private static void assertSolves(final double[][] matrix, final String system) {
        final DifferentialSystemSolution solution = DifferentialSystem.parse(system).solve();
        final int size = matrix.length;
        final Variable t = new Variable("t");
        final List<MultivariateFunction> functions = solution.functions();
        final List<MultivariateFunction> derivatives = functions.stream().map(function -> function.partialDerivative(t))
                .toList();
        final Map<Variable, Double> point = new HashMap<>(Map.of(t, 0.4));
        final double[][] starts = new double[size][size];
        for (int i = 0; i < size; i++) {
            final Map<Variable, Double> single = new HashMap<>(Map.of(t, 0.0));
            for (int j = 0; j < size; j++) {
                single.put(solution.constants().get(j), i == j ? 1.0 : 0.0);
            }
            for (int j = 0; j < size; j++) {
                starts[i][j] = functions.get(j).evaluate(single);
            }
            point.put(solution.constants().get(i), 1.5 - 0.7 * i);
        }
        assertTrue(Math.abs(determinant(starts)) > 1e-9, solution::toString);
        for (int i = 0; i < size; i++) {
            double expected = 0;
            double scale = 1;
            for (int j = 0; j < size; j++) {
                final double part = matrix[i][j] * functions.get(j).evaluate(point);
                expected += part;
                scale += Math.abs(part);
            }
            assertEquals(expected, derivatives.get(i).evaluate(point), 1e-7 * scale, () -> system + ": " + solution);
        }
    }

    private static double determinant(final double[][] matrix) {
        double determinant = 1;
        for (int column = 0; column < matrix.length; column++) {
            int pivot = column;
            for (int i = column + 1; i < matrix.length; i++) {
                pivot = Math.abs(matrix[i][column]) > Math.abs(matrix[pivot][column]) ? i : pivot;
            }
            final double[] row = matrix[pivot];
            matrix[pivot] = matrix[column];
            matrix[column] = row;
            determinant *= row[column];
            for (int i = column + 1; i < matrix.length && row[column] != 0; i++) {
                final double factor = matrix[i][column] / row[column];
                for (int j = column; j < matrix.length; j++) {
                    matrix[i][j] -= factor * row[j];
                }
            }
        }
        return determinant;
    }

    private static double[][] doubles(final int[][] matrix) {
        return IntStream.range(0, matrix.length).mapToObj(i -> IntStream.of(matrix[i]).asDoubleStream().toArray())
                .toArray(double[][]::new);
    }

    @Nested
    class Solutions {

        @ParameterizedTest
        @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "x' = x + 2y, y' = 3x + 2y     | x = 2*C_1*e^(4*t) + C_2*e^(-t), y = 3*C_1*e^(4*t) - C_2*e^(-t)",
            "x' = -y, y' = x               | x = C_1*cos(t) + C_2*sin(t), y = C_1*sin(t) - C_2*cos(t)",
            "x' = 2x + y, y' = 2y          | x = C_1*e^(2*t) + C_2*t*e^(2*t), y = C_2*e^(2*t)",
            "x' = 2x, y' = 2y              | x = C_1*e^(2*t), y = C_2*e^(2*t)",
            "x' = 0*x, y' = x              | x = C_2, y = C_1 + C_2*t",
            "x' = -3x                      | x = C_1*e^(-3*t)",
            "x' = 3y, y' = 2x              | x = 3*C_1*e^(sqrt(6)*t) + 3*C_2*e^(-sqrt(6)*t), "
                    + "y = sqrt(6)*C_1*e^(sqrt(6)*t) - sqrt(6)*C_2*e^(-sqrt(6)*t)",
            "x' + y' = 4x, x' - y' = 2x    | x = 3*C_1*e^(3*t), y = C_1*e^(3*t) + C_2",
            "dx/dC = x                     | x = K_1*e^C",
            "C' = K, K' = C                | C = A_1*e^t + A_2*e^(-t), K = A_1*e^t - A_2*e^(-t)",
            "x' = y + z, y' = x + z, z' = x + y | x = C_1*e^(2*t) + (C_2 + C_3)*e^(-t), "
                    + "y = C_1*e^(2*t) - C_2*e^(-t), z = C_1*e^(2*t) - C_3*e^(-t)"})
        void areExact(final String system, final String solution) {
            assertEquals(solution, DifferentialSystem.parse(system).solve().toString());
        }

        @Test
        void areWrittenAsLatex() {
            final DifferentialSystem system = DifferentialSystem.parse("x' = -y, y' = x");
            assertEquals("\\begin{cases} x = C_{1} \\cdot \\cos\\left(t\\right) + C_{2} \\cdot \\sin\\left(t\\right) \\\\ "
                    + "y = C_{1} \\cdot \\sin\\left(t\\right) - C_{2} \\cdot \\cos\\left(t\\right) \\end{cases}",
                    system.solve().toLatex());
            assertEquals("\\begin{cases} x' = -y \\\\ y' = x \\end{cases}", system.toLatex());
            assertEquals("x' = 2x", DifferentialSystem.parse("dx/dt = 2x").toLatex());
        }

        @Test
        void solveEverySystemOfTwoWithSmallNumbers() {
            for (int i = 0; i < 7 * 7 * 7 * 7; i += 5) {
                final int[][] matrix = {{i % 7 - 3, i / 7 % 7 - 3}, {i / 49 % 7 - 3, i / 343 - 3}};
                assertSolves(doubles(matrix), text(matrix));
            }
        }

        @Test
        void solveLargerSystemsWithRepeatedEigenvalues() {
            final Random random = new Random(11);
            for (int run = 0; run < 60; run++) {
                final int size = 3 + random.nextInt(3);
                // a triangular matrix with few different eigenvalues, on another basis
                final int[][] matrix = new int[size][size];
                for (int i = 0; i < size; i++) {
                    matrix[i][i] = random.nextInt(2) - 1;
                    for (int j = i + 1; j < size; j++) {
                        matrix[i][j] = random.nextInt(3) - 1;
                    }
                }
                for (int change = 0; change < 4; change++) {
                    final int from = random.nextInt(size);
                    final int to = (from + 1 + random.nextInt(size - 1)) % size;
                    for (int j = 0; j < size; j++) {
                        matrix[to][j] += matrix[from][j];
                    }
                    for (int i = 0; i < size; i++) {
                        matrix[i][from] -= matrix[i][to];
                    }
                }
                assertSolves(doubles(matrix), text(matrix));
            }
        }

        @Test
        void solveSystemsWithRepeatedComplexEigenvalues() {
            assertSolves(new double[][] {{0, 1, 0, 0}, {-1, 0, 0, 0}, {0, 0, 0, 1}, {1, 0, -1, 0}},
                    "x' = y, y' = -x, z' = u, u' = x - z");
            assertSolves(new double[][] {{0, -2, 0, 0}, {2, 0, 0, 0}, {0, 0, 0, -2}, {0, 0, 2, 0}},
                    "x' = -2y, y' = 2x, z' = -2u, u' = 2z");
        }

        @Test
        void solveSystemsWithSquareRoots() {
            final double root = Math.sqrt(2);
            assertSolves(new double[][] {{0, root}, {root, 0}}, "x' = sqrt(2)*y, y' = sqrt(2)*x");
            assertSolves(new double[][] {{0, 2, 0, 0}, {1, 0, 0, 0}, {0, 0, 0, 3}, {0, 0, 1, 0}},
                    "x' = 2y, y' = x, z' = 3u, u' = z");
        }

        @Test
        void solveTheLargestSystemQuickly() {
            final int[][] matrix = new int[10][10];
            for (int i = 0; i < 10; i++) {
                for (int j = i; j < 10; j++) {
                    matrix[i][j] = 1;
                }
            }
            assertTimeoutPreemptively(Duration.ofSeconds(10), () -> assertSolves(doubles(matrix), text(matrix)));
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "x' = x*y, y' = x                  | This system is not linear: ",
            "x' = 1, y' = x                    | Every term of the system has to hold one of the functions x, y: ",
            "x' = t*x, y' = x                  | The coefficients of the system can only be fractions or square roots: ",
            "x' + y' = x, x' + y' = y          | This system cannot be solved for x', y': ",
            "x' = y, y' = z, z' = x + y        | An eigenvalue of this system has no form with fractions and square roots: ",
            "x' = -6y, y' = x, z' = (1/2 - sqrt(2))*z | An eigenvalue of this system has no form with fractions and square roots: ",
            "x' = sqrt(2)*x, y' = y, z' = 2z   | An eigenvalue of this system has no form with fractions and square roots: ",
            "x' = sqrt(3)*y, y' = sqrt(3)*x + sqrt(2)*y | Different square roots meet in the solution of this system: "})
        void otherSystemsAreRefused(final String system, final String message) {
            assertEquals(message + (message.endsWith(" ") ? "" : " ") + system, assertThrows(UnsupportedOperationException.class,
                    () -> DifferentialSystem.parse(system).solve()).getMessage());
        }
    }

    @Nested
    class Parsing {

        @ParameterizedTest
        @ValueSource(strings = {"x' = x + 2y, y' = 3x", "x'=x+2y;y'=3x", "x' = x + 2y\ny' = 3x\n", "dx/dt = x + 2y, dy/dt = 3x",
            "x'(t) = x(t) + 2y(t), y'(t) = 3x(t)", "x\u2019 = x + 2y, 3x = y\u2032"})
        void readsEveryWayToWriteASystem(final String text) {
            final DifferentialSystem system = DifferentialSystem.parse(text);
            assertEquals(List.of("x", "y"), system.functionNames());
            assertEquals("t", system.variableName());
            assertEquals(DifferentialSystem.parse("x' = x + 2y, y' = 3x").solve(), system.solve());
            assertEquals(text.strip(), system.toString());
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "dx/ds = y, y' = x        | s",
            "x' = y + 0*r, y' = x     | r",
            "x' = y, y' = x + sin(s)  | s",
            "s' = y(p), y' = cos(s)   | p",
            "t' = x, x' = t           | s",
            "t' = y, y' = t           | x",
            "x' = y                   | y",
            "x' = x(y), y' = x        | t",
            "dx/dC = x                | C"})
        void findsTheVariable(final String text, final String variable) {
            assertEquals(variable, DifferentialSystem.parse(text).variableName());
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            "x = 3                | A system of differential equations needs derivatives, such as x' or dx/dt | 0",
            "x' = y, y'' = x      | A system can only hold first derivatives. Give x' a name of its own, such as v, "
                    + "and write x'' as v' | 8",
            "d^2x/dt^2 = y, y' = x| A system can only hold first derivatives. Give x' a name of its own, such as v, "
                    + "and write x'' as v' | 0",
            "x' = y, y' = x, x = y| Expected one equation for each function with a derivative, but found 3 equations for "
                    + "x, y | 0",
            "x' + y' = x          | Expected one equation for each function with a derivative, but found 1 equation for "
                    + "x, y | 0",
            "x' = y, y' = a + b   | Expected one variable besides x, y, but found a and b | 17",
            "dx/dt = y, dy/ds = x | Expected one variable besides x, y, but found t and s | 15",
            "dx/dy = y, y' = x    | The function y cannot be the variable | 4",
            "e' = x, x' = 1       | The letter e is the number 2.718..., so it cannot name an unknown function | 0",
            "x' = y, y' < x       | Expected '=' in a differential equation but found '<' | 11",
            "x' = y, y' = (x      | Expected | -1",
            "x' = y, y' = \u03b1  | Unexpected character '\u03b1' | 13",
            "a'=a,b'=b,c'=c,d'=d,f'=f,g'=g,h'=h,i'=i,j'=j,k'=k,l'=l | A system can have at most 10 functions | 50"})
        void pointsOutWhatIsWrong(final String text, final String problem, final int index) {
            final ParseException e = assertThrows(ParseException.class, () -> DifferentialSystem.parse(text));
            assertTrue(e.getMessage().startsWith(problem), e.getMessage());
            assertEquals(text, e.getInput());
            if (index >= 0) {
                assertEquals(index, e.getIndex());
            }
        }

        @Test
        void refusesNoText() {
            assertThrows(NullPointerException.class, () -> DifferentialSystem.parse(null));
        }
    }
}
