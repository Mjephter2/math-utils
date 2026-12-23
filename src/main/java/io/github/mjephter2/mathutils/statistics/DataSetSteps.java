package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.internal.StringUtils;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Shows the work behind the answers of a {@link DataSet}, the way it is done by hand. Long lists are
 * written with dots in place of the numbers in the middle.
 */
final class DataSetSteps {

    /** The longest list that is written in full. */
    private static final int LONGEST_LIST = 20;

    /** How many numbers of a longer list come before the dots; the last number comes after them. */
    private static final int BEFORE_DOTS = 10;

    private DataSetSteps() {
    }

    /** {@return the mean with its steps (see {@link DataSet#meanWithSteps()})} */
    static Solution<ExactNumber> mean(final DataSet data) {
        return mean(data, "x");
    }

    /** {@return the mean of numbers named by a letter, with its steps} */
    static Solution<ExactNumber> mean(final DataSet data, final String letter) {
        final ExactNumber mean = data.mean();
        if (data.size() == 1) {
            return Solution.of(mean, Step.of("mean.only", "\\bar{" + letter + "} = " + mean.toLatex()));
        }
        final String size = Integer.toString(data.size());
        final String sum = data.sum().toLatex();
        final String terms = shortened(data.values(), DataSetSteps::term, "\\cdots", " + ");
        return Solution.of(mean,
                Step.of("mean.add", terms + " = " + sum, Map.of("size", size)),
                Step.of("mean.divide", "\\bar{" + letter + "} = " + quotient(sum, size, mean), Map.of("size", size)));
    }

    /** {@return the median with its steps (see {@link DataSet#medianWithSteps()})} */
    static Solution<ExactNumber> median(final DataSet data) {
        final List<ExactNumber> sorted = data.sorted();
        final ExactNumber median = data.median();
        final int size = data.size();
        if (size == 1) {
            return Solution.of(median, Step.of("median.only", median.toLatex()));
        }
        final Step sort = Step.of("median.sort", list(sorted));
        final String count = Integer.toString(size);
        return Solution.of(median, sort, size % 2 == 1
                ? Step.of("median.middle", middle(sorted, median),
                        Map.of("size", count, "position", Integer.toString(size / 2 + 1)))
                : Step.of("median.halfway", middle(sorted, median), Map.of("size", count)));
    }

    /** {@return the modes with their steps (see {@link DataSet#modesWithSteps()})} */
    static Solution<List<ExactNumber>> modes(final DataSet data) {
        final Map<ExactNumber, Integer> counts = data.frequencies();
        final List<ExactNumber> modes = data.modes();
        final List<ExactNumber> different = List.copyOf(counts.keySet());
        final Step count = Step.of("mode.count", "\\begin{array}{r|" + columns(different.size()) + "} \\text{number} & "
                + shortened(different, ExactNumber::toLatex, "\\cdots", " & ") + " \\\\ \\hline \\text{times} & "
                + shortened(different, value -> counts.get(value).toString(), "\\cdots", " & ") + " \\end{array}");
        if (modes.isEmpty()) {
            return Solution.of(modes, count, Step.of("mode.none", ""));
        }
        final String found = list(modes);
        if (different.size() == 1) {
            return Solution.of(modes, count, Step.of("mode.same", found));
        }
        final String times = counts.get(modes.get(0)).toString();
        return Solution.of(modes, count, modes.size() == 1
                ? Step.of("mode.one", found, Map.of("mode", modes.get(0).toString(), "times", times))
                : Step.of("mode.several", found, Map.of("count", Integer.toString(modes.size()), "times", times)));
    }

    /** {@return the range with its step (see {@link DataSet#rangeWithSteps()})} */
    static Solution<ExactNumber> range(final DataSet data) {
        final ExactNumber range = data.range();
        return Solution.of(range, Step.of("range.subtract",
                data.max().toLatex() + " - " + term(data.min()) + " = " + range.toLatex(),
                Map.of("max", data.max().toString(), "min", data.min().toString())));
    }

    /** {@return the variance with its steps, of a sample or of a whole population} */
    static Solution<ExactNumber> variance(final DataSet data, final boolean sample) {
        return variance(data, sample, "x");
    }

    /** {@return the variance of numbers named by a letter, with its steps} */
    static Solution<ExactNumber> variance(final DataSet data, final boolean sample, final String letter) {
        final ExactNumber variance = sample ? data.sampleVariance() : data.populationVariance();
        final Solution<ExactNumber> mean = mean(data, letter);
        final int divisor = sample ? data.size() - 1 : data.size();
        final String sum = variance.multiply(ExactNumber.of(divisor)).toLatex();
        final String quotient = quotient(sum, Integer.toString(divisor), variance);
        return Solution.of(variance,
                new Step("variance.mean", "\\bar{" + letter + "} = " + mean.result().toLatex(), Map.of(), mean.steps()),
                Step.of("variance.squares", squares(data) + " = " + sum),
                sample ? Step.of("variance.sample", "s^2 = " + quotient, Map.of("divisor", Integer.toString(divisor)))
                        : Step.of("variance.population", "\\sigma^2 = " + quotient,
                                Map.of("size", Integer.toString(divisor))));
    }

    /** {@return the squares of the distances from the mean, written as a sum} */
    static String squares(final DataSet data) {
        final ExactNumber mean = data.mean();
        return shortened(data.values(), value -> difference(value, mean) + "^2", "\\cdots", " + ");
    }

    /** {@return a − b in parentheses} */
    static String difference(final ExactNumber a, final ExactNumber b) {
        return "\\left(" + a.toLatex() + " - " + term(b) + "\\right)";
    }

    /** {@return the standard deviation with its steps, of a sample or of a whole population} */
    static Solution<ExactNumber> standardDeviation(final DataSet data, final boolean sample) {
        return standardDeviation(data, sample, "x");
    }

    /** {@return the standard deviation of numbers named by a letter, with its steps} */
    static Solution<ExactNumber> standardDeviation(final DataSet data, final boolean sample, final String letter) {
        final Solution<ExactNumber> variance = variance(data, sample, letter);
        final ExactNumber deviation = variance.result().sqrt().orElseThrow();
        final String symbol = sample ? "s" : "\\sigma";
        final String root = "\\sqrt{" + variance.result().toLatex() + "}";
        final String simplified = Latex.approximateLatex(deviation);
        return Solution.of(deviation,
                new Step("deviation.variance", symbol + "^2 = " + variance.result().toLatex(), Map.of(),
                        variance.steps()),
                Step.of("deviation.root", symbol + " = "
                        + (root.equals(deviation.toLatex()) ? simplified : root + " = " + simplified)));
    }

    /** {@return the interquartile range with its steps (see {@link DataSet#interquartileRangeWithSteps()})} */
    static Solution<ExactNumber> interquartileRange(final DataSet data) {
        final ExactNumber range = data.interquartileRange();
        final List<ExactNumber> sorted = data.sorted();
        final int size = sorted.size();
        final int half = size / 2;
        final List<ExactNumber> lower = sorted.subList(0, half);
        final List<ExactNumber> upper = sorted.subList(size - half, size);
        final String halves = list(lower) + " \\;\\big|\\; " + list(upper);
        return Solution.of(range,
                Step.of("median.sort", list(sorted)),
                size % 2 == 0 ? Step.of("quartiles.halves", halves)
                        : Step.of("quartiles.halvesWithoutMiddle", halves, Map.of("middle", sorted.get(half).toString())),
                Step.of("quartiles.first", "Q_1 = " + middle(lower, data.firstQuartile())),
                Step.of("quartiles.third", "Q_3 = " + middle(upper, data.thirdQuartile())),
                Step.of("quartiles.range", "Q_3 - Q_1 = " + data.thirdQuartile().toLatex() + " - "
                        + term(data.firstQuartile()) + " = " + range.toLatex()));
    }

    /** {@return the outliers with their steps (see {@link DataSet#outliersWithSteps()})} */
    static Solution<List<ExactNumber>> outliers(final DataSet data) {
        final Solution<ExactNumber> range = interquartileRange(data);
        final List<ExactNumber> outliers = data.outliers();
        final String distance = " \\frac{3}{2} \\cdot " + range.result().toLatex() + " = ";
        return Solution.of(outliers,
                new Step("outliers.quartiles", "Q_1 = " + data.firstQuartile().toLatex() + ", \\quad Q_3 = "
                        + data.thirdQuartile().toLatex() + ", \\quad Q_3 - Q_1 = " + range.result().toLatex(), Map.of(),
                        range.steps()),
                Step.of("outliers.fences", data.firstQuartile().toLatex() + " -" + distance
                        + data.lowerFence().toLatex() + ", \\quad " + data.thirdQuartile().toLatex() + " +" + distance
                        + data.upperFence().toLatex(), Map.of("lower", data.lowerFence().toString(),
                        "upper", data.upperFence().toString())),
                outliers.isEmpty() ? Step.of("outliers.none", "") : Step.of("outliers.found", list(outliers)));
    }

    /** {@return how the median of sorted numbers is worked out, such as (2 + 3)/2 = 5/2, or just the middle number} */
    private static String middle(final List<ExactNumber> sorted, final ExactNumber median) {
        final int middle = sorted.size() / 2;
        return sorted.size() % 2 == 1 ? median.toLatex()
                : quotient(sorted.get(middle - 1).toLatex() + " + " + term(sorted.get(middle)), "2", median);
    }

    /** {@return top / bottom = the answer in LaTeX, without the answer when it is the same fraction} */
    private static String quotient(final String top, final String bottom, final ExactNumber answer) {
        final String fraction = "\\frac{" + top + "}{" + bottom + "}";
        final String simplified = answer.toLatex();
        return fraction.equals(simplified) ? fraction : fraction + " = " + simplified;
    }

    /** {@return a number as it is written after a plus or minus sign: a negative one in parentheses} */
    static String term(final ExactNumber value) {
        return value.signum() < 0 ? "\\left(" + value.toLatex() + "\\right)" : value.toLatex();
    }

    /** {@return the numbers in LaTeX with commas between them} */
    static String list(final List<ExactNumber> numbers) {
        return shortened(numbers, ExactNumber::toLatex, "\\ldots", ",\\; ");
    }

    /** {@return the centered columns of a LaTeX array with so many items in a row, which are shortened when long} */
    static String columns(final int count) {
        return "c".repeat(count > LONGEST_LIST ? BEFORE_DOTS + 2 : count);
    }

    /** {@return the items written and joined, with dots for those between the first few and the last of a long list} */
    static <T> String shortened(final List<T> items, final Function<T, String> written, final String dots,
                                final String delimiter) {
        final List<String> parts = new ArrayList<>();
        final boolean isLong = items.size() > LONGEST_LIST;
        items.subList(0, isLong ? BEFORE_DOTS : items.size()).forEach(item -> parts.add(written.apply(item)));
        if (isLong) {
            parts.add(dots);
            parts.add(written.apply(items.get(items.size() - 1)));
        }
        return StringUtils.join(parts, delimiter, "", "");
    }
}
