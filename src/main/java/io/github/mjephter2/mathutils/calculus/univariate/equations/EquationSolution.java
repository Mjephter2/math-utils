package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.StringUtils;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * The answer to an equation, as returned by {@link Equation#solve()}. It is immutable and has two
 * parts:
 * <ul>
 *   <li>the {@linkplain #roots() roots}: single values that solve the equation, each with its
 *   multiplicity (x² = 0 has the root 0 twice);</li>
 *   <li>the {@linkplain #intervals() intervals} on which every x solves it, as when both sides
 *   are equal (x + 1 = 1 + x holds on (-∞, ∞)).</li>
 * </ul>
 * A solution has roots or intervals, not both. An equation with no solution has no roots and
 * empty intervals.
 */
public final class EquationSolution {

    private static final EquationSolution NONE = new EquationSolution(new TreeMap<>(), RealSet.empty());

    private final SortedMap<Double, Integer> roots;
    private final RealSet intervals;

    private EquationSolution(final SortedMap<Double, Integer> roots, final RealSet intervals) {
        this.roots = Collections.unmodifiableSortedMap(roots);
        this.intervals = intervals;
    }

    /**
     * {@return the solution of an equation that no x solves}
     */
    public static EquationSolution none() {
        return NONE;
    }

    /**
     * The solution made of the given roots, each with its multiplicity.
     * @param roots each root mapped to its multiplicity
     * @return the solution made of these roots alone
     * @throws IllegalArgumentException when the map is null, a root is null or not finite, or a
     * multiplicity is null or below 1
     */
    public static EquationSolution ofRoots(final Map<Double, Integer> roots) {
        if (roots == null) {
            throw new IllegalArgumentException("The roots cannot be null");
        }
        final SortedMap<Double, Integer> sorted = new TreeMap<>();
        roots.forEach((root, multiplicity) -> {
            if (root == null || !Double.isFinite(root)) {
                throw new IllegalArgumentException("A root must be a finite number, not " + root);
            }
            if (multiplicity == null || multiplicity < 1) {
                throw new IllegalArgumentException("The multiplicity of " + root + " must be at least 1, not "
                        + multiplicity);
            }
            // Adding 0.0 stores -0.0 as 0.0
            sorted.merge(root + 0.0, multiplicity, Integer::sum);
        });
        return new EquationSolution(sorted, RealSet.empty());
    }

    /**
     * The solution where every x in the given set solves the equation.
     * @param intervals the values where every x solves the equation
     * @return the solution made of these intervals alone
     * @throws IllegalArgumentException when the set is null
     */
    public static EquationSolution everywhereOn(final RealSet intervals) {
        if (intervals == null) {
            throw new IllegalArgumentException("The intervals cannot be null");
        }
        return new EquationSolution(new TreeMap<>(), intervals);
    }

    /**
     * The roots of the equation.
     * @return the roots in increasing order, each mapped to its multiplicity; the map cannot be
     * changed
     */
    public Map<Double, Integer> roots() {
        return this.roots;
    }

    /**
     * {@return the values where every x solves the equation (empty when there are none)}
     */
    public RealSet intervals() {
        return this.intervals;
    }

    /**
     * {@return every value that solves the equation: the roots together with the intervals}
     */
    public RealSet solutionSet() {
        return RealSet.ofValues(this.roots.keySet().stream().mapToDouble(Double::doubleValue).toArray())
                .union(this.intervals);
    }

    /**
     * {@return whether no x solves the equation}
     */
    public boolean isEmpty() {
        return this.roots.isEmpty() && this.intervals.isEmpty();
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof EquationSolution that
                && this.roots.equals(that.roots) && this.intervals.equals(that.intervals);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.roots, this.intervals);
    }

    /**
     * @return the roots, each followed by its multiplicity when above 1, such as
     * {@code {-2.0, 0.0 (×2)}}, or else the intervals, such as {@code [1.0, ∞)}; {@code ∅} when
     * nothing solves the equation
     */
    @Override
    public String toString() {
        if (this.roots.isEmpty()) {
            return this.intervals.toString();
        }
        return this.roots.entrySet().stream()
                .map(root -> root.getValue() == 1 ? root.getKey().toString() : root.getKey() + " (×" + root.getValue() + ")")
                .collect(StringUtils.joining(", ", "{", "}"));
    }
}
