package io.github.mjephter2.mathutils.steps;

import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Explains steps in plain English: what the rule of each step did, with the step's values put in,
 * such as "Divide both sides by the coefficient 2."
 *
 * <p>The wording lives in a message file, {@code explanations.properties}, next to this class,
 * with one line per rule id. A name in braces, such as {@code {a}}, is replaced by the step's
 * value of that name. Keeping the wording out of the solvers lets it be improved, or translated,
 * without touching the math.
 */
public final class Explanations {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([^{}]+)}");

    private static final ResourceBundle TEXTS = ResourceBundle.getBundle(
            "io.github.mjephter2.mathutils.steps.explanations", Locale.ROOT);

    private Explanations() {
    }

    /**
     * {@return every rule id that has an explanation}
     */
    public static Set<String> rules() {
        return Set.copyOf(TEXTS.keySet());
    }

    /**
     * {@return the explanation of a step: its rule's wording with the step's values put in}
     * @param step the step to explain
     * @throws IllegalArgumentException when the step is null, its rule has no explanation, or the
     *     wording names a value the step does not have
     */
    public static String of(final Step step) {
        if (step == null) {
            throw new IllegalArgumentException("A step is needed");
        }
        if (!TEXTS.containsKey(step.rule())) {
            throw new IllegalArgumentException("No explanation for the rule " + step.rule());
        }
        final String text = TEXTS.getString(step.rule());
        final Map<String, String> values = step.values();
        final Matcher matcher = PLACEHOLDER.matcher(text);
        final StringBuilder explained = new StringBuilder();
        int copied = 0;
        while (matcher.find()) {
            final String value = values.get(matcher.group(1));
            if (value == null) {
                throw new IllegalArgumentException("The rule " + step.rule() + " needs the value "
                        + matcher.group(1));
            }
            explained.append(text, copied, matcher.start()).append(value);
            copied = matcher.end();
        }
        return explained.append(text, copied, text.length()).toString();
    }
}
