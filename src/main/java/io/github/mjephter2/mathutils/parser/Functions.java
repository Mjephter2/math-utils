package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.MultivariateFunctions;
import io.github.mjephter2.mathutils.calculus.multivariate.combinations.CombinedFunction.Operation;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.equations.ComplexSolution;
import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.equations.GeneralEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.StepFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.ArcTangentFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.GeneralInequality;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.InequalityType;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.geometry.shapes.curves.ConicEquation;
import io.github.mjephter2.mathutils.internal.TreeFold;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.Constant;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;
import io.github.mjephter2.mathutils.parser.Expression.NumberLiteral;
import io.github.mjephter2.mathutils.parser.Expression.VariableReference;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Functions written as text, such as {@code Functions.parse("x^2 + sin(x*y)")}.
 *
 * <p>The text is read by {@link ExpressionParser}, whose description lists what it may contain,
 * and the tree is built with {@link MultivariateFunctions}:
 * <ul>
 *   <li>a number or constant is a constant function, and a variable is a polynomial with the
 *   single term of that variable;</li>
 *   <li>+ - * / are sums, differences, products and quotients, with constants folded as
 *   {@link MultivariateFunctions#combine} does, so 2 * 3 is the constant 6;</li>
 *   <li>a function such as sin is the function of one variable composed with its argument,
 *   such as sin u with u = x*y. A function of a constant is the constant it evaluates to, so
 *   sin(pi) is 0;</li>
 *   <li>a power with a constant exponent n is: the constant 1 when n is 0; for a whole number
 *   n &gt; 0, a polynomial term when the base is a variable (x^2) and u^n composed with the base
 *   otherwise; 1 / (base^-n) for a whole number n &lt; 0; the square root of the base when n is
 *   0.5; and e^(n ln(base)) for any other n, which is defined only where the base is
 *   positive;</li>
 *   <li>a power with a positive constant base b and an exponent g is the exponential b^u
 *   composed with g, and any other power f^g is e^(g ln(f)), defined only where f is
 *   positive.</li>
 * </ul>
 * A part of the text whose value is a constant that is not a finite real number, such as 1/0,
 * ln(0) or sqrt(-1), throws a {@link ParseException} at that part.
 */
public final class Functions {

    /** The variable of the functions of one variable that are composed with an argument. */
    private static final Variable U = new Variable("u");

    private Functions() {
    }

    /**
     * {@return the function written in the given text}
     * @param text the text to parse
     * @throws NullPointerException when the text is null
     * @throws ParseException when the text is not a valid expression, or a part of it is a
     * constant that is not a finite real number
     */
    public static MultivariateFunction parse(final String text) {
        return new Builder(text).build(ExpressionParser.parse(text));
    }

    /**
     * {@return the function of one variable written in the given text, built from the one-variable types
     * so that their exact derivatives, integrals, domains and ranges apply: a polynomial such as
     * (x + 1)^2 - 3x is a {@link PolynomialFunction},
     * sin(x) a {@link TrigonometricFunction} and so on} Sums of other functions are
     * {@link ComplexFunction}s,
     * products {@link CompositeFunction}s
     * and quotients {@link RationalFunction}s,
     * with constants folded. The function's variable is the one in the text, or x when there is
     * none, and every part of it is named "f".
     *
     * <p>Powers are limited to what the one-variable types hold: a whole-number power, or a
     * fraction power p/q with q at most {@value UnivariateBuilder#MAX_ROOT_INDEX} (the real qth root
     * of the pth power, so x^(1/3) is ∛x, defined for x &lt; 0 too, and x^(-1/2) is 1/√x), of any
     * function, where the whole power of a function that is not a polynomial is at most
     * {@value UnivariateBuilder#MAX_PRODUCT_POWER}, and a positive constant raised to any function.
     * {@link #parse} reads any power.
     * @param text the text to parse
     * @throws NullPointerException when the text is null
     * @throws ParseException when the text is not a valid expression, has more than one variable,
     * has a power outside the limits above, or a part of it is a constant that is not a finite
     * real number
     */
    public static UnivariateFunction parseUnivariate(final String text) {
        final Expression tree = ExpressionParser.parse(text);
        return new UnivariateBuilder(text, onlyVariable(text, tree)).fold(tree);
    }

    /**
     * {@return the equation written in the given text, such as {@code "x^2 - 4 = 0"}, with each side
     * built as {@link #parseUnivariate} builds a function, in the same variable} Call
     * {@link GeneralEquation#solve()} to solve it.
     * @param text the text to parse
     * @throws NullPointerException when the text is null
     * @throws ParseException when the text is not two valid expressions joined by =, the sides
     * have more than one variable between them, or a side is not a function of one variable as
     * {@link #parseUnivariate} describes
     */
    public static GeneralEquation parseEquation(final String text) {
        final Relation relation = ExpressionParser.parseRelation(text);
        if (relation.operator() != RelationOperator.EQUAL_TO) {
            throw new ParseException("Expected '=' in an equation but found '" + relation.operator().symbol()
                    + "'; parseInequality reads inequalities", text, relation.operatorIndex());
        }
        final String variable = onlyVariable(text, relation.left(), relation.right());
        return GeneralEquation.builder()
                .leftSide(new UnivariateBuilder(text, variable).fold(relation.left()))
                .rightSide(new UnivariateBuilder(text, variable).fold(relation.right()))
                .build();
    }

    /**
     * Solves the equation written in the given text and records its steps, as
     * {@link GeneralEquation#solveWithSteps()} does. When both sides are polynomials and the text
     * has a product or power of a sum, such as {@code "(x - 1)(x + 3) = 0"} or
     * {@code "2(x - 3) = 4"}, the steps start with {@code equation.expand}, giving both sides
     * multiplied out, since {@link #parseEquation} multiplies them out as it reads them.
     * @param text the text to parse
     * @return the solution and its steps
     * @throws NullPointerException when the text is null
     * @throws ParseException when {@link #parseEquation} does
     * @throws UnsupportedOperationException when {@link GeneralEquation#solve()} does
     */
    public static Solution<EquationSolution> solveEquationWithSteps(final String text) {
        final GeneralEquation equation = parseEquation(text);
        return expandedFirst(text, equation, equation.solveWithSteps());
    }

    /**
     * Solves the equation written in the given text over the complex numbers and records its steps,
     * as {@link GeneralEquation#solveComplexWithSteps()} does: {@code "x^2 + 1 = 0"} gives -i and i.
     * The steps start with {@code equation.expand} when those of {@link #solveEquationWithSteps} do.
     * @param text the text to parse
     * @return the solution and its steps
     * @throws NullPointerException when the text is null
     * @throws ParseException when {@link #parseEquation} does
     * @throws UnsupportedOperationException when {@link GeneralEquation#solveComplex()} does
     * @since 2.0.0
     */
    public static Solution<ComplexSolution> solveComplexEquationWithSteps(final String text) {
        final GeneralEquation equation = parseEquation(text);
        return expandedFirst(text, equation, equation.solveComplexWithSteps());
    }

    /**
     * {@return the solution with an {@code equation.expand} step first, when both sides are
     * polynomials and the text has a product or power of a sum}
     * @param text the text of the equation
     * @param equation the equation read from it
     * @param solved its solution and steps
     */
    private static <T> Solution<T> expandedFirst(final String text, final GeneralEquation equation, final Solution<T> solved) {
        final Relation relation = ExpressionParser.parseRelation(text);
        final String left = polynomialLatex(equation.getLeftSide());
        final String right = polynomialLatex(equation.getRightSide());
        if (left == null || right == null
                || !(hasProductOfSum(relation.left()) || hasProductOfSum(relation.right()))) {
            return solved;
        }
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.of("equation.expand", left + " = " + right));
        steps.addAll(solved.steps());
        return new Solution<>(solved.result(), steps);
    }

    /** {@return a polynomial or constant side written as LaTeX, or null for any other function} */
    private static String polynomialLatex(final UnivariateFunction side) {
        if (side instanceof PolynomialFunction polynomial) {
            return polynomial.toLatex();
        }
        return side instanceof ConstantFunction constant ? Latex.number(constant.getValue()) : null;
    }

    /** {@return whether the tree multiplies, or raises to a power, a sum or difference with a variable in it} */
    private static boolean hasProductOfSum(final Expression tree) {
        if (tree instanceof BinaryOperation operation) {
            final boolean multiplies = operation.operator() == Operator.MULTIPLY
                    && (isSumWithVariable(operation.left()) || isSumWithVariable(operation.right()));
            final boolean raises = operation.operator() == Operator.POWER && isSumWithVariable(operation.left());
            return multiplies || raises || hasProductOfSum(operation.left()) || hasProductOfSum(operation.right());
        } else if (tree instanceof Negation negation) {
            return hasProductOfSum(negation.operand());
        }
        return false;
    }

    /** {@return whether the tree is a sum or difference, possibly negated, with a variable in it} */
    private static boolean isSumWithVariable(final Expression tree) {
        final Expression inner = tree instanceof Negation negation ? negation.operand() : tree;
        return inner instanceof BinaryOperation operation
                && (operation.operator() == Operator.ADD || operation.operator() == Operator.SUBTRACT)
                && hasVariable(operation);
    }

    /** {@return whether a variable appears anywhere in the tree} */
    private static boolean hasVariable(final Expression tree) {
        if (tree instanceof VariableReference) {
            return true;
        } else if (tree instanceof BinaryOperation operation) {
            return hasVariable(operation.left()) || hasVariable(operation.right());
        } else if (tree instanceof Negation negation) {
            return hasVariable(negation.operand());
        } else if (tree instanceof FunctionCall call) {
            return hasVariable(call.argument());
        }
        return false;
    }

    /**
     * {@return the inequality written in the given text, such as {@code "2x + 1 < 5"}, with a sign of
     * &lt;, &lt;=, &gt; or &gt;= and each side built as {@link #parseUnivariate} builds a
     * function, in the same variable} A side that is a constant is the constant polynomial, so
     * that {@link GeneralInequality#solve()} can solve inequalities between polynomials
     * and fractions of polynomials.
     * @param text the text to parse
     * @throws NullPointerException when the text is null
     * @throws ParseException when the text is not two valid expressions joined by one of those
     * signs, the sides have more than one variable between them, or a side is not a function of
     * one variable as {@link #parseUnivariate} describes
     */
    public static GeneralInequality parseInequality(final String text) {
        final Relation relation = ExpressionParser.parseRelation(text);
        if (relation.operator() == RelationOperator.EQUAL_TO) {
            throw new ParseException("Expected '<', '<=', '>' or '>=' in an inequality but found '='; "
                    + "parseEquation reads equations", text, relation.operatorIndex());
        }
        final String variable = onlyVariable(text, relation.left(), relation.right());
        return GeneralInequality.builder()
                .leftSide(polynomialIfConstant(new UnivariateBuilder(text, variable).fold(relation.left()), variable))
                .rightSide(polynomialIfConstant(new UnivariateBuilder(text, variable).fold(relation.right()), variable))
                .type(InequalityType.fromSymbol(relation.operator().symbol()))
                .build();
    }

    /**
     * {@return the conic written in the given text as an equation in x and y, such as
     * {@code "x^2 + y^2 - 4x + 6y = 3"}, in general form} Both sides may hold numbers, the
     * constants pi and e, x, y, +, -, *, division by a number and whole-number powers, as long as
     * no term has a degree higher than 2. Call {@link ConicEquation#shape()} for the curve.
     * @param text the text to parse
     * @throws NullPointerException when the text is null
     * @throws ParseException when the text is not two valid expressions joined by =, uses a
     * variable other than x and y, a function, division by an expression with a variable, a power
     * that is not a whole number, or a term of degree higher than 2, or has no x^2, xy or y^2 term
     * once both sides are brought to one side
     */
    public static ConicEquation parseConic(final String text) {
        final Relation relation = ExpressionParser.parseRelation(text);
        if (relation.operator() != RelationOperator.EQUAL_TO) {
            throw new ParseException("Expected '=' in a conic's equation but found '" + relation.operator().symbol()
                    + "'", text, relation.operatorIndex());
        }
        final QuadraticBuilder builder = new QuadraticBuilder(text);
        final double[][] left = builder.fold(relation.left());
        final double[][] right = builder.fold(relation.right());
        final double[] coefficients = new double[6];
        final int[][] terms = {{2, 0}, {1, 1}, {0, 2}, {1, 0}, {0, 1}, {0, 0}};
        for (int i = 0; i < terms.length; i++) {
            final double value = left[terms[i][0]][terms[i][1]] - right[terms[i][0]][terms[i][1]];
            if (!Double.isFinite(value)) {
                throw new ParseException("A coefficient of the conic is not a finite number", text, 0);
            }
            coefficients[i] = value;
        }
        if (coefficients[0] == 0 && coefficients[1] == 0 && coefficients[2] == 0) {
            throw new ParseException("A conic's equation needs an x^2, xy or y^2 term once both sides are "
                    + "brought together", text, relation.operatorIndex());
        }
        return new ConicEquation(coefficients[0], coefficients[1], coefficients[2], coefficients[3],
                coefficients[4], coefficients[5]);
    }

    private static UnivariateFunction polynomialIfConstant(final UnivariateFunction side, final String variable) {
        return side instanceof ConstantFunction constant
                ? PolynomialFunction
                .constant(constant.getValue(), UnivariateBuilder.NAME, variable)
                : side;
    }

    /** {@return the name of the one variable in the trees, or x when there is none} */
    private static String onlyVariable(final String text, final Expression... trees) {
        final String[] found = {null};
        final TreeFold<Boolean> finder = new TreeFold<>() {
            @Override
            protected Boolean leaf(final Expression node) {
                if (node instanceof VariableReference reference) {
                    final String name = reference.variable().getName();
                    if (found[0] == null) {
                        found[0] = name;
                    } else if (!found[0].equals(name)) {
                        throw new ParseException("A function of one variable can't have both " + found[0]
                                + " and " + name, text, node.start());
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
        };
        for (final Expression tree : trees) {
            finder.fold(tree);
        }
        return found[0] == null ? Variable.defaultVariable().getName() : found[0];
    }

    /** Builds the function of a tree, keeping the text for error messages. */
    private static final class Builder extends TreeFold<MultivariateFunction> {

        private final String input;

        Builder(final String input) {
            this.input = Objects.requireNonNull(input, "input");
        }

        MultivariateFunction build(final Expression root) {
            return fold(root);
        }

        @Override
        protected MultivariateFunction leaf(final Expression node) {
            if (node instanceof NumberLiteral number) {
                return MultivariateFunctions.constant(number.value());
            }
            if (node instanceof Constant constant) {
                return MultivariateFunctions.constant(constant.constant().value());
            }
            return MultivariateFunctions.variable(((VariableReference) node).variable());
        }

        @Override
        protected MultivariateFunction negation(final Negation node, final MultivariateFunction operand) {
            return negate(node, operand);
        }

        @Override
        protected MultivariateFunction call(final FunctionCall node, final MultivariateFunction argument) {
            return apply(node, argument);
        }

        @Override
        protected MultivariateFunction binary(final BinaryOperation node, final MultivariateFunction left,
                                    final MultivariateFunction right) {
            return switch (node.operator()) {
                case ADD -> combine(node, Operation.ADD, left, right);
                case SUBTRACT -> combine(node, Operation.SUBTRACT, left, right);
                case MULTIPLY -> combine(node, Operation.MULTIPLY, left, right);
                case DIVIDE -> divide(node, left, right);
                case POWER -> power(node, left, right);
            };
        }

        private MultivariateFunction negate(final Expression node, final MultivariateFunction operand) {
            if (isConstant(operand)) {
                return constant(node, -value(operand));
            }
            return MultivariateFunctions.product(MultivariateFunctions.constant(-1), operand);
        }

        private MultivariateFunction divide(final BinaryOperation node, final MultivariateFunction left,
                                            final MultivariateFunction right) {
            if (isConstant(right) && value(right) == 0) {
                throw new ParseException("Division by zero", input, node.right().start());
            }
            return combine(node, Operation.DIVIDE, left, right);
        }

        private MultivariateFunction combine(final Expression node, final Operation operation,
                                             final MultivariateFunction left, final MultivariateFunction right) {
            if (isConstant(left) && isConstant(right)) {
                final double l = value(left);
                final double r = value(right);
                return constant(node, switch (operation) {
                    case ADD -> l + r;
                    case SUBTRACT -> l - r;
                    case MULTIPLY -> l * r;
                    case DIVIDE -> l / r;
                });
            }
            return MultivariateFunctions.combine(operation, left, right);
        }

        private MultivariateFunction power(final Expression node, final MultivariateFunction base,
                                           final MultivariateFunction exponent) {
            if (isConstant(exponent)) {
                final double n = value(exponent);
                if (isConstant(base)) {
                    return constant(node, Math.pow(value(base), n));
                }
                return constantPower(node, base, n);
            }
            if (isConstant(base)) {
                final double b = value(base);
                if (!(b > 0)) {
                    throw new ParseException("A power with a variable exponent needs a positive base, not "
                            + MultivariateFunctions.formula(base), input, node.start());
                }
                return MultivariateFunctions.compose(exponential(b), exponent);
            }
            // f^g = e^(g ln f)
            return MultivariateFunctions.compose(exponential(Math.E),
                    MultivariateFunctions.product(exponent, MultivariateFunctions.compose(naturalLog(), base)));
        }

        private MultivariateFunction constantPower(final Expression node, final MultivariateFunction base,
                                                   final double n) {
            if (n == 0) {
                return MultivariateFunctions.constant(1);
            }
            if (n == Math.rint(n) && Math.abs(n) <= Integer.MAX_VALUE) {
                final MultivariateFunction positivePower = wholePower(node, base, (int) Math.abs(n));
                return n > 0 ? positivePower
                        : MultivariateFunctions.quotient(MultivariateFunctions.constant(1), positivePower);
            }
            if (n == 0.5) {
                return MultivariateFunctions.compose(squareRoot(), base);
            }
            // base^n = e^(n ln base)
            return MultivariateFunctions.compose(exponential(Math.E), MultivariateFunctions.product(
                    MultivariateFunctions.constant(n), MultivariateFunctions.compose(naturalLog(), base)));
        }

        /** base^n for a whole number n of at least 1 */
        private static MultivariateFunction wholePower(final Expression node, final MultivariateFunction base,
                                                       final int n) {
            if (n == 1) {
                return base;
            }
            if (((BinaryOperation) node).left() instanceof VariableReference reference) {
                final Variable variable = reference.variable();
                return new MultivariatePolynomial(variable.getName() + "^" + n, List.of(variable),
                        List.of(new MultivariatePolynomialTerm(Map.of(variable, (double) n), 1.0)));
            }
            return MultivariateFunctions.compose(new PolynomialFunction(
                    List.of(new PolynomialTerm(1, U.getName(), n)), "u^" + n, U.getName()), base);
        }

        private MultivariateFunction apply(final FunctionCall call, final MultivariateFunction argument) {
            final UnivariateFunction outer = outer(call.function());
            if (!isConstant(argument)) {
                return MultivariateFunctions.compose(outer, argument);
            }
            return constant(call, outer.evaluate(value(argument)));
        }

        private MultivariateFunction constant(final Expression node, final double value) {
            if (!Double.isFinite(value)) {
                throw notFinite(node);
            }
            return MultivariateFunctions.constant(value);
        }

        private ParseException notFinite(final Expression node) {
            return new ParseException(input.substring(node.start(), node.end()) + " is not a finite real number",
                    input, node.start());
        }

        private static boolean isConstant(final MultivariateFunction function) {
            return function.getVariables().isEmpty();
        }

        private static double value(final MultivariateFunction constant) {
            return constant.evaluate(Map.of());
        }

        /** u, the inner function of the functions of one variable */
        private static UnivariateFunction identity() {
            return new PolynomialFunction(
                    List.of(new io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials
                            .PolynomialTerm(1, U.getName(), 1)), U.getName(), U.getName());
        }

        /** {@return the function of one variable u that a function name stands for, such as sin u} */
        private static UnivariateFunction outer(final MathFunction function) {
            final String name = function.functionName();
            return switch (function) {
                case SIN -> trigonometric(name, TrigonometricFunctionType.SINE);
                case COS -> trigonometric(name, TrigonometricFunctionType.COSINE);
                case TAN -> trigonometric(name, TrigonometricFunctionType.TANGENT);
                case SEC -> trigonometric(name, TrigonometricFunctionType.SECANT);
                case CSC -> trigonometric(name, TrigonometricFunctionType.COSECANT);
                case COT -> trigonometric(name, TrigonometricFunctionType.COTANGENT);
                case ARCTAN -> ArcTangentFunction.builder().funcName(name).varName(U.getName())
                        .innerFunction(identity()).build();
                case EXP -> exponential(Math.E);
                case LN -> naturalLog();
                case LOG -> LogFunction.builder().funcName(name).varName(U.getName()).body(identity())
                        .base(10).build();
                case SQRT -> squareRoot();
                case ABS -> AbsoluteValueFunction.builder().funcName(name).varName(U.getName())
                        .innerFunction(identity()).build();
                case FLOOR -> new StepFunction(StepFunction.Rounding.DOWN, name, U.getName(), identity());
                case CEIL -> new StepFunction(StepFunction.Rounding.UP, name, U.getName(), identity());
            };
        }

        private static UnivariateFunction trigonometric(final String name, final TrigonometricFunctionType type) {
            return TrigonometricFunction.builder().funcName(name).varName(U.getName())
                    .trigonometricFunctionType(type).innerFunction(identity()).build();
        }

        private static UnivariateFunction exponential(final double base) {
            return ExponentialFunction.builder().funcName(base == Math.E ? "exp" : "pow").varName(U.getName())
                    .base(base).exponent(identity()).build();
        }

        private static UnivariateFunction naturalLog() {
            return new NaturalLogFunction("ln", U.getName(), identity());
        }

        private static UnivariateFunction squareRoot() {
            return new SquareRootFunction("sqrt", U.getName(), identity());
        }
    }
}
