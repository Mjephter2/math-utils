package io.github.mjephter2.mathutils.core;

import java.util.Objects;

/**
 * A variable of a function, known by its name. Two variables with the same name are equal, and
 * variables sort by name.
 */
public final class Variable implements Comparable<Variable> {
    private final String name;

    /**
     * A variable with the given name.
     * @param varName the name, such as x or y_1
     * @throws NullPointerException when the name is null
     */
    public Variable(final String varName) {
        Objects.requireNonNull(varName, "varName");
        this.name = varName;
    }

    /** {@return the variable x} */
    public static Variable defaultVariable() {
        return new Variable("x");
    }

    /**
     * Compares variables by name.
     * @param o the other variable
     * @return a negative number, 0 or a positive number as this name sorts before, the same as or
     * after the other
     */
    @Override
    public int compareTo(Variable o) {
        return this.name.compareTo(o.name);
    }

    @Override
    public boolean equals(final Object o) {
        return o instanceof Variable other && this.name.equals(other.name);
    }

    @Override
    public int hashCode() {
        return this.name.hashCode();
    }

    /**
     * {@return the name}
     */
    public String getName() {
        return this.name;
    }
}
