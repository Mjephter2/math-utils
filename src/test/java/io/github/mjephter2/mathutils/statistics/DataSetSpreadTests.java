package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.Random;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DataSetSpreadTests {

    @Nested
    class Population {

        @Test
        void varianceIsTheMeanSquaredDistanceFromTheMean() {
            assertEquals("4", DataSet.of(2, 4, 4, 4, 5, 5, 7, 9).populationVariance().toString());
            assertEquals("5/4", DataSet.of(1, 2, 3, 4).populationVariance().toString());
        }

        @Test
        void standardDeviationIsAnExactRoot() {
            assertEquals("2", DataSet.of(2, 4, 4, 4, 5, 5, 7, 9).populationStandardDeviation().toString());
            assertEquals("\u221A5/2", DataSet.of(1, 2, 3, 4).populationStandardDeviation().toString());
        }

        @Test
        void oneNumberHasNoSpread() {
            assertEquals(ExactNumber.ZERO, DataSet.of(7).populationVariance());
            assertEquals(ExactNumber.ZERO, DataSet.of(7).populationStandardDeviation());
        }
    }

    @Nested
    class Sample {

        @Test
        void varianceDividesByOneLess() {
            assertEquals("5/3", DataSet.of(1, 2, 3, 4).sampleVariance().toString());
            assertEquals("2", DataSet.of(1, 3).sampleVariance().toString());
        }

        @Test
        void standardDeviationIsAnExactRoot() {
            assertEquals("\u221A15/3", DataSet.of(1, 2, 3, 4).sampleStandardDeviation().toString());
            assertEquals("\u221A2", DataSet.of(1, 3).sampleStandardDeviation().toString());
        }

        @Test
        void oneNumberIsNotEnough() {
            final DataSet data = DataSet.of(7);
            assertThrows(IllegalStateException.class, data::sampleVariance);
            assertThrows(IllegalStateException.class, data::sampleStandardDeviation);
        }
    }

    @Test
    void equalNumbersHaveNoSpread() {
        final DataSet data = DataSet.of(0.1, 0.1, 0.1);
        assertEquals(ExactNumber.ZERO, data.populationVariance());
        assertEquals(ExactNumber.ZERO, data.sampleStandardDeviation());
    }

    @Test
    void decimalsAndNegativeNumbersStayExact() {
        assertEquals("1/100", DataSet.of(0.1, 0.2, 0.3).sampleVariance().toString());
        assertEquals("1/10", DataSet.of(-0.1, -0.2, -0.3).sampleStandardDeviation().toString());
    }

    @Test
    void addingTheSameNumberToAllKeepsTheSpread() {
        assertEquals(DataSet.of(1, 2, 4).sampleVariance(), DataSet.of(1e15 + 1, 1e15 + 2, 1e15 + 4).sampleVariance());
    }

    @Nested
    class Large {

        @Test
        @Timeout(20)
        void aMillionWholeNumbers() {
            // The variance of 1, 2, …, n is (n² - 1)/12
            final DataSet data = DataSet.of(LongStream.rangeClosed(1, 1_000_000).mapToObj(ExactNumber::of).toList());
            assertEquals(ExactNumber.fraction(999_999_999_999L, 12), data.populationVariance());
        }

        @Test
        @Timeout(20)
        void manyLongDecimals() {
            // Numbers spread evenly between 0 and 1 have a variance close to 1/12
            final DataSet data = DataSet.of(new Random(7).doubles(100_000).toArray());
            assertEquals(Math.sqrt(1 / 12.0), data.sampleStandardDeviation().doubleValue(), 0.002);
        }

        @Test
        @Timeout(20)
        void manyDifferentDenominators() {
            final List<ExactNumber> fractions = LongStream.rangeClosed(1, 5_000)
                    .mapToObj(k -> ExactNumber.fraction(1, k)).toList();
            final double mean = fractions.stream().mapToDouble(ExactNumber::doubleValue).sum() / 5_000;
            final double squares = fractions.stream().mapToDouble(x -> x.doubleValue() * x.doubleValue()).sum() / 5_000;
            assertEquals(Math.sqrt(squares - mean * mean),
                    DataSet.of(fractions).populationStandardDeviation().doubleValue(), 1e-12);
        }
    }
}
