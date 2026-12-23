package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PoissonDistributionTests {

    private static final PoissonDistribution CALLS = new PoissonDistribution(4);

    @Nested
    class Creating {

        @Test
        void aDecimalAverageIsReadAsWritten() {
            assertEquals("5/2", new PoissonDistribution(2.5).rate().toString());
        }

        @Test
        void rejectsAnAverageThatIsNotAFractionAboveZero() {
            assertThrows(IllegalArgumentException.class, () -> new PoissonDistribution(0));
            assertThrows(IllegalArgumentException.class, () -> new PoissonDistribution(-1));
            assertThrows(IllegalArgumentException.class, () -> new PoissonDistribution(Double.POSITIVE_INFINITY));
            assertThrows(IllegalArgumentException.class, () -> new PoissonDistribution(null));
            final ExactNumber root = ExactNumber.of(2).sqrt().orElseThrow();
            assertThrows(IllegalArgumentException.class, () -> new PoissonDistribution(root));
        }
    }

    @Nested
    class Probabilities {

        @Test
        void ofEachValue() {
            assertEquals("e^(-4)", CALLS.probability(0).toString());
            assertEquals("4e^(-4)", CALLS.probability(1).toString());
            assertEquals("8e^(-4)", CALLS.probability(2).toString());
            assertEquals("32e^(-4)/3", CALLS.probability(3).toString());
            assertEquals("e^(-1/2)/8", new PoissonDistribution(0.5).probability(2).toString());
        }

        @Test
        void atMostAndAtLeast() {
            assertEquals("13e^(-4)", CALLS.probabilityAtMost(2).toString());
            assertEquals("1 - e^(-4)", CALLS.probabilityAtLeast(1).toString());
            assertEquals("1 - 13e^(-4)", CALLS.probabilityAtLeast(3).toString());
        }

        @Test
        void between() {
            assertEquals("12e^(-4)", CALLS.probabilityBetween(1, 2).toString());
            assertEquals("56e^(-4)/3", CALLS.probabilityBetween(2, 3).toString());
            assertEquals(CALLS.probabilityAtMost(5), CALLS.probabilityBetween(-7, 5));
            assertEquals(ExactNumber.ZERO, CALLS.probabilityBetween(3, 2));
        }

        @Test
        void belowZero() {
            assertEquals(ExactNumber.ZERO, CALLS.probability(-1));
            assertEquals(ExactNumber.ZERO, CALLS.probabilityAtMost(Long.MIN_VALUE));
            assertEquals(ExactNumber.ONE, CALLS.probabilityAtLeast(0));
            assertEquals(ExactNumber.ONE, CALLS.probabilityAtLeast(Long.MIN_VALUE));
        }

        @Test
        void asDecimals() {
            assertEquals(0.11067397840257369, CALLS.probabilityAtLeast(7).doubleValue(), 1e-16);
            assertEquals(1, new PoissonDistribution(2.5).probabilityAtLeast(20).doubleValue()
                    / 3.480448752116278e-12, 1e-13);
        }

        @Test
        void valuesWithTooManyDigitsAreRejected() {
            assertThrows(ArithmeticException.class, () -> CALLS.probability(Long.MAX_VALUE));
            assertThrows(ArithmeticException.class, () -> CALLS.probabilityAtLeast(100_000));
        }
    }

    @Test
    void meanVarianceAndStandardDeviation() {
        assertEquals("4", CALLS.mean().toString());
        assertEquals("4", CALLS.variance().toString());
        assertEquals("2", CALLS.standardDeviation().toString());
        assertEquals("\u221A10/2", new PoissonDistribution(2.5).standardDeviation().toString());
    }

    @Test
    @Timeout(20)
    void aLargeAverage() {
        final PoissonDistribution distribution = new PoissonDistribution(1_000);
        assertEquals(0.508409367168506, distribution.probabilityAtMost(1_000).doubleValue(), 1e-13);
        assertEquals(0.01261461134872150, distribution.probability(1_000).doubleValue(), 1e-14);
        assertEquals(1, distribution.probabilityBetween(500, 2_000).doubleValue(), 1e-13);
    }

    @Test
    @Timeout(20)
    void aValueNearTheMostDigits() {
        // For a large average, the count is at most the average about half of the time
        assertEquals(0.5, new PoissonDistribution(10_000).probabilityAtMost(10_000).doubleValue(), 0.003);
    }
}
