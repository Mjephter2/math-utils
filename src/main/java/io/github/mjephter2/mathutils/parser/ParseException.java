package io.github.mjephter2.mathutils.parser;

import java.util.Objects;

/**
 * Thrown when text is not a valid expression. It says what is wrong and the index in the text
 * where the problem is, counting from 0.
 */
public final class ParseException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    /** The text that was read. */
    private final String input;
    /** Where in the text the problem is, from 0 to the text's length. */
    private final int index;

    /**
     * A problem at the given place in the text. The message names the problem, the place and the
     * text, such as {@code Expected ')' at index 4 in "(x+1"}.
     * @param problem - what is wrong, such as "Expected ')'"
     * @param input - the text that was read
     * @param index - where in the text the problem is, from 0 to the text's length
     * @throws NullPointerException when the problem or the input is null
     * @throws IndexOutOfBoundsException when the index is outside 0 to the text's length
     */
    public ParseException(final String problem, final String input, final int index) {
        super(message(problem, input, index));
        this.input = input;
        this.index = index;
    }

    private static String message(final String problem, final String input, final int index) {
        Objects.requireNonNull(problem, "problem");
        Objects.requireNonNull(input, "input");
        Objects.checkIndex(index, input.length() + 1);
        return problem + " at index " + index + " in \"" + input + "\"";
    }

    /**
     * {@return the text that was read}
     */
    public String getInput() {
        return input;
    }

    /**
     * {@return where in the text the problem is, counting from 0; the text's length when the text ended
     * too soon}
     */
    public int getIndex() {
        return index;
    }
}
