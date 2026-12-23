package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UniformDistributionTests {

    /** A wait of 0 to 10 minutes. */
    private static final UniformDistribution BUS = new UniformDistribution(0, 10);
    private static final ExactNumber ROOT = ExactNumber.of(2).sqrt().orElseThrow();

    private static ExactNumber number(final double value) {
        return ExactNumber.of(value);
    }

    private static void assertExact(final String expected, final Optional<ExactValue> actual) {
        assertEquals(expected, actual.orElseThrow().toString());
    }

    @Nested
    class Creating {

        @Test
        void decimalEndsAreReadAsWritten() {
            final UniformDistribution distribution = new UniformDistribution(-0.1, 0.25);
            assertEquals("-1/10", distribution.low().toString());
            assertEquals("1/4", distribution.high().toString());
        }

        @Test
        void rejectsEndsThatAreNotInOrder() {
            assertThrows(IllegalArgumentException.class, () -> new UniformDistribution(2, 2));
            assertThrows(IllegalArgumentException.class, () -> new UniformDistribution(2, 1));
        }

        @Test
        void rejectsEndsThatAreNotFractions() {
            assertThrows(IllegalArgumentException.class, () -> new UniformDistribution(0, Double.POSITIVE_INFINITY));
            assertThrows(IllegalArgumentException.class, () -> new UniformDistribution(null, ExactNumber.ONE));
            assertThrows(IllegalArgumentException.class, () -> new UniformDistribution(ExactNumber.ONE, null));
            assertThrows(IllegalArgumentException.class, () -> new UniformDistribution(ExactNumber.ONE, ROOT));
        }
    }

    @Nested
    class Exact {

        @Test
        void insideTheEnds() {
            assertExact("3/10", BUS.exactProbabilityAtMost(number(3)));
            assertExact("7/10", BUS.exactProbabilityAtLeast(number(3)));
            assertExact("1/4", BUS.exactProbabilityBetween(number(2), number(4.5)));
        }

        @Test
        void beyondTheEnds() {
            assertExact("0", BUS.exactProbabilityAtMost(number(-1)));
            assertExact("1", BUS.exactProbabilityAtMost(number(11)));
            assertExact("1", BUS.exactProbabilityAtLeast(number(-1)));
            assertExact("0", BUS.exactProbabilityAtLeast(number(11)));
            assertExact("1/5", BUS.exactProbabilityBetween(number(-5), number(2)));
            assertExact("0", BUS.exactProbabilityBetween(number(12), number(15)));
        }

        @Test
        void swappedEndsHaveProbabilityZero() {
            assertExact("0", BUS.exactProbabilityBetween(number(4), number(2)));
        }

        @Test
        void quantiles() {
            assertExact("9", BUS.exactQuantile(number(0.9)));
            assertExact("0", BUS.exactQuantile(ExactNumber.ZERO));
            assertExact("10", BUS.exactQuantile(ExactNumber.ONE));
            assertExact("-1/3", new UniformDistribution(-1, 1).exactQuantile(ExactNumber.fraction(1, 3)));
        }

        @Test
        void rejectsWhatIsNotAFractionOrAProbability() {
            assertThrows(IllegalArgumentException.class, () -> BUS.exactProbabilityAtMost(null));
            assertThrows(IllegalArgumentException.class, () -> BUS.exactProbabilityAtLeast(ROOT));
            assertThrows(IllegalArgumentException.class, () -> BUS.exactQuantile(number(1.5)));
        }
    }

    @Nested
    class Decimals {

        @Test
        void density() {
            assertEquals(0.1, BUS.density(5));
            assertEquals(0.1, BUS.density(0));
            assertEquals(0.1, BUS.density(10));
            assertEquals(0, BUS.density(-0.1));
            assertEquals(0, BUS.density(10.1));
            assertEquals(0, BUS.density(Double.NEGATIVE_INFINITY));
        }

        @Test
        void probabilities() {
            assertEquals(0.3, BUS.probabilityAtMost(3));
            assertEquals(0.7, BUS.probabilityAtLeast(3));
            assertEquals(0.25, BUS.probabilityBetween(2, 4.5));
            assertEquals(0, BUS.probabilityBetween(4.5, 2));
        }

        @Test
        void infiniteEnds() {
            assertEquals(1, BUS.probabilityAtMost(Double.POSITIVE_INFINITY));
            assertEquals(0, BUS.probabilityAtMost(Double.NEGATIVE_INFINITY));
            assertEquals(1, BUS.probabilityBetween(Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY));
        }

        @Test
        void quantiles() {
            assertEquals(9, BUS.quantile(0.9));
            assertEquals(5, BUS.quantile(0.5));
        }

        @Test
        void rejectsWhatIsNotANumberOrAProbability() {
            assertThrows(IllegalArgumentException.class, () -> BUS.density(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> BUS.probabilityAtMost(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> BUS.probabilityBetween(Double.NaN, 1));
            assertThrows(IllegalArgumentException.class, () -> BUS.quantile(-0.1));
            assertThrows(IllegalArgumentException.class, () -> BUS.quantile(Double.NaN));
        }
    }

    @Test
    void meanVarianceAndStandardDeviation() {
        assertEquals("5", BUS.mean().toString());
        assertEquals("25/3", BUS.variance().toString());
        assertEquals("5\u221A3/3", BUS.standardDeviation().toString());
    }
}
