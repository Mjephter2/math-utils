package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.statistics.HypothesisTest.Alternative;
import io.github.mjephter2.mathutils.steps.Explanations;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The expected decimals come from SciPy. */
class HypothesisTestTests {

    private static final ExactNumber FIVE = ExactNumber.of(5);
    private static final ExactNumber ROOT = ExactNumber.of(2).sqrt().orElseThrow();
    private static final DataSet WEIGHTS = DataSet.of(5.1, 4.9, 5.6, 5.8, 5.3, 5.2);
    private static final PairedData BEFORE_AND_AFTER =
            PairedData.of(new double[] {3, 5, 6, 5, 4}, new double[] {4, 6, 5, 9, 7});

    private static List<String> latex(final Solution<?> solution) {
        return solution.steps().stream().map(Step::latex).toList();
    }

    @Nested
    class AnyTest {

        private static final NormalDistribution NORMAL = new NormalDistribution(0, 1);
        private static final ChiSquaredDistribution CHI_SQUARED = new ChiSquaredDistribution(2);

        @Test
        void countsTheSideThatTheAlternativeNames() {
            for (final ExactNumber statistic : List.of(ExactNumber.of(2), ExactNumber.of(-2))) {
                final double less = new HypothesisTest(statistic, NORMAL, Alternative.LESS).pValue();
                final double greater = new HypothesisTest(statistic, NORMAL, Alternative.GREATER).pValue();
                assertEquals(statistic.signum() < 0, less < greater);
                assertEquals(1, less + greater, 1e-15);
                assertEquals(2 * Math.min(less, greater),
                        new HypothesisTest(statistic, NORMAL, Alternative.DIFFERENT).pValue(), 1e-15);
            }
        }

        @Test
        void canHaveADistributionWithOneSide() {
            assertEquals(Math.exp(-1),
                    new HypothesisTest(ExactNumber.of(2), CHI_SQUARED, Alternative.GREATER).pValue(), 1e-15);
        }

        @Test
        void looksAtBothSidesOnlyOfASymmetricDistribution() {
            for (final ContinuousDistribution distribution
                    : List.of(CHI_SQUARED, new NormalDistribution(1, 1), new UniformDistribution(0, 1))) {
                assertThrows(IllegalArgumentException.class,
                        () -> new HypothesisTest(FIVE, distribution, Alternative.DIFFERENT));
            }
        }

        @Test
        void needsAllItsParts() {
            assertThrows(IllegalArgumentException.class, () -> new HypothesisTest(null, NORMAL, Alternative.LESS));
            assertThrows(IllegalArgumentException.class, () -> new HypothesisTest(FIVE, null, Alternative.LESS));
            assertThrows(IllegalArgumentException.class, () -> new HypothesisTest(FIVE, NORMAL, null));
        }

        @Test
        void isSignificantUpToTheLevel() {
            // the p-value is exactly 1/2
            final HypothesisTest test = new HypothesisTest(ExactNumber.ZERO, NORMAL, Alternative.LESS);
            assertTrue(test.isSignificant(0.6));
            assertTrue(test.isSignificant(0.5));
            assertFalse(test.isSignificant(0.4));
        }

        @ParameterizedTest
        @CsvSource({"0", "1", "-0.1", "5", "NaN"})
        void rejectsALevelThatIsNotBetweenZeroAndOne(final double level) {
            final HypothesisTest test = new HypothesisTest(ExactNumber.ZERO, NORMAL, Alternative.LESS);
            assertThrows(IllegalArgumentException.class, () -> test.isSignificant(level));
        }
    }

    @Nested
    class OneMean {

        @ParameterizedTest
        @CsvSource({"DIFFERENT, 0.06619142326250807", "LESS, 0.966904288368746", "GREATER, 0.033095711631254035"})
        void withTheStandardDeviationOfTheSample(final Alternative alternative, final double pValue) {
            final HypothesisTest test = HypothesisTest.ofMean(WEIGHTS, FIVE, alternative);
            assertEquals(2.3422899454273045, test.statistic().doubleValue(), 1e-13);
            assertEquals(new StudentTDistribution(5), test.distribution());
            assertEquals(alternative, test.alternative());
            assertEquals(pValue, test.pValue(), 1e-13);
        }

        @ParameterizedTest
        @CsvSource({"DIFFERENT, 0.05247949955924678", "LESS, 0.9737602502203766", "GREATER, 0.02623974977962339"})
        void withAKnownStandardDeviation(final Alternative alternative, final double pValue) {
            final HypothesisTest test = HypothesisTest.ofMean(WEIGHTS, FIVE, ExactNumber.fraction(2, 5), alternative);
            assertEquals("19\u221A6/24", test.statistic().toString());
            assertEquals(new NormalDistribution(0, 1), test.distribution());
            assertEquals(pValue, test.pValue(), 1e-13);
        }

        @Test
        void aMeanBelowTheClaimedOneGivesANegativeStatistic() {
            final HypothesisTest test = HypothesisTest.ofMean(DataSet.of(1, 2, 3), ExactNumber.of(3), Alternative.LESS);
            assertEquals("-\u221A3", test.statistic().toString());
        }

        @Test
        void aMeanEqualToTheClaimedOneSaysNothingAgainstIt() {
            final DataSet sample = DataSet.of(4, 5, 6);
            assertEquals(1, HypothesisTest.ofMean(sample, FIVE, Alternative.DIFFERENT).pValue());
            assertEquals(0.5, HypothesisTest.ofMean(sample, FIVE, Alternative.LESS).pValue());
            assertEquals(0.5, HypothesisTest.ofMean(sample, FIVE, ExactNumber.ONE, Alternative.GREATER).pValue());
        }

        @Test
        void oneNumberIsEnoughForAKnownStandardDeviation() {
            assertEquals("2", HypothesisTest.ofMean(DataSet.of(9), FIVE, ExactNumber.of(2), Alternative.GREATER)
                    .statistic().toString());
        }

        @Test
        void numbersThatAreAllTheSameDoNotTellHowMuchTheyVary() {
            for (final DataSet same : List.of(DataSet.of(1), DataSet.of(2, 2, 2))) {
                assertEquals("The test needs at least two different numbers, to tell how much they vary",
                        assertThrows(IllegalArgumentException.class,
                                () -> HypothesisTest.ofMean(same, FIVE, Alternative.LESS)).getMessage());
            }
        }

        @Test
        void rejectsMissingAndWrongNumbers() {
            final Alternative less = Alternative.LESS;
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofMean(null, FIVE, less));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofMean(WEIGHTS, null, less));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofMean(WEIGHTS, ROOT, less));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofMean(WEIGHTS, FIVE, null));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofMean(WEIGHTS, FIVE, null, less));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofMean(WEIGHTS, FIVE, ROOT, less));
            assertThrows(IllegalArgumentException.class,
                    () -> HypothesisTest.ofMean(WEIGHTS, FIVE, ExactNumber.ZERO, less));
        }

        @Test
        void steps() {
            final Solution<HypothesisTest> solution =
                    HypothesisTest.ofMeanWithSteps(DataSet.of(1, 2, 3), ExactNumber.of(-1), Alternative.DIFFERENT);
            assertEquals(List.of("H_0: \\mu = -1, \\quad H_1: \\mu \\ne -1", "\\bar{x} = 2", "s = 1",
                    "t = \\frac{2 - \\left(-1\\right)}{1 / \\sqrt{3}} = 3\\sqrt{3} \\approx 5.196", "3 - 1 = 2",
                    "p = 2 \\cdot P(T \\ge 5.196) \\approx 0.0351"), latex(solution));
            assertEquals(DataSet.of(1, 2, 3).meanWithSteps().steps(), solution.steps().get(1).substeps());
            assertEquals(DataSet.of(1, 2, 3).sampleStandardDeviationWithSteps().steps(),
                    solution.steps().get(2).substeps());
            assertEquals("Write down the claim to test, H0: the true mean is -1. H1 is what the data may show instead.",
                    Explanations.of(solution.steps().get(0)));
        }

        @Test
        void stepsWithAKnownStandardDeviation() {
            assertEquals(List.of("H_0: \\mu = 5, \\quad H_1: \\mu < 5", "\\bar{x} = 2",
                    "z = \\frac{2 - 5}{2 / \\sqrt{3}} = -\\frac{3\\sqrt{3}}{2} \\approx -2.598",
                    "p = P(Z \\le -2.598) \\approx 0.004687"),
                    latex(HypothesisTest.ofMeanWithSteps(DataSet.of(1, 2, 3), FIVE, ExactNumber.of(2), Alternative.LESS)));
        }

        @Test
        void stepsForAStatisticOfZeroAndANegativeOne() {
            final DataSet sample = DataSet.of(4, 5, 6);
            assertEquals("p = 2 \\cdot P(T \\ge 0) = 1",
                    latex(HypothesisTest.ofMeanWithSteps(sample, FIVE, Alternative.DIFFERENT)).get(5));
            assertEquals("p = P(T \\ge 0) = 0.5",
                    latex(HypothesisTest.ofMeanWithSteps(sample, FIVE, Alternative.GREATER)).get(5));
            assertEquals("p = 2 \\cdot P(T \\ge 1.732) \\approx 0.2254",
                    latex(HypothesisTest.ofMeanWithSteps(sample, ExactNumber.of(6), Alternative.DIFFERENT)).get(5));
        }

        @Test
        @Timeout(10)
        void aHundredThousandNumbers() {
            final DataSet sample = DataSet.of(new Random(1).doubles(100_000).map(x -> Math.rint(x * 1000) / 1000)
                    .toArray());
            assertTrue(HypothesisTest.ofMean(sample, ExactNumber.fraction(51, 100), Alternative.DIFFERENT)
                    .isSignificant(1e-9));
        }
    }

    @Nested
    class Change {

        @ParameterizedTest
        @CsvSource({"DIFFERENT, 0.14035738661899447", "LESS, 0.9298213066905028", "GREATER, 0.07017869330949723"})
        void beforeAndAfter(final Alternative alternative, final double pValue) {
            final HypothesisTest test = HypothesisTest.ofChange(BEFORE_AND_AFTER, alternative);
            assertEquals(1.8353258709644944, test.statistic().doubleValue(), 1e-13);
            assertEquals(new StudentTDistribution(4), test.distribution());
            assertEquals(pValue, test.pValue(), 1e-13);
        }

        @Test
        void steps() {
            final Solution<HypothesisTest> solution = HypothesisTest.ofChangeWithSteps(
                    PairedData.of(new double[] {1, 2, 3}, new double[] {2, 4, 6}), Alternative.GREATER);
            assertEquals(List.of("H_0: \\mu_d = 0, \\quad H_1: \\mu_d > 0", "d = y - x: \\quad 1,\\; 2,\\; 3",
                    "\\bar{d} = 2", "s = 1", "t = \\frac{2 - 0}{1 / \\sqrt{3}} = 2\\sqrt{3} \\approx 3.464",
                    "3 - 1 = 2", "p = P(T \\ge 3.464) \\approx 0.03709"), latex(solution));
            assertEquals("\\bar{d} = 2", solution.steps().get(3).substeps().get(0).substeps().get(0).latex());
        }

        @Test
        void needsPairsWithDifferentChanges() {
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofChange(null, Alternative.LESS));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofChange(BEFORE_AND_AFTER, null));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofChange(
                    PairedData.of(new double[] {1, 2}, new double[] {3, 4}), Alternative.LESS));
        }
    }

    @Nested
    class TwoMeans {

        private static final DataSet LIGHTER = DataSet.of(4.8, 5, 4.7, 5.4);

        @ParameterizedTest
        @CsvSource({"DIFFERENT, 0.14092183415539802", "LESS, 0.929539082922301",
            "GREATER, 0.07046091707769901"})
        void ofGroupsOfDifferentSizes(final Alternative alternative, final double pValue) {
            final HypothesisTest test = HypothesisTest.ofMeans(WEIGHTS, LIGHTER, alternative);
            assertEquals(1.6624961522060642, test.statistic().doubleValue(), 1e-13);
            assertEquals(6.9102987178293445, ((StudentTDistribution) test.distribution()).degreesOfFreedom().doubleValue(), 1e-13);
            assertEquals(pValue, test.pValue(), 1e-13);
        }

        @Test
        void swappingTheGroupsSwapsTheSides() {
            assertEquals(HypothesisTest.ofMeans(WEIGHTS, LIGHTER, Alternative.LESS).pValue(),
                    HypothesisTest.ofMeans(LIGHTER, WEIGHTS, Alternative.GREATER).pValue(), 1e-15);
        }

        @Test
        void oneGroupMayHoldOnlyEqualNumbers() {
            final HypothesisTest test =
                    HypothesisTest.ofMeans(DataSet.of(1, 2, 3), DataSet.of(1, 1, 1, 1), Alternative.GREATER);
            assertEquals("\u221A3", test.statistic().toString());
            assertEquals(new StudentTDistribution(2), test.distribution());
        }

        @Test
        void steps() {
            final Solution<HypothesisTest> solution = HypothesisTest.ofMeansWithSteps(DataSet.of(1, 2, 3),
                    DataSet.of(-1, 1), Alternative.DIFFERENT);
            assertEquals(List.of("H_0: \\mu_x = \\mu_y, \\quad H_1: \\mu_x \\ne \\mu_y", "\\bar{x} = 2",
                    "\\bar{y} = 0", "s_x^2 = 1", "s_y^2 = 2",
                    "\\frac{s_x^2}{3} + \\frac{s_y^2}{2} = \\frac{1}{3} + 1 = \\frac{4}{3}",
                    "t = \\frac{2 - 0}{\\sqrt{\\frac{4}{3}}} = \\sqrt{3} \\approx 1.732",
                    "\\frac{\\left(\\frac{4}{3}\\right)^2}{\\left(\\frac{1}{3}\\right)^2 / 2 + 1^2 / 1}"
                            + " = \\frac{32}{19} \\approx 1.684",
                    "p = 2 \\cdot P(T \\ge 1.732) \\approx 0.2482"), latex(solution));
            assertEquals("\\bar{y} = 0", solution.steps().get(4).substeps().get(0).latex());
        }

        @Test
        void needsTwoGroupsThatVary() {
            final DataSet same = DataSet.of(1, 1);
            final Alternative less = Alternative.LESS;
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofMeans(null, WEIGHTS, less));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofMeans(WEIGHTS, null, less));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofMeans(WEIGHTS, WEIGHTS, null));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofMeans(DataSet.of(1), WEIGHTS, less));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofMeans(WEIGHTS, DataSet.of(1), less));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofMeans(same, same, less));
        }

        @Test
        @Timeout(10)
        void twiceAHundredThousandNumbers() {
            final Random random = new Random(1);
            final DataSet first = DataSet.of(random.doubles(100_000).map(x -> Math.rint(x * 1000) / 1000).toArray());
            final DataSet second = DataSet.of(random.doubles(100_000).map(x -> Math.rint(x * 900) / 1000).toArray());
            assertTrue(HypothesisTest.ofMeans(first, second, Alternative.GREATER).isSignificant(1e-9));
        }
    }

    @Nested
    class Correlation {

        @ParameterizedTest
        @CsvSource({"DIFFERENT, 0.6560668293238473", "LESS, 0.6719665853380762", "GREATER, 0.32803341466192365"})
        void ofPairs(final Alternative alternative, final double pValue) {
            final HypothesisTest test = HypothesisTest.ofCorrelation(BEFORE_AND_AFTER, alternative);
            assertEquals(new StudentTDistribution(3), test.distribution());
            assertEquals(pValue, test.pValue(), 1e-13);
        }

        @Test
        void isTheTestOfTheSlopeOfTheBestFitLine() {
            // t is also the slope over its standard error √(squares of the residuals/(n − 2)/squares of x)
            final ExactNumber squares = DataSet.of(BEFORE_AND_AFTER.residuals()).squaredDeviations();
            final double error = Math.sqrt(squares.doubleValue() / 3
                    / BEFORE_AND_AFTER.x().squaredDeviations().doubleValue());
            assertEquals(BEFORE_AND_AFTER.regressionLine().slope().doubleValue() / error,
                    HypothesisTest.ofCorrelation(BEFORE_AND_AFTER, Alternative.LESS).statistic().doubleValue(), 1e-13);
        }

        @Test
        void steps() {
            final PairedData data = PairedData.of(new double[] {1, 2, 3}, new double[] {3, 1, 2});
            final Solution<HypothesisTest> solution = HypothesisTest.ofCorrelationWithSteps(data, Alternative.LESS);
            assertEquals(List.of("H_0: \\rho = 0, \\quad H_1: \\rho < 0", "r = -\\frac{1}{2} = -0.5",
                    "t = r \\cdot \\sqrt{\\frac{n - 2}{1 - r^2}} = -\\frac{1}{2} \\cdot \\sqrt{\\frac{1}{\\frac{3}{4}}}"
                            + " = -\\frac{\\sqrt{3}}{3} \\approx -0.5774", "3 - 2 = 1",
                    "p = P(T \\le -0.5774) \\approx 0.3333"), latex(solution));
            assertEquals(data.correlationWithSteps().steps(), solution.steps().get(1).substeps());
        }

        @Test
        void needsThreePairsThatAreNotOnOneLine() {
            final Alternative less = Alternative.LESS;
            final double[] numbers = {1, 2, 3};
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofCorrelation(null, less));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofCorrelation(BEFORE_AND_AFTER, null));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofCorrelation(
                    PairedData.of(new double[] {1, 2}, new double[] {2, 1}), less));
            assertThrows(IllegalArgumentException.class,
                    () -> HypothesisTest.ofCorrelation(PairedData.of(numbers, numbers), less));
            assertThrows(IllegalStateException.class,
                    () -> HypothesisTest.ofCorrelation(PairedData.of(numbers, new double[] {1, 1, 1}), less));
        }
    }

    @Nested
    class Proportion {

        private static final ExactNumber HALF = ExactNumber.fraction(1, 2);

        @ParameterizedTest
        @CsvSource({"DIFFERENT, 0.10959858339911595", "LESS, 0.945200708300442", "GREATER, 0.054799291699557974"})
        void ofHeads(final Alternative alternative, final double pValue) {
            final HypothesisTest test = HypothesisTest.ofProportion(58, 100, HALF, alternative);
            assertEquals("8/5", test.statistic().toString());
            assertEquals(new NormalDistribution(0, 1), test.distribution());
            assertEquals(pValue, test.pValue(), 1e-13);
        }

        @Test
        void isCloseToTheExactProbabilityForManyTrials() {
            // half a success on either side of a count belongs to it
            final double exact = new BinomialDistribution(10_000, 0.5).probabilityAtLeast(5_100).doubleValue();
            final HypothesisTest more = HypothesisTest.ofProportion(5_100, 10_000, HALF, Alternative.GREATER);
            final HypothesisTest fewer = HypothesisTest.ofProportion(5_099, 10_000, HALF, Alternative.GREATER);
            assertEquals(exact, (more.pValue() + fewer.pValue()) / 2, 1e-5);
        }

        @Test
        void steps() {
            assertEquals(List.of("H_0: p = \\frac{1}{2}, \\quad H_1: p > \\frac{1}{2}",
                    "\\hat{p} = \\frac{58}{100} = \\frac{29}{50} = 0.58",
                    "z = \\frac{\\frac{29}{50} - \\frac{1}{2}}{\\sqrt{\\frac{1}{2} \\cdot \\frac{1}{2} / 100}}"
                            + " = \\frac{8}{5} = 1.6", "p = P(Z \\ge 1.6) \\approx 0.0548"),
                    latex(HypothesisTest.ofProportionWithSteps(58, 100, HALF, Alternative.GREATER)));
        }

        @Test
        void aShareInLowestTermsIsWrittenOnce() {
            assertEquals("\\hat{p} = \\frac{1}{3} \\approx 0.3333",
                    latex(HypothesisTest.ofProportionWithSteps(1, 3, HALF, Alternative.LESS)).get(1));
        }

        @ParameterizedTest
        @CsvSource({"19, 0.5, true", "20, 0.5, false", "100, 0.09, true", "100, 0.1, false", "100, 0.91, true",
            "100, 0.9, false"})
        void sayWhenTheNormalDistributionFitsRoughly(final long trials, final double claimed, final boolean isRough) {
            final List<Step> steps = HypothesisTest.ofProportionWithSteps(1, trials, ExactNumber.of(claimed),
                    Alternative.LESS).steps();
            assertEquals(isRough, steps.get(steps.size() - 1).rule().equals("test.fewTrials"));
        }

        @Test
        void explainsHowManySuccessesAreExpected() {
            assertTrue(Explanations.of(HypothesisTest.ofProportionWithSteps(1, 9, ExactNumber.fraction(1, 3),
                    Alternative.LESS).steps().get(4)).endsWith("and here these are 3 and 6."));
        }

        @ParameterizedTest
        @CsvSource({"0, 0, 0.5", "-1, 5, 0.5", "6, 5, 0.5", "1, 5, 0", "1, 5, 1", "1, 5, 2"})
        void rejectsImpossibleNumbers(final long successes, final long trials, final double claimed) {
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofProportion(successes, trials,
                    ExactNumber.of(claimed), Alternative.LESS));
        }

        @Test
        void needsAClaimAndAnAlternative() {
            assertThrows(IllegalArgumentException.class,
                    () -> HypothesisTest.ofProportion(1, 5, null, Alternative.LESS));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofProportion(1, 5, HALF, null));
        }

        @Test
        @Timeout(5)
        void veryManyTrials() {
            assertEquals(1, HypothesisTest.ofProportion(1L << 61, 1L << 62, HALF, Alternative.DIFFERENT).pValue());
            assertTrue(HypothesisTest.ofProportion(Long.MAX_VALUE, Long.MAX_VALUE, HALF, Alternative.GREATER)
                    .isSignificant(1e-300));
        }
    }

    @Nested
    class Counts {

        private static final long[] ROLLS = {8, 12, 9, 14, 7, 10};
        private static final long[] PEAS = {315, 108, 101, 32};
        private static final List<ExactNumber> SHARES =
                List.of(ExactNumber.of(9), ExactNumber.of(3), ExactNumber.of(3), ExactNumber.ONE);

        @Test
        void ofEquallyLikelyResults() {
            final HypothesisTest test = HypothesisTest.ofCounts(ROLLS);
            assertEquals("17/5", test.statistic().toString());
            assertEquals(new ChiSquaredDistribution(5), test.distribution());
            assertEquals(Alternative.GREATER, test.alternative());
            assertEquals(0.6385699231037951, test.pValue(), 1e-13);
        }

        @Test
        void withShares() {
            // Mendel's peas
            final HypothesisTest test = HypothesisTest.ofCounts(PEAS, SHARES);
            assertEquals(0.4700239808153477, test.statistic().doubleValue(), 1e-13);
            assertEquals(0.925425895103616, test.pValue(), 1e-13);
        }

        @Test
        void onlyTheRatiosOfTheSharesMatter() {
            final List<ExactNumber> probabilities =
                    SHARES.stream().map(share -> share.divide(ExactNumber.of(16))).toList();
            assertEquals(HypothesisTest.ofCounts(PEAS, SHARES), HypothesisTest.ofCounts(PEAS, probabilities));
        }

        @Test
        void countsExactlyAsExpectedSayNothingAgainstTheClaim() {
            final HypothesisTest test = HypothesisTest.ofCounts(new long[] {7, 7});
            assertEquals(ExactNumber.ZERO, test.statistic());
            assertEquals(1, test.pValue());
        }

        @Test
        void twoCountsAreTheTestOfASuccessRate() {
            assertEquals(HypothesisTest.ofProportion(58, 100, ExactNumber.fraction(1, 2), Alternative.DIFFERENT)
                    .pValue(), HypothesisTest.ofCounts(new long[] {58, 42}).pValue(), 1e-14);
        }

        @Test
        void steps() {
            final Solution<HypothesisTest> solution =
                    HypothesisTest.ofCountsWithSteps(new long[] {12, 3, 9}, List.of(ExactNumber.of(2),
                            ExactNumber.ONE, ExactNumber.ONE));
            assertEquals(List.of("", "\\begin{array}{r|ccc} \\text{observed} & 12 & 3 & 9 \\\\[0.5em] "
                            + "\\text{expected} & 12 & 6 & 6 \\end{array}",
                    "\\chi^2 = \\frac{\\left(12 - 12\\right)^2}{12} + \\frac{\\left(3 - 6\\right)^2}{6}"
                            + " + \\frac{\\left(9 - 6\\right)^2}{6} = 3", "3 - 1 = 2",
                    "p = P(X \\ge 3) \\approx 0.2231"), latex(solution));
            assertEquals("Split the total, 24, by the claimed shares. This gives the count to expect of each kind.",
                    Explanations.of(solution.steps().get(1)));
        }

        @Test
        void sayWhenACountIsExpectedToBeSmall() {
            final List<Step> few = HypothesisTest.ofCountsWithSteps(new long[] {4, 5}).steps();
            assertEquals("test.smallCounts", few.get(few.size() - 1).rule());
            final List<Step> enough = HypothesisTest.ofCountsWithSteps(new long[] {4, 6}).steps();
            assertEquals("test.pValueGreater", enough.get(enough.size() - 1).rule());
        }

        @Test
        void longListsAreShortened() {
            final long[] counts = new long[21];
            counts[20] = 21;
            final String table = latex(HypothesisTest.ofCountsWithSteps(counts)).get(1);
            assertEquals("\\begin{array}{r|cccccccccccc} \\text{observed} & " + "0 & ".repeat(10) + "\\cdots & 21 \\\\[0.5em] "
                    + "\\text{expected} & " + "1 & ".repeat(10) + "\\cdots & 1 \\end{array}", table);
        }

        @Test
        void rejectsWrongCountsAndShares() {
            final List<ExactNumber> two = List.of(ExactNumber.ONE, ExactNumber.ONE);
            for (final long[] wrong : new long[][] {null, {}, {5}, {-1, 5}, {0, 0}}) {
                assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofCounts(wrong));
            }
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofCounts(ROLLS, two));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofCounts(ROLLS, null));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofCounts(new long[] {1, 2},
                    List.of(ExactNumber.ONE, ExactNumber.ZERO)));
            assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofCounts(new long[] {1, 2},
                    List.of(ExactNumber.ONE, ROOT)));
        }

        @Test
        @Timeout(10)
        void aHundredThousandKinds() {
            final long[] counts = new Random(1).longs(100_000, 0, 20).toArray();
            assertEquals(new ChiSquaredDistribution(99_999), HypothesisTest.ofCounts(counts).distribution());
        }
    }

    @Nested
    class Table {

        @Test
        void ofTwoRowsAndThreeColumns() {
            final HypothesisTest test = HypothesisTest.ofTable(new long[][] {{20, 30, 15}, {25, 10, 20}});
            assertEquals(10.509490509490506, test.statistic().doubleValue(), 1e-12);
            assertEquals(new ChiSquaredDistribution(2), test.distribution());
            assertEquals(Alternative.GREATER, test.alternative());
            assertEquals(0.005222676574604356, test.pValue(), 1e-13);
        }

        @Test
        void swappingRowsAndColumnsChangesNothing() {
            assertEquals(HypothesisTest.ofTable(new long[][] {{20, 30, 15}, {25, 10, 20}}),
                    HypothesisTest.ofTable(new long[][] {{20, 25}, {30, 10}, {15, 20}}));
        }

        @Test
        void steps() {
            assertEquals(List.of("", "\\begin{array}{cc|c} 10 & 20 & 30 \\\\ 20 & 10 & 30 \\\\ \\hline 30 & 30 & 60 "
                            + "\\end{array}", "\\begin{array}{cc} 15 & 15 \\\\[0.5em] 15 & 15 \\end{array}",
                    "\\chi^2 = \\frac{\\left(10 - 15\\right)^2}{15} + \\frac{\\left(20 - 15\\right)^2}{15}"
                            + " + \\frac{\\left(20 - 15\\right)^2}{15} + \\frac{\\left(10 - 15\\right)^2}{15}"
                            + " = \\frac{20}{3} \\approx 6.667",
                    "\\left(2 - 1\\right) \\cdot \\left(2 - 1\\right) = 1", "p = P(X \\ge 6.667) \\approx 0.009823"),
                    latex(HypothesisTest.ofTableWithSteps(new long[][] {{10, 20}, {20, 10}})));
        }

        @Test
        void rejectsWrongTables() {
            for (final long[][] wrong : new long[][][] {null, {{1, 2}}, {null, {1, 2}}, {{1}, {2}}, {{1, 2}, null},
                {{1, 2}, {3}}, {{1, 2}, {3, -4}}, {{1, 2}, {0, 0}}, {{1, 0}, {2, 0}}}) {
                assertThrows(IllegalArgumentException.class, () -> HypothesisTest.ofTable(wrong));
            }
        }

        @Test
        @Timeout(10)
        void threeHundredRowsAndColumns() {
            final Random random = new Random(1);
            final long[][] counts = new long[300][];
            Arrays.setAll(counts, i -> random.longs(300, 1, 50).toArray());
            assertEquals(new ChiSquaredDistribution(299 * 299), HypothesisTest.ofTable(counts).distribution());
        }
    }
}
