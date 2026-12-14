package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link PieceWiseFunction#validateDomains()}: no two pieces' ranges may overlap,
 * for any number of pieces.
 */
public class PieceWiseDomainValidationTests {

    /** A constant function whose value identifies the piece; values must differ so map keys differ. */
    private static ConstantFunction piece(final double value) {
        return ConstantFunction.builder().funcName("c" + value).value(value).build();
    }

    /** A piecewise function with pieces in the given order; values are 1, 2, 3, ... */
    private static PieceWiseFunction pieceWise(final Range... ranges) {
        final Map<Function, Range> pieces = new LinkedHashMap<>();
        for (int i = 0; i < ranges.length; i++) {
            pieces.put(piece(i + 1), ranges[i]);
        }
        return new PieceWiseFunction("f", "x", pieces);
    }

    private static void assertOverlapRejected(final Range... ranges) {
        final IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> pieceWise(ranges));
        assertEquals("Overlapping Domains found!", e.getMessage());
    }

    // ---------- one piece ----------

    @Nested
    class OnePiece {

        @Test
        void singleBoundedPieceIsValid() {
            final PieceWiseFunction f = pieceWise(Range.closed(0, 1));
            assertTrue(f.validateDomains());
            assertEquals(1.0, f.evaluate(0.5));
        }

        @Test
        void singlePieceOverEverythingIsValid() {
            final PieceWiseFunction f = pieceWise(Range.all());
            assertEquals(1.0, f.evaluate(-1e6));
            assertEquals(1.0, f.evaluate(1e6));
        }

        @Test
        void singleHalfLinePieceIsValid() {
            assertDoesNotThrow(() -> pieceWise(Range.lessThan(3)));
            assertDoesNotThrow(() -> pieceWise(Range.atLeast(-3)));
        }

        @Test
        void singlePointPieceIsValid() {
            assertEquals(1.0, pieceWise(Range.singleton(2.0)).evaluate(2.0));
        }

        @Test
        void noPiecesIsRejected() {
            final IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> new PieceWiseFunction("f", "x", Map.of()));
            assertEquals("A piecewise function needs at least one piece", e.getMessage());
        }
    }

    // ---------- two pieces ----------

    @Nested
    class TwoPieces {

        @Test
        void touchingWithTheEndpointInOnePieceIsValid() {
            final PieceWiseFunction f = pieceWise(Range.lessThan(0), Range.atLeast(0));
            assertEquals(1.0, f.evaluate(-0.1));
            assertEquals(2.0, f.evaluate(0.0));
        }

        @Test
        void touchingWithTheEndpointInTheOtherPieceIsValid() {
            final PieceWiseFunction f = pieceWise(Range.atMost(0), Range.greaterThan(0));
            assertEquals(1.0, f.evaluate(0.0));
            assertEquals(2.0, f.evaluate(0.1));
        }

        @Test
        void touchingWithTheEndpointInNeitherPieceIsValid() {
            final PieceWiseFunction f = pieceWise(Range.lessThan(0), Range.greaterThan(0));
            assertThrows(IllegalArgumentException.class, () -> f.evaluate(0.0));
        }

        @Test
        void sharingAnIncludedEndpointIsAnOverlap() {
            assertOverlapRejected(Range.atMost(0), Range.atLeast(0));
        }

        @Test
        void partlyOverlappingPiecesAreRejected() {
            assertOverlapRejected(Range.closed(0, 5), Range.closed(3, 10));
        }

        @Test
        void nestedPiecesAreRejected() {
            assertOverlapRejected(Range.closed(0, 10), Range.closed(2, 3));
            assertOverlapRejected(Range.closed(2, 3), Range.closed(0, 10));
        }

        @Test
        void identicalClosedPiecesAreRejected() {
            assertOverlapRejected(Range.closed(0, 1), Range.closed(0, 1));
        }

        @Test
        void aPieceOverEverythingOverlapsAnyOtherPiece() {
            assertOverlapRejected(Range.all(), Range.closed(100, 101));
        }

        @Test
        void separatedPiecesWithAGapAreValid() {
            final PieceWiseFunction f = pieceWise(Range.closed(0, 1), Range.closed(5, 6));
            assertEquals(1.0, f.evaluate(0.5));
            assertEquals(2.0, f.evaluate(5.5));
            assertThrows(IllegalArgumentException.class, () -> f.evaluate(3.0));
        }

        @Test
        void singlePointInsideAnotherPieceIsAnOverlap() {
            assertOverlapRejected(Range.closed(0, 10), Range.singleton(4.0));
        }
    }

    // ---------- three or more pieces ----------

    @Nested
    class ManyPieces {

        @Test
        void threeAdjacentPiecesAreValid() {
            final PieceWiseFunction f = pieceWise(Range.lessThan(0), Range.closedOpen(0, 1), Range.atLeast(1));
            assertEquals(1.0, f.evaluate(-5.0));
            assertEquals(2.0, f.evaluate(0.0));
            assertEquals(2.0, f.evaluate(0.5));
            assertEquals(3.0, f.evaluate(1.0));
            assertEquals(3.0, f.evaluate(5.0));
        }

        @Test
        void aPointBetweenTwoOpenHalfLinesIsValid() {
            final PieceWiseFunction f = pieceWise(Range.lessThan(0), Range.singleton(0.0), Range.greaterThan(0));
            assertEquals(2.0, f.evaluate(0.0));
        }

        @Test
        void overlapBetweenTheFirstAndLastPieceIsFound() {
            // The middle piece is disjoint from both; the first and the third overlap on [8, 9]
            assertOverlapRejected(Range.closed(0, 9), Range.closed(20, 30), Range.closed(8, 12));
        }

        @Test
        void overlapBetweenTheLastTwoPiecesIsFound() {
            assertOverlapRejected(Range.lessThan(0), Range.closed(1, 5), Range.closed(4, 7));
        }

        @Test
        void overlapBetweenTheFirstTwoPiecesIsFound() {
            assertOverlapRejected(Range.closed(1, 5), Range.closed(4, 7), Range.greaterThan(100));
        }

        @Test
        void fiveAdjacentPiecesAreValid() {
            final PieceWiseFunction f = pieceWise(
                    Range.lessThan(-2),
                    Range.closedOpen(-2, -1),
                    Range.closedOpen(-1, 1),
                    Range.closedOpen(1, 2),
                    Range.atLeast(2));
            final double[] xs = {-3, -2, -1.5, -1, 0, 1, 1.5, 2, 3};
            final double[] expected = {1, 2, 2, 3, 3, 4, 4, 5, 5};
            for (int i = 0; i < xs.length; i++) {
                assertEquals(expected[i], f.evaluate(xs[i]), "at x = " + xs[i]);
            }
        }

        @Test
        void fivePiecesWithOneOverlapAreRejected() {
            assertOverlapRejected(
                    Range.lessThan(-2),
                    Range.closedOpen(-2, -1),
                    Range.closed(-1, 1),
                    Range.closedOpen(1, 2),
                    Range.atLeast(2));
        }

        @ParameterizedTest
        @ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8})
        void resultDoesNotDependOnThePiecesOrder(final long seed) {
            final List<Range> valid = new ArrayList<>(List.of(
                    Range.lessThan(0), Range.closedOpen(0, 1), Range.closedOpen(1, 4), Range.atLeast(4)));
            final List<Range> invalid = new ArrayList<>(List.of(
                    Range.lessThan(0), Range.closed(0, 1), Range.closedOpen(1, 4), Range.atLeast(4)));
            Collections.shuffle(valid, new Random(seed));
            Collections.shuffle(invalid, new Random(seed));
            assertDoesNotThrow(() -> pieceWise(valid.toArray(new Range[0])));
            assertOverlapRejected(invalid.toArray(new Range[0]));
        }
    }

    @Test
    void defaultFunctionIsStillValid() {
        final Function f = PieceWiseFunction.defaultFunction();
        assertEquals(1.0, f.evaluate(-1.0));
        assertEquals(-1.0, f.evaluate(0.0));
    }
}
