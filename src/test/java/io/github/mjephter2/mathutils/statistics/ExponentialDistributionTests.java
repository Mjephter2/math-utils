package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExponentialDistributionTests {

    /** The wait in hours for a call at a desk that gets 4 calls an hour. */
    private static final ExponentialDistribution CALLS = new ExponentialDistribution(4);
    private static final ExactNumber ROOT = ExactNumber.of(2).sqrt().orElseThrow();

    private static ExactNumber number(final double value) {
        return ExactNumber.of(value);
    }

    private static void assertExact(final String expected, final Optional<ExactValue> actual) {
        assertEquals(expected, actual.orElseThrow().toString());
    }

    /** Compares two numbers within a relative error of 1e-13. */
    private static void assertClose(final double expected, final double actual) {
        assertEquals(expected, actual, 1e-13 * expected);
    }

    @Nested
    class Creating {

        @Test
        void decimalRateIsReadAsWritten() {
            assertEquals("1/10", new ExponentialDistribution(0.1).rate().toString());
        }

        @Test
        void rejectsRatesThatAreNotFractionsAboveZero() {
            assertThrows(IllegalArgumentException.class, () -> new ExponentialDistribution(0));
            assertThrows(IllegalArgumentException.class, () -> new ExponentialDistribution(-1));
            assertThrows(IllegalArgumentException.class, () -> new ExponentialDistribution(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> new ExponentialDistribution(null));
            assertThrows(IllegalArgumentException.class, () -> new ExponentialDistribution(ROOT));
        }
    }

    @Nested
    class Exact {

        @Test
        void probabilitiesOnOneSideOfAValue() {
            assertExact("1 - e^(-2)", CALLS.exactProbabilityAtMost(number(0.5)));
            assertExact("e^(-2)", CALLS.exactProbabilityAtLeast(number(0.5)));
        }

        @Test
        void nothingLiesBelowZero() {
            assertExact("0", CALLS.exactProbabilityAtMost(ExactNumber.ZERO));
            assertExact("0", CALLS.exactProbabilityAtMost(number(-1)));
            assertExact("1", CALLS.exactProbabilityAtLeast(ExactNumber.ZERO));
            assertExact("1", CALLS.exactProbabilityAtLeast(number(-1)));
        }

        @Test
        void probabilityOfARangeThatNeedsOnePower() {
            assertExact("1 - e^(-2)", CALLS.exactProbabilityBetween(ExactNumber.ZERO, number(0.5)));
            assertExact("1 - e^(-2)", CALLS.exactProbabilityBetween(number(-3), number(0.5)));
            assertExact("0", CALLS.exactProbabilityBetween(number(-3), number(-1)));
            assertExact("0", CALLS.exactProbabilityBetween(number(2), number(2)));
            assertExact("0", CALLS.exactProbabilityBetween(number(2), number(1)));
        }

        @Test
        void aRangeThatNeedsTwoPowersHasNoExactProbability() {
            assertEquals(Optional.empty(), CALLS.exactProbabilityBetween(number(1), number(2)));
        }

        @Test
        void quantiles() {
            assertExact("ln(2)/4", CALLS.exactQuantile(number(0.5)));
            assertExact("ln(10)/4", CALLS.exactQuantile(number(0.9)));
            assertExact("0", CALLS.exactQuantile(ExactNumber.ZERO));
            assertEquals(Optional.empty(), CALLS.exactQuantile(ExactNumber.ONE));
        }

        @Test
        void rejectsWhatIsNotAFractionOrAProbability() {
            assertThrows(IllegalArgumentException.class, () -> CALLS.exactProbabilityAtMost(null));
            assertThrows(IllegalArgumentException.class, () -> CALLS.exactProbabilityAtLeast(ROOT));
            assertThrows(IllegalArgumentException.class, () -> CALLS.exactProbabilityBetween(ROOT, ExactNumber.ONE));
            assertThrows(IllegalArgumentException.class, () -> CALLS.exactProbabilityBetween(ExactNumber.ONE, null));
            assertThrows(IllegalArgumentException.class, () -> CALLS.exactQuantile(number(1.5)));
        }
    }

    @Nested
    class Decimals {

        @Test
        void density() {
            assertEquals(4, CALLS.density(0));
            assertClose(4 * Math.exp(-2), CALLS.density(0.5));
            assertEquals(0, CALLS.density(-0.1));
            assertEquals(0, CALLS.density(Double.POSITIVE_INFINITY));
        }

        @Test
        void probabilities() {
            assertClose(0.8646647167633873, CALLS.probabilityAtMost(0.5));
            assertClose(0.1353352832366127, CALLS.probabilityAtLeast(0.5));
            assertClose(0.23254415793482963, CALLS.probabilityBetween(0.25, 0.5));
        }

        @Test
        void belowZeroAndSwappedEnds() {
            assertEquals(0, CALLS.probabilityAtMost(-1));
            assertEquals(1, CALLS.probabilityAtLeast(-1));
            assertEquals(0, CALLS.probabilityBetween(2, 1));
        }

        @Test
        void infiniteEnds() {
            assertEquals(1, CALLS.probabilityAtMost(Double.POSITIVE_INFINITY));
            assertEquals(0, CALLS.probabilityAtLeast(Double.POSITIVE_INFINITY));
            assertEquals(1, CALLS.probabilityBetween(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY));
        }

        @Test
        void smallProbabilitiesKeepTheirDigits() {
            assertClose(4e-20, CALLS.probabilityAtMost(1e-20));
            assertClose(7.326255540841161e-11, CALLS.probabilityBetween(1, 1.000000001));
            assertClose(1.915169596714006e-174, CALLS.probabilityAtLeast(100));
        }

        @Test
        void quantiles() {
            assertClose(0.5756462732485115, CALLS.quantile(0.9));
            assertClose(2.5e-21, CALLS.quantile(1e-20));
            assertEquals(0, CALLS.quantile(0));
            assertEquals(Double.POSITIVE_INFINITY, CALLS.quantile(1));
        }

        @Test
        void quantileIsTheValueWithThatProbability() {
            for (int i = 1; i < 100; i++) {
                assertClose(i / 100.0, CALLS.probabilityAtMost(CALLS.quantile(i / 100.0)));
            }
        }

        @Test
        void rejectsWhatIsNotANumberOrAProbability() {
            assertThrows(IllegalArgumentException.class, () -> CALLS.density(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> CALLS.probabilityAtMost(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> CALLS.probabilityAtLeast(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> CALLS.quantile(-0.1));
            assertThrows(IllegalArgumentException.class, () -> CALLS.quantile(1.1));
            assertThrows(IllegalArgumentException.class, () -> CALLS.quantile(Double.NaN));
        }
    }

    @Nested
    class Large {

        @Test
        void ratesAtTheEndsOfTheDoubleRange() {
            assertClose(1 - Math.exp(-1), new ExponentialDistribution(1e300).probabilityAtMost(1e-300));
            assertClose(1 - Math.exp(-1), new ExponentialDistribution(1e-300).probabilityAtMost(1e300));
            assertEquals(1, new ExponentialDistribution(1e300).probabilityAtMost(1e300));
        }

        @Test
        @Timeout(10)
        void manyProbabilities() {
            double sum = 0;
            for (int i = 0; i < 100_000; i++) {
                sum += CALLS.probabilityBetween(i / 1000.0, (i + 1) / 1000.0);
            }
            assertEquals(1, sum, 1e-9);
        }
    }

    @Test
    void meanVarianceAndStandardDeviation() {
        assertEquals("1/4", CALLS.mean().toString());
        assertEquals("1/16", CALLS.variance().toString());
        assertEquals("1/4", CALLS.standardDeviation().toString());
    }
}
