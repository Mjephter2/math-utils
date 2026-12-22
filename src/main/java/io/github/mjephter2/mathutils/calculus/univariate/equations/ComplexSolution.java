package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.core.ComplexNumber;
import io.github.mjephter2.mathutils.internal.StringUtils;

import java.util.Collections;
import java.util.Comparator;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * The complex numbers that solve an equation: its {@linkplain #roots() roots}, real ones included,
 * each with its multiplicity, or {@linkplain #isEveryNumber() every number} when both sides are
 * equal. It is immutable. {@link EquationSolution} is the answer over the real numbers alone.
 *
 * @since 2.0.0
 */
public final class ComplexSolution {

    /** By real part, then by imaginary part, so that a - bi comes just before a + bi. */
    private static final Comparator<ComplexNumber> ORDER = Comparator.comparingDouble(ComplexNumber::real)
            .thenComparingDouble(ComplexNumber::imaginary);

    private static final ComplexSolution NONE = new ComplexSolution(new TreeMap<>(ORDER), false);

    private static final ComplexSolution EVERY_NUMBER = new ComplexSolution(new TreeMap<>(ORDER), true);

    private final SortedMap<ComplexNumber, Integer> roots;
    private final boolean everyNumber;

    private ComplexSolution(final SortedMap<ComplexNumber, Integer> roots, final boolean everyNumber) {
        this.roots = Collections.unmodifiableSortedMap(roots);
        this.everyNumber = everyNumber;
    }

    /**
     * {@return the solution of an equation that no number solves}
     */
    public static ComplexSolution none() {
        return NONE;
    }

    /**
     * {@return the solution of an equation that every complex number solves, such as x + 1 = 1 + x}
     */
    public static ComplexSolution everyNumber() {
        return EVERY_NUMBER;
    }

    /**
     * {@return the solution made of the given roots, each with its multiplicity}
     * @param roots each root mapped to its multiplicity
     * @throws IllegalArgumentException when the map or a root is null, or a multiplicity is null or
     * below 1
     */
    public static ComplexSolution ofRoots(final Map<ComplexNumber, Integer> roots) {
        if (roots == null) {
            throw new IllegalArgumentException("The roots cannot be null");
        }
        final SortedMap<ComplexNumber, Integer> sorted = new TreeMap<>(ORDER);
        roots.forEach((root, multiplicity) -> {
            if (root == null) {
                throw new IllegalArgumentException("A root cannot be null");
            }
            if (multiplicity == null || multiplicity < 1) {
                throw new IllegalArgumentException("The multiplicity of " + root + " must be at least 1, not "
                        + multiplicity);
            }
            sorted.put(root, multiplicity);
        });
        return new ComplexSolution(sorted, false);
    }

    /**
     * {@return the roots, each mapped to its multiplicity, by increasing real part and then by
     * increasing imaginary part; empty when {@linkplain #isEveryNumber() every number} solves the
     * equation} The map cannot be changed.
     */
    public Map<ComplexNumber, Integer> roots() {
        return this.roots;
    }

    /**
     * {@return whether every complex number solves the equation}
     */
    public boolean isEveryNumber() {
        return this.everyNumber;
    }

    /**
     * {@return whether no number solves the equation}
     */
    public boolean isEmpty() {
        return this.roots.isEmpty() && !this.everyNumber;
    }

    /**
     * {@return whether the other object is a solution with the same roots and multiplicities}
     * @param other the object to compare with
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof ComplexSolution that && this.everyNumber == that.everyNumber
                && this.roots.equals(that.roots);
    }

    @Override
    public int hashCode() {
        return 31 * this.roots.hashCode() + Boolean.hashCode(this.everyNumber);
    }

    /**
     * {@return the roots, each followed by its multiplicity when above 1, such as
     * {@code {-1 - 2i, -1 + 2i}} or {@code {3 (×2)}}; {@code ∅} when nothing solves the equation and
     * {@code ℂ} when every number does}
     */
    @Override
    public String toString() {
        if (this.everyNumber) {
            return "\u2102";
        }
        if (this.roots.isEmpty()) {
            return "\u2205";
        }
        return this.roots.entrySet().stream()
                .map(root -> root.getValue() == 1 ? root.getKey().toString()
                        : root.getKey() + " (\u00d7" + root.getValue() + ")")
                .collect(StringUtils.joining(", ", "{", "}"));
    }

    /**
     * {@return the solution as a LaTeX set, such as {@code \{-i, i\}}, without multiplicities;
     * {@code \varnothing} when nothing solves the equation and {@code \mathbb{C}} when every
     * number does}
     */
    public String toLatex() {
        if (this.everyNumber) {
            return "\\mathbb{C}";
        }
        return this.roots.isEmpty() ? "\\varnothing" : this.roots.keySet().stream().map(ComplexNumber::toLatex)
                .collect(StringUtils.joining(", ", "\\{", "\\}"));
    }
}
