package io.github.mjephter2.mathutils.differential;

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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Reads the text of a system of differential equations. As in {@link EquationReader}, a Greek letter takes the place of
 * each derivative, here one letter for each function, and keeps every place in the text where it was.
 */
final class SystemReader {

    /** x', or dx/dt. */
    private static final Pattern DERIVATIVE = Pattern.compile("d([A-Za-z])\\s*/\\s*d([A-Za-z])|([A-Za-z])(["
            + EquationReader.PRIMES + "]+)|d\\^\\d*[A-Za-z]\\s*/\\s*d[A-Za-z]\\^\\d*");

    private final String text;
    /** The text with a mark in place of each derivative. */
    private final StringBuilder plain;
    private final List<String> functions = new ArrayList<>();
    /** The name of the variable, once it has been read. */
    private String variable;

    private SystemReader(final String text) {
        this.text = text;
        this.plain = new StringBuilder(text);
    }

    /** {@return the system the text holds; see {@link DifferentialSystem#parse(String)}} */
    static DifferentialSystem read(final String text) {
        return new SystemReader(text).read();
    }

    private DifferentialSystem read() {
        for (int i = 0; i < this.text.length(); i++) {
            if (EquationReader.isMark(this.text.charAt(i))) {
                throw new ParseException("Unexpected character '" + this.text.charAt(i) + "'", this.text, i);
            }
        }
        markDerivatives();
        removeArguments();
        final List<Relation> equations = new ArrayList<>();
        int start = 0;
        // a piece that is empty, such as after a last line break, holds no equation
        for (final String piece : this.plain.toString().split("[,;\n]", -1)) {
            if (!piece.isBlank()) {
                equations.add(equation(piece, start));
            }
            start += piece.length() + 1;
        }
        if (equations.size() != this.functions.size()) {
            throw new ParseException("Expected one equation for each function with a derivative, but found "
                    + equations.size() + (equations.size() == 1 ? " equation" : " equations") + " for "
                    + String.join(", ", this.functions), this.text, 0);
        }
        if (this.variable == null) {
            this.variable = Stream.of("t", "x").filter(name -> !this.functions.contains(name)).findFirst().orElse("s");
        }
        return new DifferentialSystem(this.text.strip(), equations, this.functions, this.variable);
    }

    /** Puts a mark in place of each derivative, and finds the names of the functions. */
    private void markDerivatives() {
        final Matcher matcher = DERIVATIVE.matcher(this.text);
        final List<Integer> variables = new ArrayList<>();
        while (matcher.find()) {
            final boolean isFraction = matcher.group(1) != null;
            if (!isFraction && (matcher.group(3) == null || EquationReader.primes(matcher.group(4)) > 1)) {
                throw new ParseException("A system can only hold first derivatives. Give x' a name of its own, such as v, "
                        + "and write x'' as v'", this.text, matcher.start());
            }
            final int index = matcher.start(isFraction ? 1 : 3);
            if (isFraction) {
                variables.add(matcher.start(2));
            }
            final int function = function(this.text.substring(index, index + 1), index);
            for (int i = matcher.start(); i < matcher.end(); i++) {
                this.plain.setCharAt(i, ' ');
            }
            this.plain.setCharAt(matcher.start(), EquationReader.mark(function + 1).charAt(0));
        }
        if (this.functions.isEmpty()) {
            throw new ParseException("A system of differential equations needs derivatives, such as x' or dx/dt", this.text, 0);
        }
        variables.forEach(index -> nameVariable(this.text.substring(index, index + 1), index));
    }

    /** {@return the place of a function among all of them} */
    private int function(final String name, final int index) {
        if (name.equals(MathConstant.E.constantName())) {
            throw new ParseException("The letter e is the number 2.718..., so it cannot name an unknown function",
                    this.text, index);
        }
        if (!this.functions.contains(name)) {
            if (this.functions.size() == DifferentialSystem.MAX_SIZE) {
                throw new ParseException("A system can have at most " + DifferentialSystem.MAX_SIZE + " functions", this.text,
                        index);
            }
            this.functions.add(name);
        }
        return this.functions.indexOf(name);
    }

    /** Removes the (t) of x(t) and x'(t), which only says what the function depends on. */
    private void removeArguments() {
        final Matcher matcher = Pattern.compile("([A-Za-z\u03b1-\u03bb])\\s*\\(\\s*([A-Za-z])\\s*\\)")
                .matcher(this.plain.toString());
        while (matcher.find()) {
            final String before = this.plain.substring(0, matcher.end(1));
            final boolean isFunction = EquationReader.isMark(before.charAt(before.length() - 1))
                    // the s of cos(t) is not the function s
                    || this.functions.contains(matcher.group(1)) && Arrays.stream(MathFunction.values())
                    .noneMatch(name -> before.endsWith(name.functionName()));
            if (isFunction && !this.functions.contains(matcher.group(2))) {
                nameVariable(matcher.group(2), matcher.start(2));
                for (int i = matcher.end(1); i < matcher.end(); i++) {
                    this.plain.setCharAt(i, ' ');
                }
            }
        }
    }

    private Relation equation(final String piece, final int start) {
        final Relation relation;
        try {
            relation = ExpressionParser.parseRelation(piece);
        } catch (ParseException e) {
            String problem = EquationReader.problem(e);
            for (int i = 0; i < this.functions.size(); i++) {
                problem = problem.replace(EquationReader.mark(i + 1), this.functions.get(i) + "'");
            }
            throw new ParseException(problem, this.text, start + e.getIndex());
        }
        if (relation.operator() != RelationOperator.EQUAL_TO) {
            throw new ParseException("Expected '=' in a differential equation but found '"
                    + relation.operator().symbol() + "'", this.text, start + relation.operatorIndex());
        }
        nameVariables(relation.left(), start);
        nameVariables(relation.right(), start);
        return relation;
    }

    private void nameVariable(final String name, final int index) {
        if (this.functions.contains(name)) {
            throw new ParseException("The function " + name + " cannot be the variable", this.text, index);
        }
        if (this.variable != null && !this.variable.equals(name)) {
            throw new ParseException("Expected one variable besides " + String.join(", ", this.functions) + ", but found "
                    + this.variable + " and " + name, this.text, index);
        }
        this.variable = name;
    }

    /** Checks that an expression has one variable besides the functions, and finds its name. */
    private void nameVariables(final Expression side, final int start) {
        new TreeFold<Boolean>() {
            @Override
            protected Boolean leaf(final Expression node) {
                if (node instanceof VariableReference reference) {
                    final Variable found = reference.variable();
                    if (!SystemReader.this.functions.contains(found.getName())
                            && !EquationReader.isMark(found.getName().charAt(0))) {
                        nameVariable(found.getName(), start + node.start());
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
}
