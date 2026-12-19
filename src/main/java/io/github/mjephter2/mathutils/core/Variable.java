package io.github.mjephter2.mathutils.core;

import java.util.Objects;

public final class Variable implements Comparable<Variable> {
    private final String name;

    public Variable(final String varName) {
        Objects.requireNonNull(varName, "varName");
        this.name = varName;
    }

    public static Variable defaultVariable() {
        return new Variable("x");
    }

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

    public String getName() {
        return this.name;
    }
}
