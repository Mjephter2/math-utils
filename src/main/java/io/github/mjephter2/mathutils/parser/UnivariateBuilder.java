package io.github.mjephter2.mathutils.parser;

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
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.StepFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.ArcTangentFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.internal.TreeFold;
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
final class UnivariateBuilder extends TreeFold<UnivariateFunction> {

    /** The name of every function built. */
    static final String NAME = "f";

    /** The largest whole power of a function that is not a polynomial, built as a product. */
    static final int MAX_PRODUCT_POWER = 1000;
    /** the largest root a fractional exponent can take: x^(1/100) is read, x^(1/101) is not */
    static final int MAX_ROOT_INDEX = 100;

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
    protected UnivariateFunction leaf(final Expression node) {
        if (node instanceof NumberLiteral number) {
            return constant(number.value());
        }
        if (node instanceof Constant constant) {
            return constant(constant.constant().value());
        }
        return new PolynomialFunction(List.of(new PolynomialTerm(1, variable, 1)), NAME, variable);
    }

    @Override
    protected UnivariateFunction negation(final Negation node, final UnivariateFunction operand) {
        return multiply(node, constant(-1), operand);
    }

    @Override
    protected UnivariateFunction binary(final BinaryOperation node, final UnivariateFunction left, final UnivariateFunction right) {
        return switch (node.operator()) {
            case ADD -> add(node, left, right);
            case SUBTRACT -> add(node, left, multiply(node, constant(-1), right));
            case MULTIPLY -> multiply(node, left, right);
            case DIVIDE -> divide(node, left, right);
            case POWER -> power(node, left, right);
        };
    }

    @Override
    protected UnivariateFunction call(final FunctionCall node, final UnivariateFunction argument) {
        final UnivariateFunction result = switch (node.function()) {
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
            case FLOOR -> new StepFunction(StepFunction.Rounding.DOWN, NAME, variable, argument);
            case CEIL -> new StepFunction(StepFunction.Rounding.UP, NAME, variable, argument);
        };
        return argument instanceof ConstantFunction ? constant(node, result.evaluate(0.0)) : result;
    }

    private UnivariateFunction add(final Expression node, final UnivariateFunction left, final UnivariateFunction right) {
        if (left instanceof ConstantFunction && right instanceof ConstantFunction) {
            return constant(node, left.evaluate(0.0) + right.evaluate(0.0));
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
        return new ComplexFunction(NAME, variable, terms);
    }

    private void addTerms(final List<CompositeFunction> terms, final UnivariateFunction function) {
        if (function instanceof ComplexFunction sum) {
            terms.addAll(sum.getFunctions());
        } else if (function instanceof CompositeFunction product) {
            terms.add(product);
        } else {
            terms.add(new CompositeFunction(NAME, List.of(function instanceof ConstantFunction
                    ? polynomial(function) : function)));
        }
    }

    private UnivariateFunction multiply(final Expression node, final UnivariateFunction left, final UnivariateFunction right) {
        if (left instanceof ConstantFunction && right instanceof ConstantFunction) {
            return constant(node, left.evaluate(0.0) * right.evaluate(0.0));
        }
        if (isZero(left) && isDefinedEverywhere(right) || isZero(right) && isDefinedEverywhere(left)) {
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
        final List<UnivariateFunction> factors = new ArrayList<>();
        addFactors(factors, left);
        addFactors(factors, right);
        // the first factor names the product's variable, so a constant goes last
        factors.sort((a, b) -> Boolean.compare(a instanceof ConstantFunction, b instanceof ConstantFunction));
        return new CompositeFunction(NAME, factors);
    }

    private static void addFactors(final List<UnivariateFunction> factors, final UnivariateFunction function) {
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

    private UnivariateFunction divide(final BinaryOperation node, final UnivariateFunction left, final UnivariateFunction right) {
        if (right instanceof ConstantFunction divisor) {
            if (divisor.evaluate(0.0) == 0) {
                throw new ParseException("Division by zero", input, node.right().start());
            }
            return multiply(node, constant(1 / divisor.evaluate(0.0)), left);
        }
        return RationalFunction.builder().funcName(NAME).varName(variable)
                .numerator(left instanceof ConstantFunction ? polynomial(left) : left).denominator(right).build();
    }

    private UnivariateFunction power(final BinaryOperation node, final UnivariateFunction base, final UnivariateFunction exponent) {
        if (exponent instanceof ConstantFunction) {
            final double n = exponent.evaluate(0.0);
            if (base instanceof ConstantFunction) {
                return constant(node, Math.pow(base.evaluate(0.0), n));
            }
            return constantPower(node, base, n);
        }
        if (base instanceof ConstantFunction && base.evaluate(0.0) > 0) {
            return exponential(base.evaluate(0.0), exponent);
        }
        throw unsupported(node, "a power with a variable exponent needs a positive constant base");
    }

    private UnivariateFunction constantPower(final BinaryOperation node, final UnivariateFunction base, final double n) {
        if (n == 0) {
            // 0·base + 1 is 1, but only where the base is defined
            return add(node, multiply(node, constant(0), base), constant(1));
        }
        if (n != Math.rint(n)) {
            return rootPower(node, base, n);
        }
        if (Math.abs(n) > Integer.MAX_VALUE) {
            throw unsupported(node, "a power of a variable needs a whole-number exponent of at most "
                    + Integer.MAX_VALUE);
        }
        final int whole = (int) Math.abs(n);
        final UnivariateFunction positive;
        if (isPolynomial(base)) {
            positive = polynomialPower(polynomial(base), whole);
        } else if (whole <= MAX_PRODUCT_POWER) {
            UnivariateFunction product = constant(1);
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

    /**
     * {@return base^(p/q) as the qth root of base^p, the real root: x^(1/3) is ∛x, x^(2/3) is ∛(x²) and
     * x^(-1/2) is 1/√x} The exponent must be a fraction whose denominator q is at most
     * {@link #MAX_ROOT_INDEX}, in lowest terms.
     */
    private UnivariateFunction rootPower(final BinaryOperation node, final UnivariateFunction base, final double n) {
        for (int q = 2; q <= MAX_ROOT_INDEX; q++) {
            final double p = Math.rint(n * q);
            // the parser may divide as p·(1/q), so the exponent can be an ulp or two from p/q
            if (Math.abs(p / q - n) <= 2 * Math.ulp(n)) {
                final UnivariateFunction body = constantPower(node, base, Math.abs(p));
                final UnivariateFunction root = q == 2 ? new SquareRootFunction(NAME, variable, body)
                        : RadicalFunction.builder().funcName(NAME).varName(variable).rootIndex(q).body(body).build();
                if (p > 0) {
                    return root;
                }
                if (isZero(body)) {
                    throw new ParseException("Division by zero", input, node.start());
                }
                return RationalFunction.builder().funcName(NAME).varName(variable)
                        .numerator(polynomial(constant(1))).denominator(root).build();
            }
        }
        throw unsupported(node, "a power of a variable needs a whole-number exponent or a fraction with a denominator"
                + " of at most " + MAX_ROOT_INDEX);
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

    private UnivariateFunction trigonometric(final TrigonometricFunctionType type, final UnivariateFunction argument) {
        return TrigonometricFunction.builder().funcName(NAME).varName(variable).trigonometricFunctionType(type)
                .innerFunction(argument).build();
    }

    private UnivariateFunction exponential(final double base, final UnivariateFunction exponent) {
        return ExponentialFunction.builder().funcName(NAME).varName(variable).base(base).exponent(exponent).build();
    }

    private ParseException unsupported(final Expression node, final String reason) {
        return new ParseException("A function of one variable can't hold " + input.substring(node.start(), node.end())
                + ": " + reason + "; Functions.parse can", input, node.start());
    }

    private UnivariateFunction constant(final Expression node, final double value) {
        if (!Double.isFinite(value)) {
            throw new ParseException(input.substring(node.start(), node.end()) + " is not a finite real number",
                    input, node.start());
        }
        return constant(value);
    }

    private static UnivariateFunction constant(final double value) {
        return ConstantFunction.builder().funcName(NAME).value(value + 0.0).build();
    }

    private static boolean isPolynomial(final UnivariateFunction function) {
        return function instanceof PolynomialFunction || function instanceof ConstantFunction;
    }

    private PolynomialFunction polynomial(final UnivariateFunction function) {
        return function instanceof PolynomialFunction polynomial ? polynomial
                : PolynomialFunction.constant(function.evaluate(0.0), NAME, variable);
    }

    private static boolean isZero(final UnivariateFunction function) {
        return function instanceof ConstantFunction constant ? constant.evaluate(0.0) == 0
                : function instanceof PolynomialFunction polynomial && polynomial.isZeroFunction();
    }

    /**
     * {@return whether the function is known to have a value at every real number, so that 0 times it
     * is just 0, while 0·ln(x) has no value where ln(x) has none}
     */
    private static boolean isDefinedEverywhere(final UnivariateFunction function) {
        try {
            return isPolynomial(function) || function.getDomain().isAll();
        } catch (final UnsupportedOperationException e) {
            return false; // the domain cannot be worked out, as for 1/sin(x)
        }
    }

    private static boolean isOne(final UnivariateFunction function) {
        return function instanceof ConstantFunction constant && constant.evaluate(0.0) == 1;
    }
}
