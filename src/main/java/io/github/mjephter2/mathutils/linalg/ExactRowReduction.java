package io.github.mjephter2.mathutils.linalg;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.internal.ExactComplex;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gauss–Jordan elimination done by hand: in exact fractions, one row operation at a time, with
 * each operation recorded as a step.
 *
 * <p>An entry of a {@link Matrix} is read as the number it is written as
 * ({@link ExactNumber#of(double)}), so 0.5 is 1/2. Columns are taken left to right. The pivot of a
 * column is the first entry at or below the current row that is not 0, so rows are only swapped when
 * the entry in place is 0.</p>
 */
final class ExactRowReduction {

    private final int rows;
    private final int columns;
    private final ExactComplex[][] a;
    private final boolean withSteps;
    /** The steps, one for each column looked at. */
    private final List<Step> steps = new ArrayList<>();
    /** The column of each row's leading 1. */
    private final List<Integer> pivots = new ArrayList<>();

    /**
     * Reduces a matrix.
     * @param entries the entries, row by row; the reduction changes this array
     * @param withSteps whether to write down the steps
     */
    ExactRowReduction(final ExactComplex[][] entries, final boolean withSteps) {
        this.rows = entries.length;
        this.columns = entries[0].length;
        this.a = entries;
        this.withSteps = withSteps;
        reduce();
    }

    /** {@return the entries of a matrix, each read as the number it is written as} */
    static ExactComplex[][] entries(final Matrix matrix) {
        final ExactComplex[][] entries = new ExactComplex[matrix.rows()][matrix.columns()];
        for (int i = 0; i < matrix.rows(); i++) {
            for (int j = 0; j < matrix.columns(); j++) {
                entries[i][j] = ExactComplex.real(ExactNumber.of(matrix.get(i, j)));
            }
        }
        return entries;
    }

    /** {@return the steps: {@code rref.pivot} or {@code rref.noPivot} for each column looked at} */
    List<Step> steps() {
        return this.steps;
    }

    /** {@return the column of the leading 1 of each row that has one, from the top} */
    List<Integer> pivots() {
        return this.pivots;
    }

    /**
     * {@return the reduced row echelon form of the matrix with the steps that reach it}
     * @throws ArithmeticException when an entry of the result overflows a {@code double}
     */
    static Solution<Matrix> of(final Matrix matrix) {
        final ExactComplex[][] a = entries(matrix);
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.of("rref.start", latex(a), values("size", matrix.rows() + " \u00d7 " + matrix.columns())));
        final ExactRowReduction reduction = new ExactRowReduction(a, true);
        steps.addAll(reduction.steps);
        final int rank = reduction.pivots.size();
        steps.add(Step.of("rref.done", "\\operatorname{rank} = " + rank, values("rank", Integer.toString(rank))));
        final double[] entries = Arrays.stream(a).flatMap(Arrays::stream).mapToDouble(x -> x.re().doubleValue()).toArray();
        return new Solution<>(Matrix.result(matrix.rows(), matrix.columns(), entries,
                "The reduced row echelon form"), steps);
    }

    private void reduce() {
        for (int c = 0; c < this.columns && this.pivots.size() < this.rows; c++) {
            final int r = this.pivots.size();
            int pivotRow = r;
            while (pivotRow < this.rows && this.a[pivotRow][c].isZero()) {
                pivotRow++;
            }
            if (pivotRow == this.rows) {
                this.steps.add(Step.of("rref.noPivot", "", values("column", number(c), "row", number(r))));
                continue;
            }
            final List<Step> operations = new ArrayList<>();
            if (pivotRow != r) {
                final ExactComplex[] row = this.a[r];
                this.a[r] = this.a[pivotRow];
                this.a[pivotRow] = row;
                operations.add(Step.of("rref.swap", row(r) + " \\leftrightarrow " + row(pivotRow),
                        values("first", number(r), "second", number(pivotRow), "column", number(c))));
            }
            final ExactComplex pivot = this.a[r][c];
            if (!pivot.equals(ExactComplex.ONE)) {
                final ExactComplex scale = pivot.inverse();
                for (int j = c; j < this.columns; j++) {
                    this.a[r][j] = this.a[r][j].multiply(scale);
                }
                if (this.withSteps) {
                    operations.add(Step.of("rref.scale", row(r) + " \\to " + coefficient(scale) + row(r),
                            values("row", number(r), "pivot", pivot.toString())));
                }
            }
            for (int i = 0; i < this.rows; i++) {
                final ExactComplex factor = this.a[i][c];
                if (i == r || factor.isZero()) {
                    continue;
                }
                for (int j = c; j < this.columns; j++) {
                    this.a[i][j] = this.a[i][j].subtract(factor.multiply(this.a[r][j]));
                }
                if (this.withSteps) {
                    operations.add(rowOperation(i, c, r, factor));
                }
            }
            if (this.withSteps) {
                this.steps.add(new Step("rref.pivot", latex(this.a), values("column", number(c), "row", number(r)),
                        operations));
            }
            this.pivots.add(c);
        }
    }

    /** {@return the step that takes the factor times row r from row i, to clear its entry in column c} */
    private static Step rowOperation(final int i, final int c, final int r, final ExactComplex factor) {
        // -2 and -i are added as 2 and i
        final boolean subtract = !factor.toString().startsWith("-");
        final ExactComplex multiple = subtract ? factor : factor.negate();
        return Step.of(subtract ? "rref.subtract" : "rref.add",
                row(i) + " \\to " + row(i) + (subtract ? " - " : " + ") + coefficient(multiple) + row(r),
                values("row", number(i), "entry", factor.toString(), "column", number(c),
                        "multiple", multiple.toString(), "pivotRow", number(r)));
    }

    /** {@return a matrix in LaTeX, with exact entries} */
    static String latex(final ExactComplex[][] a) {
        final StringBuilder latex = new StringBuilder("\\begin{bmatrix}");
        for (int i = 0; i < a.length; i++) {
            latex.append(i == 0 ? " " : " \\\\ ");
            for (int j = 0; j < a[i].length; j++) {
                latex.append(j == 0 ? "" : " & ").append(a[i][j].toLatex());
            }
        }
        return latex.append(" \\end{bmatrix}").toString();
    }

    /** {@return row i (counted from 0) as LaTeX, such as R_{1}} */
    private static String row(final int i) {
        return "R_{" + (i + 1) + "}";
    }

    /**
     * {@return the number put in front of a row or an unknown: nothing for 1, a minus sign for -1, and a sum in
     * parentheses}
     */
    static String coefficient(final ExactComplex number) {
        if (number.equals(ExactComplex.ONE)) {
            return "";
        }
        final String latex = number.toLatex();
        return number.equals(ExactComplex.ONE.negate()) ? "-"
                : latex.contains(" ") ? "\\left(" + latex + "\\right)" : latex;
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
