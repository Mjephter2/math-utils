package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataSetCenterStepsTests {

    private static List<String> rules(final Solution<?> solution) {
        return solution.steps().stream().map(Step::rule).toList();
    }

    private static List<String> latex(final Solution<?> solution) {
        return solution.steps().stream().map(Step::latex).toList();
    }

    private static String lastExplanation(final Solution<?> solution) {
        return Explanations.of(solution.steps().get(solution.steps().size() - 1));
    }

    private static DataSet upTo(final long n) {
        return DataSet.of(LongStream.rangeClosed(1, n).mapToObj(ExactNumber::of).toList());
    }

    @Nested
    class Mean {

        @Test
        void addsAndDivides() {
            final DataSet data = DataSet.of(1, 2, 2);
            final Solution<ExactNumber> solution = data.meanWithSteps();
            assertEquals(data.mean(), solution.result());
            assertEquals(List.of("mean.add", "mean.divide"), rules(solution));
            assertEquals(List.of("1 + 2 + 2 = 5", "\\bar{x} = \\frac{5}{3}"), latex(solution));
            assertEquals("Divide the sum by how many numbers there are, 3. This is the mean.",
                    lastExplanation(solution));
        }

        @Test
        void simplifiesTheQuotient() {
            assertEquals("\\bar{x} = \\frac{10}{4} = \\frac{5}{2}",
                    DataSet.of(1, 2, 3, 4).meanWithSteps().steps().get(1).latex());
        }

        @Test
        void negativeNumbersAreInParentheses() {
            assertEquals("\\left(-1\\right) + 3 + \\left(-\\frac{1}{2}\\right) = \\frac{3}{2}",
                    DataSet.of(-1, 3, -0.5).meanWithSteps().steps().get(0).latex());
        }

        @Test
        void oneNumberIsItsOwnMeanAndMedian() {
            final Solution<ExactNumber> mean = DataSet.of(7).meanWithSteps();
            assertEquals(ExactNumber.of(7), mean.result());
            assertEquals(List.of("\\bar{x} = 7"), latex(mean));
            assertEquals("There is only one number, so it is the mean.", lastExplanation(mean));
            final Solution<ExactNumber> median = DataSet.of(7).medianWithSteps();
            assertEquals(ExactNumber.of(7), median.result());
            assertEquals(List.of("7"), latex(median));
            assertEquals("There is only one number, so it is the median.", lastExplanation(median));
        }

        @Test
        void aLongListIsShortened() {
            assertTrue(upTo(20).meanWithSteps().steps().get(0).latex().endsWith(" + 18 + 19 + 20 = 210"));
            assertEquals("1 + 2 + 3 + 4 + 5 + 6 + 7 + 8 + 9 + 10 + \\cdots + 21 = 231",
                    upTo(21).meanWithSteps().steps().get(0).latex());
        }
    }

    @Nested
    class Median {

        @Test
        void anOddCountHasANumberInTheMiddle() {
            final Solution<ExactNumber> solution = DataSet.of(9, 1, 3).medianWithSteps();
            assertEquals("3", solution.result().toString());
            assertEquals(List.of("median.sort", "median.middle"), rules(solution));
            assertEquals(List.of("1,\\; 3,\\; 9", "3"), latex(solution));
            assertEquals("There are 3 numbers, which is odd, so one of them is in the middle: number 2 in the "
                    + "sorted list. It is the median.", lastExplanation(solution));
        }

        @Test
        void anEvenCountHasTwo() {
            final Solution<ExactNumber> solution = DataSet.of(4, 1, 3, 2).medianWithSteps();
            assertEquals("5/2", solution.result().toString());
            assertEquals(List.of("median.sort", "median.halfway"), rules(solution));
            assertEquals(List.of("1,\\; 2,\\; 3,\\; 4", "\\frac{2 + 3}{2} = \\frac{5}{2}"), latex(solution));
        }

        @Test
        void aNegativeSecondNumberIsInParentheses() {
            assertEquals("\\frac{-3 + \\left(-1\\right)}{2} = -2",
                    DataSet.of(-1, -3).medianWithSteps().steps().get(1).latex());
        }

        @Test
        void aLongListIsShortened() {
            assertEquals("1,\\; 2,\\; 3,\\; 4,\\; 5,\\; 6,\\; 7,\\; 8,\\; 9,\\; 10,\\; \\ldots,\\; 30",
                    upTo(30).medianWithSteps().steps().get(0).latex());
        }
    }

    @Nested
    class Modes {

        @Test
        void oneNumberAppearsMostOften() {
            final Solution<List<ExactNumber>> solution = DataSet.of(2, 0.5, 2).modesWithSteps();
            assertEquals("[2]", solution.result().toString());
            assertEquals(List.of("mode.count", "mode.one"), rules(solution));
            assertEquals(List.of("\\begin{array}{r|cc} \\text{number} & \\frac{1}{2} & 2 \\\\ \\hline "
                    + "\\text{times} & 1 & 2 \\end{array}", "2"), latex(solution));
            assertEquals("2 appears 2 times, more often than any other number, so it is the mode.",
                    lastExplanation(solution));
        }

        @Test
        void severalNumbersTie() {
            final Solution<List<ExactNumber>> solution = DataSet.of(3, 1, 2, 3, 1).modesWithSteps();
            assertEquals(List.of("mode.count", "mode.several"), rules(solution));
            assertEquals("1,\\; 3", latex(solution).get(1));
            assertEquals("These 2 numbers each appear 2 times, more often than the others, so all of them are "
                    + "modes.", lastExplanation(solution));
        }

        @Test
        void allNumbersAreTheSame() {
            final Solution<List<ExactNumber>> solution = DataSet.of(5, 5).modesWithSteps();
            assertEquals(List.of("mode.count", "mode.same"), rules(solution));
            assertEquals("5", latex(solution).get(1));
        }

        @Test
        void thereIsNoMode() {
            final Solution<List<ExactNumber>> solution = DataSet.of(1, 2, 3).modesWithSteps();
            assertEquals(List.of(), solution.result());
            assertEquals(List.of("mode.count", "mode.none"), rules(solution));
            assertEquals("", latex(solution).get(1));
        }

        @Test
        void aLongTableIsShortened() {
            assertEquals("\\begin{array}{r|cccccccccccc} \\text{number} & 1 & 2 & 3 & 4 & 5 & 6 & 7 & 8 & 9 & 10 "
                    + "& \\cdots & 21 \\\\ \\hline \\text{times} & 1 & 1 & 1 & 1 & 1 & 1 & 1 & 1 & 1 & 1 & \\cdots "
                    + "& 1 \\end{array}", upTo(21).modesWithSteps().steps().get(0).latex());
        }
    }

    @Nested
    class Range {

        @Test
        void subtractsTheSmallestFromTheLargest() {
            final Solution<ExactNumber> solution = DataSet.of(2.5, -1, 4).rangeWithSteps();
            assertEquals("5", solution.result().toString());
            assertEquals(List.of("4 - \\left(-1\\right) = 5"), latex(solution));
            assertEquals("Subtract the smallest number, -1, from the largest, 4. The difference is the range.",
                    lastExplanation(solution));
        }
    }

    @Test
    @Timeout(20)
    void aMillionNumbersGiveShortSteps() {
        final DataSet data = upTo(1_000_000);
        for (final Solution<?> solution : List.of(data.meanWithSteps(), data.medianWithSteps(),
                data.modesWithSteps(), data.rangeWithSteps())) {
            assertTrue(latex(solution).stream().allMatch(text -> text.length() < 250));
        }
    }
}
