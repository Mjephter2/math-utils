package io.github.mjephter2.mathutils.sets;

import io.github.mjephter2.mathutils.internal.SetLatex;
import io.github.mjephter2.mathutils.internal.StringUtils;
import io.github.mjephter2.mathutils.steps.Solution;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;

/**
 * An immutable relation R from a finite set A to a finite set B: a set of ordered pairs (a, b)
 * with a in A and b in B. The pair (a, b) is in the relation when a is related to b, written a R b.
 *
 * <p>A is the {@link #source()} and B the {@link #target()}. The {@link #domain()} holds the elements
 * of A that are related to something, and the {@link #range()} the elements of B that something is
 * related to, so either can be smaller.
 *
 * <p>A relation is a set of pairs, so it has the operations of every {@link MathSet}. They combine
 * two relations between the same sets. Two relations are equal when they have the same source,
 * the same target and the same pairs. The pairs follow the order of the source's elements.
 *
 * @param <A> the type of the elements of the source
 * @param <B> the type of the elements of the target
 * @since 2.0.0
 */
public final class FiniteRelation<A, B> implements MathSet<OrderedPair<A, B>, FiniteRelation<A, B>> {

    /** How many elements one word of a {@link BitSet} covers. */
    private static final int BITS_PER_WORD = 64;

    private final FiniteSet<A> source;
    private final FiniteSet<B> target;

    /** For each element of the domain, in the order of the source, the elements it is related to. */
    private final Map<A, FiniteSet<B>> images;

    private final long cardinality;

    /**
     * Makes the relation that relates each element of the source to the elements {@code imageOf} gives
     * for it, all of which must be in the target.
     */
    FiniteRelation(final FiniteSet<A> source, final FiniteSet<B> target,
                   final Function<A, FiniteSet<B>> imageOf) {
        this.source = source;
        this.target = target;
        this.images = new LinkedHashMap<>();
        long count = 0;
        for (final A element : source) {
            final FiniteSet<B> image = imageOf.apply(element);
            if (!image.isEmpty()) {
                this.images.put(element, image);
                count += image.cardinality();
            }
        }
        this.cardinality = count;
    }

    /**
     * The relation with the given pairs.
     * @param source the set A the first values come from
     * @param target the set B the second values come from
     * @param pairs the pairs (a, b), in any order; repeats are ignored
     * @param <A> the type of the elements of the source
     * @param <B> the type of the elements of the target
     * @return the relation, which is empty for no pairs
     * @throws IllegalArgumentException when a pair is null, its first value is not in the source or
     *     its second value is not in the target
     */
    @SafeVarargs
    public static <A, B> FiniteRelation<A, B> of(final FiniteSet<A> source, final FiniteSet<B> target,
                                                 final OrderedPair<A, B>... pairs) {
        return ofPairs(source, target, Arrays.asList(pairs));
    }

    /**
     * The relation with the pairs of a set, such as a subset of A × B.
     * @param source the set A the first values come from
     * @param target the set B the second values come from
     * @param pairs the pairs (a, b)
     * @param <A> the type of the elements of the source
     * @param <B> the type of the elements of the target
     * @return the relation, which is empty for no pairs
     * @throws IllegalArgumentException when a pair's first value is not in the source or its second
     *     value is not in the target
     */
    public static <A, B> FiniteRelation<A, B> of(final FiniteSet<A> source, final FiniteSet<B> target,
                                                 final FiniteSet<OrderedPair<A, B>> pairs) {
        return ofPairs(source, target, pairs);
    }

    private static <A, B> FiniteRelation<A, B> ofPairs(final FiniteSet<A> source, final FiniteSet<B> target,
                                                       final Iterable<OrderedPair<A, B>> pairs) {
        final Map<A, List<B>> related = new HashMap<>();
        for (final OrderedPair<A, B> pair : pairs) {
            if (pair == null) {
                throw new IllegalArgumentException("A relation cannot hold null");
            }
            if (!source.contains(pair.first())) {
                throw new IllegalArgumentException(pair.first() + " in the pair " + pair + " is not in " + source);
            }
            if (!target.contains(pair.second())) {
                throw new IllegalArgumentException(pair.second() + " in the pair " + pair + " is not in " + target);
            }
            related.computeIfAbsent(pair.first(), first -> new ArrayList<>()).add(pair.second());
        }
        return new FiniteRelation<>(source, target, a -> FiniteSet.of(related.getOrDefault(a, List.of())));
    }

    /**
     * The relation of the pairs that satisfy a condition: {(a, b) ∈ A × B | condition(a, b)}. For
     * example, {@code FiniteRelation.where(a, b, (x, y) -> x < y)} is "is less than" from A to B.
     * @param source the set A
     * @param target the set B
     * @param condition whether a is related to b; it is tested once for every pair in A × B
     * @param <A> the type of the elements of the source
     * @param <B> the type of the elements of the target
     * @return the relation, which is empty when no pair passes
     */
    public static <A, B> FiniteRelation<A, B> where(final FiniteSet<A> source, final FiniteSet<B> target,
                                                    final BiPredicate<? super A, ? super B> condition) {
        return new FiniteRelation<>(source, target, a -> target.filter(b -> condition.test(a, b)));
    }

    /**
     * The relation on one set of the pairs that satisfy a condition: {(a, b) ∈ A × A | condition(a, b)}.
     * For example, {@code FiniteRelation.on(set, (a, b) -> b % a == 0)} is "divides".
     * @param set the set A, both the source and the target
     * @param condition whether a is related to b; it is tested once for every pair in A × A
     * @param <T> the type of the elements
     * @return the relation, which is empty when no pair passes
     */
    public static <T> FiniteRelation<T, T> on(final FiniteSet<T> set,
                                              final BiPredicate<? super T, ? super T> condition) {
        return where(set, set, condition);
    }

    /**
     * {@return the relation on a set that relates every element to itself and to nothing else}
     * @param set the set
     * @param <T> the type of the elements
     */
    public static <T> FiniteRelation<T, T> identity(final FiniteSet<T> set) {
        return new FiniteRelation<>(set, set, FiniteSet::of);
    }

    /**
     * {@return the set A the relation goes from}
     */
    public FiniteSet<A> source() {
        return this.source;
    }

    /**
     * {@return the set B the relation goes to}
     */
    public FiniteSet<B> target() {
        return this.target;
    }

    /**
     * {@return the pairs of the relation, a subset of A × B}
     * @throws IllegalStateException when there are more than Integer.MAX_VALUE pairs
     */
    public FiniteSet<OrderedPair<A, B>> pairs() {
        return FiniteSet.of(this.pairList());
    }

    /** {@return the pairs in the order of the source, without checking for repeats} */
    List<OrderedPair<A, B>> pairList() {
        final List<OrderedPair<A, B>> pairs = new ArrayList<>();
        this.images.forEach((a, image) -> image.forEach(b -> pairs.add(new OrderedPair<>(a, b))));
        return pairs;
    }

    /**
     * {@return the number of pairs, |R|}
     */
    public long cardinality() {
        return this.cardinality;
    }

    /**
     * {@return whether the relation has no pairs}
     */
    @Override
    public boolean isEmpty() {
        return this.images.isEmpty();
    }

    /**
     * {@return whether a is related to b: a R b} Nothing outside the source and the target is.
     * @param a the first element
     * @param b the second element
     */
    public boolean relates(final A a, final B b) {
        return this.imageOf(a).contains(b);
    }

    /**
     * {@return whether the pair is in the relation} Null never is.
     */
    @Override
    public boolean contains(final OrderedPair<A, B> pair) {
        return pair != null && this.relates(pair.first(), pair.second());
    }

    /**
     * {@return the elements of the source that are related to at least one element}
     */
    public FiniteSet<A> domain() {
        return FiniteSet.of(this.images.keySet());
    }

    /**
     * {@return the elements of the target that at least one element is related to, in the order of
     * the target}
     */
    public FiniteSet<B> range() {
        return this.image(this.source);
    }

    /**
     * {@return the elements a is related to: {b ∈ B | a R b}}
     * @param a the element; the result is empty when it is not in the source
     */
    public FiniteSet<B> imageOf(final A a) {
        return this.images.getOrDefault(a, FiniteSet.empty());
    }

    /**
     * {@return the elements that at least one element of a set is related to: R(S), in the order of
     * the target}
     * @param elements the set S; elements outside the source are related to nothing
     */
    public FiniteSet<B> image(final FiniteSet<A> elements) {
        final Set<B> reached = new LinkedHashSet<>();
        for (final A element : elements) {
            reached.addAll(this.imageOf(element).toSet());
        }
        return this.target.filter(reached::contains);
    }

    /**
     * {@return the elements that are related to at least one element of a set: R⁻¹(S), in the order
     * of the source}
     * @param elements the set S; nothing is related to elements outside the target
     */
    public FiniteSet<A> preimage(final FiniteSet<B> elements) {
        return this.source.filter(a -> !this.imageOf(a).isDisjointFrom(elements));
    }

    /**
     * {@return the relation with every pair turned around: R⁻¹ = {(b, a) | a R b}, from B to A}
     */
    public FiniteRelation<B, A> inverse() {
        final Map<B, List<A>> related = new HashMap<>();
        this.images.forEach((a, image) ->
                image.forEach(b -> related.computeIfAbsent(b, element -> new ArrayList<>()).add(a)));
        return new FiniteRelation<>(this.target, this.source, b -> FiniteSet.of(related.getOrDefault(b, List.of())));
    }

    /**
     * The relation that follows this relation and then another one, their composition S ∘ R: a is
     * related to c when there is an element b with a R b and b S c. When R is "is a child of", R
     * followed by R is "is a grandchild of".
     * @param next the relation S to follow second; it must start at this relation's target
     * @param <C> the type of the elements of the second relation's target
     * @return the composition, from this relation's source to the second relation's target
     * @throws IllegalArgumentException when the second relation's source is not this relation's
     *     target
     */
    public <C> FiniteRelation<A, C> andThen(final FiniteRelation<B, C> next) {
        if (!this.target.equals(next.source)) {
            throw new IllegalArgumentException("The second relation must start at the set " + this.target
                    + ", not at " + next.source);
        }
        // Sets of bits are faster when the second relation has many pairs, and then take no more
        // memory than those pairs do.
        final long bits = (long) next.images.size() * next.target.cardinality();
        return next.cardinality >= bits / BITS_PER_WORD ? this.composeWithBits(next) : this.composeWithSets(next);
    }

    private <C> FiniteRelation<A, C> composeWithSets(final FiniteRelation<B, C> next) {
        return new FiniteRelation<>(this.source, next.target, a -> {
            final Set<C> reached = new LinkedHashSet<>();
            this.imageOf(a).forEach(b -> reached.addAll(next.imageOf(b).toSet()));
            return FiniteSet.of(reached);
        });
    }

    private <C> FiniteRelation<A, C> composeWithBits(final FiniteRelation<B, C> next) {
        final List<C> elements = new ArrayList<>(next.target.toSet());
        final Map<C, Integer> positions = new HashMap<>();
        elements.forEach(element -> positions.put(element, positions.size()));
        final Map<B, BitSet> rows = new HashMap<>();
        next.images.forEach((b, image) -> {
            final BitSet row = new BitSet(elements.size());
            image.forEach(c -> row.set(positions.get(c)));
            rows.put(b, row);
        });
        final BitSet none = new BitSet();
        return new FiniteRelation<>(this.source, next.target, a -> {
            final BitSet reached = new BitSet(elements.size());
            this.imageOf(a).forEach(b -> reached.or(rows.getOrDefault(b, none)));
            final List<C> image = new ArrayList<>(reached.cardinality());
            for (int i = reached.nextSetBit(0); i >= 0; i = reached.nextSetBit(i + 1)) {
                image.add(elements.get(i));
            }
            return FiniteSet.of(image);
        });
    }

    /**
     * {@return the relation between part of the source and the target: the pairs whose first value is
     * in the part}
     * @param part the new source, a subset of this relation's source
     * @throws IllegalArgumentException when the part has an element outside the source
     */
    public FiniteRelation<A, B> restrictTo(final FiniteSet<A> part) {
        if (!part.isSubsetOf(this.source)) {
            throw new IllegalArgumentException(part + " is not a subset of the source " + this.source);
        }
        return new FiniteRelation<>(part, this.target, this::imageOf);
    }

    /**
     * {@return the relation of every pair in A × B that is not in this one: a is related to b exactly
     * when it was not before}
     */
    public FiniteRelation<A, B> complement() {
        return new FiniteRelation<>(this.source, this.target, a -> this.target.difference(this.imageOf(a)));
    }

    /**
     * {@return the pairs in this relation, the other one, or both: R ∪ S}
     * @throws IllegalArgumentException when the relations are not between the same sets
     */
    @Override
    public FiniteRelation<A, B> union(final FiniteRelation<A, B> other) {
        this.requireSameSets(other);
        return new FiniteRelation<>(this.source, this.target, a -> this.imageOf(a).union(other.imageOf(a)));
    }

    /**
     * {@return the pairs in both relations: R ∩ S}
     * @throws IllegalArgumentException when the relations are not between the same sets
     */
    @Override
    public FiniteRelation<A, B> intersection(final FiniteRelation<A, B> other) {
        this.requireSameSets(other);
        return new FiniteRelation<>(this.source, this.target, a -> this.imageOf(a).intersection(other.imageOf(a)));
    }

    /**
     * {@return the pairs in this relation that are not in the other one: R \ S}
     * @throws IllegalArgumentException when the relations are not between the same sets
     */
    @Override
    public FiniteRelation<A, B> difference(final FiniteRelation<A, B> other) {
        this.requireSameSets(other);
        return new FiniteRelation<>(this.source, this.target, a -> this.imageOf(a).difference(other.imageOf(a)));
    }

    /**
     * {@return the pairs in exactly one of the two relations: R △ S}
     * @throws IllegalArgumentException when the relations are not between the same sets
     */
    @Override
    public FiniteRelation<A, B> symmetricDifference(final FiniteRelation<A, B> other) {
        this.requireSameSets(other);
        return new FiniteRelation<>(this.source, this.target,
                a -> this.imageOf(a).symmetricDifference(other.imageOf(a)));
    }

    /**
     * {@return the pairs of a larger relation that are not in this one} For every pair of A × B that
     * is not in this one, use {@link #complement()}.
     * @throws IllegalArgumentException when the relations are not between the same sets, or this one
     *     has a pair that the larger one does not have
     */
    @Override
    public FiniteRelation<A, B> complementIn(final FiniteRelation<A, B> universe) {
        if (!this.isSubsetOf(universe)) {
            throw new IllegalArgumentException(this + " is not a subset of the relation " + universe);
        }
        return universe.difference(this);
    }

    /**
     * {@return whether every pair of this relation is in the other one: R ⊆ S}
     * @throws IllegalArgumentException when the relations are not between the same sets
     */
    @Override
    public boolean isSubsetOf(final FiniteRelation<A, B> other) {
        this.requireSameSets(other);
        return this.images.entrySet().stream()
                .allMatch(entry -> entry.getValue().isSubsetOf(other.imageOf(entry.getKey())));
    }

    /**
     * {@return whether this relation is a subset of the other one and not equal to it: R ⊂ S}
     * @throws IllegalArgumentException when the relations are not between the same sets
     */
    @Override
    public boolean isProperSubsetOf(final FiniteRelation<A, B> other) {
        return this.isSubsetOf(other) && this.cardinality < other.cardinality;
    }

    /**
     * {@return whether every pair of the other relation is in this one: R ⊇ S}
     * @throws IllegalArgumentException when the relations are not between the same sets
     */
    @Override
    public boolean isSupersetOf(final FiniteRelation<A, B> other) {
        return other.isSubsetOf(this);
    }

    /**
     * {@return whether this relation is a superset of the other one and not equal to it: R ⊃ S}
     * @throws IllegalArgumentException when the relations are not between the same sets
     */
    @Override
    public boolean isProperSupersetOf(final FiniteRelation<A, B> other) {
        return other.isProperSubsetOf(this);
    }

    /**
     * {@return whether the two relations have no pair in common: R ∩ S = ∅}
     * @throws IllegalArgumentException when the relations are not between the same sets
     */
    @Override
    public boolean isDisjointFrom(final FiniteRelation<A, B> other) {
        this.requireSameSets(other);
        return this.images.entrySet().stream()
                .allMatch(entry -> entry.getValue().isDisjointFrom(other.imageOf(entry.getKey())));
    }

    /**
     * {@return whether every element of the source is related to at least one element, so the domain
     * is the whole source}
     */
    public boolean isTotal() {
        return this.images.size() == this.source.cardinality();
    }

    /**
     * {@return whether no element is related to more than one element} A partial function gives each
     * element of its domain one value, and may leave out elements of the source.
     */
    public boolean isPartialFunction() {
        return this.cardinality == this.images.size();
    }

    /**
     * {@return whether every element of the source is related to exactly one element: a function
     * f: A → B}
     */
    public boolean isFunction() {
        return this.isTotal() && this.isPartialFunction();
    }

    /**
     * {@return whether no two elements are related to the same element} A function with this property
     * is one-to-one: different elements have different values.
     */
    public boolean isInjective() {
        return this.cardinality == this.range().cardinality();
    }

    /**
     * {@return whether at least one element is related to each element of the target, so the range is
     * the whole target} A function with this property is onto.
     */
    public boolean isSurjective() {
        return this.range().cardinality() == this.target.cardinality();
    }

    /**
     * {@return whether the relation is a function that is one-to-one and onto} It pairs up the
     * elements of A and B with none left over, and its inverse is a function too.
     */
    public boolean isBijection() {
        return this.isFunction() && this.isInjective() && this.isSurjective();
    }

    /**
     * {@return the one element that a is related to: f(a) for a function f}
     * @param a an element of the domain
     * @throws IllegalArgumentException when a is related to no element or to more than one
     */
    public B valueAt(final A a) {
        final FiniteSet<B> image = this.imageOf(a);
        if (image.cardinality() != 1) {
            throw new IllegalArgumentException(a + " is related to " + image.cardinality()
                    + " elements, so it has no single value");
        }
        return image.iterator().next();
    }

    /**
     * {@return whether the source and the target are the same set, so this is a relation on one set}
     * Only such a relation can be reflexive, symmetric, transitive and so on.
     */
    public boolean isOnOneSet() {
        return this.source.equals(this.target);
    }

    /**
     * {@return whether every element is related to itself: a R a for all a}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public boolean isReflexive() {
        return this.elementsRelatedToThemselves() == this.source.cardinality();
    }

    /**
     * {@return whether no element is related to itself}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public boolean isIrreflexive() {
        return this.elementsRelatedToThemselves() == 0;
    }

    private long elementsRelatedToThemselves() {
        this.requireOneSet();
        return this.images.entrySet().stream().filter(entry -> entry.getValue().contains(entry.getKey())).count();
    }

    /**
     * {@return whether the relation goes both ways: a R b always means b R a}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public boolean isSymmetric() {
        return this.pairsGoingBothWays() == this.cardinality;
    }

    /**
     * {@return whether the relation never goes both ways between two different elements: a R b and
     * b R a only when a = b}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public boolean isAntisymmetric() {
        return this.pairsGoingBothWays() == this.elementsRelatedToThemselves();
    }

    /**
     * {@return whether the relation never goes both ways: a R b always means that b is not related to
     * a} No element is related to itself then.
     * @throws IllegalStateException when the source and the target are different sets
     */
    public boolean isAsymmetric() {
        return this.pairsGoingBothWays() == 0;
    }

    /** {@return the number of pairs (a, b) for which (b, a) is a pair too, with every a R a among them} */
    private long pairsGoingBothWays() {
        this.requireOneSet();
        long count = 0;
        for (final Map.Entry<A, FiniteSet<B>> entry : this.images.entrySet()) {
            for (final B b : entry.getValue()) {
                // The sets are the same, so b is in the source as well
                if (this.images.getOrDefault(b, FiniteSet.empty()).contains(entry.getKey())) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * {@return whether the relation carries on: a R b and b R c always mean a R c}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public boolean isTransitive() {
        this.requireOneSet();
        return this.andThen(this.asRelationFromTarget()).isSubsetOf(this);
    }

    /** {@return this relation on one set, typed as one that can follow itself} */
    @SuppressWarnings("unchecked")
    private FiniteRelation<B, B> asRelationFromTarget() {
        return (FiniteRelation<B, B>) this;
    }

    /**
     * {@return whether any two different elements are related, in at least one direction}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public boolean isConnected() {
        // Among n different elements there are n(n - 1) pairs (a, b), and one that goes both ways counts for two
        final long withItself = this.elementsRelatedToThemselves();
        final long bothWays = this.pairsGoingBothWays() - withItself;
        final long oneWay = this.cardinality - withItself - bothWays;
        final long elements = this.source.cardinality();
        return 2 * oneWay + bothWays == elements * (elements - 1);
    }

    /**
     * {@return whether the relation is reflexive, symmetric and transitive} Such a relation, like
     * "has the same remainder as", splits the set into classes of elements related to each other.
     * @throws IllegalStateException when the source and the target are different sets
     */
    public boolean isEquivalence() {
        return this.isReflexive() && this.isSymmetric() && this.isTransitive();
    }

    /**
     * {@return whether the relation is reflexive, antisymmetric and transitive, like ≤ or "divides"}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public boolean isPartialOrder() {
        return this.isReflexive() && this.isAntisymmetric() && this.isTransitive();
    }

    /**
     * {@return whether the relation is irreflexive and transitive, like "is less than"}
     * It is then asymmetric as well.
     * @throws IllegalStateException when the source and the target are different sets
     */
    public boolean isStrictPartialOrder() {
        return this.isIrreflexive() && this.isTransitive();
    }

    /**
     * {@return whether the relation is a partial order that relates any two elements, so it puts them
     * all in one line, like ≤}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public boolean isTotalOrder() {
        return this.isConnected() && this.isPartialOrder();
    }

    /**
     * {@return the smallest reflexive relation that holds this one: every element is related to itself
     * as well}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public FiniteRelation<A, B> reflexiveClosure() {
        this.requireOneSet();
        return this.union(this.withSameTypes(identity(this.source)));
    }

    /**
     * {@return the smallest symmetric relation that holds this one: every pair is there turned around
     * as well, R ∪ R⁻¹}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public FiniteRelation<A, B> symmetricClosure() {
        this.requireOneSet();
        return this.union(this.withSameTypes(this.inverse()));
    }

    /**
     * {@return the smallest transitive relation that holds this one: a is related to every element
     * that can be reached from it by following one or more pairs} When R is "is a child of", its
     * transitive closure is "is a descendant of".
     * @throws IllegalStateException when the source and the target are different sets
     */
    public FiniteRelation<A, B> transitiveClosure() {
        this.requireOneSet();
        final Map<B, FiniteSet<B>> reached = Reachability.of(this.asRelationFromTarget());
        return new FiniteRelation<>(this.source, this.target, reached::get);
    }

    /**
     * {@return the smallest equivalence that holds this one: a is related to every element that can be
     * reached from it by following pairs in either direction, and to itself}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public FiniteRelation<A, B> equivalenceClosure() {
        return this.reflexiveClosure().symmetricClosure().transitiveClosure();
    }

    /**
     * {@return whether the relation is reflexive, with the reason as a step}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public Solution<Boolean> isReflexiveWithSteps() {
        return RelationSteps.reflexive(this.asRelationFromTarget());
    }

    /**
     * {@return whether the relation is irreflexive, with the reason as a step}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public Solution<Boolean> isIrreflexiveWithSteps() {
        return RelationSteps.irreflexive(this.asRelationFromTarget());
    }

    /**
     * {@return whether the relation is symmetric, with the reason as a step}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public Solution<Boolean> isSymmetricWithSteps() {
        return RelationSteps.symmetric(this.asRelationFromTarget());
    }

    /**
     * {@return whether the relation is antisymmetric, with the reason as a step}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public Solution<Boolean> isAntisymmetricWithSteps() {
        return RelationSteps.antisymmetric(this.asRelationFromTarget());
    }

    /**
     * {@return whether the relation is transitive, with the reason as a step}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public Solution<Boolean> isTransitiveWithSteps() {
        return RelationSteps.transitive(this.asRelationFromTarget());
    }

    /**
     * {@return whether the relation is connected, with the reason as a step}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public Solution<Boolean> isConnectedWithSteps() {
        return RelationSteps.connected(this.asRelationFromTarget());
    }

    /**
     * {@return whether the relation is an equivalence, with a step for each property up to the
     * first that fails}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public Solution<Boolean> isEquivalenceWithSteps() {
        return RelationSteps.all(List.of(this::isReflexiveWithSteps, this::isSymmetricWithSteps,
                this::isTransitiveWithSteps));
    }

    /**
     * {@return whether the relation is a partial order, with a step for each property up to the
     * first that fails}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public Solution<Boolean> isPartialOrderWithSteps() {
        return RelationSteps.all(List.of(this::isReflexiveWithSteps, this::isAntisymmetricWithSteps,
                this::isTransitiveWithSteps));
    }

    /**
     * {@return whether the relation is a strict partial order, with a step for each property up
     * to the first that fails}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public Solution<Boolean> isStrictPartialOrderWithSteps() {
        return RelationSteps.all(List.of(this::isIrreflexiveWithSteps, this::isTransitiveWithSteps));
    }

    /**
     * {@return whether the relation is a total order, with a step for each property up to the
     * first that fails}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public Solution<Boolean> isTotalOrderWithSteps() {
        return RelationSteps.all(List.of(this::isPartialOrderWithSteps, this::isConnectedWithSteps));
    }

    /**
     * {@return whether the relation is a function, with a step for each half: at least one value,
     * and at most one}
     */
    public Solution<Boolean> isFunctionWithSteps() {
        return RelationSteps.all(List.of(() -> RelationSteps.total(this), () -> RelationSteps.partialFunction(this)));
    }

    /**
     * {@return whether no two elements are related to the same one, with the reason as a step}
     */
    public Solution<Boolean> isInjectiveWithSteps() {
        return RelationSteps.injective(this);
    }

    /**
     * {@return whether something is related to each element of the target, with the reason as a
     * step}
     */
    public Solution<Boolean> isSurjectiveWithSteps() {
        return RelationSteps.surjective(this);
    }

    /**
     * {@return whether the relation is a bijection, with a step for each property up to the first
     * that fails}
     */
    public Solution<Boolean> isBijectionWithSteps() {
        return RelationSteps.all(List.of(this::isFunctionWithSteps, this::isInjectiveWithSteps,
                this::isSurjectiveWithSteps));
    }

    /**
     * {@return the relation that follows this one and then another (see {@link #andThen}), with a step
     * for each element of the domain, up to 20 of them}
     * @param next the relation S to follow second; it must start at this relation's target
     * @param <C> the type of the elements of the second relation's target
     * @throws IllegalArgumentException when the second relation's source is not this relation's
     *     target
     */
    public <C> Solution<FiniteRelation<A, C>> andThenWithSteps(final FiniteRelation<B, C> next) {
        return RelationSteps.composition(this, next);
    }

    /**
     * {@return the transitive closure (see {@link #transitiveClosure()}), with a step for each round of
     * adding the pairs that are missing}
     * @throws IllegalStateException when the source and the target are different sets
     */
    public Solution<FiniteRelation<A, B>> transitiveClosureWithSteps() {
        this.requireOneSet();
        final Solution<FiniteRelation<B, B>> closure = RelationSteps.transitiveClosure(this.asRelationFromTarget());
        return new Solution<>(this.withSameTypes(closure.result()), closure.steps());
    }

    /**
     * {@return a relation on this relation's one set, typed as this relation is} The elements of the
     * source and the target are the same then, whatever their types are called.
     */
    @SuppressWarnings("unchecked")
    private FiniteRelation<A, B> withSameTypes(final FiniteRelation<?, ?> relation) {
        return (FiniteRelation<A, B>) relation;
    }

    private void requireOneSet() {
        if (!this.isOnOneSet()) {
            throw new IllegalStateException("This needs a relation on one set, and this one goes from "
                    + this.source + " to " + this.target);
        }
    }

    private void requireSameSets(final FiniteRelation<A, B> other) {
        if (!this.source.equals(other.source) || !this.target.equals(other.target)) {
            throw new IllegalArgumentException("The relations are between different sets: from " + this.source + " to "
                    + this.target + ", and from " + other.source + " to " + other.target);
        }
    }

    /**
     * Two relations are equal when they have the same source, the same target and the same pairs.
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof FiniteRelation<?, ?> relation && this.source.equals(relation.source)
                && this.target.equals(relation.target) && this.images.equals(relation.images);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * this.source.hashCode() + this.target.hashCode()) + this.images.hashCode();
    }

    /**
     * {@return the relation as LaTeX, such as \{(1, 2), (2, 3)\}, or \varnothing when it has no pairs}
     */
    public String toLatex() {
        return SetLatex.braces(SetLatex.list(this.pairList()));
    }

    /**
     * {@return the pairs in roster notation, such as "{(1, 2), (2, 3)}", or "∅" when there are none}
     */
    @Override
    public String toString() {
        if (this.isEmpty()) {
            return "∅";
        }
        return this.pairList().stream().map(OrderedPair::toString).collect(StringUtils.joining(", ", "{", "}"));
    }
}
