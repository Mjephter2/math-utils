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
class ChiSquaredDistributionTests {

    private static final double INFINITY = Double.POSITIVE_INFINITY;
    private static final ExactNumber ROOT = ExactNumber.of(2).sqrt().orElseThrow();
    private static final ChiSquaredDistribution THREE = new ChiSquaredDistribution(3);
    private static final ChiSquaredDistribution FOUR = new ChiSquaredDistribution(4);
    private static final ChiSquaredDistribution NINE = new ChiSquaredDistribution(9);

    /** Compares two numbers within a relative error of 1e-12. */
    private static void assertClose(final double expected, final double actual) {
        assertEquals(expected, actual, 1e-12 * Math.abs(expected));
    }

    @Test
    void needsAtLeastOneDegreeOfFreedom() {
        assertThrows(IllegalArgumentException.class, () -> new ChiSquaredDistribution(0));
    }

    @Test
    void meanAndVariance() {
        assertEquals("9", NINE.mean().toString());
        assertEquals("18", NINE.variance().toString());
        assertEquals("3\u221A2", NINE.standardDeviation().toString());
    }

    @Nested
    class Decimals {

        @ParameterizedTest
        @CsvSource({"1, 0.5, 0.4393912894677224", "3, 2, 0.20755374871029735", "10, 30, 0.00032263135365426939",
            "500, 520, 0.0099798029765304332", "1, 0, Infinity", "2, 0, 0.5", "3, 0, 0", "3, -1, 0",
            "3, Infinity, 0"})
        void density(final long degrees, final double value, final double expected) {
            assertClose(expected, new ChiSquaredDistribution(degrees).density(value));
        }

        @ParameterizedTest
        @CsvSource({"1, 3.841, 0.050013683763956705, 0.9499863162360433",
            "3, 7.815, 0.049993902974883896, 0.9500060970251161",
            "3, 0.001, 0.99999159208094195, 8.4079190580461591e-6", "10, 300, 1.5546747543803181e-58, 1",
            "500, 400, 0.99963792954171031, 0.00036207045828969313",
            "20000, 20100, 0.30765755929743444, 0.69234244070256556", "3, 4.9e-324, 1, 0", "3, 0, 1, 0", "3, -5, 1, 0", "3, Infinity, 0, 1"})
        void oneSide(final long degrees, final double value, final double atLeast, final double atMost) {
            final ChiSquaredDistribution distribution = new ChiSquaredDistribution(degrees);
            assertClose(atLeast, distribution.probabilityAtLeast(value));
            assertClose(atMost, distribution.probabilityAtMost(value));
        }

        @ParameterizedTest
        @CsvSource({"5, 5.0001, 8.7173386960186094e-6", "20, 20.001, 6.170357981965832e-6",
            "8.99, 9.01, 0.0018461804744904739", "2, 30, 0.99102888485783406", "2, 6, 0.25154931453415983"})
        void betweenTwoValues(final double low, final double high, final double expected) {
            assertClose(expected, NINE.probabilityBetween(low, high));
        }

        @Test
        void rangesWithoutAnEndAndEmptyOnes() {
            assertEquals(1, NINE.probabilityBetween(-INFINITY, INFINITY));
            assertEquals(NINE.probabilityAtLeast(2), NINE.probabilityBetween(2, INFINITY));
            assertEquals(NINE.probabilityAtMost(2), NINE.probabilityBetween(-1, 2));
            assertEquals(0, NINE.probabilityBetween(2, 2));
            assertEquals(0, NINE.probabilityBetween(-3, -2));
        }

        @ParameterizedTest
        @CsvSource({"1, 0.95, 3.841458820694126", "3, 0.05, 0.3518463177492714", "10, 1e-30, 5.2103444317015672e-6",
            "200, 0.4, 194.31933362022923", "5, 0.999, 20.515005652432878", "5, 0, 0", "5, 1, Infinity"})
        void quantiles(final long degrees, final double probability, final double expected) {
            assertClose(expected, new ChiSquaredDistribution(degrees).quantile(probability));
        }

        @Test
        void quantilesUndoProbabilities() {
            for (long degrees = 1; degrees < 20_000; degrees = degrees * 3 + 1) {
                final ChiSquaredDistribution distribution = new ChiSquaredDistribution(degrees);
                for (double probability = 1e-12; probability < 1; probability *= 3) {
                    assertEquals(probability, distribution.probabilityAtMost(distribution.quantile(probability)),
                            1e-11 * probability);
                }
            }
        }

        @Test
        void oneDegreeIsTheSquareOfANormalMeasurement() {
            final NormalDistribution normal = new NormalDistribution(0, 1);
            final ChiSquaredDistribution one = new ChiSquaredDistribution(1);
            for (final double value : new double[] {0.01, 0.5, 1, 3, 30}) {
                assertClose(2 * normal.probabilityAtLeast(value), one.probabilityAtLeast(value * value));
            }
        }

        @Test
        void rejectsWhatIsNotANumberOrAProbability() {
            assertThrows(IllegalArgumentException.class, () -> NINE.density(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> NINE.probabilityAtLeast(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> NINE.probabilityAtMost(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> NINE.probabilityBetween(Double.NaN, 1));
            assertThrows(IllegalArgumentException.class, () -> NINE.probabilityBetween(1, Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> NINE.quantile(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> NINE.quantile(-0.1));
            assertThrows(IllegalArgumentException.class, () -> NINE.quantile(1.1));
        }

        @Test
        @Timeout(10)
        void aHundredThousandProbabilities() {
            double last = 1;
            for (int i = 1; i < 100_000; i++) {
                final double next = THREE.probabilityAtLeast(i / 1000.0);
                assertTrue(next < last);
                last = next;
            }
        }
    }

    @Nested
    class Exact {

        @Test
        void forAnEvenNumberOfDegreesOfFreedom() {
            assertEquals("3e^(-2)", FOUR.exactProbabilityAtLeast(ExactNumber.of(4)).orElseThrow().toString());
            assertEquals("1 - 3e^(-2)", FOUR.exactProbabilityAtMost(ExactNumber.of(4)).orElseThrow().toString());
            for (long degrees = 2; degrees < 60; degrees += 2) {
                final ChiSquaredDistribution distribution = new ChiSquaredDistribution(degrees);
                assertClose(distribution.exactProbabilityAtLeast(ExactNumber.of(50)).orElseThrow().doubleValue(),
                        distribution.probabilityAtLeast(50));
            }
        }

        @Test
        void notForAnOddNumber() {
            assertEquals(Optional.empty(), THREE.exactProbabilityAtLeast(ExactNumber.ONE));
            assertEquals(Optional.empty(), THREE.exactProbabilityAtMost(ExactNumber.ONE));
        }

        @Test
        void neverBelowZero() {
            assertEquals(Optional.of(ExactNumber.ONE), THREE.exactProbabilityAtLeast(ExactNumber.ZERO));
            assertEquals(Optional.of(ExactNumber.ZERO), THREE.exactProbabilityAtMost(ExactNumber.of(-1)));
        }

        @Test
        void ranges() {
            assertEquals(FOUR.exactProbabilityAtMost(ExactNumber.ONE),
                    FOUR.exactProbabilityBetween(ExactNumber.ZERO, ExactNumber.ONE));
            assertEquals(Optional.empty(), FOUR.exactProbabilityBetween(ExactNumber.ONE, ExactNumber.of(2)));
            assertEquals(Optional.of(ExactNumber.ZERO), FOUR.exactProbabilityBetween(ExactNumber.ONE, ExactNumber.ONE));
        }

        @Test
        void quantiles() {
            final ExactNumber half = ExactNumber.fraction(1, 2);
            assertEquals(2 * Math.log(2),
                    new ChiSquaredDistribution(2).exactQuantile(half).orElseThrow().doubleValue(), 1e-15);
            assertEquals(Optional.empty(), THREE.exactQuantile(half));
            assertEquals(Optional.of(ExactNumber.ZERO), THREE.exactQuantile(ExactNumber.ZERO));
        }

        @Test
        void needsFractions() {
            assertThrows(IllegalArgumentException.class, () -> FOUR.exactProbabilityAtMost(ROOT));
            assertThrows(IllegalArgumentException.class, () -> FOUR.exactProbabilityAtLeast(null));
            assertThrows(IllegalArgumentException.class, () -> FOUR.exactProbabilityBetween(ROOT, ROOT));
            assertThrows(IllegalArgumentException.class, () -> FOUR.exactProbabilityBetween(ExactNumber.ONE, null));
            assertThrows(IllegalArgumentException.class, () -> FOUR.exactQuantile(ExactNumber.of(2)));
        }
    }
}
