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

class VectorTests {

    private static final double MAX = Double.MAX_VALUE;

    @Nested
    class Building {

        @Test
        void holdsItsEntriesInOrder() {
            final Vector v = Vector.of(3.0, -1.5, 3.0);
            assertEquals(3, v.dimension());
            assertEquals(3.0, v.get(0));
            assertEquals(-1.5, v.get(1));
            assertEquals(3.0, v.get(2));
            assertArrayEquals(new double[] {3.0, -1.5, 3.0}, v.toArray());
        }

        @Test
        void needsAtLeastOneEntry() {
            assertThrows(IllegalArgumentException.class, Vector::of);
            assertThrows(IllegalArgumentException.class, () -> Vector.zero(0));
            assertThrows(IllegalArgumentException.class, () -> Vector.zero(-1));
            assertThrows(IllegalArgumentException.class, () -> Vector.unit(0, 0));
        }

        @Test
        void rejectsNonFiniteEntries() {
            assertThrows(IllegalArgumentException.class, () -> Vector.of(1.0, Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> Vector.of(Double.POSITIVE_INFINITY));
            assertThrows(IllegalArgumentException.class, () -> Vector.of(0.0, Double.NEGATIVE_INFINITY));
        }

        @Test
        void zeroVector() {
            final Vector zero = Vector.zero(4);
            assertEquals(4, zero.dimension());
            assertArrayEquals(new double[4], zero.toArray());
            assertTrue(zero.isZero());
        }

        @Test
        void standardBasisVectors() {
            assertEquals(Vector.of(0.0, 1.0, 0.0), Vector.unit(3, 1));
            assertEquals(Vector.of(1.0), Vector.unit(1, 0));
            assertThrows(IndexOutOfBoundsException.class, () -> Vector.unit(3, 3));
            assertThrows(IndexOutOfBoundsException.class, () -> Vector.unit(3, -1));
        }

        @Test
        void positionOutsideTheVectorThrows() {
            assertThrows(IndexOutOfBoundsException.class, () -> Vector.of(1.0).get(1));
            assertThrows(IndexOutOfBoundsException.class, () -> Vector.of(1.0).get(-1));
        }

        @Test
        void cannotBeChangedThroughArrays() {
            final double[] source = {1.0, 2.0};
            final Vector v = Vector.of(source);
            source[0] = 9.0;
            v.toArray()[1] = 9.0;
            assertEquals(Vector.of(1.0, 2.0), v);
        }

        @Test
        void negativeZeroIsStoredAsZero() {
            final Vector v = Vector.of(-0.0, 1.0);
            assertEquals(0.0, v.get(0));
            assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(v.get(0)));
            assertEquals(Vector.of(0.0, 1.0), v);
        }
    }

    @Nested
    class Arithmetic {

        @Test
        void addsEntryByEntry() {
            assertEquals(Vector.of(5.0, 1.0, 0.0), Vector.of(1.0, 2.0, 3.0).add(Vector.of(4.0, -1.0, -3.0)));
        }

        @Test
        void subtractsEntryByEntry() {
            assertEquals(Vector.of(-3.0, 3.0, 6.0), Vector.of(1.0, 2.0, 3.0).subtract(Vector.of(4.0, -1.0, -3.0)));
        }

        @Test
        void subtractingAVectorFromItselfGivesZeroWithoutNegativeZeros() {
            final Vector v = Vector.of(-2.0, 0.0, 7.5);
            final Vector difference = v.subtract(v);
            assertTrue(difference.isZero());
            assertEquals(Vector.zero(3), difference);
        }

        @Test
        void scalesEveryEntry() {
            assertEquals(Vector.of(2.0, -4.0, 0.0), Vector.of(1.0, -2.0, 0.0).scale(2.0));
            assertEquals(Vector.zero(2), Vector.of(1.0, -2.0).scale(0.0));
            assertEquals(Vector.zero(2), Vector.of(1.0, -2.0).scale(-0.0));
        }

        @Test
        void scaleRejectsNonFiniteFactors() {
            assertThrows(IllegalArgumentException.class, () -> Vector.of(1.0).scale(Double.NaN));
            assertThrows(IllegalArgumentException.class, () -> Vector.of(1.0).scale(Double.POSITIVE_INFINITY));
        }

        @Test
        void negatesEveryEntry() {
            assertEquals(Vector.of(-1.0, 2.0, 0.0), Vector.of(1.0, -2.0, 0.0).negate());
            assertEquals(Vector.zero(2), Vector.zero(2).negate());
        }

        @Test
        void differentDimensionsThrow() {
            final Vector two = Vector.of(1.0, 2.0);
            final Vector three = Vector.of(1.0, 2.0, 3.0);
            assertThrows(IllegalArgumentException.class, () -> two.add(three));
            assertThrows(IllegalArgumentException.class, () -> two.subtract(three));
            assertThrows(IllegalArgumentException.class, () -> two.dot(three));
            assertThrows(IllegalArgumentException.class, () -> two.distanceTo(three));
        }

        @Test
        void overflowThrows() {
            final Vector big = Vector.of(MAX, 1.0);
            assertThrows(ArithmeticException.class, () -> big.add(big));
            assertThrows(ArithmeticException.class, () -> big.subtract(big.negate()));
            assertThrows(ArithmeticException.class, () -> big.scale(2.0));
        }

        @Test
        void resultsNearTheLimitAreKept() {
            final Vector half = Vector.of(MAX / 2);
            assertEquals(Vector.of(MAX), half.add(half));
            assertEquals(Vector.of(MAX), Vector.of(MAX / 4).scale(4.0));
        }
    }

    @Nested
    class Products {

        @Test
        void dotProduct() {
            assertEquals(32.0, Vector.of(1.0, 2.0, 3.0).dot(Vector.of(4.0, 5.0, 6.0)));
            assertEquals(0.0, Vector.of(1.0, 0.0).dot(Vector.of(0.0, 1.0)));
            assertEquals(-1.0, Vector.of(1.0).dot(Vector.of(-1.0)));
        }

        @Test
        void dotProductOfOppositeSignsIsZeroNotNegativeZero() {
            final double dot = Vector.of(-1.0, 1.0).dot(Vector.of(0.0, 0.0));
            assertEquals(Double.doubleToLongBits(0.0), Double.doubleToLongBits(dot));
        }

        @Test
        void dotProductIsExactWhenProductsOverflowButTheSumDoesNot() {
            final Vector u = Vector.of(1e200, 1e200);
            final Vector v = Vector.of(1e200, -1e200);
            assertEquals(0.0, u.dot(v));
            assertEquals(1e200, Vector.of(1e300, 1.0).dot(Vector.of(1e-100, 0.0)), 1e186);
            assertEquals(1e300, Vector.of(1e200, 1e200, 1e200).dot(Vector.of(3e100, -1e100, -1e100)), 1e286);
        }

        @Test
        void dotProductThatOverflowsThrows() {
            final Vector big = Vector.of(1e200, 1e200);
            assertThrows(ArithmeticException.class, () -> big.dot(big));
        }

        @Test
        void crossProduct() {
            final Vector x = Vector.unit(3, 0);
            final Vector y = Vector.unit(3, 1);
            final Vector z = Vector.unit(3, 2);
            assertEquals(z, x.cross(y));
            assertEquals(x, y.cross(z));
            assertEquals(y, z.cross(x));
            assertEquals(z.negate(), y.cross(x));
            assertEquals(Vector.of(-3.0, 6.0, -3.0), Vector.of(1.0, 2.0, 3.0).cross(Vector.of(4.0, 5.0, 6.0)));
        }

        @Test
        void crossProductIsPerpendicularToBothVectors() {
            final Vector u = Vector.of(2.0, -1.0, 4.0);
            final Vector v = Vector.of(0.5, 3.0, -2.0);
            final Vector w = u.cross(v);
            assertEquals(0.0, w.dot(u), 1e-12);
            assertEquals(0.0, w.dot(v), 1e-12);
        }

        @Test
        void crossProductOfParallelVectorsIsZero() {
            final Vector u = Vector.of(1.0, 2.0, 3.0);
            assertEquals(Vector.zero(3), u.cross(u.scale(-2.0)));
        }

        @Test
        void crossProductNeedsThreeEntries() {
            final Vector three = Vector.of(1.0, 2.0, 3.0);
            assertThrows(IllegalArgumentException.class, () -> Vector.of(1.0, 2.0).cross(three));
            assertThrows(IllegalArgumentException.class, () -> three.cross(Vector.of(1.0, 2.0, 3.0, 4.0)));
        }

        @Test
        void crossProductThatOverflowsThrows() {
            final Vector big = Vector.of(1e200, 0.0, 0.0);
            assertThrows(ArithmeticException.class, () -> big.cross(Vector.of(0.0, 1e200, 0.0)));
        }
    }

    @Nested
    class Norms {

        @Test
        void euclideanNorm() {
            assertEquals(5.0, Vector.of(3.0, 4.0).norm());
            assertEquals(13.0, Vector.of(-5.0, 0.0, 12.0).norm());
            assertEquals(2.0, Vector.of(-2.0).norm());
            assertEquals(0.0, Vector.zero(3).norm());
        }

        @Test
        void normOfHugeEntriesDoesNotOverflow() {
            assertEquals(5e300, Vector.of(3e300, 4e300).norm(), 1e286);
            assertEquals(MAX, Vector.of(MAX, 0.0).norm());
        }

        @Test
        void normOfTinyEntriesDoesNotUnderflow() {
            assertEquals(5e-300, Vector.of(3e-300, 4e-300).norm(), 1e-314);
            assertEquals(Double.MIN_VALUE, Vector.of(Double.MIN_VALUE).norm());
            assertEquals(1e-200, Vector.of(0.0, 1e-200).norm());
        }

        @Test
        void normTooLargeForADoubleThrows() {
            assertThrows(ArithmeticException.class, () -> Vector.of(MAX, MAX).norm());
        }

        @Test
        void normalizeGivesAUnitVectorInTheSameDirection() {
            final Vector unit = Vector.of(3.0, -4.0).normalize();
            assertTrue(unit.equalsWithin(Vector.of(0.6, -0.8), 1e-15));
            assertEquals(1.0, unit.norm(), 1e-15);
        }

        @Test
        void normalizeWorksForHugeAndTinyVectors() {
            final Vector expected = Vector.of(Math.sqrt(0.5), Math.sqrt(0.5));
            assertTrue(Vector.of(MAX, MAX).normalize().equalsWithin(expected, 1e-15));
            assertTrue(Vector.of(Double.MIN_VALUE, Double.MIN_VALUE).normalize().equalsWithin(expected, 1e-15));
            assertEquals(Vector.of(0.0, -1.0), Vector.of(0.0, -1e-310).normalize());
        }

        @Test
        void zeroVectorCannotBeNormalized() {
            assertThrows(ArithmeticException.class, () -> Vector.zero(2).normalize());
        }

        @Test
        void distanceBetweenPoints() {
            assertEquals(5.0, Vector.of(1.0, 1.0).distanceTo(Vector.of(4.0, 5.0)));
            assertEquals(0.0, Vector.of(1.0, 1.0).distanceTo(Vector.of(1.0, 1.0)));
        }

        @Test
        void distanceThatOverflowsThrows() {
            assertThrows(ArithmeticException.class, () -> Vector.of(MAX).distanceTo(Vector.of(-MAX)));
        }

        @Test
        void isZeroOnlyForTheZeroVector() {
            assertTrue(Vector.of(0.0, -0.0).isZero());
            assertFalse(Vector.of(0.0, Double.MIN_VALUE).isZero());
        }
    }

    @Nested
    class Comparison {

        @Test
        void equalWithinATolerance() {
            final Vector v = Vector.of(1.0, 2.0);
            assertTrue(v.equalsWithin(Vector.of(1.0 + 1e-10, 2.0 - 1e-10), 1e-9));
            assertFalse(v.equalsWithin(Vector.of(1.0, 2.1), 1e-9));
            assertTrue(v.equalsWithin(Vector.of(1.0, 2.1), 0.2));
            assertTrue(v.equalsWithin(v, 0.0));
        }

        @Test
        void differentDimensionsAreNeverEqualWithinATolerance() {
            assertFalse(Vector.of(1.0).equalsWithin(Vector.of(1.0, 0.0), 1.0));
        }

        @Test
        void hugeDifferencesAreNotEqualWithinAnyFiniteTolerance() {
            assertFalse(Vector.of(MAX).equalsWithin(Vector.of(-MAX), MAX));
            assertTrue(Vector.of(MAX).equalsWithin(Vector.of(-MAX), Double.POSITIVE_INFINITY));
        }

        @Test
        void toleranceMustBeZeroOrMore() {
            final Vector v = Vector.of(1.0);
            assertThrows(IllegalArgumentException.class, () -> v.equalsWithin(v, -1e-9));
            assertThrows(IllegalArgumentException.class, () -> v.equalsWithin(v, Double.NaN));
        }

        @Test
        void exactEquality() {
            assertEquals(Vector.of(1.0, 2.0), Vector.of(1.0, 2.0));
            assertEquals(Vector.of(1.0, 2.0).hashCode(), Vector.of(1.0, 2.0).hashCode());
            assertEquals(Vector.of(0.0).hashCode(), Vector.of(-0.0).hashCode());
            assertNotEquals(Vector.of(1.0, 2.0), Vector.of(2.0, 1.0));
            assertNotEquals(Vector.of(1.0), Vector.of(1.0, 0.0));
            assertNotEquals(Vector.of(0.1 + 0.2), Vector.of(0.3));
        }

        @Test
        void aVectorIsNotEqualToOtherTypes() {
            assertNotEquals(Vector.of(1.0, 2.0), new double[] {1.0, 2.0});
            assertNotEquals(Vector.of(1.0, 2.0), null);
        }

        @Test
        void text() {
            assertEquals("(1.0, -2.5, 3.0)", Vector.of(1.0, -2.5, 3.0).toString());
            assertEquals("(0.0)", Vector.of(-0.0).toString());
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
            final Vector u = Vector.of(ramp(1.0));
            final Vector v = Vector.of(ramp(-1.0));
            assertTrue(u.add(v).isZero());
            assertEquals(u.scale(2.0), u.subtract(v));
            assertEquals(v, u.negate());
        }

        @Test
        void dotProductAndNormOnTwoMillionEntries() {
            final double[] ones = new double[SIZE];
            Arrays.fill(ones, 1.0);
            final Vector u = Vector.of(ones);
            final Vector v = Vector.of(ramp(1.0));
            final double n = SIZE;
            assertEquals(n * (n - 1) / 2, u.dot(v));
            assertEquals(Math.sqrt(n), u.norm(), 1e-9);
            assertEquals(1.0, u.normalize().norm(), 1e-9);
            assertEquals(Math.sqrt(n), u.distanceTo(Vector.zero(SIZE)), 1e-9);
        }

        @Test
        void hugeEntriesOnTwoMillionEntries() {
            final double[] huge = new double[SIZE];
            Arrays.fill(huge, 1e300);
            final Vector u = Vector.of(huge);
            assertEquals(1e300 * Math.sqrt(SIZE), u.norm(), 1e294);
            assertThrows(ArithmeticException.class, () -> u.dot(u));
        }
    }
}
