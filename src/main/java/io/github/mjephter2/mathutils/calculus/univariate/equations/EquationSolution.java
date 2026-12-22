package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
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
 *
 * <p>An equation such as sin x = 1/2 has infinitely many roots, which come in {@linkplain
 * #families() families} such as π/6 + 2kπ for every whole number k. Such a solution has families
 * and no roots or intervals; {@link #rootsIn(Range)} lists the roots of every kind in a window.
 *
 * <p>A root can also carry its {@linkplain #exactValues() exact value}, such as 1/3, √2 or e², when
 * the solver worked it out exactly. {@link #toString()} then shows that value instead of the decimal.
 */
public final class EquationSolution {

    private static final EquationSolution NONE = new EquationSolution(new TreeMap<>(), new TreeMap<>(),
            RealSet.empty());


    private final SortedMap<Double, Integer> roots;
    private final SortedMap<Double, ExactValue> exactValues;
    private final SortedMap<Double, ExactNumber> exactRoots;
    private final RealSet intervals;
    private final List<RootFamily> families;

    private EquationSolution(final SortedMap<Double, Integer> roots, final SortedMap<Double, ExactValue> exactValues,
                             final RealSet intervals) {
        this(roots, exactValues, intervals, List.of());
    }

    private EquationSolution(final SortedMap<Double, Integer> roots, final SortedMap<Double, ExactValue> exactValues,
                             final RealSet intervals, final List<RootFamily> families) {
        this.families = families;
        this.roots = Collections.unmodifiableSortedMap(roots);
        this.exactValues = Collections.unmodifiableSortedMap(exactValues);
        final SortedMap<Double, ExactNumber> numbers = new TreeMap<>();
        exactValues.forEach((root, value) -> {
            if (value instanceof ExactNumber number) {
                numbers.put(root, number);
            }
        });
        this.exactRoots = Collections.unmodifiableSortedMap(numbers);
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
        return new EquationSolution(sorted, new TreeMap<>(), RealSet.empty());
    }

    /**
     * The solution made of the given exact roots, each with its multiplicity. Each root is also
     * kept as the nearest double, which {@link #roots()} returns; two exact roots with the same
     * nearest double count as one root, with their multiplicities added.
     * @param roots each exact root mapped to its multiplicity
     * @return the solution made of these roots alone
     * @throws IllegalArgumentException when the map is null, a root is null or too large for a
     * double, or a multiplicity is null or below 1
     */
    public static EquationSolution ofExactRoots(final Map<ExactNumber, Integer> roots) {
        return ofExactValues(roots);
    }

    /**
     * The solution made of the given exact roots, each with its multiplicity, as
     * {@link #ofExactRoots(Map)} makes it, where a root can also be a power such as e²
     * ({@link io.github.mjephter2.mathutils.core.ExactPower}).
     * @param roots each exact root mapped to its multiplicity
     * @return the solution made of these roots alone
     * @throws IllegalArgumentException when the map is null, a root is null or too large for a
     * double, or a multiplicity is null or below 1
     */
    public static EquationSolution ofExactValues(final Map<? extends ExactValue, Integer> roots) {
        if (roots == null) {
            throw new IllegalArgumentException("The roots cannot be null");
        }
        final Map<Double, Integer> approximate = new TreeMap<>();
        final SortedMap<Double, ExactValue> exact = new TreeMap<>();
        roots.forEach((root, multiplicity) -> {
            if (root == null) {
                throw new IllegalArgumentException("A root cannot be null");
            }
            if (multiplicity == null || multiplicity < 1) {
                throw new IllegalArgumentException("The multiplicity of " + root + " must be at least 1, not "
                        + multiplicity);
            }
            final double value = root.doubleValue();
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException("A root must fit in a double, not " + root);
            }
            // Adding 0.0 stores -0.0 as 0.0
            approximate.merge(value + 0.0, multiplicity, Integer::sum);
            exact.putIfAbsent(value + 0.0, root);
        });
        return new EquationSolution(ofRoots(approximate).roots, exact, RealSet.empty());
    }

    /**
     * The solution made of exact roots, as {@link #ofExactValues(Map)} makes them, together with
     * roots known only as doubles, as {@link #ofRoots(Map)} makes them: the roots of x³ - 2x² - 2x
     * + 4 are 2 and ±√2, while those of x⁵ - x - 1 can only be given as doubles. A root that is in
     * both maps counts once, with its multiplicities added.
     * @param exactRoots each exact root mapped to its multiplicity
     * @param roots each other root mapped to its multiplicity
     * @return the solution made of these roots alone
     * @throws IllegalArgumentException when a map is null, or a root or multiplicity is not valid
     * as {@link #ofExactValues(Map)} and {@link #ofRoots(Map)} say
     */
    public static EquationSolution ofExactValuesAndRoots(final Map<? extends ExactValue, Integer> exactRoots,
                                                         final Map<Double, Integer> roots) {
        final EquationSolution exact = ofExactValues(exactRoots);
        final Map<Double, Integer> all = new TreeMap<>(exact.roots);
        ofRoots(roots).roots.forEach((root, multiplicity) -> all.merge(root, multiplicity, Integer::sum));
        return new EquationSolution(ofRoots(all).roots, new TreeMap<>(exact.exactValues), RealSet.empty());
    }

    /**
     * The solution made of families of roots, such as π/6 + 2kπ and 5π/6 + 2kπ for sin x = 1/2.
     * @param families the families, in any order; the same family given twice counts once
     * @return the solution made of these families alone, with the families sorted by their first root
     * @throws IllegalArgumentException when the list is null or holds null
     */
    public static EquationSolution ofFamilies(final List<RootFamily> families) {
        if (families == null || families.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("The families cannot be null");
        }
        return new EquationSolution(new TreeMap<>(), new TreeMap<>(), RealSet.empty(), families.stream().distinct()
                .sorted(Comparator.comparingDouble(RootFamily::first)).toList());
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
        return new EquationSolution(new TreeMap<>(), new TreeMap<>(), intervals);
    }

    /**
     * The roots of the equation.
     * @return the roots in increasing order, each mapped to its multiplicity; the map cannot be
     * changed
     * @throws UnsupportedOperationException when the solution has {@linkplain #families() families};
     *     the same holds for {@link #exactRoots()}, {@link #exactValues()} and {@link #intervals()}
     */
    public Map<Double, Integer> roots() {
        return finite(this.roots);
    }

    /**
     * The exact values of the roots the solver worked out exactly, such as 1/3 or √2.
     * @return each such root, as a key of {@link #roots()}, mapped to its exact value; empty when no
     * root is known exactly; the map cannot be changed
     */
    public Map<Double, ExactNumber> exactRoots() {
        return finite(this.exactRoots);
    }

    /**
     * The exact values of the roots the solver worked out exactly, as {@link #exactRoots()} gives
     * them, together with roots that are powers, such as e² or (e³ - 1)/2.
     * @return each such root, as a key of {@link #roots()}, mapped to its exact value; empty when no
     * root is known exactly; the map cannot be changed
     */
    public Map<Double, ExactValue> exactValues() {
        return finite(this.exactValues);
    }

    /**
     * {@return the values where every x solves the equation (empty when there are none)}
     */
    public RealSet intervals() {
        return finite(this.intervals);
    }

    /**
     * {@return the families of roots, such as π/6 + 2kπ, sorted by their first root; empty when the
     * solution has none} The list cannot be changed.
     */
    public List<RootFamily> families() {
        return this.families;
    }

    /**
     * {@return every value in a window that solves the equation: the roots and the roots of every
     * family there, together with the intervals}
     * @param window the values to look at
     * @throws IllegalArgumentException when the window is null, or a family has more than
     *     {@value RootFamily#MAX_LISTED} roots there
     */
    public RealSet rootsIn(final Range window) {
        if (window == null) {
            throw new IllegalArgumentException("The window cannot be null");
        }
        final List<Double> values = new ArrayList<>(this.roots.keySet());
        this.families.forEach(family -> values.addAll(family.rootsIn(window)));
        return RealSet.ofValues(values.stream().mapToDouble(Double::doubleValue).toArray()).union(this.intervals)
                .intersection(RealSet.of(window));
    }

    /**
     * {@return a part of a solution that has no families, for readers that know only roots and
     * intervals}
     * @throws UnsupportedOperationException when the solution has families, so that such a reader
     *     does not take the solution for one with no roots
     */
    private <T> T finite(final T part) {
        if (!this.families.isEmpty()) {
            throw new UnsupportedOperationException("The solution " + this + " has infinitely many roots;"
                    + " read them with families() or list those in a window with rootsIn");
        }
        return part;
    }

    /**
     * {@return every value that solves the equation: the roots together with the intervals}
     * @throws UnsupportedOperationException when the solution has {@linkplain #families() families},
     *     whose infinitely many roots a set of intervals cannot hold; {@link #rootsIn(Range)} lists
     *     them in a window
     */
    public RealSet solutionSet() {
        return finite(RealSet.ofValues(this.roots.keySet().stream().mapToDouble(Double::doubleValue).toArray())
                .union(this.intervals));
    }

    /**
     * {@return whether no x solves the equation}
     */
    public boolean isEmpty() {
        return this.roots.isEmpty() && this.intervals.isEmpty() && this.families.isEmpty();
    }

    /**
     * {@return whether the other object is a solution with the same roots, multiplicities,
     * intervals and families} Exact values do not count, since they only name the same roots more precisely.
     * @param other the object to compare with
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof EquationSolution that
                && this.roots.equals(that.roots) && this.intervals.equals(that.intervals)
                && this.families.equals(that.families);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.roots, this.intervals, this.families);
    }

    /**
     * @return the roots, each written exactly when its {@linkplain #exactValues() exact value} is
     * known and as a double otherwise, and followed by its multiplicity when above 1, such as
     * {@code {-√2, 1/3 (×2)}}, {@code {e^2}} or {@code {-2.0, 0.0 (×2)}}, or else the intervals, such as {@code [1.0, ∞)}; {@code ∅} when
     * nothing solves the equation; the families with the whole numbers k they run over, such as
     * {@code {π/6 + 2kπ, 5π/6 + 2kπ : k ∈ ℤ}}
     */
    @Override
    public String toString() {
        if (!this.families.isEmpty()) {
            return this.families.stream().map(RootFamily::toString)
                    .collect(StringUtils.joining(", ", "{", " : k ∈ ℤ}"));
        }
        if (this.roots.isEmpty()) {
            return this.intervals.toString();
        }
        return this.roots.entrySet().stream()
                .map(root -> {
                    final ExactValue exact = this.exactValues.get(root.getKey());
                    final String value = exact != null ? exact.toString() : StringUtils.number(root.getKey());
                    return root.getValue() == 1 ? value : value + " (×" + root.getValue() + ")";
                })
                .collect(StringUtils.joining(", ", "{", "}"));
    }
}
