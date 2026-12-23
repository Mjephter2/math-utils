package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GeometricDistributionTests {

    private static final GeometricDistribution DIE = new GeometricDistribution(ExactNumber.fraction(1, 6));
    private static final GeometricDistribution CERTAIN = new GeometricDistribution(1);

    @Nested
    class Creating {

        @Test
        void aDecimalProbabilityIsReadAsWritten() {
            assertEquals("3/10", new GeometricDistribution(0.3).success().toString());
            assertEquals("7/10", new GeometricDistribution(0.3).failure().toString());
        }

        @Test
        void rejectsWhatIsNotAProbabilityAboveZero() {
            assertThrows(IllegalArgumentException.class, () -> new GeometricDistribution(0));
            assertThrows(IllegalArgumentException.class, () -> new GeometricDistribution(-0.1));
            assertThrows(IllegalArgumentException.class, () -> new GeometricDistribution(1.1));
            assertThrows(IllegalArgumentException.class, () -> new GeometricDistribution(null));
        }
    }

    @Nested
    class Probabilities {

        @Test
        void ofEachValue() {
            assertEquals("1/6", DIE.probability(1).toString());
            assertEquals("5/36", DIE.probability(2).toString());
            assertEquals("25/216", DIE.probability(3).toString());
        }

        @Test
        void belowOneAreZero() {
            assertEquals(ExactNumber.ZERO, DIE.probability(0));
            assertEquals(ExactNumber.ZERO, DIE.probability(Long.MIN_VALUE));
            assertEquals(ExactNumber.ZERO, DIE.probabilityAtMost(0));
            assertEquals(ExactNumber.ONE, DIE.probabilityAtLeast(0));
            assertEquals(ExactNumber.ONE, DIE.probabilityAtLeast(Long.MIN_VALUE));
        }

        @Test
        void atMostAndAtLeast() {
            assertEquals("91/216", DIE.probabilityAtMost(3).toString());
            assertEquals("125/216", DIE.probabilityAtLeast(4).toString());
            assertEquals(ExactNumber.ONE, DIE.probabilityAtLeast(1));
        }

        @Test
        void betweenIsTheSumOfItsValues() {
            assertEquals(DIE.probability(2).add(DIE.probability(3)).add(DIE.probability(4)),
                    DIE.probabilityBetween(2, 4));
            assertEquals(DIE.probabilityAtMost(4), DIE.probabilityBetween(-3, 4));
            assertEquals(ExactNumber.ZERO, DIE.probabilityBetween(4, 2));
        }

        @Test
        void aTrialThatAlwaysSucceedsTakesOne() {
            assertEquals(ExactNumber.ONE, CERTAIN.probability(1));
            assertEquals(ExactNumber.ZERO, CERTAIN.probability(2));
            assertEquals(ExactNumber.ONE, CERTAIN.probabilityAtMost(Long.MAX_VALUE));
            assertEquals(ExactNumber.ONE, CERTAIN.probabilityAtLeast(1));
            assertEquals(ExactNumber.ZERO, CERTAIN.probabilityAtLeast(Long.MAX_VALUE));
        }

        @Test
        void valuesWithTooManyDigitsAreRejected() {
            assertThrows(ArithmeticException.class, () -> DIE.probability(Long.MAX_VALUE));
            assertThrows(ArithmeticException.class, () -> DIE.probabilityAtMost(200_000));
            assertThrows(ArithmeticException.class, () -> DIE.probabilityAtLeast(200_000));
        }
    }

    @Test
    void meanVarianceAndStandardDeviation() {
        assertEquals("6", DIE.mean().toString());
        assertEquals("30", DIE.variance().toString());
        assertEquals("\u221A30", DIE.standardDeviation().toString());
        assertEquals(ExactNumber.ONE, CERTAIN.mean());
        assertEquals(ExactNumber.ZERO, CERTAIN.variance());
    }

    @Test
    @Timeout(10)
    void aLargeValue() {
        final GeometricDistribution rare = new GeometricDistribution(0.0001);
        assertEquals(1 - Math.exp(10_000 * Math.log1p(-0.0001)), rare.probabilityAtMost(10_000).doubleValue(), 1e-12);
        assertEquals(ExactNumber.ONE, rare.probabilityAtMost(10_000).add(rare.probabilityAtLeast(10_001)));
    }

    @Test
    @Timeout(10)
    void aLargeValueOfAnEvenChance() {
        assertEquals(100_000, new GeometricDistribution(0.5).probability(100_000).denominator().getLowestSetBit());
    }
}
