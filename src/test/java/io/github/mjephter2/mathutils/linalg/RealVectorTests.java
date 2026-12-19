package io.github.mjephter2.mathutils.linalg;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RealVectorTests {

    private static final double MAX = Double.MAX_VALUE;

    @Nested
    class Building {

        @Test
        void holdsItsEntriesInOrder() {
            final RealVector v = RealVector.of(3.0, -1.5, 3.0);
            assertEquals(3, v.dimension());
            assertEquals(3.0, v.get(0));
            assertEquals(-1.5, v.get(1));
            assertEquals(3.0, v.get(2));
            assertArrayEquals(new double[] {3.0, -1.5, 3.0}, v.toArray());
        }

        @Test
        void needsAtLeastOneEntry() {
            assertThrows(IllegalArgumentException.class, RealVector::of);
            assertThrows(IllegalArgumentException.class, () -> RealVector.zero(0));
            assertThrows(IllegalArgumentException.class, () -> RealVector.zero(-1));
            assertThrows(IllegalArgumentException.class, () -> RealVector.unit(0, 0));
        }

        @Test
        void rejectsNonFiniteEntries() {
            assertThrows(IllegalArgumentException.class, () -> RealVector.of(1.0, Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> RealVector.of(Double.POSITIVE_INFINITY));
            assertThrows(IllegalArgumentException.class, () -> RealVector.of(0.0, Double.NEGATIVE_INFINITY));
        }

        @Test
        void zeroVector() {
            final RealVector zero = RealVector.zero(4);
            assertEquals(4, zero.dimension());
            assertArrayEquals(new double[4], zero.toArray());
            assertTrue(zero.isZero());
        }

        @Test
        void standardBasisVectors() {
            assertEquals(RealVector.of(0.0, 1.0, 0.0), RealVector.unit(3, 1));
            assertEquals(RealVector.of(1.0), RealVector.unit(1, 0));
            assertThrows(IndexOutOfBoundsException.class, () -> RealVector.unit(3, 3));
            assertThrows(IndexOutOfBoundsException.class, () -> RealVector.unit(3, -1));
        }

        @Test
        void positionOutsideTheVectorThrows() {
            assertThrows(IndexOutOfBoundsException.class, () -> RealVector.of(1.0).get(1));
            assertThrows(IndexOutOfBoundsException.class, () -> RealVector.of(1.0).get(-1));
        }

        @Test
        void cannotBeChangedThroughArrays() {
            final double[] source = {1.0, 2.0};
            final RealVector v = RealVector.of(source);
            source[0] = 9.0;
            v.toArray()[1] = 9.0;
            assertEquals(RealVector.of(1.0, 2.0), v);
        }

        @Test
        void negativeZeroIsStoredAsZero() {
            final RealVector v = RealVector.of(-0.0, 1.0);
            assertEquals(0.0, v.get(0));
            assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(v.get(0)));
            assertEquals(RealVector.of(0.0, 1.0), v);
        }
    }

    @Nested
    class Arithmetic {

        @Test
        void addsEntryByEntry() {
            assertEquals(RealVector.of(5.0, 1.0, 0.0), RealVector.of(1.0, 2.0, 3.0).add(RealVector.of(4.0, -1.0, -3.0)));
        }

        @Test
        void subtractsEntryByEntry() {
            assertEquals(RealVector.of(-3.0, 3.0, 6.0), RealVector.of(1.0, 2.0, 3.0).subtract(RealVector.of(4.0, -1.0, -3.0)));
        }

        @Test
        void subtractingAVectorFromItselfGivesZeroWithoutNegativeZeros() {
            final RealVector v = RealVector.of(-2.0, 0.0, 7.5);
            final RealVector difference = v.subtract(v);
            assertTrue(difference.isZero());
            assertEquals(RealVector.zero(3), difference);
        }

        @Test
        void scalesEveryEntry() {
            assertEquals(RealVector.of(2.0, -4.0, 0.0), RealVector.of(1.0, -2.0, 0.0).scale(2.0));
            assertEquals(RealVector.zero(2), RealVector.of(1.0, -2.0).scale(0.0));
            assertEquals(RealVector.zero(2), RealVector.of(1.0, -2.0).scale(-0.0));
        }

        @Test
        void scaleRejectsNonFiniteFactors() {
            assertThrows(IllegalArgumentException.class, () -> RealVector.of(1.0).scale(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> RealVector.of(1.0).scale(Double.POSITIVE_INFINITY));
        }

        @Test
        void negatesEveryEntry() {
            assertEquals(RealVector.of(-1.0, 2.0, 0.0), RealVector.of(1.0, -2.0, 0.0).negate());
            assertEquals(RealVector.zero(2), RealVector.zero(2).negate());
        }

        @Test
        void differentDimensionsThrow() {
            final RealVector two = RealVector.of(1.0, 2.0);
            final RealVector three = RealVector.of(1.0, 2.0, 3.0);
            assertThrows(IllegalArgumentException.class, () -> two.add(three));
            assertThrows(IllegalArgumentException.class, () -> two.subtract(three));
            assertThrows(IllegalArgumentException.class, () -> two.dot(three));
            assertThrows(IllegalArgumentException.class, () -> two.distanceTo(three));
        }

        @Test
        void overflowThrows() {
            final RealVector big = RealVector.of(MAX, 1.0);
            assertThrows(ArithmeticException.class, () -> big.add(big));
            assertThrows(ArithmeticException.class, () -> big.subtract(big.negate()));
            assertThrows(ArithmeticException.class, () -> big.scale(2.0));
        }

        @Test
        void resultsNearTheLimitAreKept() {
            final RealVector half = RealVector.of(MAX / 2);
            assertEquals(RealVector.of(MAX), half.add(half));
            assertEquals(RealVector.of(MAX), RealVector.of(MAX / 4).scale(4.0));
        }
    }

    @Nested
    class Products {

        @Test
        void dotProduct() {
            assertEquals(32.0, RealVector.of(1.0, 2.0, 3.0).dot(RealVector.of(4.0, 5.0, 6.0)));
            assertEquals(0.0, RealVector.of(1.0, 0.0).dot(RealVector.of(0.0, 1.0)));
            assertEquals(-1.0, RealVector.of(1.0).dot(RealVector.of(-1.0)));
        }

        @Test
        void dotProductOfOppositeSignsIsZeroNotNegativeZero() {
            final double dot = RealVector.of(-1.0, 1.0).dot(RealVector.of(0.0, 0.0));
            assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(dot));
        }

        @Test
        void dotProductIsExactWhenProductsOverflowButTheSumDoesNot() {
            final RealVector u = RealVector.of(1e200, 1e200);
            final RealVector v = RealVector.of(1e200, -1e200);
            assertEquals(0.0, u.dot(v));
            assertEquals(1e200, RealVector.of(1e300, 1.0).dot(RealVector.of(1e-100, 0.0)), 1e186);
            assertEquals(1e300, RealVector.of(1e200, 1e200, 1e200).dot(RealVector.of(3e100, -1e100, -1e100)), 1e286);
        }

        @Test
        void dotProductThatOverflowsThrows() {
            final RealVector big = RealVector.of(1e200, 1e200);
            assertThrows(ArithmeticException.class, () -> big.dot(big));
        }

        @Test
        void crossProduct() {
            final RealVector x = RealVector.unit(3, 0);
            final RealVector y = RealVector.unit(3, 1);
            final RealVector z = RealVector.unit(3, 2);
            assertEquals(z, x.cross(y));
            assertEquals(x, y.cross(z));
            assertEquals(y, z.cross(x));
            assertEquals(z.negate(), y.cross(x));
            assertEquals(RealVector.of(-3.0, 6.0, -3.0), RealVector.of(1.0, 2.0, 3.0).cross(RealVector.of(4.0, 5.0, 6.0)));
        }

        @Test
        void crossProductIsPerpendicularToBothVectors() {
            final RealVector u = RealVector.of(2.0, -1.0, 4.0);
            final RealVector v = RealVector.of(0.5, 3.0, -2.0);
            final RealVector w = u.cross(v);
            assertEquals(0.0, w.dot(u), 1e-12);
            assertEquals(0.0, w.dot(v), 1e-12);
        }

        @Test
        void crossProductOfParallelVectorsIsZero() {
            final RealVector u = RealVector.of(1.0, 2.0, 3.0);
            assertEquals(RealVector.zero(3), u.cross(u.scale(-2.0)));
        }

        @Test
        void crossProductNeedsThreeEntries() {
            final RealVector three = RealVector.of(1.0, 2.0, 3.0);
            assertThrows(IllegalArgumentException.class, () -> RealVector.of(1.0, 2.0).cross(three));
            assertThrows(IllegalArgumentException.class, () -> three.cross(RealVector.of(1.0, 2.0, 3.0, 4.0)));
        }

        @Test
        void crossProductThatOverflowsThrows() {
            final RealVector big = RealVector.of(1e200, 0.0, 0.0);
            assertThrows(ArithmeticException.class, () -> big.cross(RealVector.of(0.0, 1e200, 0.0)));
        }
    }

    @Nested
    class Norms {

        @Test
        void euclideanNorm() {
            assertEquals(5.0, RealVector.of(3.0, 4.0).norm());
            assertEquals(13.0, RealVector.of(-5.0, 0.0, 12.0).norm());
            assertEquals(2.0, RealVector.of(-2.0).norm());
            assertEquals(0.0, RealVector.zero(3).norm());
        }

        @Test
        void normOfHugeEntriesDoesNotOverflow() {
            assertEquals(5e300, RealVector.of(3e300, 4e300).norm(), 1e286);
            assertEquals(MAX, RealVector.of(MAX, 0.0).norm());
        }

        @Test
        void normOfTinyEntriesDoesNotUnderflow() {
            assertEquals(5e-300, RealVector.of(3e-300, 4e-300).norm(), 1e-314);
            assertEquals(Double.MIN_VALUE, RealVector.of(Double.MIN_VALUE).norm());
            assertEquals(1e-200, RealVector.of(0.0, 1e-200).norm());
        }

        @Test
        void normTooLargeForADoubleThrows() {
            assertThrows(ArithmeticException.class, () -> RealVector.of(MAX, MAX).norm());
        }

        @Test
        void normalizeGivesAUnitVectorInTheSameDirection() {
            final RealVector unit = RealVector.of(3.0, -4.0).normalize();
            assertTrue(unit.equalsWithin(RealVector.of(0.6, -0.8), 1e-15));
            assertEquals(1.0, unit.norm(), 1e-15);
        }

        @Test
        void normalizeWorksForHugeAndTinyVectors() {
            final RealVector expected = RealVector.of(Math.sqrt(0.5), Math.sqrt(0.5));
            assertTrue(RealVector.of(MAX, MAX).normalize().equalsWithin(expected, 1e-15));
            assertTrue(RealVector.of(Double.MIN_VALUE, Double.MIN_VALUE).normalize().equalsWithin(expected, 1e-15));
            assertEquals(RealVector.of(0.0, -1.0), RealVector.of(0.0, -1e-310).normalize());
        }

        @Test
        void zeroVectorCannotBeNormalized() {
            assertThrows(ArithmeticException.class, () -> RealVector.zero(2).normalize());
        }

        @Test
        void distanceBetweenPoints() {
            assertEquals(5.0, RealVector.of(1.0, 1.0).distanceTo(RealVector.of(4.0, 5.0)));
            assertEquals(0.0, RealVector.of(1.0, 1.0).distanceTo(RealVector.of(1.0, 1.0)));
        }

        @Test
        void distanceThatOverflowsThrows() {
            assertThrows(ArithmeticException.class, () -> RealVector.of(MAX).distanceTo(RealVector.of(-MAX)));
        }

        @Test
        void isZeroOnlyForTheZeroVector() {
            assertTrue(RealVector.of(0.0, -0.0).isZero());
            assertFalse(RealVector.of(0.0, Double.MIN_VALUE).isZero());
        }
    }

    @Nested
    class Comparison {

        @Test
        void equalWithinATolerance() {
            final RealVector v = RealVector.of(1.0, 2.0);
            assertTrue(v.equalsWithin(RealVector.of(1.0 + 1e-10, 2.0 - 1e-10), 1e-9));
            assertFalse(v.equalsWithin(RealVector.of(1.0, 2.1), 1e-9));
            assertTrue(v.equalsWithin(RealVector.of(1.0, 2.1), 0.2));
            assertTrue(v.equalsWithin(v, 0.0));
        }

        @Test
        void differentDimensionsAreNeverEqualWithinATolerance() {
            assertFalse(RealVector.of(1.0).equalsWithin(RealVector.of(1.0, 0.0), 1.0));
        }

        @Test
        void hugeDifferencesAreNotEqualWithinAnyFiniteTolerance() {
            assertFalse(RealVector.of(MAX).equalsWithin(RealVector.of(-MAX), MAX));
            assertTrue(RealVector.of(MAX).equalsWithin(RealVector.of(-MAX), Double.POSITIVE_INFINITY));
        }

        @Test
        void toleranceMustBeZeroOrMore() {
            final RealVector v = RealVector.of(1.0);
            assertThrows(IllegalArgumentException.class, () -> v.equalsWithin(v, -1e-9));
            assertThrows(IllegalArgumentException.class, () -> v.equalsWithin(v, Double.NaN));
        }

        @Test
        void exactEquality() {
            assertEquals(RealVector.of(1.0, 2.0), RealVector.of(1.0, 2.0));
            assertEquals(RealVector.of(1.0, 2.0).hashCode(), RealVector.of(1.0, 2.0).hashCode());
            assertEquals(RealVector.of(0.0).hashCode(), RealVector.of(-0.0).hashCode());
            assertNotEquals(RealVector.of(1.0, 2.0), RealVector.of(2.0, 1.0));
            assertNotEquals(RealVector.of(1.0), RealVector.of(1.0, 0.0));
            assertNotEquals(RealVector.of(0.1 + 0.2), RealVector.of(0.3));
        }

        @Test
        void aVectorIsNotEqualToOtherTypes() {
            assertNotEquals(RealVector.of(1.0, 2.0), new double[] {1.0, 2.0});
            assertNotEquals(RealVector.of(1.0, 2.0), null);
        }

        @Test
        void text() {
            assertEquals("(1.0, -2.5, 3.0)", RealVector.of(1.0, -2.5, 3.0).toString());
            assertEquals("(0.0)", RealVector.of(-0.0).toString());
        }
    }

    @Nested
    @Timeout(10)
    class LargeVectors {

        private static final int SIZE = 2_000_000;

        private double[] ramp(final double step) {
            final double[] entries = new double[SIZE];
            for (int i = 0; i < SIZE; i++) {
                entries[i] = i * step;
            }
            return entries;
        }

        @Test
        void arithmeticOnTwoMillionEntries() {
            final RealVector u = RealVector.of(ramp(1.0));
            final RealVector v = RealVector.of(ramp(-1.0));
            assertTrue(u.add(v).isZero());
            assertEquals(u.scale(2.0), u.subtract(v));
            assertEquals(v, u.negate());
        }

        @Test
        void dotProductAndNormOnTwoMillionEntries() {
            final double[] ones = new double[SIZE];
            Arrays.fill(ones, 1.0);
            final RealVector u = RealVector.of(ones);
            final RealVector v = RealVector.of(ramp(1.0));
            final double n = SIZE;
            assertEquals(n * (n - 1) / 2, u.dot(v));
            assertEquals(Math.sqrt(n), u.norm(), 1e-9);
            assertEquals(1.0, u.normalize().norm(), 1e-9);
            assertEquals(Math.sqrt(n), u.distanceTo(RealVector.zero(SIZE)), 1e-9);
        }

        @Test
        void hugeEntriesOnTwoMillionEntries() {
            final double[] huge = new double[SIZE];
            Arrays.fill(huge, 1e300);
            final RealVector u = RealVector.of(huge);
            assertEquals(1e300 * Math.sqrt(SIZE), u.norm(), 1e294);
            assertThrows(ArithmeticException.class, () -> u.dot(u));
        }
    }
}
