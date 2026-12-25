package io.github.mjephter2.mathutils.parser;

import java.util.Optional;

/**
 * A function that can be written by name in an expression, such as sin in sin(x). Each takes
 * one argument in parentheses.
 */
public enum MathFunction {

    /** Sine, sin(x) */
    SIN("sin"),
    /** Cosine, cos(x) */
    COS("cos"),
    /** Tangent, tan(x) */
    TAN("tan"),
    /** Secant, sec(x) = 1 / cos(x) */
    SEC("sec"),
    /** Cosecant, csc(x) = 1 / sin(x) */
    CSC("csc"),
    /** Cotangent, cot(x) = 1 / tan(x) */
    COT("cot"),
    /** Inverse tangent, arctan(x) */
    ARCTAN("arctan"),
    /** The exponential function, exp(x) = eˣ */
    EXP("exp"),
    /** The natural logarithm, ln(x), of base e */
    LN("ln"),
    /** The logarithm of base 10, log(x) */
    LOG("log"),
    /** The square root, sqrt(x) */
    SQRT("sqrt"),
    /** The absolute value, abs(x) = |x| */
    ABS("abs"),
    /**
     * The floor, floor(x) = ⌊x⌋: x rounded down to a whole number
     * @since 2.0.0
     */
    FLOOR("floor"),
    /**
     * The ceiling, ceil(x) = ⌈x⌉: x rounded up to a whole number
     * @since 2.0.0
     */
    CEIL("ceil");

    private final String functionName;

    MathFunction(final String functionName) {
        this.functionName = functionName;
    }

    /**
     * {@return the name the function is written with, such as "sin"}
     */
    public String functionName() {
        return functionName;
    }

    /**
     * {@return the function written with the given name, such as {@link #SIN} for "sin"} Names are case
     * sensitive.
     * @param name the name, such as <code>sin</code>
     */
    public static Optional<MathFunction> fromName(final String name) {
        for (final MathFunction function : values()) {
            if (function.functionName.equals(name)) {
                return Optional.of(function);
            }
        }
        return Optional.empty();
    }
}
