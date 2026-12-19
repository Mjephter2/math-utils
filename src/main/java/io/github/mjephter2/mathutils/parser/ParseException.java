package io.github.mjephter2.mathutils.parser;

import java.util.Objects;

/**
 * Thrown when text is not a valid expression. It says what is wrong and the index in the text
 * where the problem is, counting from 0.
 */
public final class ParseException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    private final String input;
    private final int index;

    /**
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
     * The text that was read.
     */
    public String getInput() {
        return input;
    }

    /**
     * Where in the text the problem is, counting from 0; the text's length when the text ended
     * too soon.
     */
    public int getIndex() {
        return index;
    }
}
