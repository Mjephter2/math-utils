package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The expected decimals were worked out to 20 digits with arithmetic of 40 digits. */
class NormalDistributionTests {

    private static final double INFINITY = Double.POSITIVE_INFINITY;
    private static final NormalDistribution STANDARD = new NormalDistribution(0, 1);
    /** Test scores with mean 100 and standard deviation 15. */
    private static final NormalDistribution SCORES = new NormalDistribution(100, 15);
    private static final ExactNumber ROOT = ExactNumber.of(2).sqrt().orElseThrow();

    private static ExactNumber number(final double value) {
        return ExactNumber.of(value);
    }

    /** Compares two numbers within a relative error of 1e-13. */
    private static void assertClose(final double expected, final double actual) {
        assertEquals(expected, actual, 1e-13 * Math.abs(expected));
    }

    @Nested
    class Creating {

        @Test
        void decimalsAreReadAsWritten() {
            final NormalDistribution distribution = new NormalDistribution(0.1, 0.25);
            assertEquals("1/10", distribution.mean().toString());
            assertEquals("1/4", distribution.standardDeviation().toString());
            assertEquals("1/16", distribution.variance().toString());
        }

        @Test
        void standardDeviationCanHaveASquareRoot() {
            final NormalDistribution distribution = new NormalDistribution(ExactNumber.ONE, ROOT);
            assertEquals("2", distribution.variance().toString());
            assertEquals("\u221A2", distribution.standardDeviation().toString());
            assertClose(0.15865525393145705, distribution.probabilityAtLeast(1 + Math.sqrt(2)));
            assertClose(1 + Math.sqrt(2) * 1.2815515655446005, distribution.quantile(0.9));
        }

        @Test
        void rejectsWhatIsNotAMeanOrAStandardDeviation() {
            assertThrows(IllegalArgumentException.class, () -> new NormalDistribution(INFINITY, 1));
            assertThrows(IllegalArgumentException.class, () -> new NormalDistribution(0, 0));
            assertThrows(IllegalArgumentException.class, () -> new NormalDistribution(0, -1));
            assertThrows(IllegalArgumentException.class, () -> new NormalDistribution(null, ExactNumber.ONE));
            assertThrows(IllegalArgumentException.class, () -> new NormalDistribution(ROOT, ExactNumber.ONE));
            assertThrows(IllegalArgumentException.class, () -> new NormalDistribution(ExactNumber.ONE, null));
        }
    }

    @Nested
    class Decimals {

        @Test
        void standardScore() {
            assertEquals(2, SCORES.standardScore(130));
            assertEquals(-1, SCORES.standardScore(85));
            assertEquals(INFINITY, SCORES.standardScore(INFINITY));
            assertEquals(-INFINITY, SCORES.standardScore(-INFINITY));
        }

        @Test
        void density() {
            assertClose(0.3989422804014327, STANDARD.density(0));
            assertClose(0.24197072451914335, STANDARD.density(1));
            assertClose(0.24197072451914335, STANDARD.density(-1));
            assertClose(1.4736461348785475e-196, STANDARD.density(30));
            assertClose(0.24197072451914335 / 15, SCORES.density(115));
            assertEquals(0, STANDARD.density(INFINITY));
        }

        @Test
        void probabilitiesOnOneSideOfAValue() {
            assertEquals(0.5, STANDARD.probabilityAtMost(0));
            assertClose(0.3085375387259869, STANDARD.probabilityAtLeast(0.5));
            assertClose(0.15865525393145705, SCORES.probabilityAtLeast(115));
            assertClose(0.15865525393145705, SCORES.probabilityAtMost(85));
            assertClose(1 - 0.024997895148220435, STANDARD.probabilityAtMost(1.96));
        }

        @Test
        void smallTailsKeepTheirDigits() {
            assertClose(0.0013498980316300946, STANDARD.probabilityAtLeast(3));
            assertClose(7.619853024160526e-24, STANDARD.probabilityAtLeast(10));
            assertClose(5.725571222524577e-300, STANDARD.probabilityAtMost(-37));
            assertEquals(0, STANDARD.probabilityAtLeast(40));
        }

        @Test
        void probabilityOfARange() {
            assertClose(1 - 2 * 0.15865525393145705, STANDARD.probabilityBetween(-1, 1));
            assertClose(0.6901125632423830, STANDARD.probabilityBetween(-0.5, 3));
            assertClose(0.6901125632423830, STANDARD.probabilityBetween(-3, 0.5));
            assertClose(0.15862358268962393, STANDARD.probabilityBetween(1, 4));
            assertClose(0.15862358268962393, SCORES.probabilityBetween(40, 85));
            assertEquals(0, STANDARD.probabilityBetween(2, 1));
            assertEquals(0, STANDARD.probabilityBetween(2, 2));
        }

        @Test
        void narrowRangesKeepTheirDigits() {
            assertClose(3.813877582522939e-7, STANDARD.probabilityBetween(0.3, 0.300001));
            assertClose(5.520893153043283e-94, STANDARD.probabilityBetween(20, 20.000001));
            assertEquals(0, STANDARD.probabilityBetween(50, 50.000001));
        }

        @Test
        void infiniteEnds() {
            assertEquals(1, SCORES.probabilityBetween(-INFINITY, INFINITY));
            assertClose(0.15865525393145705, SCORES.probabilityBetween(-INFINITY, 85));
            assertClose(0.15865525393145705, SCORES.probabilityBetween(115, INFINITY));
            assertEquals(1, SCORES.probabilityAtMost(INFINITY));
            assertEquals(0, SCORES.probabilityAtMost(-INFINITY));
        }

        @Test
        void quantiles() {
            assertEquals(100, SCORES.quantile(0.5));
            assertClose(1.9599639845400543, STANDARD.quantile(0.975));
            assertClose(-1.9599639845400543, STANDARD.quantile(0.025));
            assertClose(0.2533471031357998, STANDARD.quantile(0.6));
            assertClose(100 + 15 * 1.2815515655446005, SCORES.quantile(0.9));
            assertClose(-37.0470962993612, STANDARD.quantile(1e-300));
            assertEquals(-INFINITY, STANDARD.quantile(0));
            assertEquals(INFINITY, STANDARD.quantile(1));
        }

        @Test
        void quantileIsTheValueWithThatProbability() {
            for (int i = 1; i < 1000; i++) {
                assertClose(i / 1000.0, STANDARD.probabilityAtMost(STANDARD.quantile(i / 1000.0)));
            }
        }

        @Test
        void rejectsWhatIsNotANumberOrAProbability() {
            assertThrows(IllegalArgumentException.class, () -> STANDARD.density(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> STANDARD.probabilityAtMost(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> STANDARD.probabilityBetween(Double.NaN, 1));
            assertThrows(IllegalArgumentException.class, () -> STANDARD.probabilityBetween(1, Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> STANDARD.quantile(-0.1));
            assertThrows(IllegalArgumentException.class, () -> STANDARD.quantile(1.1));
            assertThrows(IllegalArgumentException.class, () -> STANDARD.quantile(Double.NaN));
        }
    }

    @Nested
    class Exact {

        @Test
        void halfLiesOnEachSideOfTheMean() {
            assertEquals("1/2", SCORES.exactProbabilityAtMost(number(100)).orElseThrow().toString());
            assertEquals("1/2", SCORES.exactProbabilityAtLeast(number(100)).orElseThrow().toString());
            assertEquals("100", SCORES.exactQuantile(number(0.5)).orElseThrow().toString());
        }

        @Test
        void nothingElseIsExact() {
            assertEquals(Optional.empty(), SCORES.exactProbabilityAtMost(number(101)));
            assertEquals(Optional.empty(), SCORES.exactProbabilityAtLeast(number(99)));
            assertEquals(Optional.empty(), SCORES.exactProbabilityBetween(number(85), number(115)));
            assertEquals(Optional.empty(), SCORES.exactQuantile(number(0.9)));
        }

        @Test
        void anEmptyRangeHasProbabilityZero() {
            assertEquals(Optional.of(ExactNumber.ZERO), SCORES.exactProbabilityBetween(number(2), number(2)));
            assertEquals(Optional.of(ExactNumber.ZERO), SCORES.exactProbabilityBetween(number(2), number(1)));
        }

        @Test
        void rejectsWhatIsNotAFractionOrAProbability() {
            assertThrows(IllegalArgumentException.class, () -> SCORES.exactProbabilityAtMost(null));
            assertThrows(IllegalArgumentException.class, () -> SCORES.exactProbabilityAtLeast(ROOT));
            assertThrows(IllegalArgumentException.class, () -> SCORES.exactProbabilityBetween(ROOT, ExactNumber.ONE));
            assertThrows(IllegalArgumentException.class, () -> SCORES.exactProbabilityBetween(ExactNumber.ONE, ROOT));
            assertThrows(IllegalArgumentException.class, () -> SCORES.exactQuantile(number(2)));
        }
    }

    @Nested
    class Large {

        @Test
        void valuesAtTheEndsOfTheDoubleRange() {
            assertEquals(1, STANDARD.probabilityBetween(-1e308, 1e308));
            assertClose(0.15865525393145705, new NormalDistribution(0, 1e300).probabilityAtLeast(1e300));
            assertClose(0.15865525393145705, new NormalDistribution(0, 1e-300).probabilityAtLeast(1e-300));
            assertEquals(1, new NormalDistribution(0, 1e-300).probabilityBetween(-1e300, 1e300));
        }

        @Test
        @Timeout(10)
        void probabilitiesOfManyRangesAddUpToOne() {
            double sum = 0;
            for (int i = -50_000; i < 50_000; i++) {
                sum += STANDARD.probabilityBetween(i / 5000.0, (i + 1) / 5000.0);
            }
            assertEquals(1, sum, 1e-9);
        }
    }
}
