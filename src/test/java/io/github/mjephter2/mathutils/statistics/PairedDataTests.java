package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.Random;
import java.util.stream.DoubleStream;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PairedDataTests {

    private static final PairedData THREE = PairedData.of(new double[] {1, 2, 3}, new double[] {1, 3, 2});
    private static final PairedData STUDY = PairedData.of(new double[] {1, 2, 3, 4, 5}, new double[] {2, 4, 5, 4, 5});

    private static double[] numbers(final double... values) {
        return values;
    }

    private static List<String> latex(final Solution<?> solution) {
        return solution.steps().stream().map(Step::latex).toList();
    }

    @Nested
    class Pairs {

        @Test
        void keepTheirOrder() {
            final PairedData data = PairedData.of(numbers(3, 0.5), numbers(-1, 2));
            assertEquals(2, data.size());
            assertEquals("[(3, -1), (1/2, 2)]", data.toString());
            assertEquals(DataSet.of(3, 0.5), data.x());
            assertEquals(DataSet.of(-1, 2), data.y());
        }

        @Test
        void giveTheirChanges() {
            assertEquals(DataSet.of(-4, 1.5), PairedData.of(numbers(3, 0.5), numbers(-1, 2)).changes());
        }

        @Test
        void areEqualWhenAllNumbersAre() {
            assertEquals(THREE, PairedData.of(numbers(1, 2, 3), numbers(1, 3, 2)));
            assertNotEquals(THREE, PairedData.of(numbers(1, 2, 3), numbers(1, 2, 3)));
        }

        @Test
        void needAsManyXValuesAsYValues() {
            assertEquals("Every x value needs a y value, but there are 2 x values and 1 y values",
                    assertThrows(IllegalArgumentException.class, () -> PairedData.of(numbers(1, 2), numbers(1)))
                            .getMessage());
        }

        @Test
        void needNumbers() {
            final DataSet one = DataSet.of(1);
            assertThrows(IllegalArgumentException.class, () -> new PairedData(null, one));
            assertThrows(IllegalArgumentException.class, () -> new PairedData(one, null));
            assertThrows(IllegalArgumentException.class, () -> PairedData.of(numbers(), numbers()));
            assertThrows(IllegalArgumentException.class, () -> PairedData.of(numbers(Double.NaN), numbers(1)));
        }
    }

    @Nested
    class Covariance {

        @Test
        void dividesByTheCountOrByOneLess() {
            assertEquals("6/5", STUDY.populationCovariance().toString());
            assertEquals("3/2", STUDY.sampleCovariance().toString());
        }

        @Test
        void isNegativeWhenOneFallsAsTheOtherGrows() {
            assertEquals("-1", PairedData.of(numbers(1, 2, 3), numbers(7, 6, 5)).sampleCovariance().toString());
        }

        @Test
        void withItselfIsTheVariance() {
            final DataSet data = DataSet.of(0.1, 4, -3, 2.5);
            assertEquals(data.sampleVariance(), new PairedData(data, data).sampleCovariance());
            assertEquals(data.populationVariance(), new PairedData(data, data).populationCovariance());
        }

        @Test
        void ofOnePair() {
            final PairedData one = PairedData.of(numbers(4), numbers(5));
            assertEquals(ExactNumber.ZERO, one.populationCovariance());
            assertThrows(IllegalStateException.class, one::sampleCovariance);
        }
    }

    @Nested
    class Correlation {

        @Test
        void isExact() {
            assertEquals("1/2", THREE.correlation().toString());
            assertEquals("√15/5", STUDY.correlation().toString());
        }

        @Test
        void isOneOrMinusOneOnALine() {
            assertEquals(ExactNumber.ONE, PairedData.of(numbers(1, 2, 4), numbers(0.3, 0.5, 0.9)).correlation());
            assertEquals(ExactNumber.of(-1), PairedData.of(numbers(1, 2, 4), numbers(7, 5, 1)).correlation());
        }

        @Test
        void isZeroForACurveThatGoesDownAndUpEqually() {
            assertEquals(ExactNumber.ZERO,
                    PairedData.of(numbers(-2, -1, 0, 1, 2), numbers(4, 1, 0, 1, 4)).correlation());
        }

        @Test
        void changesOnlyItsSignWhenXAndYAreScaled() {
            final PairedData scaled = PairedData.of(numbers(-10, -20, -30, -40, -50), numbers(2.5, 4.5, 5.5, 4.5, 5.5));
            assertEquals(STUDY.correlation().negate(), scaled.correlation());
            assertEquals(STUDY.correlation(), new PairedData(STUDY.y(), STUDY.x()).correlation());
        }

        @Test
        void needsDifferentValues() {
            final PairedData sameX = PairedData.of(numbers(3, 3), numbers(1, 2));
            assertThrows(IllegalStateException.class, sameX::correlation);
            assertThrows(IllegalStateException.class, sameX::correlationWithSteps);
            assertThrows(IllegalStateException.class, PairedData.of(numbers(1, 2), numbers(3, 3))::correlation);
            assertThrows(IllegalStateException.class, PairedData.of(numbers(1), numbers(3))::correlation);
        }
    }

    @Nested
    class Steps {

        @Test
        void findBothSpreadsAndTheProducts() {
            final Solution<ExactNumber> solution = THREE.correlationWithSteps();
            assertEquals(THREE.correlation(), solution.result());
            assertEquals(List.of("correlation.meanX", "correlation.meanY", "correlation.squaresX",
                    "correlation.squaresY", "correlation.products", "correlation.divide"),
                    solution.steps().stream().map(Step::rule).toList());
            assertEquals(List.of("\\bar{x} = 2", "\\bar{y} = 2",
                    "\\left(1 - 2\\right)^2 + \\left(2 - 2\\right)^2 + \\left(3 - 2\\right)^2 = 2",
                    "\\left(1 - 2\\right)^2 + \\left(3 - 2\\right)^2 + \\left(2 - 2\\right)^2 = 2",
                    "\\left(1 - 2\\right)\\left(1 - 2\\right) + \\left(2 - 2\\right)\\left(3 - 2\\right)"
                            + " + \\left(3 - 2\\right)\\left(2 - 2\\right) = 1",
                    "r = \\frac{1}{\\sqrt{2 \\cdot 2}} = \\frac{1}{2} = 0.5"), latex(solution));
        }

        @Test
        void theMeanOfYIsNamedAfterIt() {
            final List<Step> steps = STUDY.correlationWithSteps().steps();
            assertEquals("\\bar{x} = \\frac{15}{5} = 3", steps.get(0).substeps().get(1).latex());
            assertEquals("\\bar{y} = \\frac{20}{5} = 4", steps.get(1).substeps().get(1).latex());
        }

        @Test
        void aRootComesWithItsDecimal() {
            assertEquals("r = \\frac{6}{\\sqrt{10 \\cdot 6}} = \\frac{\\sqrt{15}}{5} \\approx 0.7746",
                    latex(STUDY.correlationWithSteps()).get(5));
        }

        @Test
        void nearlyMinusOneIsNotRoundedToIt() {
            final PairedData data = PairedData.of(numbers(1, 2, 3), numbers(3000, 2000, 1001));
            assertTrue(latex(data.correlationWithSteps()).get(5).endsWith("\\approx -0.99999996"),
                    latex(data.correlationWithSteps()).get(5));
        }

        @Test
        void longListsAreShortened() {
            final double[] values = LongStream.rangeClosed(1, 21).asDoubleStream().toArray();
            final String products = latex(PairedData.of(values, values).correlationWithSteps()).get(4);
            assertTrue(products.endsWith(" + \\cdots + \\left(21 - 11\\right)\\left(21 - 11\\right) = 770"), products);
        }
    }

    @Nested
    class Large {

        @Test
        @Timeout(20)
        void aMillionPairs() {
            final DataSet x = DataSet.of(LongStream.rangeClosed(1, 1_000_000).mapToObj(ExactNumber::of).toList());
            final DataSet y = DataSet.of(LongStream.rangeClosed(1, 1_000_000).mapToObj(i -> ExactNumber.of(5 - 3 * i))
                    .toList());
            assertEquals(ExactNumber.of(-1), new PairedData(x, y).correlation());
        }

        @Test
        @Timeout(20)
        void manyLongDecimals() {
            // r = 1/√(1 + 1/9) ≈ 0.9487 for y = 3x + noise with the spread of x
            final Random random = new Random(7);
            final double[] x = DoubleStream.generate(random::nextGaussian).limit(20_000).toArray();
            final double[] y = DoubleStream.of(x).map(value -> 3 * value + random.nextGaussian()).toArray();
            assertEquals(0.9487, PairedData.of(x, y).correlation().doubleValue(), 0.005);
        }
    }
}
