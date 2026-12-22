package io.github.mjephter2.mathutils.parser;

import java.util.Optional;

/**
 * A constant that can be written by name in an expression.
 */
public enum MathConstant {

    /** π, the ratio of a circle's circumference to its diameter, written pi or π */
    PI("pi", "\u03c0", Math.PI),
    /** e, the base of the natural logarithm, written e */
    E("e", "e", Math.E);

    private final String constantName;
    /** The symbol the constant can also be written with, such as π; the name itself when there is none. */
    private final String symbol;
    private final double value;

    MathConstant(final String constantName, final String symbol, final double value) {
        this.constantName = constantName;
        this.symbol = symbol;
        this.value = value;
    }

    /**
     * {@return the name the constant is written with, such as "pi"}
     */
    public String constantName() {
        return constantName;
    }

    /**
     * {@return the constant's value}
     */
    public double value() {
        return value;
    }

    /**
     * {@return the constant written with the given name, such as {@link #PI} for "pi" or "π"} Names
     * are case sensitive.
     * @param name the name, such as <code>pi</code>
     */
    public static Optional<MathConstant> fromName(final String name) {
        for (final MathConstant constant : values()) {
            if (constant.constantName.equals(name) || constant.symbol.equals(name)) {
                return Optional.of(constant);
            }
        }
        return Optional.empty();
    }
}
