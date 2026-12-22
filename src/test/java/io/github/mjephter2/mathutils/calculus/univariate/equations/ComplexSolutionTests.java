package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.core.ComplexNumber;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link ComplexSolution}: its order, text, equality and checks.
 */
class ComplexSolutionTests {

    private static final ComplexNumber UPPER = ComplexNumber.of(-1, 2);
    private static final ComplexNumber LOWER = ComplexNumber.of(-1, -2);
    private static final ComplexNumber THREE = ComplexNumber.of(3, 0);

    @Test
    void rootsAreSortedByRealThenImaginaryPart() {
        final ComplexSolution solution = ComplexSolution.ofRoots(Map.of(THREE, 2, UPPER, 1, LOWER, 1));
        assertEquals(List.of(LOWER, UPPER, THREE), List.copyOf(solution.roots().keySet()));
        assertEquals(2, solution.roots().get(THREE));
        assertEquals("{-1 - 2i, -1 + 2i, 3 (×2)}", solution.toString());
        assertFalse(solution.isEmpty());
        assertFalse(solution.isEveryNumber());
    }

    @Test
    void theRootsCannotBeChanged() {
        final Map<ComplexNumber, Integer> roots = ComplexSolution.ofRoots(Map.of(THREE, 1)).roots();
        assertThrows(UnsupportedOperationException.class, () -> roots.put(UPPER, 1));
    }

    @Test
    void noNumber() {
        assertTrue(ComplexSolution.none().isEmpty());
        assertFalse(ComplexSolution.none().isEveryNumber());
        assertEquals("∅", ComplexSolution.none().toString());
        assertEquals(ComplexSolution.none(), ComplexSolution.ofRoots(Map.of()));
    }

    @Test
    void everyNumber() {
        assertTrue(ComplexSolution.everyNumber().isEveryNumber());
        assertFalse(ComplexSolution.everyNumber().isEmpty());
        assertTrue(ComplexSolution.everyNumber().roots().isEmpty());
        assertEquals("ℂ", ComplexSolution.everyNumber().toString());
    }

    @Test
    void equality() {
        final ComplexSolution solution = ComplexSolution.ofRoots(Map.of(UPPER, 1, LOWER, 1));
        final ComplexSolution same = ComplexSolution.ofRoots(Map.of(LOWER, 1, ComplexNumber.approximate(-1, 2), 1));
        assertEquals(solution, same);
        assertEquals(solution.hashCode(), same.hashCode());
        assertNotEquals(solution, ComplexSolution.ofRoots(Map.of(UPPER, 1, LOWER, 2)));
        assertNotEquals(ComplexSolution.none(), ComplexSolution.everyNumber());
        assertNotEquals(solution, (Object) "{-1 - 2i, -1 + 2i}");
    }

    @Test
    void rootsAndMultiplicitiesAreChecked() {
        assertThrows(IllegalArgumentException.class, () -> ComplexSolution.ofRoots(null));
        assertThrows(IllegalArgumentException.class, () -> ComplexSolution.ofRoots(Collections.singletonMap(null, 1)));
        assertThrows(IllegalArgumentException.class, () -> ComplexSolution.ofRoots(Collections.singletonMap(THREE, null)));
        assertThrows(IllegalArgumentException.class, () -> ComplexSolution.ofRoots(Map.of(THREE, 0)));
    }

    @Test
    void latexIsTheSetOfRoots() {
        assertEquals("\\varnothing", ComplexSolution.none().toLatex());
        assertEquals("\\mathbb{C}", ComplexSolution.everyNumber().toLatex());
        assertEquals("\\{-i, i, \\frac{1}{2}\\}", ComplexSolution.ofRoots(Map.of(ComplexNumber.I, 2,
                ComplexNumber.I.negate(), 2, ComplexNumber.of(0.5, 0), 1)).toLatex());
    }
}
