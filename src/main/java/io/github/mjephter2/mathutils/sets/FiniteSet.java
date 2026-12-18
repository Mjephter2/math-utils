package io.github.mjephter2.mathutils.sets;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * An immutable finite set, such as {1, 2, 3} or {"a", "b"}.
 *
 * <p>A set holds each element once and never holds null. Two sets are equal when they hold the
 * same elements, in any order. Iterating over a set, and its text, follow the order in which its
 * elements were first given; operations on two sets list this set's elements first.
 *
 * <p>Elements are compared with their {@code equals} and {@code hashCode}, so they should be
 * immutable: an element changed after it was added can no longer be found.
 *
 * @param <T> the type of the elements
 */
public final class FiniteSet<T> implements Iterable<T> {

    private static final FiniteSet<?> EMPTY = new FiniteSet<>(new LinkedHashSet<>());

    private final Set<T> elements;

    private FiniteSet(final LinkedHashSet<T> elements) {
        this.elements = Collections.unmodifiableSet(elements);
    }

    /**
     * The set with no elements, ∅.
     * @param <T> the type of the elements
     */
    @SuppressWarnings("unchecked")
    public static <T> FiniteSet<T> empty() {
        return (FiniteSet<T>) EMPTY;
    }

    /**
     * The set of the given elements.
     * @param elements - the elements, in any order; repeats are ignored
     * @param <T> the type of the elements
     * @return the set, or the empty set for no elements
     * @throws IllegalArgumentException when an element is null
     */
    @SafeVarargs
    public static <T> FiniteSet<T> of(final T... elements) {
        return of(Arrays.asList(elements));
    }

    /**
     * The set of the elements of a collection.
     * @param elements - the elements, in any order; repeats are ignored
     * @param <T> the type of the elements
     * @return the set, or the empty set for an empty collection
     * @throws IllegalArgumentException when an element is null
     */
    public static <T> FiniteSet<T> of(final Collection<? extends T> elements) {
        if (elements.stream().anyMatch(element -> element == null)) {
            throw new IllegalArgumentException("A FiniteSet cannot hold null");
        }
        return build(new LinkedHashSet<>(elements));
    }

    private static <T> FiniteSet<T> build(final LinkedHashSet<T> elements) {
        if (elements.isEmpty()) {
            return empty();
        }
        return new FiniteSet<>(elements);
    }

    /**
     * The number of elements, |A|.
     */
    public int cardinality() {
        return this.elements.size();
    }

    /**
     * Whether this set has no elements.
     */
    public boolean isEmpty() {
        return this.elements.isEmpty();
    }

    /**
     * Whether the element is in this set. Null never is.
     */
    public boolean contains(final Object element) {
        return element != null && this.elements.contains(element);
    }

    /**
     * The elements in this set, the other set, or both: A ∪ B.
     */
    public FiniteSet<T> union(final FiniteSet<? extends T> other) {
        final LinkedHashSet<T> result = new LinkedHashSet<>(this.elements);
        result.addAll(other.elements);
        return build(result);
    }

    /**
     * The elements in both this set and the other set: A ∩ B.
     */
    public FiniteSet<T> intersection(final FiniteSet<?> other) {
        final LinkedHashSet<T> result = new LinkedHashSet<>(this.elements);
        result.retainAll(other.elements);
        return build(result);
    }

    /**
     * The elements in this set that are not in the other set: A \ B.
     */
    public FiniteSet<T> difference(final FiniteSet<?> other) {
        final LinkedHashSet<T> result = new LinkedHashSet<>(this.elements);
        result.removeAll(other.elements);
        return build(result);
    }

    /**
     * The elements in exactly one of this set and the other set: A △ B, which is (A \ B) ∪ (B \ A).
     */
    public FiniteSet<T> symmetricDifference(final FiniteSet<? extends T> other) {
        final LinkedHashSet<T> result = new LinkedHashSet<>(this.elements);
        result.removeAll(other.elements);
        for (final T element : other.elements) {
            if (!this.elements.contains(element)) {
                result.add(element);
            }
        }
        return build(result);
    }

    /**
     * The elements of a universe that are not in this set: Aᶜ, which is U \ A. Its elements
     * follow the universe's order.
     * @param universe - the set of every element under consideration; it must contain this set
     * @return the complement of this set relative to the universe
     * @throws IllegalArgumentException when this set has an element outside the universe
     */
    public FiniteSet<T> complementIn(final FiniteSet<? extends T> universe) {
        if (!this.isSubsetOf(universe)) {
            throw new IllegalArgumentException(this + " is not a subset of the universe " + universe);
        }
        final LinkedHashSet<T> result = new LinkedHashSet<>(universe.elements);
        result.removeAll(this.elements);
        return build(result);
    }

    /**
     * The elements of this set that satisfy a condition, as in set-builder notation:
     * {x ∈ A | condition(x)}. They keep this set's order.
     * @param condition - the test each element must pass
     * @return the elements that pass, or the empty set when none does
     */
    public FiniteSet<T> filter(final Predicate<? super T> condition) {
        final LinkedHashSet<T> result = new LinkedHashSet<>();
        for (final T element : this.elements) {
            if (condition.test(element)) {
                result.add(element);
            }
        }
        return build(result);
    }

    /**
     * Whether every element of this set is in the other set: A ⊆ B. The empty set is a subset of
     * every set, and every set is a subset of itself.
     */
    public boolean isSubsetOf(final FiniteSet<?> other) {
        return other.elements.containsAll(this.elements);
    }

    /**
     * Whether this set is a subset of the other set and not equal to it: A ⊂ B.
     */
    public boolean isProperSubsetOf(final FiniteSet<?> other) {
        return this.cardinality() < other.cardinality() && this.isSubsetOf(other);
    }

    /**
     * Whether every element of the other set is in this set: A ⊇ B.
     */
    public boolean isSupersetOf(final FiniteSet<?> other) {
        return other.isSubsetOf(this);
    }

    /**
     * Whether this set is a superset of the other set and not equal to it: A ⊃ B.
     */
    public boolean isProperSupersetOf(final FiniteSet<?> other) {
        return other.isProperSubsetOf(this);
    }

    /**
     * Whether this set and the other set have no element in common: A ∩ B = ∅.
     */
    public boolean isDisjointFrom(final FiniteSet<?> other) {
        return Collections.disjoint(this.elements, other.elements);
    }

    /**
     * The elements as a {@link Set} that cannot be changed, in the order they were first given.
     */
    public Set<T> toSet() {
        return this.elements;
    }

    /**
     * The elements as a stream, in the order they were first given.
     */
    public Stream<T> stream() {
        return this.elements.stream();
    }

    /**
     * The elements in the order they were first given. The iterator cannot remove elements.
     */
    @Override
    public Iterator<T> iterator() {
        return this.elements.iterator();
    }

    /**
     * Two sets are equal when they hold the same elements, in any order.
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof FiniteSet<?> set && this.elements.equals(set.elements);
    }

    @Override
    public int hashCode() {
        return this.elements.hashCode();
    }

    /**
     * The set in roster notation, such as "{1, 2, 3}", or "∅" when it is empty.
     */
    @Override
    public String toString() {
        if (this.elements.isEmpty()) {
            return "∅";
        }
        return this.elements.stream().map(String::valueOf).collect(Collectors.joining(", ", "{", "}"));
    }
}
