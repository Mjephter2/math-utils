package io.github.mjephter2.mathutils.sets;

import io.github.mjephter2.mathutils.internal.SetLatex;

/**
 * An ordered pair (a, b): two values where order matters, so (1, 2) and (2, 1) differ.
 * Pairs are the elements of a Cartesian product A × B.
 *
 * @param first the first value, a; never null
 * @param second the second value, b; never null
 * @param <A> the type of the first value
 * @param <B> the type of the second value
 */
public record OrderedPair<A, B>(A first, B second) {

    /**
     * Checks that both values are given.
     * @param first the first value, a; never null
     * @param second the second value, b; never null
     * @throws IllegalArgumentException when either value is null
     */
    public OrderedPair {
        if (first == null || second == null) {
            throw new IllegalArgumentException("An ordered pair cannot hold null");
        }
    }

    /**
     * {@return the pair as LaTeX, such as (1, 2)}
     */
    public String toLatex() {
        return "(" + SetLatex.of(this.first) + ", " + SetLatex.of(this.second) + ")";
    }

    /**
     * {@return the pair as text, such as "(1, 2)"}
     */
    @Override
    public String toString() {
        return "(" + this.first + ", " + this.second + ")";
    }
}
