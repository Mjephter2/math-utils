package io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric;

/**
 * Represents the type of trigonometric function
 */
public enum  TrigonometricFunctionType {

    /** cos(x). */
    COSINE("Cosine", "cos"),
    /** sin(x). */
    SINE("Sine", "sin"),
    /** tan(x) = sin(x) / cos(x). */
    TANGENT("Tangent", "tan"),
    /** sec(x) = 1 / cos(x). */
    SECANT("Secant", "sec"),
    /** csc(x) = 1 / sin(x). */
    COSECANT("Cosecant", "csc"),
    /** cot(x) = cos(x) / sin(x). */
    COTANGENT("Cotangent", "cot");

    private final String name;
    private final String shortName;

    TrigonometricFunctionType(final String name, final String shortName) {
        this.name = name;
        this.shortName = shortName;
    }

    /**
     * The type with the given name, ignoring case, such as "Sine".
     * @param name the name of the type
     * @return the type with that name
     * @throws IllegalArgumentException when no type has that name
     */
    public static TrigonometricFunctionType fromString(final String name) {
        for (final TrigonometricFunctionType type : TrigonometricFunctionType.values()) {
            if (type.getName().equalsIgnoreCase(name)) {
                return type;
            }
        }
        throw new IllegalArgumentException("No trigonometric function type with name " + name);
    }

    /**
     * {@return the usual abbreviation of the type's name, such as "sin" for {@link #SINE}}
     * @param type the function type
     */
    public static String toShortName(final TrigonometricFunctionType type) {
        return type.getShortName();
    }

    /**
     * {@return the name}
     */
    public String getName() {
        return this.name;
    }

    /**
     * {@return the short name}
     */
    public String getShortName() {
        return this.shortName;
    }
}
