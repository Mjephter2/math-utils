package io.github.mjephter2.mathutils.internal;

/**
 * Enum for digit superscript characters
 */
public enum SuperscriptEnum {
    /** The superscript digit 0. */
    ZERO("⁰"),
    /** The superscript digit 1. */
    ONE("¹"),
    /** The superscript digit 2. */
    TWO("²"),
    /** The superscript digit 3. */
    THREE("³"),
    /** The superscript digit 4. */
    FOUR("⁴"),
    /** The superscript digit 5. */
    FIVE("⁵"),
    /** The superscript digit 6. */
    SIX("⁶"),
    /** The superscript digit 7. */
    SEVEN("⁷"),
    /** The superscript digit 8. */
    EIGHT("⁸"),
    /** The superscript digit 9. */
    NINE("⁹"),
    /** The superscript dot. */
    DOT("˙");

    private final String superscript;

    SuperscriptEnum(final String superscript) {
        this.superscript = superscript;
    }

    /**
     * {@return the superscript}
     */
    public String getSuperscript() {
        return this.superscript;
    }
}
