package io.github.mjephter2.mathutils.calculus.univariate.functions;

/**
 * Represents the type of mathematical function
 */
public enum FunctionType {

    /** A function with the same value everywhere. */
    CONSTANT("Constant"),
    /** A polynomial, such as x² + 1. */
    POLYNOMIAL("Polynomial"),
    /** A trigonometric function, such as sin(x). */
    TRIGONOMETRIC("Trigonometric"),
    /** An inverse trigonometric function, such as arctan(x). */
    INVERSE_TRIGONOMETRIC("Inverse Trigonometric"),
    /** An exponential function, such as 2^x. */
    EXPONENTIAL("Exponential"),
    /** A logarithm, such as ln(x). */
    LOGARITHMIC("Logarithmic"),
    /** A quotient of two functions. */
    RATIONAL("Rational"),
    /** A root, such as √x. */
    RADICAL("Radical"),
    /** An absolute value, such as |x|. */
    ABSOLUTE_VALUE("Absolute Value"),
    /**
     * A step function, such as the floor of x: values rounded to whole numbers.
     * @since 2.0.0
     */
    STEP("Step"),
    /** A function defined by different functions on different ranges. */
    PIECEWISE("Piecewise"),
    /** Any other function, such as a sum, product or composition. */
    OTHER("Other");

    private final String name;

    FunctionType(final String name) {
        this.name = name;
    }

    /**
     * The type with the given name, ignoring case, such as "Polynomial".
     * @param name the name of the type
     * @return the type with that name
     * @throws IllegalArgumentException when no type has that name
     */
    public static FunctionType fromString(final String name) {
        for (final FunctionType type : FunctionType.values()) {
            if (type.getName().equalsIgnoreCase(name)) {
                return type;
            }
        }
        return FunctionType.OTHER;
    }

    /**
     * {@return the name}
     */
    public String getName() {
        return this.name;
    }
}
