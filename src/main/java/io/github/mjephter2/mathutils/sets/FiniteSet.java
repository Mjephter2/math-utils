package io.github.mjephter2.mathutils.sets;

import io.github.mjephter2.mathutils.internal.SetLatex;
import io.github.mjephter2.mathutils.internal.StringUtils;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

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
public final class FiniteSet<T> implements MathSet<T, FiniteSet<T>>, Iterable<T> {

    private static final FiniteSet<?> EMPTY = new FiniteSet<>(new LinkedHashSet<>());

    /**
     * The most elements a set can have for {@link #powerSet()}: 2³⁰ subsets is the most a set can
     * count, as its cardinality is an int. {@link #subsets()} has no limit.
     */
    public static final int MAX_POWER_SET_SOURCE_SIZE = 30;

    private final Set<T> elements;

    /**
     * The hash code, worked out once since the set cannot change.
     */
    private final int hash;

    private FiniteSet(final LinkedHashSet<T> elements) {
        this.elements = Collections.unmodifiableSet(elements);
        int sum = 0;
        for (final T element : elements) {
            sum += mix(element.hashCode());
        }
        this.hash = sum;
    }

    /**
     * Spreads the bits of a hash code (the final step of MurmurHash3). Summing the elements' own
     * hash codes would give many sets the same total, such as every subset of a few small
     * integers, and a set of such sets would then compare most of its elements with each other.
     */
    private static int mix(final int hashCode) {
        // The offset keeps an element whose hash code is 0 from mixing to 0 and adding nothing.
        int h = hashCode + 0x9e3779b9;
        h ^= h >>> 16;
        h *= 0x85ebca6b;
        h ^= h >>> 13;
        h *= 0xc2b2ae35;
        h ^= h >>> 16;
        return h;
    }

    /**
     * {@return the set with no elements, ∅}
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
     * {@return the number of elements, |A|}
     */
    public int cardinality() {
        return this.elements.size();
    }

    /**
     * {@return whether this set has no elements}
     */
    @Override
    public boolean isEmpty() {
        return this.elements.isEmpty();
    }

    /**
     * {@return whether the element is in this set} Null never is. Any object may be asked about; one of
     * another type is not in the set.
     */
    @Override
    public boolean contains(final Object element) {
        return element != null && this.elements.contains(element);
    }

    /**
     * {@return the elements in this set, the other set, or both: A ∪ B}
     */
    @Override
    public FiniteSet<T> union(final FiniteSet<T> other) {
        final LinkedHashSet<T> result = new LinkedHashSet<>(this.elements);
        result.addAll(other.elements);
        return build(result);
    }

    /**
     * {@return the elements in both this set and the other set: A ∩ B}
     */
    @Override
    public FiniteSet<T> intersection(final FiniteSet<T> other) {
        final LinkedHashSet<T> result = new LinkedHashSet<>(this.elements);
        result.retainAll(other.elements);
        return build(result);
    }

    /**
     * {@return the elements in this set that are not in the other set: A \ B}
     */
    @Override
    public FiniteSet<T> difference(final FiniteSet<T> other) {
        final LinkedHashSet<T> result = new LinkedHashSet<>(this.elements);
        result.removeAll(other.elements);
        return build(result);
    }

    /**
     * {@return the elements in exactly one of this set and the other set: A △ B, which is (A \ B) ∪ (B \ A)}
     */
    @Override
    public FiniteSet<T> symmetricDifference(final FiniteSet<T> other) {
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
    @Override
    public FiniteSet<T> complementIn(final FiniteSet<T> universe) {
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
     * The subsets of this set with exactly the given number of elements, the k-combinations of
     * the set. There are n choose k of them. They come in lexicographic order of this set's
     * elements: the subsets of size 2 of {a, b, c} are {a, b}, {a, c}, {b, c}.
     * @param size - the number of elements in each subset, k
     * @return the subsets, or the empty set when the size is larger than this set
     * @throws IllegalArgumentException when the size is negative
     * @throws IllegalStateException when there are more than Integer.MAX_VALUE such subsets;
     *     {@link #subsets(int)} gives them one at a time instead
     */
    public FiniteSet<FiniteSet<T>> subsetsOfSize(final int size) {
        requireSubsetSize(size);
        if (binomialExceedsIntRange(this.cardinality(), size)) {
            throw new IllegalStateException("A set of " + this.cardinality() + " elements has more than "
                    + Integer.MAX_VALUE + " subsets of size " + size + "; use subsets(int) to go through them one at a time");
        }
        return collect(this.subsets(size));
    }

    /**
     * The subsets of this set with exactly the given number of elements, made one at a time as
     * the stream is read, in the order of {@link #subsetsOfSize}. There is no limit on the size
     * of this set: only the subsets read are ever built.
     * @param size - the number of elements in each subset, k
     * @return the subsets; none when the size is larger than this set
     * @throws IllegalArgumentException when the size is negative
     */
    public Stream<FiniteSet<T>> subsets(final int size) {
        requireSubsetSize(size);
        return streamOf(new SubsetIterator<>(new ArrayList<>(this.elements), size, size));
    }

    /**
     * Every subset of this set, made one at a time as the stream is read, in the order of
     * {@link #powerSet()}: by size, then as in {@link #subsetsOfSize}. There is no limit on the
     * size of this set: only the subsets read are ever built, so
     * {@code set.subsets().filter(...).findFirst()} works on a set of any size.
     * @return the 2ⁿ subsets, from ∅ to this set
     */
    public Stream<FiniteSet<T>> subsets() {
        return streamOf(new SubsetIterator<>(new ArrayList<>(this.elements), 0, this.cardinality()));
    }

    /**
     * {@return the number of subsets of this set, |𝒫(A)| = 2ⁿ, exact for a set of any size}
     */
    public BigInteger powerSetSize() {
        return BigInteger.ONE.shiftLeft(this.cardinality());
    }

    /**
     * The set of every subset of this set, 𝒫(A), from ∅ up to the set itself. A set of n elements
     * has 2ⁿ subsets. They come in order of size, and in each size as in {@link #subsetsOfSize}:
     * 𝒫({a, b}) is {∅, {a}, {b}, {a, b}}.
     *
     * <p>Every subset is built and held in memory, which suits sets of up to about 20 elements.
     * For larger sets, {@link #subsets()} gives the subsets one at a time and
     * {@link #powerSetSize()} counts them.
     * @return the power set
     * @throws IllegalStateException when this set has more than {@value #MAX_POWER_SET_SOURCE_SIZE}
     *     elements, as the power set would have more than Integer.MAX_VALUE elements
     */
    public FiniteSet<FiniteSet<T>> powerSet() {
        if (this.cardinality() > MAX_POWER_SET_SOURCE_SIZE) {
            throw new IllegalStateException("The power set of a set of " + this.cardinality()
                    + " elements has more than " + Integer.MAX_VALUE + " elements; use subsets() to go through them one at a time");
        }
        return collect(this.subsets());
    }

    private static void requireSubsetSize(final int size) {
        if (size < 0) {
            throw new IllegalArgumentException("A subset cannot have a negative size: " + size);
        }
    }

    /**
     * {@return whether n choose k is more than Integer.MAX_VALUE} The running value C(n − k + i, i) stays at
     * most Integer.MAX_VALUE before each step, so its product with a number up to n fits in a long.
     */
    private static boolean binomialExceedsIntRange(final int n, final int k) {
        if (k > n) {
            return false;
        }
        final int steps = Math.min(k, n - k);
        long count = 1;
        for (int i = 1; i <= steps; i++) {
            count = count * (n - steps + i) / i;
            if (count > Integer.MAX_VALUE) {
                return true;
            }
        }
        return false;
    }

    private static <T> FiniteSet<FiniteSet<T>> collect(final Stream<FiniteSet<T>> subsets) {
        final LinkedHashSet<FiniteSet<T>> result = new LinkedHashSet<>();
        subsets.forEachOrdered(result::add);
        return build(result);
    }

    private static <T> Stream<FiniteSet<T>> streamOf(final Iterator<FiniteSet<T>> iterator) {
        return StreamSupport.stream(Spliterators.spliteratorUnknownSize(iterator,
                Spliterator.ORDERED | Spliterator.DISTINCT | Spliterator.NONNULL | Spliterator.IMMUTABLE), false);
    }

    /**
     * Goes through the subsets of a list of distinct elements with sizes from a first to a last
     * size, size by size. Each subset is a set of increasing indices into the list, and the next
     * one moves the rightmost index that can still move one step on and puts the ones after it
     * right behind it.
     */
    private static final class SubsetIterator<T> implements Iterator<FiniteSet<T>> {

        private final List<T> source;
        private final int lastSize;
        /**
         * The indices of the next subset to give, or null when there are no more.
         */
        private int[] indices;

        SubsetIterator(final List<T> source, final int firstSize, final int lastSize) {
            this.source = source;
            this.lastSize = Math.min(lastSize, source.size());
            this.indices = firstSize <= this.lastSize ? firstIndices(firstSize) : null;
        }

        private static int[] firstIndices(final int size) {
            final int[] first = new int[size];
            for (int i = 0; i < size; i++) {
                first[i] = i;
            }
            return first;
        }

        @Override
        public boolean hasNext() {
            return this.indices != null;
        }

        /**
         * Only called by the stream after {@link #hasNext()} returned true.
         */
        @Override
        public FiniteSet<T> next() {
            final LinkedHashSet<T> subset = new LinkedHashSet<>();
            for (final int index : this.indices) {
                subset.add(this.source.get(index));
            }
            this.advance();
            return build(subset);
        }

        private void advance() {
            final int size = this.indices.length;
            int position = size - 1;
            while (position >= 0 && this.indices[position] == this.source.size() - size + position) {
                position--;
            }
            if (position >= 0) {
                this.indices[position]++;
                for (int i = position + 1; i < size; i++) {
                    this.indices[i] = this.indices[i - 1] + 1;
                }
            } else if (size < this.lastSize) {
                this.indices = firstIndices(size + 1);
            } else {
                this.indices = null;
            }
        }
    }

    /**
     * The Cartesian product A × B: every ordered pair (a, b) with a in this set and b in the
     * other. Its size is |A| · |B|. The pairs come in lexicographic order, with this set's
     * element changing slowest: {1, 2} × {x, y} is {(1, x), (1, y), (2, x), (2, y)}.
     * @param other - the set of second values, B
     * @param <U> the type of the second values
     * @return the product, or the empty set when either set is empty
     * @throws IllegalStateException when the product would have more than Integer.MAX_VALUE pairs
     */
    public <U> FiniteSet<OrderedPair<T, U>> cartesianProduct(final FiniteSet<U> other) {
        checkProductSize(List.of(this, other));
        final LinkedHashSet<OrderedPair<T, U>> result = new LinkedHashSet<>();
        for (final T first : this.elements) {
            for (final U second : other.elements) {
                result.add(new OrderedPair<>(first, second));
            }
        }
        return build(result);
    }

    /**
     * The Cartesian power Aⁿ = A × A × … × A: every tuple of n elements of this set, repeats
     * allowed. A⁰ is {()}, the set holding only the empty tuple.
     * @param n - the number of factors
     * @return the tuples, in lexicographic order as in {@link #cartesianProduct(List)}
     * @throws IllegalArgumentException when n is negative
     * @throws IllegalStateException when the result would have more than Integer.MAX_VALUE tuples
     */
    public FiniteSet<Tuple<T>> cartesianPower(final int n) {
        if (n < 0) {
            throw new IllegalArgumentException("A Cartesian power cannot have a negative exponent: " + n);
        }
        return cartesianProduct(Collections.nCopies(n, this));
    }

    /**
     * The Cartesian product A₁ × A₂ × … × Aₙ: every tuple (x₁, x₂, …, xₙ) with each xᵢ in Aᵢ.
     * Its size is the product of the sets' sizes. The tuples come in lexicographic order, with
     * the first set's element changing slowest. The product of no sets is {()}, the set holding
     * only the empty tuple.
     * @param sets - the sets A₁ to Aₙ, in order
     * @param <T> the type of the tuples' values
     * @return the product, or the empty set when any set is empty
     * @throws IllegalStateException when the product would have more than Integer.MAX_VALUE tuples
     */
    public static <T> FiniteSet<Tuple<T>> cartesianProduct(final List<? extends FiniteSet<? extends T>> sets) {
        checkProductSize(sets);
        List<List<T>> partials = List.of(List.of());
        for (final FiniteSet<? extends T> set : sets) {
            final List<List<T>> extended = new ArrayList<>();
            for (final List<T> partial : partials) {
                for (final T element : set.elements) {
                    final List<T> next = new ArrayList<>(partial);
                    next.add(element);
                    extended.add(next);
                }
            }
            partials = extended;
        }
        final LinkedHashSet<Tuple<T>> result = new LinkedHashSet<>();
        for (final List<T> values : partials) {
            result.add(Tuple.of(values));
        }
        return build(result);
    }

    /**
     * Checks that the product of the sets' sizes is an int.
     */
    private static void checkProductSize(final List<? extends FiniteSet<?>> sets) {
        int size = 1;
        for (final FiniteSet<?> set : sets) {
            try {
                size = Math.multiplyExact(size, set.cardinality());
            } catch (final ArithmeticException overflow) {
                throw new IllegalStateException("The Cartesian product is too large: it has more than "
                        + Integer.MAX_VALUE + " elements", overflow);
            }
        }
    }

    /**
     * {@return whether every element of this set is in the other set: A ⊆ B} The empty set is a subset of
     * every set, and every set is a subset of itself.
     */
    @Override
    public boolean isSubsetOf(final FiniteSet<T> other) {
        return other.elements.containsAll(this.elements);
    }

    /**
     * {@return whether this set is a subset of the other set and not equal to it: A ⊂ B}
     */
    @Override
    public boolean isProperSubsetOf(final FiniteSet<T> other) {
        return this.cardinality() < other.cardinality() && this.isSubsetOf(other);
    }

    /**
     * {@return whether every element of the other set is in this set: A ⊇ B}
     */
    @Override
    public boolean isSupersetOf(final FiniteSet<T> other) {
        return other.isSubsetOf(this);
    }

    /**
     * {@return whether this set is a superset of the other set and not equal to it: A ⊃ B}
     */
    @Override
    public boolean isProperSupersetOf(final FiniteSet<T> other) {
        return other.isProperSubsetOf(this);
    }

    /**
     * {@return whether this set and the other set have no element in common: A ∩ B = ∅}
     */
    @Override
    public boolean isDisjointFrom(final FiniteSet<T> other) {
        return Collections.disjoint(this.elements, other.elements);
    }

    /**
     * {@return the elements as a {@link Set} that cannot be changed, in the order they were first given}
     */
    public Set<T> toSet() {
        return this.elements;
    }

    /**
     * {@return the elements as a stream, in the order they were first given}
     */
    public Stream<T> stream() {
        return this.elements.stream();
    }

    /**
     * {@return the elements in the order they were first given} The iterator cannot remove elements.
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

    /**
     * Equal sets have equal hash codes, whatever the order of their elements.
     */
    @Override
    public int hashCode() {
        return this.hash;
    }

    /**
     * {@return the set as LaTeX, such as \{1, 2, 3\}, or \varnothing when it is empty}
     */
    public String toLatex() {
        return SetLatex.braces(SetLatex.list(this.elements));
    }

    /**
     * {@return the set in roster notation, such as "{1, 2, 3}", or "∅" when it is empty}
     */
    @Override
    public String toString() {
        if (this.elements.isEmpty()) {
            return "∅";
        }
        return this.elements.stream().map(String::valueOf).collect(StringUtils.joining(", ", "{", "}"));
    }
}
