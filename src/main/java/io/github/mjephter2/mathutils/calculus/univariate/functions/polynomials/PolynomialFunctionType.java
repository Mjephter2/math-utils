package io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials;

/**
 * Enum of different types of Polynomial functions
 */
public enum PolynomialFunctionType {

    /** Degree 1 or less. */
    LINEAR("Linear"),
    /** Degree 2. */
    QUADRATIC("Quadratic"),
    /** Degree 3. */
    CUBIC("Cubic"),
    /** Degree 4 or more. */
    HIGHER_DEGREES("Higher Degrees");

    private final String name;

    PolynomialFunctionType(String name) {
        this.name = name;
    }

    /**
     * The type with the given name, ignoring case, such as "Quadratic".
     * @param name the name of the type
     * @return the type with that name
     * @throws IllegalArgumentException when no type has that name
     */
    public static PolynomialFunctionType fromString(final String name) {
        for (final PolynomialFunctionType type: PolynomialFunctionType.values()) {
            if (type.getName().equalsIgnoreCase(name)) {
                return type;
            }
        }
        throw  new IllegalArgumentException("No such PolynomialFunction types found!");
    }

    /**
     * {@return the name}
     */
    public String getName() {
        return this.name;
    }
}
