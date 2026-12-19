package io.github.mjephter2.mathutils.sets;
import io.github.mjephter2.mathutils.core.RealSet;

/**
 * The operations every kind of set in the library shares, so finite sets and sets of real numbers
 * read the same way: {@code a.union(b)}, {@code a.isSubsetOf(b)} and so on.
 *
 * <p>Sets are immutable: every operation returns a new set and leaves both operands unchanged.
 * Operations combine two sets of the same kind, such as two {@link FiniteSet}s or two
 * {@link RealSet}s.
 *
 * @param <T> the type of the elements
 * @param <S> the kind of set, which operations take and return
 */
public interface MathSet<T, S extends MathSet<T, S>> {

    /**
     * {@return whether this set has no elements}
     */
    boolean isEmpty();

    /**
     * {@return whether the element is in this set} Null never is.
     * @param element the element to look for
     */
    boolean contains(T element);

    /**
     * {@return the elements in this set, the other set, or both: A ∪ B}
     * @param other the other set
     */
    S union(S other);

    /**
     * {@return the elements in both this set and the other set: A ∩ B}
     * @param other the other set
     */
    S intersection(S other);

    /**
     * {@return the elements in this set that are not in the other set: A \ B}
     * @param other the other set
     */
    S difference(S other);

    /**
     * {@return the elements in exactly one of this set and the other set: A △ B, which is (A \ B) ∪ (B \ A)}
     * @param other the other set
     */
    S symmetricDifference(S other);

    /**
     * {@return the elements of a universe that are not in this set: U \ A}
     * @param universe the set to take the complement in
     * @throws IllegalArgumentException when this set has an element outside the universe
     */
    S complementIn(S universe);

    /**
     * {@return whether every element of this set is in the other set: A ⊆ B} The empty set is a subset of
     * every set, and every set is a subset of itself.
     * @param other the other set
     */
    boolean isSubsetOf(S other);

    /**
     * {@return whether this set is a subset of the other set and not equal to it: A ⊂ B}
     * @param other the other set
     */
    boolean isProperSubsetOf(S other);

    /**
     * {@return whether every element of the other set is in this set: A ⊇ B}
     * @param other the other set
     */
    boolean isSupersetOf(S other);

    /**
     * {@return whether this set is a superset of the other set and not equal to it: A ⊃ B}
     * @param other the other set
     */
    boolean isProperSupersetOf(S other);

    /**
     * {@return whether this set and the other set have no element in common: A ∩ B = ∅}
     * @param other the other set
     */
    boolean isDisjointFrom(S other);
}
