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
     * Whether this set has no elements.
     */
    boolean isEmpty();

    /**
     * Whether the element is in this set. Null never is.
     */
    boolean contains(T element);

    /**
     * The elements in this set, the other set, or both: A ∪ B.
     */
    S union(S other);

    /**
     * The elements in both this set and the other set: A ∩ B.
     */
    S intersection(S other);

    /**
     * The elements in this set that are not in the other set: A \ B.
     */
    S difference(S other);

    /**
     * The elements in exactly one of this set and the other set: A △ B, which is (A \ B) ∪ (B \ A).
     */
    S symmetricDifference(S other);

    /**
     * The elements of a universe that are not in this set: U \ A.
     * @throws IllegalArgumentException when this set has an element outside the universe
     */
    S complementIn(S universe);

    /**
     * Whether every element of this set is in the other set: A ⊆ B. The empty set is a subset of
     * every set, and every set is a subset of itself.
     */
    boolean isSubsetOf(S other);

    /**
     * Whether this set is a subset of the other set and not equal to it: A ⊂ B.
     */
    boolean isProperSubsetOf(S other);

    /**
     * Whether every element of the other set is in this set: A ⊇ B.
     */
    boolean isSupersetOf(S other);

    /**
     * Whether this set is a superset of the other set and not equal to it: A ⊃ B.
     */
    boolean isProperSupersetOf(S other);

    /**
     * Whether this set and the other set have no element in common: A ∩ B = ∅.
     */
    boolean isDisjointFrom(S other);
}
