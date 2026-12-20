package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RowReductionStepsTests {

    private static List<String> rules(final List<Step> steps) {
        return steps.stream().map(Step::rule).toList();
    }

    @Test
    void reducesATwoByThreeMatrixInFractions() {
        final Solution<Matrix> solution = Matrix.of(new double[]{2, 1, 5}, new double[]{4, 3, 6})
                .reducedRowEchelonFormWithSteps();
        assertTrue(solution.result().equalsWithin(Matrix.of(new double[]{1, 0, 4.5}, new double[]{0, 1, -4}), 1e-15));
        final List<Step> steps = solution.steps();
        assertEquals(List.of("rref.start", "rref.pivot", "rref.pivot", "rref.done"), rules(steps));

        final Step start = steps.get(0);
        assertEquals("\\begin{bmatrix} 2 & 1 & 5 \\\\ 4 & 3 & 6 \\end{bmatrix}", start.latex());
        assertEquals(Map.of("size", "2 \u00d7 3"), start.values());

        final Step first = steps.get(1);
        assertEquals("\\begin{bmatrix} 1 & \\frac{1}{2} & \\frac{5}{2} \\\\ 0 & 1 & -4 \\end{bmatrix}", first.latex());
        assertEquals(Map.of("column", "1", "row", "1"), first.values());
        assertEquals(List.of("rref.scale", "rref.subtract"), rules(first.substeps()));
        assertEquals("R_{1} \\to \\frac{1}{2}R_{1}", first.substeps().get(0).latex());
        assertEquals(Map.of("row", "1", "pivot", "2"), first.substeps().get(0).values());
        assertEquals("R_{2} \\to R_{2} - 4R_{1}", first.substeps().get(1).latex());
        assertEquals(Map.of("row", "2", "entry", "4", "column", "1", "multiple", "4", "pivotRow", "1"),
                first.substeps().get(1).values());

        final Step second = steps.get(2);
        assertEquals("\\begin{bmatrix} 1 & 0 & \\frac{9}{2} \\\\ 0 & 1 & -4 \\end{bmatrix}", second.latex());
        // The pivot is already 1, so only the entry above it is cleared
        assertEquals(List.of("rref.subtract"), rules(second.substeps()));
        assertEquals("R_{1} \\to R_{1} - \\frac{1}{2}R_{2}", second.substeps().get(0).latex());
        assertEquals("1/2", second.substeps().get(0).values().get("multiple"));

        assertEquals("\\operatorname{rank} = 2", steps.get(3).latex());
        assertEquals(Map.of("rank", "2"), steps.get(3).values());
    }

    @Test
    void swapsRowsWhenThePivotPositionIsZero() {
        final List<Step> steps = Matrix.of(new double[]{0, 1}, new double[]{0, 0}, new double[]{3, 1})
                .reducedRowEchelonFormWithSteps().steps();
        final Step first = steps.get(1);
        // The first entry that is not 0 is in row 3, so rows 1 and 3 swap
        assertEquals(List.of("rref.swap", "rref.scale"), rules(first.substeps()));
        assertEquals("R_{1} \\leftrightarrow R_{3}", first.substeps().get(0).latex());
        assertEquals(Map.of("first", "1", "second", "3", "column", "1"), first.substeps().get(0).values());
        assertEquals("R_{1} \\to \\frac{1}{3}R_{1}", first.substeps().get(1).latex());
        assertEquals("\\begin{bmatrix} 1 & \\frac{1}{3} \\\\ 0 & 0 \\\\ 0 & 1 \\end{bmatrix}", first.latex());
        // Column 2: row 2 is 0, so rows 2 and 3 swap, then the entry 1/3 above is cleared
        final Step second = steps.get(2);
        assertEquals(List.of("rref.swap", "rref.subtract"), rules(second.substeps()));
        assertEquals("R_{2} \\leftrightarrow R_{3}", second.substeps().get(0).latex());
        assertEquals("\\begin{bmatrix} 1 & 0 \\\\ 0 & 1 \\\\ 0 & 0 \\end{bmatrix}", second.latex());
        assertEquals(Map.of("rank", "2"), steps.get(3).values());
    }

    @Test
    void addsARowToClearANegativeEntry() {
        final Step first = Matrix.of(new double[]{1, 2}, new double[]{-3, 1}).reducedRowEchelonFormWithSteps()
                .steps().get(1);
        assertEquals(List.of("rref.add"), rules(first.substeps()));
        final Step add = first.substeps().get(0);
        assertEquals("R_{2} \\to R_{2} + 3R_{1}", add.latex());
        assertEquals(Map.of("row", "2", "entry", "-3", "column", "1", "multiple", "3", "pivotRow", "1"), add.values());
        assertEquals("\\begin{bmatrix} 1 & 2 \\\\ 0 & 7 \\end{bmatrix}", first.latex());
    }

    @Test
    void aMultipleOfOneIsWrittenWithoutTheOne() {
        final Step first = Matrix.of(new double[]{1, 2}, new double[]{1, 1}, new double[]{-1, 0})
                .reducedRowEchelonFormWithSteps().steps().get(1);
        assertEquals("R_{2} \\to R_{2} - R_{1}", first.substeps().get(0).latex());
        assertEquals("R_{3} \\to R_{3} + R_{1}", first.substeps().get(1).latex());
    }

    @Test
    void aPivotOfMinusOneNegatesTheRow() {
        final Step scale = Matrix.of(new double[]{-1, 2}).reducedRowEchelonFormWithSteps().steps().get(1)
                .substeps().get(0);
        assertEquals("R_{1} \\to -R_{1}", scale.latex());
        assertEquals(Map.of("row", "1", "pivot", "-1"), scale.values());
    }

    @Test
    void aNegativeFractionPivot() {
        final Solution<Matrix> solution = Matrix.of(new double[]{-1.5, 3}).reducedRowEchelonFormWithSteps();
        final Step scale = solution.steps().get(1).substeps().get(0);
        assertEquals("R_{1} \\to -\\frac{2}{3}R_{1}", scale.latex());
        assertEquals("-3/2", scale.values().get("pivot"));
        assertEquals(Matrix.of(new double[]{1, -2}), solution.result());
    }

    @Test
    void columnsWithoutAPivotAreSkipped() {
        final List<Step> steps = Matrix.of(new double[]{0, 1, 2, 3}, new double[]{0, 2, 4, 7})
                .reducedRowEchelonFormWithSteps().steps();
        assertEquals(List.of("rref.start", "rref.noPivot", "rref.pivot", "rref.noPivot", "rref.pivot", "rref.done"),
                rules(steps));
        assertEquals("", steps.get(1).latex());
        assertEquals(Map.of("column", "1", "row", "1"), steps.get(1).values());
        assertEquals(Map.of("column", "3", "row", "2"), steps.get(3).values());
        assertEquals(Map.of("column", "4", "row", "2"), steps.get(4).values());
        assertEquals("\\begin{bmatrix} 0 & 1 & 2 & 0 \\\\ 0 & 0 & 0 & 1 \\end{bmatrix}", steps.get(4).latex());
    }

    @Test
    void stopsOnceEveryRowHasAPivot() {
        // Columns 3 and 4 come after the last row's pivot, so no step looks at them
        final List<Step> steps = Matrix.of(new double[]{1, 0, 5, 6}, new double[]{0, 1, 7, 8})
                .reducedRowEchelonFormWithSteps().steps();
        assertEquals(List.of("rref.start", "rref.pivot", "rref.pivot", "rref.done"), rules(steps));
        assertTrue(steps.get(1).substeps().isEmpty());
        assertTrue(steps.get(2).substeps().isEmpty());
    }

    @Test
    void theZeroMatrixHasRankZero() {
        final Solution<Matrix> solution = Matrix.zero(2, 2).reducedRowEchelonFormWithSteps();
        assertEquals(Matrix.zero(2, 2), solution.result());
        assertEquals(List.of("rref.start", "rref.noPivot", "rref.noPivot", "rref.done"), rules(solution.steps()));
        assertEquals("\\operatorname{rank} = 0", solution.steps().get(3).latex());
    }

    @Test
    void decimalsAreReadAsWritten() {
        // 0.1 + 0.2 is not 0.3 in doubles, but 1/10 + 2/10 is 3/10, so the rows are dependent
        final Solution<Matrix> solution = Matrix.of(new double[]{0.1, 0.2}, new double[]{0.3, 0.6})
                .reducedRowEchelonFormWithSteps();
        assertEquals("\\begin{bmatrix} \\frac{1}{10} & \\frac{1}{5} \\\\ \\frac{3}{10} & \\frac{3}{5} \\end{bmatrix}",
                solution.steps().get(0).latex());
        assertEquals("R_{1} \\to 10R_{1}", solution.steps().get(1).substeps().get(0).latex());
        assertEquals("R_{2} \\to R_{2} - \\frac{3}{10}R_{1}", solution.steps().get(1).substeps().get(1).latex());
        assertEquals(Map.of("rank", "1"), solution.steps().get(3).values());
        assertEquals(Matrix.of(new double[]{1, 2}, new double[]{0, 0}), solution.result());
    }

    @Test
    void agreesWithTheFloatingPointFormOnAnInvertibleMatrix() {
        final Matrix matrix = Matrix.of(new double[]{2, -1, 0}, new double[]{-1, 2, -1}, new double[]{0, -1, 2});
        final Solution<Matrix> solution = matrix.reducedRowEchelonFormWithSteps();
        assertEquals(Matrix.identity(3), solution.result());
        assertEquals("\\operatorname{rank} = 3", solution.steps().get(solution.steps().size() - 1).latex());
    }

    @Test
    void everyStepCanBeExplained() {
        final Matrix matrix = Matrix.of(new double[]{0, 2, -4}, new double[]{0, 0, 0}, new double[]{3, -1, 1},
                new double[]{6, 1, 2});
        for (final Step step : matrix.reducedRowEchelonFormWithSteps().steps()) {
            for (final Step each : step.hasSubsteps() ? step.substeps() : List.of(step)) {
                final String explanation = Explanations.of(each);
                assertFalse(explanation.contains("{"), explanation);
                assertFalse(explanation.contains("\\"), explanation);
            }
            assertFalse(Explanations.of(step).contains("{"));
        }
        assertEquals("Row 1 has -1/3 in column 2, so add 1/3 times row 2 to it to make that entry 0.",
                Explanations.of(matrix.reducedRowEchelonFormWithSteps().steps().get(2).substeps().get(2)));
    }

    @Test
    void theResultOverflowingADoubleThrows() {
        // Dividing by the tiny pivot gives an entry far beyond the largest double
        final Matrix matrix = Matrix.of(new double[]{Double.MIN_VALUE, Double.MAX_VALUE});
        assertThrows(ArithmeticException.class, matrix::reducedRowEchelonFormWithSteps);
    }

    @Test
    @Timeout(20)
    void aLargeMatrixIsReducedExactly() {
        // A 60 × 61 matrix of random whole numbers from -9 to 9: its fractions grow large but stay exact
        final Random random = new Random(7);
        final int size = 60;
        final double[][] rows = new double[size][size + 1];
        for (final double[] row : rows) {
            for (int j = 0; j <= size; j++) {
                row[j] = random.nextInt(19) - 9;
            }
        }
        final Matrix matrix = Matrix.of(rows);
        final Solution<Matrix> solution = matrix.reducedRowEchelonFormWithSteps();
        assertTrue(solution.result().equalsWithin(matrix.reducedRowEchelonForm(), 1e-9));
        assertEquals(Map.of("rank", "60"), solution.steps().get(solution.steps().size() - 1).values());
        // One start step, one step per pivot and the last step
        assertEquals(size + 2, solution.steps().size());
    }
}
