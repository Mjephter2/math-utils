package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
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
        final ExactNumber mean = data.mean();
        final String size = Integer.toString(data.size());
        final String sum = data.sum().toLatex();
        final String terms = shortened(data.values(), DataSetSteps::term, "\\cdots", " + ");
        return Solution.of(mean,
                Step.of("mean.add", data.size() == 1 ? sum : terms + " = " + sum, Map.of("size", size)),
                Step.of("mean.divide", "\\bar{x} = " + quotient(sum, size, mean), Map.of("size", size)));
    }

    /** {@return the median with its steps (see {@link DataSet#medianWithSteps()})} */
    static Solution<ExactNumber> median(final DataSet data) {
        final List<ExactNumber> sorted = data.sorted();
        final ExactNumber median = data.median();
        final int size = data.size();
        final Step sort = Step.of("median.sort", list(sorted));
        if (size % 2 == 1) {
            return Solution.of(median, sort, Step.of("median.middle", median.toLatex(),
                    Map.of("size", Integer.toString(size), "position", Integer.toString(size / 2 + 1))));
        }
        final String sum = sorted.get(size / 2 - 1).toLatex() + " + " + term(sorted.get(size / 2));
        return Solution.of(median, sort, Step.of("median.halfway", quotient(sum, "2", median),
                Map.of("size", Integer.toString(size))));
    }

    /** {@return the modes with their steps (see {@link DataSet#modesWithSteps()})} */
    static Solution<List<ExactNumber>> modes(final DataSet data) {
        final Map<ExactNumber, Integer> counts = data.frequencies();
        final List<ExactNumber> modes = data.modes();
        final List<ExactNumber> different = List.copyOf(counts.keySet());
        final int columns = different.size() > LONGEST_LIST ? BEFORE_DOTS + 2 : different.size();
        final Step count = Step.of("mode.count", "\\begin{array}{r|" + "c".repeat(columns) + "} \\text{number} & "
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

    /** {@return top / bottom = the answer in LaTeX, without the answer when it is the same fraction} */
    private static String quotient(final String top, final String bottom, final ExactNumber answer) {
        final String fraction = "\\frac{" + top + "}{" + bottom + "}";
        final String simplified = answer.toLatex();
        return fraction.equals(simplified) ? fraction : fraction + " = " + simplified;
    }

    /** {@return a number as it is written after a plus or minus sign: a negative one in parentheses} */
    private static String term(final ExactNumber value) {
        return value.signum() < 0 ? "\\left(" + value.toLatex() + "\\right)" : value.toLatex();
    }

    /** {@return the numbers in LaTeX with commas between them} */
    private static String list(final List<ExactNumber> numbers) {
        return shortened(numbers, ExactNumber::toLatex, "\\ldots", ",\\; ");
    }

    /** {@return the numbers written and joined, with dots for those between the first few and the last of a long list} */
    private static String shortened(final List<ExactNumber> numbers, final Function<ExactNumber, String> written,
                                    final String dots, final String delimiter) {
        final List<String> parts = new ArrayList<>();
        final boolean isLong = numbers.size() > LONGEST_LIST;
        numbers.subList(0, isLong ? BEFORE_DOTS : numbers.size()).forEach(value -> parts.add(written.apply(value)));
        if (isLong) {
            parts.add(dots);
            parts.add(written.apply(numbers.get(numbers.size() - 1)));
        }
        return StringUtils.join(parts, delimiter, "", "");
    }
}
