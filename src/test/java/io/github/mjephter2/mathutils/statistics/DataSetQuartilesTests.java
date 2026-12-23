package io.github.mjephter2.mathutils.statistics;

import io.github.mjephter2.mathutils.core.ExactNumber;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DataSetQuartilesTests {

    private static void assertQuartiles(final String first, final String third, final DataSet data) {
        assertEquals(first, data.firstQuartile().toString());
        assertEquals(third, data.thirdQuartile().toString());
    }

    @Nested
    class Quartiles {

        @Test
        void anEvenCountSplitsInTwoHalves() {
            assertQuartiles("5/2", "13/2", DataSet.of(1, 2, 3, 4, 5, 6, 7, 8));
            assertQuartiles("2", "5", DataSet.of(1, 2, 3, 4, 5, 6));
        }

        @Test
        void anOddCountLeavesOutTheMiddleNumber() {
            assertQuartiles("2", "6", DataSet.of(1, 2, 3, 4, 5, 6, 7));
            assertQuartiles("3/2", "9/2", DataSet.of(1, 2, 3, 4, 5));
        }

        @Test
        void theOrderDoesNotMatter() {
            assertQuartiles("2", "5", DataSet.of(6, 1, 5, 2, 4, 3));
        }

        @Test
        void theSmallestSets() {
            assertQuartiles("1", "4", DataSet.of(4, 1));
            assertQuartiles("1", "4", DataSet.of(4, 1, 2));
        }

        @Test
        void interquartileRangeIsTheDistanceBetweenThem() {
            assertEquals("4", DataSet.of(1, 2, 3, 4, 5, 6, 7, 8).interquartileRange().toString());
            assertEquals("1/5", DataSet.of(0.1, 0.2, 0.3).interquartileRange().toString());
            assertEquals("0", DataSet.of(5, 5, 5, 5).interquartileRange().toString());
        }

        @Test
        void oneNumberIsNotEnough() {
            final DataSet data = DataSet.of(7);
            assertThrows(IllegalStateException.class, data::firstQuartile);
            assertThrows(IllegalStateException.class, data::thirdQuartile);
            assertThrows(IllegalStateException.class, data::interquartileRange);
            assertThrows(IllegalStateException.class, data::lowerFence);
            assertThrows(IllegalStateException.class, data::upperFence);
            assertThrows(IllegalStateException.class, data::outliers);
        }
    }

    @Nested
    class Outliers {

        @Test
        void fencesLieOneAndAHalfRangesFromTheQuartiles() {
            final DataSet data = DataSet.of(1, 2, 3, 4, 5, 6, 7, 8);
            assertEquals("-7/2", data.lowerFence().toString());
            assertEquals("25/2", data.upperFence().toString());
            assertEquals(List.of(), data.outliers());
        }

        @Test
        void numbersBeyondEitherFenceAreOutliers() {
            assertEquals("[-30, 40, 40]",
                    DataSet.of(40, 1, 2, 3, 4, 5, 6, 7, 8, 9, -30, 40).outliers().toString());
        }

        @Test
        void numbersOnAFenceAreNot() {
            // Q1 = 0 and Q3 = 2, so the fences are -3 and 5
            final DataSet data = DataSet.of(-3, 0, 0, 1, 1, 2, 2, 5);
            assertEquals("-3", data.lowerFence().toString());
            assertEquals("5", data.upperFence().toString());
            assertEquals(List.of(), data.outliers());
        }

        @Test
        void anyDifferentNumberIsAnOutlierWhenTheMiddleHalfIsEqual() {
            assertEquals("[6]", DataSet.of(5, 5, 5, 5, 5, 5, 5, 6).outliers().toString());
        }
    }

    @Test
    @Timeout(20)
    void aMillionWholeNumbers() {
        final DataSet data = DataSet.of(LongStream.rangeClosed(1, 1_000_000).mapToObj(ExactNumber::of).toList());
        assertQuartiles("500001/2", "1500001/2", data);
        assertEquals(List.of(), data.outliers());
    }
}
