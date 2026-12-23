package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.statistics.HypothesisTest.Alternative;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/** Chi-squared tests about counts, with the work behind them, the way it is done by hand. */
final class CountHypotheses {

    /** How much every count should be expected to be, at least, for the chi-squared distribution to fit well. */
    private static final ExactNumber ENOUGH = ExactNumber.of(5);

    /** Goes between two rows of a LaTeX array. */
    private static final String NEW_ROW = " \\\\ ";
    /** Goes between two rows that can hold fractions, which need more room. */
    private static final String NEW_TALL_ROW = " \\\\[0.5em] ";

    private CountHypotheses() {
    }

    /** {@return the test of {@link HypothesisTest#ofCountsWithSteps(long[])}} */
    static Solution<HypothesisTest> counts(final long[] observed) {
        return counts(observed, observed == null ? null
                : Collections.nCopies(observed.length, ExactNumber.ONE));
    }

    /** {@return the test of {@link HypothesisTest#ofCountsWithSteps(long[], List)}} */
    static Solution<HypothesisTest> counts(final long[] observed, final List<ExactNumber> shares) {
        if (observed == null || shares == null || observed.length < 2 || observed.length != shares.size()) {
            throw new IllegalArgumentException("A test needs at least two counts, and a share for each of them");
        }
        for (final ExactNumber share : shares) {
            Fractions.requireFraction(share);
            if (share.signum() <= 0) {
                throw new IllegalArgumentException("A share is above 0, not " + share);
            }
        }
        final List<ExactNumber> counts = exact(observed);
        final ExactNumber total = total(counts);
        final ExactNumber part = total.divide(DataSet.sum(shares));
        final List<ExactNumber> expected = shares.stream().map(part::multiply).toList();
        final int degrees = observed.length - 1;
        return solution(counts, expected, degrees, List.of(
                Step.of("test.claimCounts", ""),
                Step.of("test.expectedCounts", "\\begin{array}{r|" + DataSetSteps.columns(observed.length)
                        + "} \\text{observed} & " + row(counts) + NEW_TALL_ROW + "\\text{expected} & " + row(expected)
                        + " \\end{array}", Map.of("total", total.toString()))),
                Step.of("test.degreesCounts", observed.length + " - 1 = " + degrees,
                        Map.of("degrees", Integer.toString(degrees))));
    }

    /** {@return the test of {@link HypothesisTest#ofTableWithSteps(long[][])}} */
    static Solution<HypothesisTest> table(final long[][] observed) {
        if (observed == null || observed.length < 2 || observed[0] == null || observed[0].length < 2) {
            throw new IllegalArgumentException("A table needs at least two rows and two columns");
        }
        final int width = observed[0].length;
        final List<List<ExactNumber>> rows = new ArrayList<>();
        for (final long[] row : observed) {
            if (row == null || row.length != width) {
                throw new IllegalArgumentException("Every row of the table needs " + width + " counts");
            }
            rows.add(exact(row));
        }
        final List<ExactNumber> rowTotals = rows.stream().map(CountHypotheses::total).toList();
        final List<ExactNumber> columnTotals = IntStream.range(0, width)
                .mapToObj(column -> total(rows.stream().map(row -> row.get(column)).toList())).toList();
        final ExactNumber total = DataSet.sum(rowTotals);
        final List<List<ExactNumber>> expected = rowTotals.stream().map(rowTotal -> columnTotals.stream()
                .map(columnTotal -> rowTotal.multiply(columnTotal).divide(total)).toList()).toList();
        final int degrees = Math.multiplyExact(rows.size() - 1, width - 1);
        return solution(rows.stream().flatMap(List::stream).toList(), expected.stream().flatMap(List::stream).toList(),
                degrees, List.of(
                        Step.of("test.claimTable", ""),
                        Step.of("test.totals", "\\begin{array}{" + DataSetSteps.columns(width) + "|c} "
                                + DataSetSteps.shortened(IntStream.range(0, rows.size()).boxed().toList(),
                                        i -> row(rows.get(i)) + " & " + rowTotals.get(i).toLatex(), "\\vdots", NEW_ROW)
                                + " \\\\ \\hline " + row(columnTotals) + " & " + total.toLatex() + " \\end{array}",
                                Map.of("total", total.toString())),
                        Step.of("test.expectedTable", "\\begin{array}{" + DataSetSteps.columns(width) + "} "
                                + DataSetSteps.shortened(expected, CountHypotheses::row, "\\vdots", NEW_TALL_ROW)
                                + " \\end{array}", Map.of("total", total.toString()))),
                Step.of("test.degreesTable", "\\left(" + rows.size() + " - 1\\right) \\cdot \\left(" + width
                        + " - 1\\right) = " + degrees, Map.of("degrees", Integer.toString(degrees))));
    }

    private static Solution<HypothesisTest> solution(final List<ExactNumber> observed, final List<ExactNumber> expected,
                                                     final int degrees, final List<Step> firstSteps,
                                                     final Step degreesStep) {
        final List<Integer> positions = IntStream.range(0, observed.size()).boxed().toList();
        final ExactNumber statistic = DataSet.sum(positions.stream().map(i -> {
            final ExactNumber distance = observed.get(i).subtract(expected.get(i));
            return distance.multiply(distance).divide(expected.get(i));
        }).toList());
        final HypothesisTest test = new HypothesisTest(statistic, new ChiSquaredDistribution(degrees),
                Alternative.GREATER);
        final List<Step> steps = new ArrayList<>(firstSteps);
        steps.add(Step.of("test.chiSquared", "\\chi^2 = " + DataSetSteps.shortened(positions, i -> "\\frac{"
                + DataSetSteps.difference(observed.get(i), expected.get(i)) + "^2}{" + expected.get(i).toLatex() + "}",
                "\\cdots", " + ") + ProbabilityLatex.equal(statistic)));
        steps.add(degreesStep);
        steps.add(HypothesisSteps.pValue(test, "X"));
        if (expected.stream().anyMatch(count -> count.subtract(ENOUGH).signum() < 0)) {
            steps.add(Step.of("test.smallCounts", ""));
        }
        return new Solution<>(test, steps);
    }

    /** {@return the counts as exact numbers, after checking that none is below 0} */
    private static List<ExactNumber> exact(final long[] counts) {
        if (Arrays.stream(counts).anyMatch(count -> count < 0)) {
            throw new IllegalArgumentException("A count is 0 or more, not as in " + Arrays.toString(counts));
        }
        return Arrays.stream(counts).mapToObj(ExactNumber::of).toList();
    }

    /** {@return the sum of the counts, after checking that they are not all 0} */
    private static ExactNumber total(final List<ExactNumber> counts) {
        final ExactNumber total = DataSet.sum(counts);
        if (total.signum() == 0) {
            throw new IllegalArgumentException("The counts of a test, or of a row or column of a table, are not all 0");
        }
        return total;
    }

    /** {@return the numbers as one row of a LaTeX array} */
    private static String row(final List<ExactNumber> numbers) {
        return DataSetSteps.shortened(numbers, ExactNumber::toLatex, "\\cdots", " & ");
    }
}
