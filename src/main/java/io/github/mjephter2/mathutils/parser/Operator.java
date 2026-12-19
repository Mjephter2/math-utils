package io.github.mjephter2.mathutils.parser;

/**
 * An operator between two expressions, such as the + in x + 1.
 */
public enum Operator {

    /** a + b */
    ADD("+"),
    /** a - b */
    SUBTRACT("-"),
    /** a * b */
    MULTIPLY("*"),
    /** a / b */
    DIVIDE("/"),
    /** a ^ b, a raised to the power b */
    POWER("^");

    private final String symbol;

    Operator(final String symbol) {
        this.symbol = symbol;
    }

    /**
     * {@return the operator as it is written, such as "+"}
     */
    public String symbol() {
        return symbol;
    }
}
