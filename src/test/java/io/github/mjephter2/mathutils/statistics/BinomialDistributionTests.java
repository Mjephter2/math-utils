package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BinomialDistributionTests {

    private static final BinomialDistribution COINS = new BinomialDistribution(4, 0.5);
    private static final BinomialDistribution DICE = new BinomialDistribution(3, ExactNumber.fraction(1, 6));

    @Nested
    class Creating {

        @Test
        void aDecimalProbabilityIsReadAsWritten() {
            assertEquals("3/10", new BinomialDistribution(5, 0.3).success().toString());
            assertEquals("7/10", new BinomialDistribution(5, 0.3).failure().toString());
        }

        @Test
        void rejectsFewerThanOneTrial() {
            assertThrows(IllegalArgumentException.class, () -> new BinomialDistribution(0, 0.5));
            assertThrows(IllegalArgumentException.class, () -> new BinomialDistribution(-1, 0.5));
        }

        @Test
        void rejectsWhatIsNotAProbability() {
            assertThrows(IllegalArgumentException.class, () -> new BinomialDistribution(3, -0.1));
            assertThrows(IllegalArgumentException.class, () -> new BinomialDistribution(3, 1.1));
            assertThrows(IllegalArgumentException.class, () -> new BinomialDistribution(3, Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> new BinomialDistribution(3, null));
            final ExactNumber root = ExactNumber.fraction(1, 2).sqrt().orElseThrow();
            assertThrows(IllegalArgumentException.class, () -> new BinomialDistribution(3, root));
        }
    }

    @Nested
    class Probabilities {

        @Test
        void ofEachValue() {
            final String[] expected = {"1/16", "1/4", "3/8", "1/4", "1/16"};
            for (int k = 0; k <= 4; k++) {
                assertEquals(expected[k], COINS.probability(k).toString());
            }
            assertEquals("5/72", DICE.probability(2).toString());
        }

        @Test
        void ofValuesTheCountCannotHaveAreZero() {
            for (final long value : new long[] {-1, 5, Long.MIN_VALUE, Long.MAX_VALUE}) {
                assertEquals(ExactNumber.ZERO, COINS.probability(value));
            }
        }

        @Test
        void atMostAndAtLeast() {
            assertEquals("5/16", COINS.probabilityAtMost(1).toString());
            assertEquals("11/16", COINS.probabilityAtLeast(2).toString());
            assertEquals("91/216", DICE.probabilityAtLeast(1).toString());
        }

        @Test
        void atMostAndAtLeastBeyondTheEnds() {
            assertEquals(ExactNumber.ZERO, COINS.probabilityAtMost(-1));
            assertEquals(ExactNumber.ONE, COINS.probabilityAtMost(Long.MAX_VALUE));
            assertEquals(ExactNumber.ONE, COINS.probabilityAtLeast(Long.MIN_VALUE));
            assertEquals(ExactNumber.ZERO, COINS.probabilityAtLeast(5));
        }

        @Test
        void between() {
            assertEquals("7/8", COINS.probabilityBetween(1, 3).toString());
            assertEquals(ExactNumber.ONE, COINS.probabilityBetween(-5, 10));
            assertEquals(ExactNumber.ZERO, COINS.probabilityBetween(3, 1));
        }

        @Test
        void aTrialThatNeverOrAlwaysSucceeds() {
            final BinomialDistribution never = new BinomialDistribution(3, 0);
            assertEquals(ExactNumber.ONE, never.probability(0));
            assertEquals(ExactNumber.ZERO, never.probabilityAtLeast(1));
            assertEquals(ExactNumber.ONE, never.probabilityAtMost(2));
            final BinomialDistribution always = new BinomialDistribution(3, 1);
            assertEquals(ExactNumber.ONE, always.probability(3));
            assertEquals(ExactNumber.ZERO, always.probabilityAtMost(2));
        }
    }

    @Nested
    class Summary {

        @Test
        void meanVarianceAndStandardDeviation() {
            assertEquals("2", COINS.mean().toString());
            assertEquals("1", COINS.variance().toString());
            assertEquals("1", COINS.standardDeviation().toString());
            assertEquals("1/2", DICE.mean().toString());
            assertEquals("5/12", DICE.variance().toString());
            assertEquals("\u221A15/6", DICE.standardDeviation().toString());
        }

        @Test
        void matchTheirDefinitions() {
            final BinomialDistribution distribution = new BinomialDistribution(12, 0.3);
            ExactNumber mean = ExactNumber.ZERO;
            ExactNumber squares = ExactNumber.ZERO;
            for (int k = 0; k <= 12; k++) {
                final ExactNumber part = distribution.probability(k).multiply(ExactNumber.of(k));
                mean = mean.add(part);
                squares = squares.add(part.multiply(ExactNumber.of(k)));
            }
            assertEquals(mean, distribution.mean());
            assertEquals(squares.subtract(mean.multiply(mean)), distribution.variance());
        }
    }

    @Nested
    class Large {

        @Test
        @Timeout(20)
        void allValuesOfTenThousandTrialsAddUpToOne() {
            final BinomialDistribution distribution = new BinomialDistribution(10_000, 0.3);
            assertEquals(ExactNumber.ONE, distribution.probabilityBetween(0, 10_000));
            assertEquals(ExactNumber.ONE,
                    distribution.probabilityAtMost(3_000).add(distribution.probabilityAtLeast(3_001)));
        }

        @Test
        @Timeout(20)
        void halfOfAnOddNumberOfFairTrials() {
            assertEquals("1/2", new BinomialDistribution(10_001, 0.5).probabilityAtMost(5_000).toString());
        }
    }
}
