package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.combinations.CombinedFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.combinations.ComposedFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariateConstant;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomial;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariatePolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.StepFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.ArcTangentFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.Constant;
import io.github.mjephter2.mathutils.parser.Expression.FunctionCall;
import io.github.mjephter2.mathutils.parser.Expression.Negation;
import io.github.mjephter2.mathutils.parser.Expression.NumberLiteral;
import io.github.mjephter2.mathutils.parser.Expression.VariableReference;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Writes a function the way a person would, with exact numbers: the antiderivative of x² + 1/3
 * is {@code x^3/3 + x/3}, the derivative of x·eˣ is {@code e^x + x*e^x}, and the derivative of
 * √x is {@code sqrt(x)/(2*x)}.
 *
 * <p>The function is turned into a sum of terms, each a number times factors. Along the way a
 * factor of 1 is dropped, numbers are multiplied together, equal factors are gathered into
 * powers (x · x is x², x / x² is 1/x), like terms are added (2x² - x² is x²), and a coefficient
 * that is a decimal is written as the fraction or root it stands for ({@link ExactNumber#recognize(double)}),
 * or as a multiple of π or e. The number e is written {@code e}, a logarithm to base e
 * {@code ln} and to base 10 {@code log}.</p>
 *
 * <p>Products of sums are not multiplied out, so (x + 1)(x - 1) stays as it is.</p>
 *
 * <p>Functions of several variables, such as those {@link Functions#parse(String)} reads and
 * their partial derivatives, are written the same way: a function of one variable composed
 * with another function, such as sin u with u = x*y, is written with that function in place of
 * u (sin(x*y)), and the terms of a polynomial in several variables are written highest degree
 * first (x^2 + x*y + y^2).</p>
 */
public final class FormulaWriter {

    /** The largest denominator of a fraction written as a fraction. */
    private static final long SIMPLE_DENOMINATOR = 1000;

    /** The most significant digits of a decimal that is written as it was typed. */
    private static final int TYPED_DIGITS = 12;

    /** How close a base must be to e to be written as e. */
    private static final double E_TOLERANCE = 1e-9;

    private FormulaWriter() {
    }

    /**
     * {@return the function as a syntax tree, read back from {@link #text(UnivariateFunction)}}
     * @param function the function; never null
     * @throws NullPointerException when the function is null
     * @throws UnsupportedOperationException when the function is a piecewise function or a kind
     *     this class does not know
     */
    public static Expression tree(final UnivariateFunction function) {
        return tree((MultivariateFunction) function);
    }

    /**
     * {@return the function's expression as text in the syntax {@link ExpressionParser} reads,
     * such as {@code x^3/3 + x/3}}
     * @param function the function; never null
     * @throws NullPointerException when the function is null
     * @throws UnsupportedOperationException when the function is a piecewise function or a kind
     *     this class does not know
     */
    public static String text(final UnivariateFunction function) {
        return text((MultivariateFunction) function);
    }

    /**
     * {@return the function's expression as LaTeX, such as {@code \frac{x^{3}}{3} + \frac{x}{3}}}
     * @param function the function; never null
     * @throws NullPointerException when the function is null
     * @throws UnsupportedOperationException when the function is a piecewise function or a kind
     *     this class does not know
     */
    public static String latex(final UnivariateFunction function) {
        return latex((MultivariateFunction) function);
    }

    /**
     * {@return the function of several variables as a syntax tree, read back from
     * {@link #text(MultivariateFunction)}}
     * @param function the function; never null
     * @throws NullPointerException when the function is null
     * @throws UnsupportedOperationException when the function, or a part of it, is a kind this
     *     class does not know
     * @since 2.0.0
     */
    public static Expression tree(final MultivariateFunction function) {
        return ExpressionParser.parse(text(function));
    }

    /**
     * {@return the function of several variables as text in the syntax {@link ExpressionParser}
     * reads, such as {@code 2*x*y + cos(x*y)*y} for a function that {@link Functions#parse(String)}
     * read, or one of its partial derivatives}
     * @param function the function; never null
     * @throws NullPointerException when the function is null
     * @throws UnsupportedOperationException when the function, or a part of it, is a kind this
     *     class does not know
     * @since 2.0.0
     */
    public static String text(final MultivariateFunction function) {
        return ExpressionPrinter.print(expression(function));
    }

    /**
     * {@return the function of several variables as LaTeX, such as {@code 2 x y}}
     * @param function the function; never null
     * @throws NullPointerException when the function is null
     * @throws UnsupportedOperationException when the function, or a part of it, is a kind this
     *     class does not know
     * @since 2.0.0
     */
    public static String latex(final MultivariateFunction function) {
        return LatexPrinter.print(tree(function));
    }

    private static Expression expression(final MultivariateFunction function) {
        Objects.requireNonNull(function, "function");
        return sum(function, Map.of()).toExpression();
    }

    /** A factor raised to a whole power; a negative power puts it under the fraction bar. */
    private record Factor(Expression base, String key, int power) {
        static Factor of(final Expression base) {
            return new Factor(base, ExpressionPrinter.print(base), 1);
        }

        Factor withPower(final int newPower) {
            return new Factor(this.base, this.key, newPower);
        }

        Expression toExpression() {
            final int size = Math.abs(this.power);
            return size == 1 ? this.base : node(Operator.POWER, this.base, literal(BigInteger.valueOf(size)));
        }
    }

    /** A number times factors, with equal factors gathered into one power. */
    private record Term(ExactNumber coefficient, List<Factor> factors) {

        static Term number(final ExactNumber value) {
            return new Term(value, List.of());
        }

        static Term of(final ExactNumber coefficient, final List<Factor> factors) {
            final Map<String, Factor> gathered = new LinkedHashMap<>();
            for (final Factor factor : factors) {
                gathered.merge(factor.key(), factor, (a, b) -> a.withPower(a.power() + b.power()));
            }
            return new Term(coefficient, gathered.values().stream().filter(factor -> factor.power() != 0).toList());
        }

        Term times(final Term other) {
            final List<Factor> all = new ArrayList<>(this.factors);
            all.addAll(other.factors);
            return of(this.coefficient.multiply(other.coefficient), all);
        }

        Term reciprocal() {
            return of(ExactNumber.ONE.divide(this.coefficient),
                    this.factors.stream().map(factor -> factor.withPower(-factor.power())).toList());
        }

        /** {@return what like terms share: the factors and their powers} */
        String signature() {
            return this.factors.stream().map(factor -> factor.key() + "^" + factor.power()).sorted()
                    .collect(Collectors.joining(" "));
        }

        boolean isOne() {
            return this.factors.isEmpty() && this.coefficient.equals(ExactNumber.ONE);
        }

        /** {@return the term without its sign; the sign is written by the sum} */
        Expression toExpression() {
            final ExactNumber size = this.coefficient.doubleValue() < 0 ? this.coefficient.negate() : this.coefficient;
            final List<Expression> top = new ArrayList<>();
            final List<Expression> bottom = new ArrayList<>();
            final Expression coefficientTop = coefficientTop(size);
            final boolean hasTopFactors = this.factors.stream().anyMatch(factor -> factor.power() > 0);
            if (!(isUnit(coefficientTop) && hasTopFactors)) {
                top.add(coefficientTop);
            }
            if (!size.denominator().equals(BigInteger.ONE)) {
                bottom.add(literal(size.denominator()));
            }
            for (final Factor factor : inWrittenOrder(this.factors)) {
                (factor.power() > 0 ? top : bottom).add(factor.toExpression());
            }
            final Expression numerator = product(top);
            return bottom.isEmpty() ? numerator : node(Operator.DIVIDE, numerator, product(bottom));
        }

        /**
         * {@return the factors in the order they are written: numbers such as π or ln(2) first,
         * then the variables by name, then the rest, as in pi*x*y*cos(x*y)}
         */
        private static List<Factor> inWrittenOrder(final List<Factor> factors) {
            final List<Factor> sorted = new ArrayList<>();
            factors.stream().filter(factor -> !hasVariable(factor.base())).forEach(sorted::add);
            factors.stream().filter(factor -> factor.base() instanceof VariableReference)
                    .sorted(Comparator.comparing(Factor::key)).forEach(sorted::add);
            factors.stream().filter(factor -> hasVariable(factor.base()) && !(factor.base() instanceof VariableReference))
                    .forEach(sorted::add);
            return sorted;
        }

        /**
         * {@return the term with its sign: a minus on its first factor (-3x²), or before the whole
         * fraction (-x³/6)}
         */
        Expression toSignedExpression() {
            final Expression unsigned = toExpression();
            if (!isNegative()) {
                return unsigned;
            }
            if (unsigned instanceof BinaryOperation operation && operation.operator() == Operator.MULTIPLY) {
                return node(Operator.MULTIPLY, negateFirst(operation.left()), operation.right());
            }
            return new Negation(unsigned, 0, 1);
        }

        private static Expression negateFirst(final Expression expression) {
            if (expression instanceof BinaryOperation operation && operation.operator() == Operator.MULTIPLY) {
                return node(Operator.MULTIPLY, negateFirst(operation.left()), operation.right());
            }
            return new Negation(expression, 0, 1);
        }

        boolean isNegative() {
            return this.coefficient.doubleValue() < 0;
        }
    }

    /** A sum of terms, with like terms added and zero terms left out. */
    private record Sum(List<Term> terms) {

        static Sum of(final List<Term> terms) {
            final Map<String, Term> combined = new LinkedHashMap<>();
            for (final Term term : terms) {
                combined.merge(term.signature(), term,
                        (a, b) -> new Term(a.coefficient().add(b.coefficient()), a.factors()));
            }
            return new Sum(combined.values().stream().filter(term -> term.coefficient().signum() != 0).toList());
        }

        static Sum of(final Term term) {
            return of(List.of(term));
        }

        Sum plus(final Sum other) {
            final List<Term> all = new ArrayList<>(this.terms);
            all.addAll(other.terms);
            return of(all);
        }

        /** {@return the sum to a whole power, as one power when it has several terms: (x + y)²} */
        Sum power(final int exponent) {
            Sum result = of(Term.number(ExactNumber.ONE));
            Sum square = this;
            for (int n = Math.abs(exponent); n > 0; n >>= 1) {
                if ((n & 1) == 1) {
                    result = result.times(square);
                }
                if (n > 1) {
                    square = square.times(square);
                }
            }
            return exponent < 0 ? of(Term.number(ExactNumber.ONE)).dividedBy(result) : result;
        }

        Sum times(final Sum other) {
            if (this.terms.isEmpty() || other.terms.isEmpty()) {
                return of(List.of());
            }
            if (this.terms.size() == 1 && other.terms.size() == 1) {
                return of(this.terms.get(0).times(other.terms.get(0)));
            }
            if (this.terms.size() == 1 && this.terms.get(0).isOne()) {
                return other;
            }
            return of(this.asTerm().times(other.asTerm()));
        }

        /** {@return the sum as one term: itself when it has one term, else 1 times the whole sum} */
        Term asTerm() {
            return this.terms.size() == 1 ? this.terms.get(0)
                    : new Term(ExactNumber.ONE, List.of(Factor.of(this.toExpression())));
        }

        Sum dividedBy(final Sum other) {
            if (other.terms.isEmpty()) {
                throw new ArithmeticException("A fraction's denominator is 0");
            }
            final Term divisor = other.terms.size() == 1 ? other.terms.get(0)
                    : new Term(ExactNumber.ONE, List.of(Factor.of(other.toExpression()).withPower(-1)));
            final Term reciprocal = other.terms.size() == 1 ? divisor.reciprocal() : divisor;
            if (this.terms.size() > 1 && reciprocal.factors().isEmpty()) {
                // a sum over a number: each term over the number
                return of(this.terms.stream().map(term -> term.times(reciprocal)).toList());
            }
            return of(this.asTerm().times(reciprocal));
        }

        Expression toExpression() {
            if (this.terms.isEmpty()) {
                return literal(BigInteger.ZERO);
            }
            final Term first = this.terms.get(0);
            Expression result = first.toSignedExpression();
            for (final Term term : this.terms.subList(1, this.terms.size())) {
                result = node(term.isNegative() ? Operator.SUBTRACT : Operator.ADD, result, term.toExpression());
            }
            return result;
        }
    }

    /**
     * {@return the function as a sum of terms, with each variable named in the map replaced by
     * the sum it stands for: the u of sin u composed with x*y is x*y}
     */
    private static Sum sum(final MultivariateFunction function, final Map<String, Sum> values) {
        if (function instanceof CombinedFunction combined) {
            return combined(combined, values);
        } else if (function instanceof ComposedFunction composed) {
            final Map<String, Sum> inner = new LinkedHashMap<>(values);
            composed.getSubstitutions().forEach((variable, part) -> inner.put(variable.getName(), sum(part, values)));
            return sum(composed.getOuter(), inner);
        } else if (function instanceof MultivariatePolynomial polynomial) {
            return multivariatePolynomial(polynomial, values);
        } else if (function instanceof MultivariateConstant constant) {
            return Sum.of(numberTerm(constant.getValue()));
        } else if (function instanceof ConstantFunction constant) {
            return Sum.of(numberTerm(constant.getValue()));
        } else if (function instanceof PolynomialFunction polynomial) {
            return polynomial(polynomial, values);
        } else if (function instanceof ComplexFunction complex) {
            return Sum.of(complex.getFunctions().stream().flatMap(part -> sum(part, values).terms().stream()).toList());
        } else if (function instanceof CompositeFunction composite) {
            return product(composite, values);
        } else if (function instanceof RationalFunction quotient) {
            return sum(quotient.getNumerator(), values).dividedBy(sum(quotient.getDenominator(), values));
        } else if (function instanceof ExponentialFunction exponential) {
            return exponential(exponential, values);
        } else if (function instanceof LogFunction log) {
            return logarithm(log, values);
        } else if (function instanceof RadicalFunction radical) {
            return radical(radical, values);
        } else if (function instanceof TrigonometricFunction trigonometric) {
            final MathFunction name = MathFunction.valueOf(switch (trigonometric.getTrigonometricFunctionType()) {
                case SINE -> "SIN";
                case COSINE -> "COS";
                case TANGENT -> "TAN";
                case SECANT -> "SEC";
                case COSECANT -> "CSC";
                case COTANGENT -> "COT";
            });
            return call(name, trigonometric.getInnerFunction(), values);
        } else if (function instanceof ArcTangentFunction arcTangent) {
            return call(MathFunction.ARCTAN, arcTangent.getInnerFunction(), values);
        } else if (function instanceof AbsoluteValueFunction absolute) {
            return call(MathFunction.ABS, absolute.getInnerFunction(), values);
        } else if (function instanceof StepFunction step) {
            return call(step.getRounding() == StepFunction.Rounding.DOWN ? MathFunction.FLOOR : MathFunction.CEIL,
                    step.getInnerFunction(), values);
        } else if (function instanceof UnivariateFunction univariate) {
            throw new UnsupportedOperationException("No formula is written for a " + univariate.getFuncType()
                    + " function");
        }
        throw new UnsupportedOperationException("No formula is written for a "
                + function.getClass().getSimpleName());
    }

    private static Sum combined(final CombinedFunction combined, final Map<String, Sum> values) {
        final Sum left = sum(combined.getLeft(), values);
        final Sum right = sum(combined.getRight(), values);
        return switch (combined.getOperation()) {
            case ADD -> left.plus(right);
            case SUBTRACT -> left.plus(right.times(Sum.of(Term.number(ExactNumber.ONE.negate()))));
            case MULTIPLY -> left.times(right);
            case DIVIDE -> left.dividedBy(right);
        };
    }

    /** {@return the variable, or the sum it stands for} */
    private static Sum variable(final String name, final Map<String, Sum> values) {
        final Sum value = values.get(name);
        return value != null ? value : Sum.of(Term.of(ExactNumber.ONE, List.of(Factor.of(variable(name)))));
    }

    private static Sum polynomial(final PolynomialFunction polynomial, final Map<String, Sum> values) {
        final Sum variable = variable(polynomial.getVarName(), values);
        final List<Term> terms = new ArrayList<>();
        for (final PolynomialTerm term : polynomial.getTerms()) {
            terms.addAll(Sum.of(numberTerm(term.getCoefficient())).times(variable.power(term.getExponent())).terms());
        }
        return Sum.of(terms);
    }

    /**
     * {@return the polynomial's terms, those of highest degree first, and among those of one degree
     * the one with the higher power of the first variable first (x² before x·y before y²)}
     */
    private static Sum multivariatePolynomial(final MultivariatePolynomial polynomial,
                                              final Map<String, Sum> values) {
        Comparator<Map<Variable, Double>> order = Comparator.comparingDouble(
                (Map<Variable, Double> powers) -> powers.values().stream().mapToDouble(Double::doubleValue).sum()).reversed();
        final List<Variable> variables = polynomial.getTerms().stream()
                .flatMap(term -> term.getVariableToExponentMap().keySet().stream()).distinct().sorted().toList();
        for (final Variable variable : variables) {
            order = order.thenComparing(Comparator.comparingDouble(
                    (Map<Variable, Double> powers) -> powers.getOrDefault(variable, 0.0)).reversed());
        }
        final List<Term> terms = new ArrayList<>();
        for (final MultivariatePolynomialTerm term : polynomial.getTerms().stream()
                .sorted(Comparator.comparing(MultivariatePolynomialTerm::getVariableToExponentMap, order)).toList()) {
            Sum product = Sum.of(numberTerm(term.getCoefficient()));
            for (final Map.Entry<Variable, Double> power : term.getVariableToExponentMap().entrySet()) {
                product = product.times(power(variable(power.getKey().getName(), values), power.getValue()));
            }
            terms.addAll(product.terms());
        }
        return Sum.of(terms);
    }

    /** {@return the sum raised to the power: a whole power multiplied out of its factors, any other written as a power} */
    private static Sum power(final Sum base, final double exponent) {
        if (exponent == Math.rint(exponent)) {
            return base.power((int) exponent);
        }
        final Expression power = node(Operator.POWER, base.toExpression(), Sum.of(numberTerm(exponent)).toExpression());
        return Sum.of(Term.of(ExactNumber.ONE, List.of(Factor.of(power))));
    }

    private static Sum product(final CompositeFunction composite, final Map<String, Sum> values) {
        Sum result = Sum.of(Term.number(ExactNumber.ONE));
        for (final UnivariateFunction factor : Stream.of(composite.getConstantFunctions(),
                        composite.getPolynomialFactors(), composite.getRadicalFactors(),
                        composite.getExponentialFunctions(), composite.getRationalFunctions(),
                        composite.getTrigonometricFunctions(), composite.getOthers())
                .flatMap(List::stream).toList()) {
            result = result.times(sum(factor, values));
        }
        return result;
    }

    private static Sum exponential(final ExponentialFunction exponential, final Map<String, Sum> values) {
        final boolean natural = Math.abs(exponential.getBase() - Math.E) < E_TOLERANCE;
        final Expression base = natural ? new Constant(MathConstant.E, 0, 1)
                : Sum.of(numberTerm(exponential.getBase())).toExpression();
        final Sum exponent = sum(exponential.getExponent(), values);
        return Sum.of(Term.of(ExactNumber.ONE, List.of(Factor.of(node(Operator.POWER, base, exponent.toExpression())))));
    }

    private static Sum logarithm(final LogFunction log, final Map<String, Sum> values) {
        final Expression body = sum(log.getBody(), values).toExpression();
        final double base = log.getBase();
        if (Math.abs(base - Math.E) < E_TOLERANCE) {
            return Sum.of(Term.of(ExactNumber.ONE, List.of(Factor.of(new FunctionCall(MathFunction.LN, body, 0, 1)))));
        }
        if (base == 10) {
            return Sum.of(Term.of(ExactNumber.ONE, List.of(Factor.of(new FunctionCall(MathFunction.LOG, body, 0, 1)))));
        }
        // log_b(u) = ln(u) / ln(b)
        final Expression lnBase = new FunctionCall(MathFunction.LN, Sum.of(numberTerm(base)).toExpression(), 0, 1);
        return Sum.of(Term.of(ExactNumber.ONE, List.of(Factor.of(new FunctionCall(MathFunction.LN, body, 0, 1)),
                Factor.of(lnBase).withPower(-1))));
    }

    private static Sum radical(final RadicalFunction radical, final Map<String, Sum> values) {
        final Expression body = sum(radical.getBody(), values).toExpression();
        if (radical.getRootIndex() == 2) {
            return Sum.of(Term.of(ExactNumber.ONE, List.of(Factor.of(new FunctionCall(MathFunction.SQRT, body, 0, 1)))));
        }
        final Expression exponent = node(Operator.DIVIDE, literal(BigInteger.ONE),
                literal(BigInteger.valueOf((long) radical.getRootIndex())));
        return Sum.of(Term.of(ExactNumber.ONE, List.of(Factor.of(node(Operator.POWER, body, exponent)))));
    }

    private static Sum call(final MathFunction name, final UnivariateFunction inner, final Map<String, Sum> values) {
        return Sum.of(Term.of(ExactNumber.ONE, List.of(Factor.of(
                new FunctionCall(name, sum(inner, values).toExpression(), 0, 1)))));
    }

    /**
     * {@return a number as a term: a simple fraction, a decimal as typed, a simple fraction's
     * square root, a simple fraction times π or e, the logarithm of a simple fraction or 1 over
     * one, or else the decimal itself}
     */
    private static Term numberTerm(final double value) {
        final Optional<ExactNumber> fraction = simple(value);
        if (fraction.isPresent()) {
            return Term.number(fraction.get());
        }
        if (BigDecimal.valueOf(value).precision() <= TYPED_DIGITS) {
            return decimal(value);
        }
        final Optional<ExactNumber> root = simple(value * value).flatMap(ExactNumber::sqrt);
        if (root.isPresent()) {
            return Term.number(value < 0 ? root.get().negate() : root.get());
        }
        for (final MathConstant constant : MathConstant.values()) {
            final Optional<ExactNumber> multiple = simple(value / constant.value());
            if (multiple.isPresent()) {
                return Term.of(multiple.get(), List.of(Factor.of(new Constant(constant, 0, 1))));
            }
        }
        final Optional<Term> logarithm = logarithmOf(value);
        if (logarithm.isPresent()) {
            return logarithm.get();
        }
        final Optional<Term> reciprocal = logarithmOf(1 / value);
        if (reciprocal.isPresent()) {
            return reciprocal.get().reciprocal();
        }
        return decimal(value);
    }

    /**
     * {@return ln(q) for a simple fraction q when the value is ln(q) and positive, or -ln(q) when
     * the value is -ln(q) and negative}
     */
    private static Optional<Term> logarithmOf(final double value) {
        final double power = Math.exp(Math.abs(value));
        return simple(power).map(q -> Term.of(
                value < 0 ? ExactNumber.ONE.negate() : ExactNumber.ONE,
                List.of(Factor.of(new FunctionCall(MathFunction.LN, Sum.of(Term.number(q)).toExpression(), 0, 1)))));
    }

    /** {@return the value as a fraction with a denominator up to {@value #SIMPLE_DENOMINATOR}, when it is one} */
    private static Optional<ExactNumber> simple(final double value) {
        return ExactNumber.recognize(value)
                .filter(q -> q.denominator().compareTo(BigInteger.valueOf(SIMPLE_DENOMINATOR)) <= 0);
    }

    /** {@return the decimal as a factor, with its sign as the coefficient} */
    private static Term decimal(final double value) {
        final Expression literal = new NumberLiteral(Math.abs(value), 0, 1);
        return Term.of(value < 0 ? ExactNumber.ONE.negate() : ExactNumber.ONE, List.of(Factor.of(literal)));
    }

    /** {@return the coefficient's part above the fraction bar, without its sign} */
    private static Expression coefficientTop(final ExactNumber size) {
        if (size.isRational()) {
            return literal(size.wholePart());
        }
        final Expression root = new FunctionCall(MathFunction.SQRT, literal(size.radicand()), 0, 1);
        final BigInteger rootCoefficient = size.rootCoefficient().abs();
        final Expression surd = rootCoefficient.equals(BigInteger.ONE) ? root
                : node(Operator.MULTIPLY, literal(rootCoefficient), root);
        if (size.wholePart().signum() == 0) {
            return surd;
        }
        final Expression whole = literal(size.wholePart().abs());
        final Expression first = size.wholePart().signum() < 0 ? new Negation(whole, 0, 1) : whole;
        return node(size.rootCoefficient().signum() < 0 ? Operator.SUBTRACT : Operator.ADD, first, surd);
    }

    private static boolean hasVariable(final Expression expression) {
        if (expression instanceof VariableReference) {
            return true;
        } else if (expression instanceof Negation negation) {
            return hasVariable(negation.operand());
        } else if (expression instanceof BinaryOperation operation) {
            return hasVariable(operation.left()) || hasVariable(operation.right());
        } else if (expression instanceof FunctionCall call) {
            return hasVariable(call.argument());
        }
        return false;
    }

    private static boolean isUnit(final Expression expression) {
        return expression instanceof NumberLiteral literal && literal.value() == 1;
    }

    private static Expression product(final List<Expression> factors) {
        Expression result = factors.get(0);
        for (final Expression factor : factors.subList(1, factors.size())) {
            result = node(Operator.MULTIPLY, result, factor);
        }
        return result;
    }

    private static Expression variable(final String name) {
        return new VariableReference(new Variable(name), 0, 1);
    }

    private static Expression literal(final BigInteger value) {
        return new NumberLiteral(value.abs().doubleValue(), 0, 1);
    }

    private static Expression node(final Operator operator, final Expression left, final Expression right) {
        return new BinaryOperation(operator, left, right, 0, 1);
    }
}
