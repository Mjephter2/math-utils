package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.ArcTangentFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.Constant;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;
import io.github.mjephter2.mathutils.parser.Expression.NumberLiteral;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds the function of one variable of a tree, see {@link Functions#parseUnivariate}.
 */
final class UnivariateBuilder extends TreeFold<Function> {

    /** The name of every function built. */
    static final String NAME = "f";

    /** The largest whole power of a function that is not a polynomial, built as a product. */
    static final int MAX_PRODUCT_POWER = 1000;

    private final String input;
    private final String variable;

    /**
     * @param input - the text, for error messages
     * @param variable - the name of the function's variable
     */
    UnivariateBuilder(final String input, final String variable) {
        this.input = input;
        this.variable = variable;
    }

    @Override
    Function leaf(final Expression node) {
        if (node instanceof NumberLiteral number) {
            return constant(number.value());
        }
        if (node instanceof Constant constant) {
            return constant(constant.constant().value());
        }
        return new PolynomialFunction(List.of(new PolynomialTerm(1, variable, 1)), NAME, variable);
    }

    @Override
    Function negation(final Negation node, final Function operand) {
        return multiply(node, constant(-1), operand);
    }

    @Override
    Function binary(final BinaryOperation node, final Function left, final Function right) {
        return switch (node.operator()) {
            case ADD -> add(node, left, right);
            case SUBTRACT -> add(node, left, multiply(node, constant(-1), right));
            case MULTIPLY -> multiply(node, left, right);
            case DIVIDE -> divide(node, left, right);
            case POWER -> power(node, left, right);
        };
    }

    @Override
    Function call(final FunctionCall node, final Function argument) {
        final Function result = switch (node.function()) {
            case SIN -> trigonometric(TrigonometricFunctionType.SINE, argument);
            case COS -> trigonometric(TrigonometricFunctionType.COSINE, argument);
            case TAN -> trigonometric(TrigonometricFunctionType.TANGENT, argument);
            case SEC -> trigonometric(TrigonometricFunctionType.SECANT, argument);
            case CSC -> trigonometric(TrigonometricFunctionType.COSECANT, argument);
            case COT -> trigonometric(TrigonometricFunctionType.COTANGENT, argument);
            case ARCTAN -> ArcTangentFunction.builder().funcName(NAME).varName(variable).innerFunction(argument)
                    .build();
            case EXP -> exponential(Math.E, argument);
            case LN -> new NaturalLogFunction(NAME, variable, argument);
            case LOG -> LogFunction.builder().funcName(NAME).varName(variable).body(argument).base(10).build();
            case SQRT -> new SquareRootFunction(NAME, variable, argument);
            case ABS -> AbsoluteValueFunction.builder().funcName(NAME).varName(variable).innerFunction(argument)
                    .build();
        };
        return argument instanceof ConstantFunction ? constant(node, result.evaluate()) : result;
    }

    private Function add(final Expression node, final Function left, final Function right) {
        if (left instanceof ConstantFunction && right instanceof ConstantFunction) {
            return constant(node, left.evaluate() + right.evaluate());
        }
        if (isZero(left)) {
            return right;
        }
        if (isZero(right)) {
            return left;
        }
        if (isPolynomial(left) && isPolynomial(right)) {
            return polynomial(left).add(polynomial(right));
        }
        final List<CompositeFunction> terms = new ArrayList<>();
        addTerms(terms, left);
        addTerms(terms, right);
        return new ComplexFunction(NAME, variable, terms, false);
    }

    private void addTerms(final List<CompositeFunction> terms, final Function function) {
        if (function instanceof ComplexFunction sum) {
            terms.addAll(sum.getFunctions());
        } else if (function instanceof CompositeFunction product) {
            terms.add(product);
        } else {
            terms.add(new CompositeFunction(NAME, List.of(function instanceof ConstantFunction
                    ? polynomial(function) : function)));
        }
    }

    private Function multiply(final Expression node, final Function left, final Function right) {
        if (left instanceof ConstantFunction && right instanceof ConstantFunction) {
            return constant(node, left.evaluate() * right.evaluate());
        }
        if (isZero(left) || isZero(right)) {
            return constant(0);
        }
        if (isOne(left)) {
            return right;
        }
        if (isOne(right)) {
            return left;
        }
        if (isPolynomial(left) && isPolynomial(right)) {
            return polynomial(left).multiplyBy(polynomial(right));
        }
        final List<Function> factors = new ArrayList<>();
        addFactors(factors, left);
        addFactors(factors, right);
        // the first factor names the product's variable, so a constant goes last
        factors.sort((a, b) -> Boolean.compare(a instanceof ConstantFunction, b instanceof ConstantFunction));
        return new CompositeFunction(NAME, factors);
    }

    private static void addFactors(final List<Function> factors, final Function function) {
        if (function instanceof CompositeFunction product) {
            factors.addAll(product.getConstantFunctions());
            factors.addAll(product.getPolynomialFactors());
            factors.addAll(product.getRadicalFactors());
            factors.addAll(product.getRationalFunctions());
            factors.addAll(product.getExponentialFunctions());
            factors.addAll(product.getTrigonometricFunctions());
            factors.addAll(product.getOthers());
        } else {
            factors.add(function);
        }
    }

    private Function divide(final BinaryOperation node, final Function left, final Function right) {
        if (right instanceof ConstantFunction divisor) {
            if (divisor.evaluate() == 0) {
                throw new ParseException("Division by zero", input, node.right().start());
            }
            return multiply(node, constant(1 / divisor.evaluate()), left);
        }
        if (isZero(left)) {
            return left;
        }
        return RationalFunction.builder().funcName(NAME).varName(variable)
                .numerator(left instanceof ConstantFunction ? polynomial(left) : left).denominator(right).build();
    }

    private Function power(final BinaryOperation node, final Function base, final Function exponent) {
        if (exponent instanceof ConstantFunction) {
            final double n = exponent.evaluate();
            if (base instanceof ConstantFunction) {
                return constant(node, Math.pow(base.evaluate(), n));
            }
            return constantPower(node, base, n);
        }
        if (base instanceof ConstantFunction && base.evaluate() > 0) {
            return exponential(base.evaluate(), exponent);
        }
        throw unsupported(node, "a power with a variable exponent needs a positive constant base");
    }

    private Function constantPower(final BinaryOperation node, final Function base, final double n) {
        if (n == 0) {
            return constant(1);
        }
        if (n == 0.5) {
            return new SquareRootFunction(NAME, variable, base);
        }
        if (n != Math.rint(n) || Math.abs(n) > Integer.MAX_VALUE) {
            throw unsupported(node, "a power of a variable needs a whole-number exponent or 0.5");
        }
        final int whole = (int) Math.abs(n);
        final Function positive;
        if (isPolynomial(base)) {
            positive = polynomialPower(polynomial(base), whole);
        } else if (whole <= MAX_PRODUCT_POWER) {
            Function product = constant(1);
            for (int i = 0; i < whole; i++) {
                product = multiply(node, product, base);
            }
            positive = product;
        } else {
            throw unsupported(node, "a power of a function that is not a polynomial needs an exponent of at most "
                    + MAX_PRODUCT_POWER);
        }
        if (n > 0) {
            return positive;
        }
        if (isZero(positive)) {
            throw new ParseException("Division by zero", input, node.start());
        }
        return RationalFunction.builder().funcName(NAME).varName(variable).numerator(polynomial(constant(1)))
                .denominator(positive).build();
    }

    /** p^n by repeated squaring */
    private PolynomialFunction polynomialPower(final PolynomialFunction p, final int n) {
        PolynomialFunction result = polynomial(constant(1));
        PolynomialFunction square = p;
        for (int remaining = n; remaining > 0; remaining >>= 1) {
            if ((remaining & 1) == 1) {
                result = result.multiplyBy(square);
            }
            if (remaining > 1) {
                square = square.multiplyBy(square);
            }
        }
        return result;
    }

    private Function trigonometric(final TrigonometricFunctionType type, final Function argument) {
        return TrigonometricFunction.builder().funcName(NAME).varName(variable).trigonometricFunctionType(type)
                .innerFunction(argument).build();
    }

    private Function exponential(final double base, final Function exponent) {
        return ExponentialFunction.builder().funcName(NAME).varName(variable).base(base).exponent(exponent).build();
    }

    private ParseException unsupported(final Expression node, final String reason) {
        return new ParseException("A function of one variable can't hold " + input.substring(node.start(), node.end())
                + ": " + reason + "; Functions.parse can", input, node.start());
    }

    private Function constant(final Expression node, final double value) {
        if (!Double.isFinite(value)) {
            throw new ParseException(input.substring(node.start(), node.end()) + " is not a finite real number",
                    input, node.start());
        }
        return constant(value);
    }

    private static Function constant(final double value) {
        return ConstantFunction.builder().funcName(NAME).value(value + 0.0).build();
    }

    private static boolean isPolynomial(final Function function) {
        return function instanceof PolynomialFunction || function instanceof ConstantFunction;
    }

    private PolynomialFunction polynomial(final Function function) {
        return function instanceof PolynomialFunction polynomial ? polynomial
                : PolynomialFunction.constant(function.evaluate(), NAME, variable);
    }

    private static boolean isZero(final Function function) {
        return function instanceof ConstantFunction constant ? constant.evaluate() == 0
                : function instanceof PolynomialFunction polynomial && polynomial.isZeroFunction();
    }

    private static boolean isOne(final Function function) {
        return function instanceof ConstantFunction constant && constant.evaluate() == 1;
    }
}
