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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DataSetSpreadStepsTests {

    private static final DataSet ONE_TO_FOUR = DataSet.of(1, 2, 3, 4);

    private static List<String> rules(final Solution<?> solution) {
        return solution.steps().stream().map(Step::rule).toList();
    }

    private static List<String> latex(final Solution<?> solution) {
        return solution.steps().stream().map(Step::latex).toList();
    }

    private static DataSet upTo(final long n) {
        return DataSet.of(LongStream.rangeClosed(1, n).mapToObj(ExactNumber::of).toList());
    }

    @Nested
    class Variance {

        @Test
        void ofAPopulationDividesByTheCount() {
            final Solution<ExactNumber> solution = DataSet.of(1, 2, 6).populationVarianceWithSteps();
            assertEquals("14/3", solution.result().toString());
            assertEquals(List.of("variance.mean", "variance.squares", "variance.population"), rules(solution));
            assertEquals(List.of("\\bar{x} = 3",
                    "\\left(1 - 3\\right)^2 + \\left(2 - 3\\right)^2 + \\left(6 - 3\\right)^2 = 14",
                    "\\sigma^2 = \\frac{14}{3}"), latex(solution));
        }

        @Test
        void ofASampleDividesByOneLess() {
            final Solution<ExactNumber> solution = DataSet.of(1, 2, 6).sampleVarianceWithSteps();
            assertEquals("7", solution.result().toString());
            assertEquals(List.of("variance.mean", "variance.squares", "variance.sample"), rules(solution));
            assertEquals("s^2 = \\frac{14}{2} = 7", latex(solution).get(2));
            assertEquals("Divide the sum by one less than how many numbers there are, 2. This is the variance "
                    + "of a sample.", Explanations.of(solution.steps().get(2)));
        }

        @Test
        void theStepsOfTheMeanAreInside() {
            assertEquals(ONE_TO_FOUR.meanWithSteps().steps(),
                    ONE_TO_FOUR.sampleVarianceWithSteps().steps().get(0).substeps());
        }

        @Test
        void aNegativeMeanIsInParentheses() {
            assertEquals("\\left(-3 - \\left(-2\\right)\\right)^2 + \\left(-1 - \\left(-2\\right)\\right)^2 = 2",
                    latex(DataSet.of(-3, -1).populationVarianceWithSteps()).get(1));
        }

        @Test
        void aLongListIsShortened() {
            assertTrue(latex(upTo(21).populationVarianceWithSteps()).get(1)
                    .endsWith("\\left(10 - 11\\right)^2 + \\cdots + \\left(21 - 11\\right)^2 = 770"));
        }

        @Test
        void aSampleOfOneNumberIsNotEnough() {
            final DataSet data = DataSet.of(7);
            assertEquals(ExactNumber.ZERO, data.populationVarianceWithSteps().result());
            assertThrows(IllegalStateException.class, data::sampleVarianceWithSteps);
            assertThrows(IllegalStateException.class, data::sampleStandardDeviationWithSteps);
        }
    }

    @Nested
    class StandardDeviation {

        @Test
        void isTheRootOfTheVariance() {
            final Solution<ExactNumber> population = ONE_TO_FOUR.populationStandardDeviationWithSteps();
            assertEquals(ONE_TO_FOUR.populationStandardDeviation(), population.result());
            assertEquals(List.of("deviation.variance", "deviation.root"), rules(population));
            assertEquals(List.of("\\sigma^2 = \\frac{5}{4}",
                    "\\sigma = \\sqrt{\\frac{5}{4}} = \\frac{\\sqrt{5}}{2} \\approx 1.118"), latex(population));
            final Solution<ExactNumber> sample = ONE_TO_FOUR.sampleStandardDeviationWithSteps();
            assertEquals(ONE_TO_FOUR.sampleStandardDeviation(), sample.result());
            assertEquals("s = \\sqrt{\\frac{5}{3}} = \\frac{\\sqrt{15}}{3} \\approx 1.291", latex(sample).get(1));
        }

        @Test
        void aRootThatCannotBeSimplifiedIsWrittenOnce() {
            assertEquals("s = \\sqrt{2} \\approx 1.4142",
                    latex(DataSet.of(1, 3).sampleStandardDeviationWithSteps()).get(1));
        }

        @Test
        void aWholeRootNeedsNoDecimal() {
            assertEquals("\\sigma = \\sqrt{4} = 2",
                    latex(DataSet.of(1, 5).populationStandardDeviationWithSteps()).get(1));
        }

        @Test
        void theStepsOfTheVarianceAreInside() {
            assertEquals(ONE_TO_FOUR.sampleVarianceWithSteps().steps(),
                    ONE_TO_FOUR.sampleStandardDeviationWithSteps().steps().get(0).substeps());
        }
    }

    @Nested
    class Quartiles {

        @Test
        void anEvenCountSplitsInTwoHalves() {
            final Solution<ExactNumber> solution = DataSet.of(4, -2, -1, 3).interquartileRangeWithSteps();
            assertEquals("5", solution.result().toString());
            assertEquals(List.of("median.sort", "quartiles.halves", "quartiles.first", "quartiles.third",
                    "quartiles.range"), rules(solution));
            assertEquals(List.of("-2,\\; -1,\\; 3,\\; 4", "-2,\\; -1 \\;\\big|\\; 3,\\; 4",
                    "Q_1 = \\frac{-2 + \\left(-1\\right)}{2} = -\\frac{3}{2}", "Q_3 = \\frac{3 + 4}{2} = \\frac{7}{2}",
                    "Q_3 - Q_1 = \\frac{7}{2} - \\left(-\\frac{3}{2}\\right) = 5"), latex(solution));
        }

        @Test
        void anOddCountLeavesOutTheMiddleNumber() {
            final Solution<ExactNumber> solution = upTo(7).interquartileRangeWithSteps();
            assertEquals("quartiles.halvesWithoutMiddle", rules(solution).get(1));
            assertEquals("1,\\; 2,\\; 3 \\;\\big|\\; 5,\\; 6,\\; 7", latex(solution).get(1));
            assertEquals("Leave out the number in the middle, 4, and split the others into a lower and an upper "
                    + "half.", Explanations.of(solution.steps().get(1)));
            assertEquals(List.of("Q_1 = 2", "Q_3 = 6", "Q_3 - Q_1 = 6 - 2 = 4"), latex(solution).subList(2, 5));
        }

        @Test
        void oneNumberIsNotEnough() {
            assertThrows(IllegalStateException.class, () -> DataSet.of(7).interquartileRangeWithSteps());
            assertThrows(IllegalStateException.class, () -> DataSet.of(7).outliersWithSteps());
        }
    }

    @Nested
    class Outliers {

        @Test
        void areBeyondTheFences() {
            final DataSet data = DataSet.of(1, 2, 3, 4, 5, 6, 7, 50);
            final Solution<List<ExactNumber>> solution = data.outliersWithSteps();
            assertEquals("[50]", solution.result().toString());
            assertEquals(List.of("outliers.quartiles", "outliers.fences", "outliers.found"), rules(solution));
            assertEquals(List.of("Q_1 = \\frac{5}{2}, \\quad Q_3 = \\frac{13}{2}, \\quad Q_3 - Q_1 = 4",
                    "\\frac{5}{2} - \\frac{3}{2} \\cdot 4 = -\\frac{7}{2}, \\quad "
                            + "\\frac{13}{2} + \\frac{3}{2} \\cdot 4 = \\frac{25}{2}", "50"), latex(solution));
            assertEquals(data.interquartileRangeWithSteps().steps(), solution.steps().get(0).substeps());
            assertTrue(Explanations.of(solution.steps().get(1)).endsWith("the fences, are -7/2 and 25/2."));
        }

        @Test
        void thereCanBeNone() {
            final Solution<List<ExactNumber>> solution = ONE_TO_FOUR.outliersWithSteps();
            assertEquals(List.of(), solution.result());
            assertEquals("outliers.none", rules(solution).get(2));
            assertEquals("", latex(solution).get(2));
        }
    }

    @Test
    @Timeout(30)
    void aMillionNumbersGiveShortSteps() {
        final DataSet data = upTo(1_000_000);
        for (final Solution<?> solution : List.of(data.sampleStandardDeviationWithSteps(),
                data.outliersWithSteps())) {
            assertTrue(solution.steps().stream().flatMap(step -> step.substeps().stream())
                    .allMatch(step -> step.latex().length() < 800));
        }
    }
}
