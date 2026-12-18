package io.github.mjephter2.mathutils.sets;

import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MathSetTests {

    /**
     * (A ∪ B) \ (A ∩ B), written once for any kind of set.
     */
    private static <T, S extends MathSet<T, S>> S unionWithoutIntersection(final S a, final S b) {
        return a.union(b).difference(a.intersection(b));
    }

    @Test
    void codeWrittenForMathSetWorksOnFiniteSets() {
        final FiniteSet<Integer> a = FiniteSet.of(1, 2, 3);
        final FiniteSet<Integer> b = FiniteSet.of(3, 4);
        assertEquals(a.symmetricDifference(b), unionWithoutIntersection(a, b));
    }

    @Test
    void codeWrittenForMathSetWorksOnRealSets() {
        final RealSet a = RealSet.of(Range.closed(0, 2));
        final RealSet b = RealSet.of(Range.closed(1, 3));
        assertEquals(a.symmetricDifference(b), unionWithoutIntersection(a, b));
    }

    @Test
    void finiteAndRealSetsShareTheVocabulary() {
        final MathSet<Integer, FiniteSet<Integer>> finite = FiniteSet.of(1, 2);
        final MathSet<Double, RealSet> real = RealSet.of(Range.closed(1, 2));
        assertTrue(finite.contains(1));
        assertTrue(real.contains(1.5));
        assertFalse(finite.isEmpty());
        assertFalse(real.isEmpty());
        assertTrue(finite.isSubsetOf(FiniteSet.of(1, 2, 3)));
        assertTrue(real.isSubsetOf(RealSet.of(Range.closed(0, 3))));
    }
}
