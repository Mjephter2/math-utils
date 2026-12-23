package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Random;
import java.util.stream.DoubleStream;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DataSetTests {

    private static final ExactNumber THIRD = ExactNumber.fraction(1, 3);

    @Nested
    class Creating {

        @Test
        void keepsTheGivenOrderAndSortsSeparately() {
            final DataSet data = DataSet.of(3, 0.5, -2, 3);
            assertEquals("[3, 1/2, -2, 3]", data.values().toString());
            assertEquals("[-2, 1/2, 3, 3]", data.sorted().toString());
            assertEquals(4, data.size());
        }

        @Test
        void sortsFractionsWithDifferentDenominators() {
            final DataSet data = DataSet.of(List.of(ExactNumber.fraction(1, 2), THIRD, ExactNumber.fraction(-1, 2),
                    ExactNumber.fraction(-2, 3), ExactNumber.ZERO));
            assertEquals("[-2/3, -1/2, 0, 1/3, 1/2]", data.sorted().toString());
        }

        @Test
        void laterChangesToTheInputDoNotMatter() {
            final double[] numbers = {1, 2};
            final List<ExactNumber> list = new ArrayList<>(List.of(ExactNumber.ONE));
            final DataSet fromArray = DataSet.of(numbers);
            final DataSet fromList = DataSet.of(list);
            numbers[0] = 100;
            list.add(ExactNumber.ZERO);
            assertEquals("[1, 2]", fromArray.toString());
            assertEquals("[1]", fromList.toString());
        }

        @Test
        void listsCannotBeChanged() {
            final DataSet data = DataSet.of(1, 2);
            assertThrows(UnsupportedOperationException.class, () -> data.values().set(0, ExactNumber.ZERO));
            assertThrows(UnsupportedOperationException.class, () -> data.sorted().set(0, ExactNumber.ZERO));
            assertThrows(UnsupportedOperationException.class, () -> data.frequencies().clear());
        }

        @Test
        void rejectsMissingNumbers() {
            assertThrows(IllegalArgumentException.class, () -> DataSet.of());
            assertThrows(IllegalArgumentException.class, () -> DataSet.of((double[]) null));
            assertThrows(IllegalArgumentException.class, () -> DataSet.of((Collection<ExactNumber>) null));
            assertThrows(IllegalArgumentException.class, () -> DataSet.of(List.of()));
            assertThrows(IllegalArgumentException.class, () -> DataSet.of(Arrays.asList(ExactNumber.ONE, null)));
        }

        @Test
        void rejectsNumbersThatAreNotFractions() {
            assertThrows(IllegalArgumentException.class, () -> DataSet.of(1, Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> DataSet.of(1, Double.POSITIVE_INFINITY));
            final ExactNumber root = ExactNumber.of(2).sqrt().orElseThrow();
            final String message = assertThrows(IllegalArgumentException.class, () -> DataSet.of(List.of(root)))
                    .getMessage();
            assertEquals("A data set holds whole numbers and fractions, not \u221A2", message);
        }
    }

    @Nested
    class Center {

        @Test
        void meanIsExact() {
            assertEquals("5/3", DataSet.of(1, 2, 2).mean().toString());
            assertEquals("1/5", DataSet.of(0.1, 0.2, 0.3).mean().toString());
            assertEquals("0", DataSet.of(-4, 4).mean().toString());
            assertEquals("7", DataSet.of(7).mean().toString());
        }

        @Test
        void sumIsExact() {
            assertEquals("3/5", DataSet.of(0.1, 0.2, 0.3).sum().toString());
            assertEquals("1", DataSet.of(List.of(THIRD, THIRD, THIRD)).sum().toString());
            assertEquals("1", DataSet.of(1e15, 1, -1e15).sum().toString());
        }

        @Test
        void medianOfAnOddCountIsTheMiddleNumber() {
            assertEquals("3", DataSet.of(9, 1, 3).median().toString());
            assertEquals("7", DataSet.of(7).median().toString());
        }

        @Test
        void medianOfAnEvenCountIsBetweenTheMiddleTwo() {
            assertEquals("5/2", DataSet.of(4, 1, 3, 2).median().toString());
            assertEquals("2", DataSet.of(2, 2).median().toString());
        }

        @Test
        void modesAreTheMostFrequentNumbers() {
            assertEquals("[2]", DataSet.of(1, 2, 2, 3).modes().toString());
            assertEquals("[1, 3]", DataSet.of(3, 1, 2, 3, 1).modes().toString());
        }

        @Test
        void aSingleDifferentNumberIsTheMode() {
            assertEquals("[5]", DataSet.of(5).modes().toString());
            assertEquals("[5]", DataSet.of(5, 5, 5).modes().toString());
        }

        @Test
        void thereIsNoModeWhenAllNumbersAreEquallyFrequent() {
            assertEquals(List.of(), DataSet.of(1, 2, 3).modes());
            assertEquals(List.of(), DataSet.of(1, 2, 1, 2).modes());
        }

        @Test
        void frequenciesGoFromSmallestToLargest() {
            assertEquals("{-1=1, 1/2=2, 3=1}", DataSet.of(0.5, 3, -1, 0.5).frequencies().toString());
        }
    }

    @Nested
    class Ends {

        @Test
        void minMaxAndRange() {
            final DataSet data = DataSet.of(2.5, -1, 4);
            assertEquals("-1", data.min().toString());
            assertEquals("4", data.max().toString());
            assertEquals("5", data.range().toString());
        }

        @Test
        void oneNumberHasRangeZero() {
            assertEquals(ExactNumber.ZERO, DataSet.of(6).range());
        }
    }

    @Nested
    class Comparing {

        @Test
        void equalWithTheSameNumbersInTheSameOrder() {
            final DataSet data = DataSet.of(1, 0.5);
            assertEquals(data, DataSet.of(List.of(ExactNumber.ONE, ExactNumber.fraction(1, 2))));
            assertEquals(data.hashCode(), DataSet.of(1, 0.5).hashCode());
            assertNotEquals(data, DataSet.of(0.5, 1));
            assertNotEquals(data, "[1, 1/2]");
        }
    }

    @Nested
    class Large {

        @Test
        @Timeout(20)
        void aMillionWholeNumbers() {
            final DataSet data = DataSet.of(LongStream.rangeClosed(1, 1_000_000)
                    .mapToDouble(value -> 1_000_001 - value).toArray());
            assertEquals("1000001/2", data.mean().toString());
            assertEquals("1000001/2", data.median().toString());
            assertEquals("999999", data.range().toString());
            assertEquals(List.of(), data.modes());
        }

        @Test
        @Timeout(20)
        void manyLongDecimals() {
            final double[] numbers = new Random(7).doubles(200_000).toArray();
            assertEquals(DoubleStream.of(numbers).average().orElseThrow(), DataSet.of(numbers).mean().doubleValue(),
                    1e-14);
        }

        @Test
        @Timeout(20)
        void manyDifferentDenominators() {
            // 1/(1·2) + 1/(2·3) + … + 1/(n(n + 1)) = n/(n + 1)
            final DataSet data = DataSet.of(LongStream.rangeClosed(1, 20_000)
                    .mapToObj(k -> ExactNumber.fraction(1, k * (k + 1))).toList());
            assertEquals("20000/20001", data.sum().toString());
            assertEquals("1/20001", data.mean().toString());
        }
    }
}
