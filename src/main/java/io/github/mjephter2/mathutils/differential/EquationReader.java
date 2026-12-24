package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.internal.TreeFold;
import io.github.mjephter2.mathutils.parser.Expression;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;
import io.github.mjephter2.mathutils.parser.Expression.VariableReference;
import io.github.mjephter2.mathutils.parser.ExpressionParser;
import io.github.mjephter2.mathutils.parser.MathConstant;
import io.github.mjephter2.mathutils.parser.MathFunction;
import io.github.mjephter2.mathutils.parser.ParseException;
import io.github.mjephter2.mathutils.parser.Relation;
import io.github.mjephter2.mathutils.parser.RelationOperator;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the text of a differential equation. {@link ExpressionParser} knows no derivatives, so each one
 * is replaced by a Greek letter, padded with spaces to the length it had, before the text is parsed.
 * That keeps every place in the text where it was, so a mistake is reported where the reader made it.
 */
final class EquationReader {

    /** The letter that stands for the derivative of each order, from the first one on. */
    private static final String MARKS = "\u03b1\u03b2\u03b3\u03b4\u03b5\u03b6\u03b7\u03b9\u03ba\u03bb";

    /** The characters that mark a derivative after a name, where a double quote counts as two. */
    static final String PRIMES = "'\u2019\u2032\"\u201d\u2033";

    /** dy/dx or d^2y/dx^2, or a letter followed by primes. */
    private static final Pattern DERIVATIVE = Pattern.compile(
            "d(?:\\^(\\d{1,3}))?([A-Za-z])\\s*/\\s*d([A-Za-z])(?:\\^(\\d{1,3}))?"
                    + "|([A-Za-z])([" + PRIMES + "]+)");

    private final String text;
    /** The text with a mark in place of each derivative. */
    private final StringBuilder plain;
    /** The name of the unknown function, once it has been read. */
    private String function;
    /** The name of the variable the function depends on, once it has been read. */
    private String variable;
    /** The highest order of a derivative in the text. */
    private int order;

    private EquationReader(final String text) {
        this.text = text;
        this.plain = new StringBuilder(text);
    }

    /** {@return the equation the text holds; see {@link DifferentialEquation#parse(String)}} */
    static DifferentialEquation read(final String text) {
        return new EquationReader(text).read();
    }

    private DifferentialEquation read() {
        for (int i = 0; i < this.text.length(); i++) {
            if (isMark(this.text.charAt(i))) {
                throw new ParseException("Unexpected character '" + this.text.charAt(i) + "'", this.text, i);
            }
        }
        markDerivatives();
        if (this.function == null) {
            throw new ParseException("A differential equation needs a derivative, such as y' or dy/dx", this.text, 0);
        }
        removeArguments();
        final Relation relation = parse();
        if (relation.operator() != RelationOperator.EQUAL_TO) {
            throw new ParseException("Expected '=' in a differential equation but found '"
                    + relation.operator().symbol() + "'", this.text, relation.operatorIndex());
        }
        checkVariables(relation.left());
        checkVariables(relation.right());
        if (this.variable == null) {
            this.variable = this.function.equals("x") ? "t" : "x";
        }
        final DifferentialEquation equation = new DifferentialEquation(this.text.strip(), relation, this.function,
                this.variable, this.order, LinearForm.of(relation.left(), relation.right(), orders()));
        if (equation.order() == 0) {
            throw new ParseException("The derivatives cancel out", this.text, relation.operatorIndex());
        }
        return equation;
    }

    /** Puts a mark in place of each derivative, and finds the name of the unknown function. */
    private void markDerivatives() {
        final Matcher matcher = DERIVATIVE.matcher(this.text);
        while (matcher.find()) {
            final int found;
            if (matcher.group(5) == null) {
                found = orderOf(matcher.group(1));
                if (found != orderOf(matcher.group(4))) {
                    throw new ParseException("Expected the same order above and below, as in d^2y/dx^2",
                            this.text, matcher.start());
                }
                nameFunction(matcher.group(2), matcher.start(2));
                nameVariable(matcher.group(3), matcher.start(3));
            } else {
                found = primes(matcher.group(6));
                nameFunction(matcher.group(5), matcher.start(5));
            }
            if (found < 1 || found > MARKS.length()) {
                throw new ParseException("The order of a derivative must be from 1 to " + MARKS.length() + ", not "
                        + found, this.text, matcher.start());
            }
            this.order = Math.max(this.order, found);
            blank(matcher.start(), matcher.end());
            this.plain.setCharAt(matcher.start(), MARKS.charAt(found - 1));
        }
    }

    private static int orderOf(final String digits) {
        return digits == null ? 1 : Integer.parseInt(digits);
    }

    /** {@return the order that a row of primes stands for} */
    static int primes(final String marks) {
        return marks.chars().map(mark -> mark == '"' || mark == '\u201d' || mark == '\u2033' ? 2 : 1).sum();
    }

    /** Removes the (x) of y(x) and y'(x), which only says what the function depends on. */
    private void removeArguments() {
        final Matcher matcher = Pattern.compile("([" + this.function + MARKS + "])\\s*\\(\\s*([A-Za-z])\\s*\\)")
                .matcher(this.plain.toString());
        while (matcher.find()) {
            final String before = this.plain.substring(0, matcher.end(1));
            // the s of cos(t) is not the function s
            final boolean isFunctionName = Arrays.stream(MathFunction.values())
                    .anyMatch(name -> before.endsWith(name.functionName()));
            if (!isFunctionName && !matcher.group(2).equals(this.function)) {
                nameVariable(matcher.group(2), matcher.start(2));
                blank(matcher.end(1), matcher.end());
            }
        }
    }

    private void blank(final int start, final int end) {
        for (int i = start; i < end; i++) {
            this.plain.setCharAt(i, ' ');
        }
    }

    private Relation parse() {
        try {
            return ExpressionParser.parseRelation(this.plain.toString());
        } catch (ParseException e) {
            String problem = problem(e);
            for (int i = 0; i < MARKS.length(); i++) {
                problem = problem.replace(mark(i + 1), this.function + "'".repeat(i + 1));
            }
            throw new ParseException(problem, this.text, e.getIndex());
        }
    }

    /** {@return what is wrong, without the place and the text that the message ends with} */
    static String problem(final ParseException e) {
        final String end = " at index " + e.getIndex() + " in \"" + e.getInput() + "\"";
        return e.getMessage().substring(0, e.getMessage().length() - end.length());
    }

    private void nameFunction(final String name, final int index) {
        if (name.equals(MathConstant.E.constantName())) {
            throw new ParseException("The letter e is the number 2.718..., so it cannot name the unknown function",
                    this.text, index);
        }
        if (this.function != null && !this.function.equals(name)) {
            throw new ParseException("Expected derivatives of one function, but found those of " + this.function
                    + " and " + name, this.text, index);
        }
        this.function = name;
    }

    private void nameVariable(final String name, final int index) {
        if (name.equals(this.function)) {
            throw new ParseException("The function " + name + " cannot depend on itself", this.text, index);
        }
        if (this.variable != null && !this.variable.equals(name)) {
            throw new ParseException("Expected one variable besides " + this.function + ", but found " + this.variable
                    + " and " + name, this.text, index);
        }
        this.variable = name;
    }

    /** {@return the order of the derivative that each name in the marked text stands for} */
    private Map<String, Integer> orders() {
        final Map<String, Integer> orders = new LinkedHashMap<>();
        orders.put(this.function, 0);
        for (int i = 0; i < MARKS.length(); i++) {
            orders.put(mark(i + 1), i + 1);
        }
        return orders;
    }

    /** Checks that the expression has one variable besides the function, and finds its name. */
    private void checkVariables(final Expression side) {
        final Map<String, Integer> orders = orders();
        new TreeFold<Boolean>() {
            @Override
            protected Boolean leaf(final Expression node) {
                if (node instanceof VariableReference reference) {
                    final Variable found = reference.variable();
                    if (!orders.containsKey(found.getName())) {
                        nameVariable(found.getName(), node.start());
                    }
                }
                return true;
            }

            @Override
            protected Boolean negation(final Negation node, final Boolean operand) {
                return true;
            }

            @Override
            protected Boolean binary(final BinaryOperation node, final Boolean left, final Boolean right) {
                return true;
            }

            @Override
            protected Boolean call(final FunctionCall node, final Boolean argument) {
                return true;
            }
        }.fold(side);
    }

    /** {@return the LaTeX of a marked relation with the derivatives written back, such as y'' or y^{(4)}} */
    static String withDerivatives(final String latex, final String function) {
        String written = latex;
        for (int i = 0; i < MARKS.length(); i++) {
            final int order = i + 1;
            written = written.replace(Latex.variable(mark(i + 1)),
                    derivativeLatex(function, order));
        }
        return written;
    }

    /** {@return the letter that stands for the derivative of an order from 1 on} */
    static String mark(final int order) {
        return MARKS.substring(order - 1, order);
    }

    static boolean isMark(final char letter) {
        return MARKS.indexOf(letter) >= 0;
    }

    /** {@return a derivative as LaTeX: primes up to the third, and a number in parentheses from there on} */
    static String derivativeLatex(final String function, final int order) {
        return order <= 3 ? function + "'".repeat(order) : "{" + function + "^{(" + order + ")}}";
    }
}
