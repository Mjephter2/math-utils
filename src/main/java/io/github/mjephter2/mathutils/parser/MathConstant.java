package io.github.mjephter2.mathutils.parser;

import java.util.Optional;

/**
 * A constant that can be written by name in an expression.
 */
public enum MathConstant {

    /** π, the ratio of a circle's circumference to its diameter, written pi */
    PI("pi", Math.PI),
    /** e, the base of the natural logarithm, written e */
    E("e", Math.E);

    private final String constantName;
    private final double value;

    MathConstant(final String constantName, final double value) {
        this.constantName = constantName;
        this.value = value;
    }

    /**
     * The name the constant is written with, such as "pi".
     */
    public String constantName() {
        return constantName;
    }

    /**
     * The constant's value.
     */
    public double value() {
        return value;
    }

    /**
     * The constant written with the given name, such as {@link #PI} for "pi". Names are case
     * sensitive.
     */
    public static Optional<MathConstant> fromName(final String name) {
        for (final MathConstant constant : values()) {
            if (constant.constantName.equals(name)) {
                return Optional.of(constant);
            }
        }
        return Optional.empty();
    }
}
