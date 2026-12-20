package io.github.mjephter2.mathutils.steps;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * An answer together with the steps that produced it, in the order they were taken.
 *
 * @param result the answer; never null
 * @param steps the steps taken to reach the answer, in order; never null
 * @param <T> the type of the answer
 */
public record Solution<T>(T result, List<Step> steps) {

    /**
     * Checks both parts and makes an unchangeable copy of the steps.
     * @param result the answer; never null
     * @param steps the steps taken, in order; never null, with no null step
     * @throws IllegalArgumentException when either part is null or a step is null
     */
    public Solution {
        if (result == null) {
            throw new IllegalArgumentException("A solution needs a result");
        }
        if (steps == null || steps.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("A solution's steps cannot be or hold null");
        }
        steps = List.copyOf(steps);
    }

    /**
     * Makes a solution from an answer and its steps.
     * @param result the answer; never null
     * @param steps the steps taken, in order
     * @param <T> the type of the answer
     * @return the solution
     * @throws IllegalArgumentException when the answer or a step is null
     */
    @SafeVarargs
    public static <T> Solution<T> of(final T result, final Step... steps) {
        if (steps == null) {
            throw new IllegalArgumentException("A solution's steps cannot be or hold null");
        }
        return new Solution<>(result, Arrays.asList(steps));
    }

    /**
     * {@return how many steps there are, counting every sub-step at every depth}
     */
    public int totalSteps() {
        return countAll(this.steps);
    }

    private static int countAll(final List<Step> steps) {
        int count = 0;
        for (final Step step : steps) {
            count += 1 + countAll(step.substeps());
        }
        return count;
    }
}
