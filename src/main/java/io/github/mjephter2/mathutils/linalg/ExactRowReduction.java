package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gauss–Jordan elimination done by hand: in exact fractions, one row operation at a time, with
 * each operation recorded as a step.
 *
 * <p>Each entry is read as the number it is written as ({@link ExactNumber#of(double)}), so 0.5 is
 * 1/2. Columns are taken left to right. The pivot of a column is the first entry at or below the
 * current row that is not 0, so rows are only swapped when the entry in place is 0.</p>
 */
final class ExactRowReduction {

    private final int rows;
    private final int columns;
    private final ExactNumber[][] a;

    private ExactRowReduction(final Matrix matrix) {
        this.rows = matrix.rows();
        this.columns = matrix.columns();
        this.a = new ExactNumber[this.rows][this.columns];
        for (int i = 0; i < this.rows; i++) {
            for (int j = 0; j < this.columns; j++) {
                this.a[i][j] = ExactNumber.of(matrix.get(i, j));
            }
        }
    }

    /**
     * {@return the reduced row echelon form of the matrix with the steps that reach it}
     * @throws ArithmeticException when an entry of the result overflows a {@code double}
     */
    static Solution<Matrix> of(final Matrix matrix) {
        return new ExactRowReduction(matrix).reduce();
    }

    private Solution<Matrix> reduce() {
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.of("rref.start", latex(), values("size", this.rows + " \u00d7 " + this.columns)));
        int r = 0;
        for (int c = 0; c < this.columns && r < this.rows; c++) {
            int pivotRow = r;
            while (pivotRow < this.rows && this.a[pivotRow][c].signum() == 0) {
                pivotRow++;
            }
            if (pivotRow == this.rows) {
                steps.add(Step.of("rref.noPivot", "", values("column", number(c), "row", number(r))));
                continue;
            }
            final List<Step> operations = new ArrayList<>();
            if (pivotRow != r) {
                final ExactNumber[] row = this.a[r];
                this.a[r] = this.a[pivotRow];
                this.a[pivotRow] = row;
                operations.add(Step.of("rref.swap", row(r) + " \\leftrightarrow " + row(pivotRow),
                        values("first", number(r), "second", number(pivotRow), "column", number(c))));
            }
            final ExactNumber pivot = this.a[r][c];
            if (!pivot.equals(ExactNumber.ONE)) {
                final ExactNumber scale = ExactNumber.ONE.divide(pivot);
                for (int j = c; j < this.columns; j++) {
                    this.a[r][j] = this.a[r][j].multiply(scale);
                }
                operations.add(Step.of("rref.scale", row(r) + " \\to " + coefficient(scale) + row(r),
                        values("row", number(r), "pivot", pivot.toString())));
            }
            for (int i = 0; i < this.rows; i++) {
                final ExactNumber factor = this.a[i][c];
                if (i == r || factor.signum() == 0) {
                    continue;
                }
                for (int j = c; j < this.columns; j++) {
                    this.a[i][j] = this.a[i][j].subtract(factor.multiply(this.a[r][j]));
                }
                final boolean subtract = factor.signum() > 0;
                final ExactNumber multiple = subtract ? factor : factor.negate();
                operations.add(Step.of(subtract ? "rref.subtract" : "rref.add",
                        row(i) + " \\to " + row(i) + (subtract ? " - " : " + ") + coefficient(multiple) + row(r),
                        values("row", number(i), "entry", factor.toString(), "column", number(c),
                                "multiple", multiple.toString(), "pivotRow", number(r))));
            }
            steps.add(new Step("rref.pivot", latex(), values("column", number(c), "row", number(r)), operations));
            r++;
        }
        steps.add(Step.of("rref.done", "\\operatorname{rank} = " + r, values("rank", Integer.toString(r))));
        final double[] entries = new double[this.rows * this.columns];
        for (int i = 0; i < this.rows; i++) {
            for (int j = 0; j < this.columns; j++) {
                entries[i * this.columns + j] = this.a[i][j].doubleValue();
            }
        }
        return new Solution<>(Matrix.result(this.rows, this.columns, entries, "The reduced row echelon form"), steps);
    }

    /** {@return the matrix as it stands, in LaTeX, with exact entries} */
    private String latex() {
        final StringBuilder latex = new StringBuilder("\\begin{bmatrix}");
        for (int i = 0; i < this.rows; i++) {
            latex.append(i == 0 ? " " : " \\\\ ");
            for (int j = 0; j < this.columns; j++) {
                latex.append(j == 0 ? "" : " & ").append(this.a[i][j].toLatex());
            }
        }
        return latex.append(" \\end{bmatrix}").toString();
    }

    /** {@return row i (counted from 0) as LaTeX, such as R_{1}} */
    private static String row(final int i) {
        return "R_{" + (i + 1) + "}";
    }

    /** {@return the number put in front of a row: nothing for 1, a minus sign for -1} */
    private static String coefficient(final ExactNumber number) {
        if (number.equals(ExactNumber.ONE)) {
            return "";
        }
        return number.equals(ExactNumber.ONE.negate()) ? "-" : number.toLatex();
    }

    /** {@return a row or column counted from 0, as counted from 1} */
    private static String number(final int index) {
        return Integer.toString(index + 1);
    }

    private static Map<String, String> values(final String... namesAndValues) {
        final Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            values.put(namesAndValues[i], namesAndValues[i + 1]);
        }
        return values;
    }
}
