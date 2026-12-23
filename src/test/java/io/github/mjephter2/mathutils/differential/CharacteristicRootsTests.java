package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.differential.CharacteristicRoots.Root;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Which roots count as exact when the starting values are put in. */
class CharacteristicRootsTests {

    @Test
    void bothPartsHaveToBeFractionsOrSquareRoots() {
        final ExactNumber two = ExactNumber.of(2);
        assertEquals("2 + 2i", CharacteristicRoots.exact(new Root(ComplexNumber.of(two, two), 1)).orElseThrow().toString());
        assertTrue(CharacteristicRoots.exact(new Root(ComplexNumber.of(ExactPower.exp(two), two), 1)).isEmpty());
        assertTrue(CharacteristicRoots.exact(new Root(ComplexNumber.of(two, ExactPower.exp(two)), 1)).isEmpty());
        assertTrue(CharacteristicRoots.exact(new Root(ComplexNumber.approximate(0.1, 0.2), 1)).isEmpty());
    }
}
