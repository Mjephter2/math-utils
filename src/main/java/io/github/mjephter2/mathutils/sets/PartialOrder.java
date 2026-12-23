package io.github.mjephter2.mathutils.sets;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * An immutable partial order ≼ on a finite set, such as "divides" or "is a subset of": a relation
 * that is reflexive, antisymmetric and transitive.
 *
 * <p>In a partial order two elements need not be comparable: neither 2 nor 3 divides the other. So
 * a set can have several minimal elements, with nothing below them, and no least element, which
 * would be below all others.
 *
 * @param <T> the type of the elements
 * @since 2.0.0
 */
public final class PartialOrder<T> {

    /** For each element, the elements above it, itself among them. */
    private final FiniteRelation<T, T> above;
    /** For each element, the elements below it, itself among them. */
    private final FiniteRelation<T, T> below;

    private PartialOrder(final FiniteRelation<T, T> relation) {
        this.above = relation;
        this.below = relation.inverse();
    }

    /**
     * The order in which a ≼ b when a is related to b. To get one from a strict order such as "is
     * less than", take its {@link FiniteRelation#reflexiveClosure()} first.
     * @param relation a relation that is reflexive, antisymmetric and transitive
     * @param <T> the type of the elements
     * @return the order
     * @throws IllegalArgumentException when the relation is not a partial order
     */
    public static <T> PartialOrder<T> of(final FiniteRelation<T, T> relation) {
        if (!relation.isOnOneSet() || !relation.isPartialOrder()) {
            throw new IllegalArgumentException("Not a partial order: it must be on one set, reflexive, antisymmetric "
                    + "and transitive");
        }
        return new PartialOrder<>(relation);
    }

    /**
     * {@return the set that is ordered}
     */
    public FiniteSet<T> set() {
        return this.above.source();
    }

    /**
     * {@return the order as a relation: every pair (a, b) with a ≼ b}
     */
    public FiniteRelation<T, T> relation() {
        return this.above;
    }

    /**
     * {@return whether one element is below another or equal to it: a ≼ b}
     * @param a the lower element
     * @param b the upper element; nothing outside the set is below or above anything
     */
    public boolean isAtMost(final T a, final T b) {
        return this.above.relates(a, b);
    }

    /**
     * {@return whether one of two elements is below the other: a ≼ b or b ≼ a}
     * @param a an element
     * @param b another element, or the same one
     */
    public boolean areComparable(final T a, final T b) {
        return this.isAtMost(a, b) || this.isAtMost(b, a);
    }

    /**
     * {@return whether any two elements are comparable, so the order puts them all in one line}
     */
    public boolean isTotal() {
        return this.above.isConnected();
    }

    /**
     * {@return the elements with no other element below them}
     */
    public FiniteSet<T> minimalElements() {
        return this.set().filter(element -> this.below.imageOf(element).cardinality() == 1);
    }

    /**
     * {@return the elements with no other element above them}
     */
    public FiniteSet<T> maximalElements() {
        return this.set().filter(element -> this.above.imageOf(element).cardinality() == 1);
    }

    /**
     * {@return the element below every element, or nothing when there is none}
     */
    public Optional<T> least() {
        return relatedToAll(this.above, this.set());
    }

    /**
     * {@return the element above every element, or nothing when there is none}
     */
    public Optional<T> greatest() {
        return relatedToAll(this.below, this.set());
    }

    /**
     * {@return the elements that every element of a part is below or equal to} For "divides" these are
     * the common multiples in the set.
     * @param part a subset of the set; everything is an upper bound of the empty set
     * @throws IllegalArgumentException when the part has an element outside the set
     */
    public FiniteSet<T> upperBounds(final FiniteSet<T> part) {
        return this.relatedFromAll(this.above, part);
    }

    /**
     * {@return the elements that are below or equal to every element of a part} For "divides" these are
     * the common divisors in the set.
     * @param part a subset of the set; everything is a lower bound of the empty set
     * @throws IllegalArgumentException when the part has an element outside the set
     */
    public FiniteSet<T> lowerBounds(final FiniteSet<T> part) {
        return this.relatedFromAll(this.below, part);
    }

    /**
     * {@return the least of the upper bounds of a part, its supremum, or nothing when there is none} For
     * "divides" this is the least common multiple.
     * @param part a subset of the set
     * @throws IllegalArgumentException when the part has an element outside the set
     */
    public Optional<T> leastUpperBound(final FiniteSet<T> part) {
        return relatedToAll(this.above, this.upperBounds(part));
    }

    /**
     * {@return the greatest of the lower bounds of a part, its infimum, or nothing when there is none}
     * For "divides" this is the greatest common divisor.
     * @param part a subset of the set
     * @throws IllegalArgumentException when the part has an element outside the set
     */
    public Optional<T> greatestLowerBound(final FiniteSet<T> part) {
        return relatedToAll(this.below, this.lowerBounds(part));
    }

    private FiniteSet<T> relatedFromAll(final FiniteRelation<T, T> direction, final FiniteSet<T> part) {
        if (!part.isSubsetOf(this.set())) {
            throw new IllegalArgumentException(part + " is not a subset of " + this.set());
        }
        FiniteSet<T> bounds = this.set();
        for (final T element : part) {
            bounds = bounds.intersection(direction.imageOf(element));
        }
        return bounds;
    }

    /** {@return the element of some bounds that is related to all of them} There is at most one. */
    private static <T> Optional<T> relatedToAll(final FiniteRelation<T, T> direction, final FiniteSet<T> bounds) {
        // What is above an upper bound is an upper bound too, so comparing the numbers is enough
        return bounds.stream()
                .filter(element -> direction.imageOf(element).cardinality() == bounds.cardinality()).findFirst();
    }

    /**
     * The pairs (a, b) in which b covers a: a is below b with no other element between them. These are
     * the lines of the order's Hasse diagram, and all other pairs follow from them.
     * @return the covering relation
     */
    public FiniteRelation<T, T> coveringRelation() {
        final FiniteRelation<T, T> strictlyBelow = this.above.difference(FiniteRelation.identity(this.set()));
        return strictlyBelow.difference(strictlyBelow.andThen(strictlyBelow));
    }

    /**
     * {@return the elements in a line in which each comes after every element below it} When the order
     * says that a task must be done before another one, this is an order to do all tasks in. Among
     * several possible lines, the elements with fewer elements below them come first, and then the
     * order of the set decides.
     */
    public List<T> sorted() {
        // When a is below b, everything below a is below b too, so b has more elements below it
        final List<T> elements = new ArrayList<>(this.set().toSet());
        elements.sort(Comparator.comparingInt(element -> this.below.imageOf(element).cardinality()));
        return List.copyOf(elements);
    }

    /**
     * {@return the order turned upside down: a is below b in it when b is below a in this one}
     */
    public PartialOrder<T> reversed() {
        return new PartialOrder<>(this.below);
    }

    /**
     * Two orders are equal when they order the same set in the same way.
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof PartialOrder<?> order && this.above.equals(order.above);
    }

    @Override
    public int hashCode() {
        return this.above.hashCode();
    }

    /**
     * {@return the pairs (a, b) with a ≼ b in roster notation, such as "{(1, 1), (1, 2), (2, 2)}"}
     */
    @Override
    public String toString() {
        return this.above.toString();
    }
}
