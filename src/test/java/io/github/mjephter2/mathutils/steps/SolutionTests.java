package io.github.mjephter2.mathutils.steps;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SolutionTests {

    @Test
    void holdsItsResultAndSteps() {
        final Step first = Step.of("quadratic.discriminant", "\\Delta = 25");
        final Step second = Step.of("quadratic.formula", "x = \\frac{-3 \\pm 5}{4}");
        final Solution<List<Double>> solution = new Solution<>(List.of(0.5, -2.0), List.of(first, second));
        assertEquals(List.of(0.5, -2.0), solution.result());
        assertEquals(List.of(first, second), solution.steps());
    }

    @Test
    void ofKeepsStepOrder() {
        final Step first = Step.of("a", "1");
        final Step second = Step.of("b", "2");
        assertEquals(List.of(first, second), Solution.of(3, first, second).steps());
        assertEquals(List.of(second, first), Solution.of(3, second, first).steps());
    }

    @Test
    void ofWithNoStepsHasNoSteps() {
        final Solution<Integer> solution = Solution.of(7);
        assertTrue(solution.steps().isEmpty());
        assertEquals(0, solution.totalSteps());
    }

    @Test
    void stepsAreCopiedAndCannotBeChanged() {
        final List<Step> steps = new ArrayList<>(List.of(Step.of("a", "1")));
        final Solution<Integer> solution = new Solution<>(1, steps);
        steps.add(Step.of("b", "2"));
        assertEquals(1, solution.steps().size());
        assertThrows(UnsupportedOperationException.class, () -> solution.steps().clear());
    }

    @Test
    void totalStepsCountsSubstepsAtEveryDepth() {
        final Step leaf = Step.of("leaf", "x");
        final Step middle = new Step("middle", "y", Map.of(), List.of(leaf, leaf));
        final Step outer = new Step("outer", "z", Map.of(), List.of(middle));
        assertEquals(4, Solution.of(1, outer).totalSteps());
        assertEquals(5, Solution.of(1, outer, leaf).totalSteps());
    }

    @Test
    void nullPartsThrow() {
        assertThrows(IllegalArgumentException.class, () -> new Solution<>(null, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new Solution<>(1, null));
        assertThrows(IllegalArgumentException.class,
                () -> new Solution<>(1, Arrays.asList(Step.of("a", "1"), null)));
        assertThrows(IllegalArgumentException.class, () -> Solution.of(null));
        assertThrows(IllegalArgumentException.class, () -> Solution.of(1, (Step[]) null));
        assertThrows(IllegalArgumentException.class, () -> Solution.of(1, Step.of("a", "1"), null));
    }

    @Test
    void equalSolutionsHaveEqualHashCodes() {
        final Solution<Integer> one = Solution.of(1, Step.of("a", "1"));
        final Solution<Integer> two = Solution.of(1, Step.of("a", "1"));
        assertEquals(one, two);
        assertEquals(one.hashCode(), two.hashCode());
        assertNotEquals(one, Solution.of(2, Step.of("a", "1")));
        assertNotEquals(one, Solution.of(1, Step.of("b", "1")));
    }
}
