package io.github.mjephter2.mathutils.sets;

import io.github.mjephter2.mathutils.internal.SetLatex;
import io.github.mjephter2.mathutils.internal.StringUtils;

import java.util.Arrays;
import java.util.List;

/**
 * An immutable tuple (x₁, x₂, …, xₙ): values where order matters and repeats count, so (1, 2)
 * and (2, 1) differ and (1, 1) has two values. Tuples are the elements of a Cartesian product
 * A₁ × A₂ × … × Aₙ. The empty tuple () has no values.
 *
 * @param <T> the type of the values
 */
public final class Tuple<T> {

    private final List<T> values;

    private Tuple(final List<T> values) {
        this.values = values;
    }

    /**
     * {@return the tuple of the given values, in order}
     * @param <T> the type of the entries
     * @param values the entries, in order
     * @throws IllegalArgumentException when a value is null
     */
    @SafeVarargs
    public static <T> Tuple<T> of(final T... values) {
        return of(Arrays.asList(values));
    }

    /**
     * {@return the tuple of the values of a list, in order}
     * @param <T> the type of the entries
     * @param values the entries, in order
     * @throws IllegalArgumentException when a value is null
     */
    public static <T> Tuple<T> of(final List<? extends T> values) {
        if (values.stream().anyMatch(value -> value == null)) {
            throw new IllegalArgumentException("A tuple cannot hold null");
        }
        return new Tuple<>(List.copyOf(values));
    }

    /**
     * {@return the number of values, n}
     */
    public int size() {
        return this.values.size();
    }

    /**
     * {@return the value at a position, counting from 0}
     * @param index the index, counted from 0
     * @throws IndexOutOfBoundsException when the position is negative or not below the size
     */
    public T get(final int index) {
        return this.values.get(index);
    }

    /**
     * {@return the values as a list that cannot be changed}
     */
    public List<T> toList() {
        return this.values;
    }

    /**
     * Two tuples are equal when they hold equal values in the same order.
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof Tuple<?> tuple && this.values.equals(tuple.values);
    }

    @Override
    public int hashCode() {
        return this.values.hashCode();
    }

    /**
     * {@return the tuple as LaTeX, such as (1, 2, 3)}
     */
    public String toLatex() {
        return "(" + SetLatex.list(this.values) + ")";
    }

    /**
     * {@return the tuple as text, such as "(1, 2, 3)", or "()" when it is empty}
     */
    @Override
    public String toString() {
        return this.values.stream().map(String::valueOf).collect(StringUtils.joining(", ", "(", ")"));
    }
}
