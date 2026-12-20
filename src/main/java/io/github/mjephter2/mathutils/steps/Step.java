package io.github.mjephter2.mathutils.steps;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * One step of a solution: the rule applied, the expression it produced, the values it used,
 * and any finer steps inside it.
 *
 * <p>Steps are immutable. The values keep the order they were given in, so they can be shown in
 * that order.
 *
 * @param rule the id of the rule applied, such as {@code "quadratic.discriminant"}; never blank
 * @param latex the expression after the step, in LaTeX; never null, and empty when the step
 *     produces no expression
 * @param values the named values the rule used, such as {@code a = 2}; never null
 * @param substeps the finer steps inside this one, in order; never null
 */
public record Step(String rule, String latex, Map<String, String> values, List<Step> substeps) {

    /**
     * Checks every part and makes unchangeable copies of the values and sub-steps.
     * @param rule the id of the rule applied; never blank
     * @param latex the expression after the step, in LaTeX; never null
     * @param values the named values the rule used; never null, with no null key or value
     * @param substeps the finer steps inside this one; never null, with no null step
     * @throws IllegalArgumentException when a part is missing, the rule is blank, or a value,
     *     key or sub-step is null
     */
    public Step {
        if (rule == null || rule.isBlank()) {
            throw new IllegalArgumentException("A step needs a rule");
        }
        if (latex == null) {
            throw new IllegalArgumentException("A step's LaTeX cannot be null");
        }
        if (values == null) {
            throw new IllegalArgumentException("A step's values cannot be null");
        }
        if (substeps == null) {
            throw new IllegalArgumentException("A step's sub-steps cannot be null");
        }
        final LinkedHashMap<String, String> copy = new LinkedHashMap<>();
        values.forEach((name, value) -> {
            if (name == null || value == null) {
                throw new IllegalArgumentException("A step's values cannot hold null");
            }
            copy.put(name, value);
        });
        if (substeps.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("A step's sub-steps cannot hold null");
        }
        values = Collections.unmodifiableMap(copy);
        substeps = List.copyOf(substeps);
    }

    /**
     * Makes a step with no values and no sub-steps.
     * @param rule the id of the rule applied; never blank
     * @param latex the expression after the step, in LaTeX; never null
     * @return the step
     * @throws IllegalArgumentException when the rule is blank or either part is null
     */
    public static Step of(final String rule, final String latex) {
        return new Step(rule, latex, Map.of(), List.of());
    }

    /**
     * Makes a step with values and no sub-steps.
     * @param rule the id of the rule applied; never blank
     * @param latex the expression after the step, in LaTeX; never null
     * @param values the named values the rule used, in the order to show them; never null
     * @return the step
     * @throws IllegalArgumentException when a part is missing, the rule is blank, or a value or
     *     key is null
     */
    public static Step of(final String rule, final String latex, final Map<String, String> values) {
        return new Step(rule, latex, values, List.of());
    }

    /**
     * {@return whether this step holds finer steps}
     */
    public boolean hasSubsteps() {
        return !this.substeps.isEmpty();
    }
}
