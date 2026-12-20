package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.sets.FiniteSet;
import io.github.mjephter2.mathutils.sets.OrderedPair;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads and works out expressions with finite sets written as text, such as
 * {@code "A = {1, 2, 3}; B = {3, 4}; A ∪ B"}.
 *
 * <p>The text is a list of statements, split by new lines or semicolons. Each statement but the
 * last can name a set, as in {@code A = {1, 2, 3}}; the last is the expression to work out. A set
 * named {@code U} is the universal set, which complements are taken in.</p>
 *
 * <p>Elements are numbers (whole numbers, decimals and fractions, read exactly, so 0.5 and 1/2 are
 * the same element), words such as {@code apple}, ordered pairs such as {@code (1, a)} and sets
 * such as <code>{1, 2}</code> or ∅. The operations, from the one that binds loosest:</p>
 * <ul>
 *   <li>union {@code ∪} (or {@code union}, {@code cup}), difference {@code ∖} (or {@code \},
 *       {@code -}, {@code minus}) and symmetric difference {@code Δ} (or {@code △}, {@code xor}),
 *       taken left to right;</li>
 *   <li>intersection {@code ∩} (or {@code intersect}, {@code cap}, {@code &});</li>
 *   <li>Cartesian product {@code ×} (or {@code *}, {@code times}), whose elements are ordered
 *       pairs;</li>
 *   <li>complement in U, written after the set: {@code A'}, {@code Aᶜ} or {@code A^c};</li>
 *   <li>power set {@code P(A)} or {@code 𝒫(A)}, and brackets.</li>
 * </ul>
 * <p>Results keep their elements in order: numbers from smallest, then words in alphabetical
 * order, then ordered pairs, then sets from smallest. A result may hold at most
 * {@value #MAX_ELEMENTS} elements.</p>
 */
public final class SetExpressions {

    /** The most elements a set in an expression, given or worked out, may have. */
    public static final int MAX_ELEMENTS = 10_000;

    private static final Pattern DEFINITION = Pattern.compile("\\s*([A-Za-z][A-Za-z0-9_]*)\\s*=(?!=)");
    private static final Set<String> WORDS = Set.of("union", "cup", "minus", "xor", "intersect", "cap", "times");

    /** Orders elements: numbers, then words, then ordered pairs, then sets. */
    private static final Comparator<Object> ORDER = SetExpressions::compare;

    private SetExpressions() {
    }

    /**
     * {@return the set the text's last statement stands for}
     * @param text the statements; never null
     * @throws ParseException when the text cannot be read, names a set it does not define, takes a
     *     complement without a universal set U, or would make a set of more than
     *     {@value #MAX_ELEMENTS} elements
     */
    public static FiniteSet<Object> evaluate(final String text) {
        return evaluateWithSteps(text).result();
    }

    /**
     * {@return the set the text's last statement stands for, with one step for each operation, in
     * the order it is worked out}
     *
     * <p>Each step's LaTeX shows the operation and its result, such as
     * <code>A \cup B = \{1, 2, 3, 4\}</code>, with an operand written as its name when it is a named set,
     * as written when it is a set written out, and as its value otherwise. Rules and values:
     * {@code sets.union}, {@code sets.intersection}, {@code sets.difference} and
     * {@code sets.symmetricDifference} ({@code left}, {@code right}, {@code result});
     * {@code sets.complement} ({@code set}, {@code result}); {@code sets.powerSet} ({@code set},
     * {@code size}, {@code count}, {@code result}); {@code sets.product} ({@code left},
     * {@code right}, {@code count}, {@code result}); and {@code sets.given} ({@code set},
     * {@code result}) when the expression has no operation.</p>
     * @param text the statements; never null
     * @throws ParseException as {@link #evaluate(String)} does
     */
    public static Solution<FiniteSet<Object>> evaluateWithSteps(final String text) {
        if (text == null) {
            throw new IllegalArgumentException("Some text is needed");
        }
        final Map<String, FiniteSet<Object>> named = new HashMap<>();
        final List<int[]> statements = statements(text);
        if (statements.isEmpty()) {
            throw new ParseException("Write a set expression, such as {1, 2} \u222a {2, 3}", text, 0);
        }
        for (int s = 0; s < statements.size() - 1; s++) {
            final int[] statement = statements.get(s);
            final Matcher matcher = DEFINITION.matcher(text).region(statement[0], statement[1]);
            if (!matcher.lookingAt()) {
                throw new ParseException("Only the last line can be the expression to work out; name the set on this line, "
                        + "as in A = {1, 2}", text, statement[0]);
            }
            final String name = matcher.group(1);
            if (WORDS.contains(name)) {
                throw new ParseException("\"" + name + "\" is an operation and cannot name a set", text, matcher.start(1));
            }
            final Reader reader = new Reader(text, matcher.end(), statement[1], named, null);
            named.put(name, reader.whole().value);
        }
        final int[] last = statements.get(statements.size() - 1);
        if (DEFINITION.matcher(text).region(last[0], last[1]).lookingAt()) {
            throw new ParseException("The last line should be the expression to work out, such as A \u222a B", text, last[0]);
        }
        final List<Step> steps = new ArrayList<>();
        final Operand result = new Reader(text, last[0], last[1], named, steps).whole();
        if (steps.isEmpty()) {
            steps.add(Step.of("sets.given", result.latex + " = " + latex(result.value),
                    values("set", result.text, "result", result.value.toString())));
        }
        return new Solution<>(result.value, steps);
    }

    /** {@return the start and end of each statement that is not blank} */
    private static List<int[]> statements(final String text) {
        final List<int[]> statements = new ArrayList<>();
        int start = 0;
        for (int i = 0; i <= text.length(); i++) {
            if (i == text.length() || text.charAt(i) == '\n' || text.charAt(i) == ';') {
                if (!text.substring(start, i).isBlank()) {
                    statements.add(new int[]{start, i});
                }
                start = i + 1;
            }
        }
        return statements;
    }

    /**
     * {@return an element or set as LaTeX: numbers as fractions, words as text, sets with braces and
     * ∅ as \varnothing}
     * @param element a number ({@link ExactNumber}), word ({@link String}), {@link OrderedPair} or
     *     {@link FiniteSet}
     */
    public static String latex(final Object element) {
        if (element instanceof FiniteSet<?> set) {
            if (set.isEmpty()) {
                return "\\varnothing";
            }
            final StringBuilder latex = new StringBuilder("\\{");
            final Iterator<?> elements = set.iterator();
            while (elements.hasNext()) {
                latex.append(latex(elements.next())).append(elements.hasNext() ? ", " : "");
            }
            return latex.append("\\}").toString();
        }
        if (element instanceof OrderedPair<?, ?> pair) {
            return "(" + latex(pair.first()) + ", " + latex(pair.second()) + ")";
        }
        if (element instanceof ExactNumber number) {
            return number.toLatex();
        }
        return "\\text{" + element + "}";
    }

    /** A set with the ways to write it in a step: as text and as LaTeX. */
    private record Operand(FiniteSet<Object> value, String text, String latex, boolean simple) {

        /** {@return the operand as it reads inside a larger expression} */
        String textInside() {
            return this.simple ? this.text : "(" + this.text + ")";
        }

        String latexInside() {
            return this.simple ? this.latex : "\\left(" + this.latex + "\\right)";
        }
    }

    /** Reads one statement by recursive descent, working it out as it goes. */
    private static final class Reader {

        private final String text;
        private final int end;
        private final Map<String, FiniteSet<Object>> named;
        /** Where steps go, or null when no steps are kept. */
        private final List<Step> steps;
        private int at;

        Reader(final String text, final int start, final int end, final Map<String, FiniteSet<Object>> named,
               final List<Step> steps) {
            this.text = text;
            this.at = start;
            this.end = end;
            this.named = named;
            this.steps = steps;
        }

        Operand whole() {
            final Operand result = union();
            skipSpaces();
            if (this.at < this.end) {
                throw error("Unexpected \"" + this.text.charAt(this.at) + "\"; join sets with \u222a, \u2229, \u2216, \u0394 or \u00d7");
            }
            return result;
        }

        private Operand union() {
            Operand left = intersection();
            while (true) {
                final String operator = operator("\u222a", "union", "cup", "\u2216", "\\", "-", "\u2212", "minus",
                        "\u0394", "\u25b3", "xor");
                if (operator == null) {
                    return left;
                }
                final Operand right = intersection();
                left = switch (operator) {
                    case "\u222a", "union", "cup" -> binary("sets.union", " \u222a ", " \\cup ", left, right,
                            left.value.union(right.value));
                    case "\u0394", "\u25b3", "xor" -> binary("sets.symmetricDifference", " \u0394 ", " \\triangle ", left,
                            right, left.value.symmetricDifference(right.value));
                    default -> binary("sets.difference", " \u2216 ", " \\setminus ", left, right,
                            left.value.difference(right.value));
                };
            }
        }

        private Operand intersection() {
            Operand left = product();
            while (operator("\u2229", "intersect", "cap", "&") != null) {
                final Operand right = product();
                left = binary("sets.intersection", " \u2229 ", " \\cap ", left, right, left.value.intersection(right.value));
            }
            return left;
        }

        private Operand product() {
            Operand left = complement();
            while (operator("\u00d7", "*", "times") != null) {
                final Operand right = complement();
                final long count = (long) left.value.cardinality() * right.value.cardinality();
                checkSize(count);
                final FiniteSet<Object> pairs = sorted(left.value.cartesianProduct(right.value));
                left = record(new Operand(pairs, left.textInside() + " \u00d7 " + right.textInside(),
                        left.latexInside() + " \\times " + right.latexInside(), false), "sets.product",
                        shown(left) + " \\times " + shown(right), values("left", left.textInside(), "right", right.textInside(),
                                "count", Long.toString(count), "result", pairs.toString()));
            }
            return left;
        }

        private Operand complement() {
            Operand set = primary();
            while (operator("'", "\u2032", "\u1d9c", "^c") != null) {
                final FiniteSet<Object> universe = this.named.get("U");
                if (universe == null) {
                    throw error("A complement is taken in the universal set: name it first, as in U = {1, 2, 3, 4}");
                }
                if (!set.value.isSubsetOf(universe)) {
                    throw error(set.text + " has elements outside the universal set U, so it has no complement in U");
                }
                final FiniteSet<Object> result = sorted(set.value.complementIn(universe));
                final String text = set.textInside() + "\u1d9c";
                final String latex = set.latexInside() + "^{c}";
                set = record(new Operand(result, text, latex, true), "sets.complement", latex,
                        values("set", set.textInside(), "result", result.toString()));
            }
            return set;
        }

        private Operand primary() {
            skipSpaces();
            final int start = this.at;
            if (take("(")) {
                final Operand inside = union();
                expect(")", "Close the bracket with )");
                return inside;
            }
            if (take("{") || take("\u2205")) {
                this.at = start;
                final FiniteSet<Object> set = sorted((FiniteSet<?>) element());
                return new Operand(set, set.toString(), latex(set), true);
            }
            if (take("\ud835\udcab") || peekPowerSet()) {
                expect("(", "Write the power set as P(A)");
                final Operand inside = union();
                expect(")", "Close the bracket with )");
                final int size = inside.value.cardinality();
                checkSize(size >= 31 ? Long.MAX_VALUE : 1L << size);
                final FiniteSet<Object> power = sorted(inside.value.powerSet());
                final String latex = "\\mathcal{P}\\left(" + inside.latex + "\\right)";
                return record(new Operand(power, "P(" + inside.text + ")", latex, true), "sets.powerSet", latex,
                        values("set", inside.textInside(), "size", Integer.toString(size),
                                "count", Integer.toString(power.cardinality()), "result", power.toString()));
            }
            final String name = name();
            if (name == null) {
                throw error(this.at < this.end ? "Expected a set here, such as A or {1, 2}"
                        : "The expression ends too early: a set is missing");
            }
            final FiniteSet<Object> set = this.named.get(name);
            if (set == null) {
                this.at = start;
                skipSpaces();
                throw error("The set " + name + " is not named yet: add a line such as " + name + " = {1, 2}");
            }
            return new Operand(set, name, name, true);
        }

        /** {@return whether the next text is P followed by a bracket, taking the P} */
        private boolean peekPowerSet() {
            final int start = this.at;
            if (take("P")) {
                skipSpaces();
                if (this.at < this.end && this.text.charAt(this.at) == '(') {
                    return true;
                }
            }
            this.at = start;
            return false;
        }

        /** {@return an element: a number, a word, an ordered pair or a set} */
        private Object element() {
            skipSpaces();
            final int start = this.at;
            if (take("\u2205")) {
                return FiniteSet.empty();
            }
            if (take("{")) {
                final List<Object> elements = new ArrayList<>();
                skipSpaces();
                if (!take("}")) {
                    do {
                        elements.add(element());
                        checkSize(elements.size());
                    } while (take(","));
                    expect("}", "Close the set with }, with commas between its elements");
                }
                return sorted(FiniteSet.of(elements));
            }
            if (take("(")) {
                final Object first = element();
                expect(",", "Write an ordered pair as (a, b)");
                final Object second = element();
                expect(")", "Close the ordered pair with )");
                return new OrderedPair<>(first, second);
            }
            final String name = name();
            if (name != null) {
                return name;
            }
            final Matcher number = Pattern.compile("[-+\u2212]?\\d+(\\.\\d+)?(/\\d+)?").matcher(this.text)
                    .region(this.at, this.end);
            if (number.lookingAt()) {
                this.at = number.end();
                final String written = number.group().replace('\u2212', '-');
                final int slash = written.indexOf('/');
                if (slash < 0) {
                    return ExactNumber.of(new BigDecimal(written));
                }
                final ExactNumber denominator = ExactNumber.of(new BigDecimal(written.substring(slash + 1)));
                if (denominator.signum() == 0) {
                    this.at = start;
                    throw error("A fraction cannot have 0 below the line");
                }
                return ExactNumber.of(new BigDecimal(written.substring(0, slash))).divide(denominator);
            }
            throw error(this.at < this.end ? "Expected an element here: a number, a word, a pair (a, b) or a set"
                    : "The set ends too early: close it with }");
        }

        /** {@return a name or word, or null when the text does not start with a letter} */
        private String name() {
            skipSpaces();
            final Matcher matcher = Pattern.compile("[A-Za-z][A-Za-z0-9_]*").matcher(this.text).region(this.at, this.end);
            if (!matcher.lookingAt()) {
                return null;
            }
            this.at = matcher.end();
            return matcher.group();
        }

        /** {@return the operator taken, or null when the text does not start with one} */
        private String operator(final String... operators) {
            skipSpaces();
            for (final String operator : operators) {
                if (this.text.startsWith(operator, this.at)) {
                    final boolean word = Character.isLetter(operator.charAt(operator.length() - 1));
                    final int after = this.at + operator.length();
                    // A word operator must not run on into a name, as "unionB" would
                    if (word && after < this.end && Character.isLetterOrDigit(this.text.charAt(after))) {
                        continue;
                    }
                    this.at = after;
                    return operator;
                }
            }
            return null;
        }

        private Operand binary(final String rule, final String symbol, final String latexSymbol, final Operand left,
                               final Operand right, final FiniteSet<Object> value) {
            final FiniteSet<Object> result = sorted(value);
            return record(new Operand(result, left.textInside() + symbol + right.textInside(),
                            left.latexInside() + latexSymbol + right.latexInside(), false), rule,
                    shown(left) + latexSymbol + shown(right),
                    values("left", left.textInside(), "right", right.textInside(), "result", result.toString()));
        }

        /** {@return the operand as a step shows it: its name or the set as written, else its value} */
        private static String shown(final Operand operand) {
            return operand.simple ? operand.latex : latex(operand.value);
        }

        private Operand record(final Operand operand, final String rule, final String latex,
                               final Map<String, String> values) {
            if (this.steps != null) {
                this.steps.add(Step.of(rule, latex + " = " + SetExpressions.latex(operand.value), values));
            }
            return operand;
        }

        private void checkSize(final long size) {
            if (size > MAX_ELEMENTS) {
                throw error("This set would have more than " + MAX_ELEMENTS + " elements, too many to show");
            }
        }

        private void skipSpaces() {
            while (this.at < this.end && Character.isWhitespace(this.text.charAt(this.at))) {
                this.at++;
            }
        }

        private boolean take(final String expected) {
            skipSpaces();
            if (this.text.startsWith(expected, this.at)) {
                this.at += expected.length();
                return true;
            }
            return false;
        }

        private void expect(final String expected, final String problem) {
            if (!take(expected)) {
                throw error(problem);
            }
        }

        private ParseException error(final String problem) {
            return new ParseException(problem, this.text, Math.min(this.at, this.text.length()));
        }
    }

    /** {@return the set with its elements in order} */
    @SuppressWarnings("unchecked")
    private static FiniteSet<Object> sorted(final FiniteSet<?> set) {
        final List<Object> elements = new ArrayList<>(set.toSet());
        elements.sort(ORDER);
        return (FiniteSet<Object>) (FiniteSet<?>) FiniteSet.of(elements);
    }

    private static int kind(final Object element) {
        if (element instanceof ExactNumber) {
            return 0;
        }
        if (element instanceof String) {
            return 1;
        }
        return element instanceof OrderedPair ? 2 : 3;
    }

    private static int compare(final Object first, final Object second) {
        final int kinds = Integer.compare(kind(first), kind(second));
        if (kinds != 0) {
            return kinds;
        }
        if (first instanceof ExactNumber a) {
            return a.subtract((ExactNumber) second).signum();
        }
        if (first instanceof String a) {
            return a.compareTo((String) second);
        }
        if (first instanceof OrderedPair<?, ?> a) {
            final OrderedPair<?, ?> b = (OrderedPair<?, ?>) second;
            final int firsts = compare(a.first(), b.first());
            return firsts != 0 ? firsts : compare(a.second(), b.second());
        }
        final List<Object> a = new ArrayList<>(((FiniteSet<?>) first).toSet());
        final List<Object> b = new ArrayList<>(((FiniteSet<?>) second).toSet());
        if (a.size() != b.size()) {
            return Integer.compare(a.size(), b.size());
        }
        a.sort(ORDER);
        b.sort(ORDER);
        for (int i = 0; i < a.size(); i++) {
            final int elements = compare(a.get(i), b.get(i));
            if (elements != 0) {
                return elements;
            }
        }
        return 0;
    }

    private static Map<String, String> values(final String... namesAndValues) {
        final Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            values.put(namesAndValues[i], namesAndValues[i + 1]);
        }
        return values;
    }
}
