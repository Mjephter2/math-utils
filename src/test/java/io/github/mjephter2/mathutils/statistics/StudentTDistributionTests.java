package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The expected decimals were worked out to 17 digits with arithmetic of 40 digits. */
class StudentTDistributionTests {

    private static final double INFINITY = Double.POSITIVE_INFINITY;
    private static final ExactNumber ROOT = ExactNumber.of(2).sqrt().orElseThrow();
    private static final StudentTDistribution FOUR = new StudentTDistribution(4);
    private static final StudentTDistribution NINE = new StudentTDistribution(9);

    /** Compares two numbers within a relative error of 1e-12. */
    private static void assertClose(final double expected, final double actual) {
        assertEquals(expected, actual, 1e-12 * Math.abs(expected));
    }

    @Nested
    class Creating {

        @Test
        void decimalsAreReadAsWritten() {
            assertEquals("36/5", new StudentTDistribution(7.2).degreesOfFreedom().toString());
        }

        @Test
        void needsAtLeastOneDegreeOfFreedom() {
            assertThrows(IllegalArgumentException.class, () -> new StudentTDistribution(0.99));
            assertThrows(IllegalArgumentException.class, () -> new StudentTDistribution(INFINITY));
            assertThrows(IllegalArgumentException.class, () -> new StudentTDistribution(null));
            assertThrows(IllegalArgumentException.class, () -> new StudentTDistribution(ROOT));
        }
    }

    @Nested
    class Moments {

        @Test
        void exist() {
            assertEquals(ExactNumber.ZERO, FOUR.mean());
            assertEquals("2", FOUR.variance().toString());
            assertEquals("\u221A2", FOUR.standardDeviation().toString());
            assertEquals(ExactNumber.ZERO, new StudentTDistribution(2).mean());
        }

        @Test
        void areMissingForFewDegreesOfFreedom() {
            assertThrows(ArithmeticException.class, new StudentTDistribution(1)::mean);
            assertThrows(ArithmeticException.class, new StudentTDistribution(2)::variance);
            assertThrows(ArithmeticException.class, new StudentTDistribution(1.5)::standardDeviation);
        }
    }

    @Nested
    class Decimals {

        @ParameterizedTest
        @CsvSource({"1, 0, 0.31830988618379067", "5, 2, 0.065090310326216466", "7.5, -3, 0.013526306150169076",
            "200, 1, 0.24136705608785199", "3, Infinity, 0"})
        void density(final double degrees, final double value, final double expected) {
            assertClose(expected, new StudentTDistribution(degrees).density(value));
        }

        @ParameterizedTest
        @CsvSource({"1, 1, 0.25", "4, 2, 0.058058261758407797", "4, 2.776, 0.025011389159988201",
            "7.5, 3, 0.0091954693041022551", "30, 40, 6.8630225972032014e-28", "1000, 1.96, 0.025136592477874357",
            "3, 0, 0.5", "3, Infinity, 0", "3, -Infinity, 1"})
        void oneSide(final double degrees, final double value, final double expected) {
            final StudentTDistribution distribution = new StudentTDistribution(degrees);
            assertClose(expected, distribution.probabilityAtLeast(value));
            assertClose(expected, distribution.probabilityAtMost(-value));
            assertClose(1 - expected, distribution.probabilityAtMost(value));
        }

        @Test
        void betweenTwoValues() {
            assertClose(6.1706821483160988e-6, NINE.probabilityBetween(2, 2.0001));
            assertClose(6.1706821483160988e-6, NINE.probabilityBetween(-2.0001, -2));
            assertClose(0.030798229930143413, NINE.probabilityBetween(2, 3));
            assertClose(0.79000539004569272, NINE.probabilityBetween(-1, 2));
            assertClose(0.79000539004569272, NINE.probabilityBetween(-2, 1));
            assertEquals(1, NINE.probabilityBetween(-1e9, 1e9));
        }

        @Test
        void rangesWithoutAnEndAndEmptyOnes() {
            assertEquals(1, FOUR.probabilityBetween(-INFINITY, INFINITY));
            assertEquals(FOUR.probabilityAtLeast(2), FOUR.probabilityBetween(2, INFINITY));
            assertEquals(FOUR.probabilityAtMost(2), FOUR.probabilityBetween(-INFINITY, 2));
            assertEquals(0, FOUR.probabilityBetween(2, 2));
            assertEquals(0, FOUR.probabilityBetween(3, 2));
        }

        @ParameterizedTest
        @CsvSource({"4, 0.025, -2.7764451051977944", "1, 0.1, -3.0776835371752534", "7.5, 0.3, -0.5474128775812612",
            "100, 1e-30, -16.564489177605758", "9, 0.5, 0"})
        void quantiles(final double degrees, final double probability, final double expected) {
            assertClose(expected, new StudentTDistribution(degrees).quantile(probability));
        }

        @Test
        void quantilesAboveTheMiddle() {
            assertClose(2.7764451051977944, FOUR.quantile(0.975));
            assertClose(0.5474128775812612, new StudentTDistribution(7.5).quantile(0.7));
            assertEquals(INFINITY, FOUR.quantile(1));
            assertEquals(-INFINITY, FOUR.quantile(0));
        }

        @Test
        void withOneDegreeOfFreedomFarOut() {
            // the probability of at least t is nearly 1/(πt)
            final StudentTDistribution one = new StudentTDistribution(1);
            assertClose(1 / (Math.PI * 1e170), one.probabilityAtLeast(1e170));
            assertClose(-1 / (Math.PI * 1e-300), one.quantile(1e-300));
            assertEquals(-INFINITY, one.quantile(Double.MIN_VALUE));
        }

        @Test
        void withManyDegreesOfFreedomIsNearlyNormal() {
            final NormalDistribution normal = new NormalDistribution(0, 1);
            final StudentTDistribution many = new StudentTDistribution(1e15);
            for (final double value : new double[] {-3, 0.1, 1, 6}) {
                assertClose(normal.density(value), many.density(value));
                assertClose(normal.probabilityAtLeast(value), many.probabilityAtLeast(value));
            }
            assertClose(normal.quantile(1e-9), many.quantile(1e-9));
        }

        @Test
        void quantilesUndoProbabilities() {
            for (double degrees = 1; degrees < 1e6; degrees *= 2.7) {
                final StudentTDistribution distribution = new StudentTDistribution(degrees);
                for (double probability = 1e-12; probability < 0.5; probability *= 3) {
                    assertClose(probability, distribution.probabilityAtMost(distribution.quantile(probability)));
                }
            }
        }

        @Test
        void rejectsWhatIsNotANumberOrAProbability() {
            assertThrows(IllegalArgumentException.class, () -> FOUR.density(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> FOUR.probabilityAtLeast(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> FOUR.probabilityAtMost(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> FOUR.probabilityBetween(Double.NaN, 1));
            assertThrows(IllegalArgumentException.class, () -> FOUR.probabilityBetween(1, Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> FOUR.quantile(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> FOUR.quantile(-0.1));
            assertThrows(IllegalArgumentException.class, () -> FOUR.quantile(1.1));
        }

        @Test
        @Timeout(10)
        void aHundredThousandProbabilities() {
            double last = 1;
            for (int i = 0; i < 100_000; i++) {
                final double next = NINE.probabilityAtLeast(i / 1000.0);
                assertTrue(next < last);
                last = next;
            }
        }
    }

    @Nested
    class Exact {

        @Test
        void onlyAtZero() {
            final Optional<ExactNumber> half = Optional.of(ExactNumber.fraction(1, 2));
            assertEquals(half, FOUR.exactProbabilityAtMost(ExactNumber.ZERO));
            assertEquals(half, FOUR.exactProbabilityAtLeast(ExactNumber.ZERO));
            assertEquals(Optional.empty(), FOUR.exactProbabilityAtLeast(ExactNumber.ONE));
            assertEquals(Optional.of(ExactNumber.ZERO), FOUR.exactQuantile(ExactNumber.fraction(1, 2)));
            assertEquals(Optional.empty(), FOUR.exactQuantile(ExactNumber.ONE));
        }

        @Test
        void emptyRanges() {
            assertEquals(Optional.of(ExactNumber.ZERO), FOUR.exactProbabilityBetween(ExactNumber.ONE, ExactNumber.ZERO));
            assertEquals(Optional.empty(), FOUR.exactProbabilityBetween(ExactNumber.ZERO, ExactNumber.ONE));
        }

        @Test
        void needsFractions() {
            assertThrows(IllegalArgumentException.class, () -> FOUR.exactProbabilityAtMost(ROOT));
            assertThrows(IllegalArgumentException.class, () -> FOUR.exactProbabilityBetween(ROOT, ROOT));
            assertThrows(IllegalArgumentException.class, () -> FOUR.exactProbabilityBetween(ExactNumber.ONE, null));
            assertThrows(IllegalArgumentException.class, () -> FOUR.exactQuantile(ExactNumber.of(2)));
        }
    }
}
