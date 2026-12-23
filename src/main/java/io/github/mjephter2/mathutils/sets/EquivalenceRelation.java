package io.github.mjephter2.mathutils.sets;

import io.github.mjephter2.mathutils.steps.Solution;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * An immutable equivalence on a finite set, such as "has the same remainder as": a relation that is
 * reflexive, symmetric and transitive.
 *
 * <p>An equivalence splits its set into classes. Every element is in exactly one class, and two
 * elements are equivalent when they are in the same class. The classes form a partition of the
 * set, and every partition gives an equivalence in turn, so either can be used to make one.
 *
 * @param <T> the type of the elements
 * @since 2.0.0
 */
public final class EquivalenceRelation<T> {

    private final FiniteSet<T> set;
    private final Map<T, FiniteSet<T>> classes;

    private EquivalenceRelation(final FiniteSet<T> set, final Map<T, FiniteSet<T>> classes) {
        this.set = set;
        this.classes = classes;
    }

    /**
     * The equivalence with the pairs of a relation. To get one from any relation on one set, take
     * its {@link FiniteRelation#equivalenceClosure()} first.
     * @param relation a relation that is reflexive, symmetric and transitive
     * @param <T> the type of the elements
     * @return the equivalence
     * @throws IllegalArgumentException when the relation is not an equivalence
     */
    public static <T> EquivalenceRelation<T> of(final FiniteRelation<T, T> relation) {
        if (!relation.isOnOneSet() || !relation.isEquivalence()) {
            throw new IllegalArgumentException("Not an equivalence: it must be on one set, reflexive, symmetric and "
                    + "transitive");
        }
        final Map<T, FiniteSet<T>> classes = new HashMap<>();
        relation.source().forEach(element -> classes.put(element, relation.imageOf(element)));
        return new EquivalenceRelation<>(relation.source(), classes);
    }

    /**
     * The equivalence of having something in common: two elements are equivalent when a function
     * gives the same value for both. For example, {@code EquivalenceRelation.by(set, x -> x % 3)}
     * puts numbers with the same remainder in one class.
     * @param set the set
     * @param property the function; its values are compared with {@code equals}
     * @param <T> the type of the elements
     * @return the equivalence
     */
    public static <T> EquivalenceRelation<T> by(final FiniteSet<T> set, final Function<? super T, ?> property) {
        final Map<Object, List<T>> members = new LinkedHashMap<>();
        for (final T element : set) {
            members.computeIfAbsent(property.apply(element), value -> new ArrayList<>()).add(element);
        }
        final Map<T, FiniteSet<T>> classes = new HashMap<>();
        for (final List<T> member : members.values()) {
            final FiniteSet<T> elements = FiniteSet.of(member);
            member.forEach(element -> classes.put(element, elements));
        }
        return new EquivalenceRelation<>(set, classes);
    }

    /**
     * The equivalence whose classes are the parts of a partition.
     * @param parts the sets the partition consists of: none is empty, and no two share an element
     * @param <T> the type of the elements
     * @return the equivalence on all elements of the parts
     * @throws IllegalArgumentException when a part is empty or two parts share an element
     */
    public static <T> EquivalenceRelation<T> ofPartition(final FiniteSet<FiniteSet<T>> parts) {
        final Map<T, FiniteSet<T>> classes = new LinkedHashMap<>();
        for (final FiniteSet<T> part : parts) {
            if (part.isEmpty()) {
                throw new IllegalArgumentException("A partition has no empty part");
            }
            for (final T element : part) {
                final FiniteSet<T> earlier = classes.put(element, part);
                if (earlier != null) {
                    throw new IllegalArgumentException("Not a partition: " + element + " is in both " + earlier
                            + " and " + part);
                }
            }
        }
        return new EquivalenceRelation<>(FiniteSet.of(classes.keySet()), classes);
    }

    /**
     * {@return the set the equivalence is on}
     */
    public FiniteSet<T> set() {
        return this.set;
    }

    /**
     * {@return the classes, which form a partition of the set: the quotient set A/~} They come in the
     * order of their first elements.
     */
    public FiniteSet<FiniteSet<T>> classes() {
        return FiniteSet.of(this.set.stream().map(this.classes::get).toList());
    }

    /**
     * {@return the classes (see {@link #classes()}), with a step for each one, up to 20 of them}
     */
    public Solution<FiniteSet<FiniteSet<T>>> classesWithSteps() {
        return RelationSteps.classes(this);
    }

    /**
     * {@return the class of an element, [a]: the elements equivalent to it, itself among them}
     * @param element an element of the set
     * @throws IllegalArgumentException when the element is not in the set
     */
    public FiniteSet<T> classOf(final T element) {
        final FiniteSet<T> members = this.classes.get(element);
        if (members == null) {
            throw new IllegalArgumentException(element + " is not in the set");
        }
        return members;
    }

    /**
     * {@return whether two elements are equivalent: a ~ b}
     * @param a an element of the set
     * @param b another element, or the same one; one outside the set is equivalent to none
     * @throws IllegalArgumentException when the first element is not in the set
     */
    public boolean areEquivalent(final T a, final T b) {
        return this.classOf(a).contains(b);
    }

    /**
     * {@return the equivalence as a relation: every pair of equivalent elements}
     */
    public FiniteRelation<T, T> relation() {
        return new FiniteRelation<>(this.set, this.set, this.classes::get);
    }

    /**
     * Two equivalences are equal when they have the same classes.
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof EquivalenceRelation<?> equivalence && this.classes.equals(equivalence.classes);
    }

    @Override
    public int hashCode() {
        return this.classes.hashCode();
    }

    /**
     * {@return the classes in roster notation, such as "{{1, 3}, {2, 4}}"}
     */
    @Override
    public String toString() {
        return this.classes().toString();
    }
}
