package io.github.mjephter2.mathutils.calculus.univariate.functions.combinations;

import io.github.mjephter2.mathutils.internal.RootPowerIntegrals;

import io.github.mjephter2.mathutils.internal.CalculusRange;
import io.github.mjephter2.mathutils.internal.Domains;
import io.github.mjephter2.mathutils.internal.Zeros;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import io.github.mjephter2.mathutils.core.ExactValue;
import java.util.ArrayList;
import java.util.Map;
import io.github.mjephter2.mathutils.internal.ExactBounds;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.NumericExtremes;
import io.github.mjephter2.mathutils.internal.StringUtils;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * This class implements a composite function.
 * A composite function is a function that is made up of two or more functions as factors.
 * It never changes once built: every list of factors is a copy that cannot be changed.
 */
public final class CompositeFunction implements UnivariateFunction {

    private final String funcName;
    private final String varName;

    private final List<PolynomialFunction> polynomialFactors;
    private final List<RadicalFunction> radicalFactors;
    private final List<ExponentialFunction> exponentialFunctions;
    private final List<RationalFunction> rationalFunctions;
    private final List<TrigonometricFunction> trigonometricFunctions;
    private final List<UnivariateFunction> others;
    private final List<ConstantFunction> constantFunctions;

    /**
     * Sorts the factors by type. The constant factors are multiplied into one, named
     * "combConstant" (1 when there are none).
     * @param funcName the function's name
     * @param compositeFactors the factors; the variable name is the first factor's
     */
    public CompositeFunction(final String funcName, final List<UnivariateFunction> compositeFactors) {
        this.funcName = funcName;
        this.varName = compositeFactors.get(0).getVarName();

        final List<ConstantFunction> constants = ofType(compositeFactors, ConstantFunction.class);
        this.polynomialFactors = ofType(compositeFactors, PolynomialFunction.class);
        this.radicalFactors = ofType(compositeFactors, SquareRootFunction.class).stream()
                .map(RadicalFunction.class::cast)
                .toList();
        this.exponentialFunctions = ofType(compositeFactors, ExponentialFunction.class);
        this.rationalFunctions = ofType(compositeFactors, RationalFunction.class);
        this.trigonometricFunctions = ofType(compositeFactors, TrigonometricFunction.class);
        this.others = compositeFactors.stream()
                .filter(func -> !(
                        func instanceof ConstantFunction ||
                        func instanceof PolynomialFunction ||
                        func instanceof SquareRootFunction ||
                        func instanceof ExponentialFunction ||
                        func instanceof RationalFunction ||
                        func instanceof TrigonometricFunction
                ))
                .toList();

        final double combValue = constants.stream().map(ConstantFunction::getValue).reduce(1.0, (d1, d2) -> d1 * d2);
        this.constantFunctions = List.of(ConstantFunction.builder()
                .value(combValue)
                .funcName("combConstant")
                .build());
    }

    /** {@return the factors of the given type, in order, in a list that cannot be changed} */
    private static <T> List<T> ofType(final List<UnivariateFunction> factors, final Class<T> type) {
        return factors.stream().filter(type::isInstance).map(type::cast).toList();
    }

    /**
     * Builds a composite function from factors already sorted by type. Every list is copied into
     * one that cannot be changed, so changing a given list later leaves this function alone; a
     * null list means no factors of that type.
     * @param funcName the function name
     * @param varName the variable name
     * @param polynomialFactors the polynomial factors
     * @param radicalFactors the radical factors
     * @param exponentialFunctions the exponential factors
     * @param rationalFunctions the rational factors
     * @param trigonometricFunctions the trigonometric factors
     * @param others the other factors
     * @param constantFunctions the constant factors
     */
    public CompositeFunction(
            final String funcName,
            final String varName,
            final List<PolynomialFunction> polynomialFactors,
            final List<RadicalFunction> radicalFactors,
            final List<ExponentialFunction> exponentialFunctions,
            final List<RationalFunction> rationalFunctions,
            final List<TrigonometricFunction> trigonometricFunctions,
            final List<UnivariateFunction> others,
            final List<ConstantFunction> constantFunctions) {
        this.funcName = funcName;
        this.varName = varName;
        this.polynomialFactors = copy(polynomialFactors);
        this.radicalFactors = copy(radicalFactors);
        this.exponentialFunctions = copy(exponentialFunctions);
        this.rationalFunctions = copy(rationalFunctions);
        this.trigonometricFunctions = copy(trigonometricFunctions);
        this.others = copy(others);
        this.constantFunctions = copy(constantFunctions);
    }

    /**
     * Factors sorted by type, with no variable name, other factors or constants.
     * @param funcName the function name
     * @param polynomialFactors the polynomial factors
     * @param radicalFactors the radical factors
     * @param exponentialFunctions the exponential factors
     * @param rationalFunctions the rational factors
     * @param trigonometricFunctions the trigonometric factors
     */
    public CompositeFunction(
            final String funcName,
            final List<PolynomialFunction> polynomialFactors,
            final List<RadicalFunction> radicalFactors,
            final List<ExponentialFunction> exponentialFunctions,
            final List<RationalFunction> rationalFunctions,
            final List<TrigonometricFunction> trigonometricFunctions) {
        this(funcName, null, polynomialFactors, radicalFactors, exponentialFunctions, rationalFunctions,
                trigonometricFunctions, null, null);
    }

    private static <T> List<T> copy(final List<T> factors) {
        return factors == null ? List.of() : List.copyOf(factors);
    }

    /**
     * Multiplies all the factors of the composite function.
     * @return the product of all the factors
     */
    public CompositeFunction reduce() {
        final PolynomialFunction constantUnitFunc = new PolynomialFunction(
                new LinkedList<>(){{ add(new PolynomialTerm(1.0, polynomialFactors.get(0).getVarName(), 0)); }},
                polynomialFactors.get(0).getFuncName(),
                polynomialFactors.get(0).getVarName());
        
        final PolynomialFunction reducedPolynomialFunction = this.polynomialFactors.stream()
            .reduce(constantUnitFunc, PolynomialFunction::multiplyBy);

        return CompositeFunction.builder()
                .polynomialFactors(new LinkedList<PolynomialFunction>() {{
                    add(reducedPolynomialFunction);
                }})
                .radicalFactors(this.radicalFactors)
                .funcName(this.funcName)
                .varName(this.varName)
                .build();
    }

    @Override
    public String getVarName() {
        return this.varName;
    }

    @Override
    public FunctionType getFuncType() {
        return FunctionType.OTHER;
    }

    @Override
    /**
     * {@return where every factor is defined: the intersection of the factors' domains}
     * @throws UnsupportedOperationException when a factor's domain is not implemented
     */
    public RealSet getDomain() {
        return allFactors()
                .map(UnivariateFunction::getDomain)
                .reduce(RealSet.all(), RealSet::intersection);
    }

    /** {@inheritDoc} The gaps each factor has in the window are taken out too. */
    @Override
    public RealSet getDomain(final Range window) {
        return Domains.ofParts(window, allFactors().toList());
    }

    /** {@inheritDoc} The exact values of its parts' gaps in the window are kept too. */
    @Override
    public Map<Double, ExactValue> exactDomainValues(final Range window) {
        return Domains.exactWithin(this, window, allFactors().toList());
    }

    /** {@inheritDoc} These are the exact zeros of its parts where the whole is 0. */
    @Override
    public Map<Double, ExactValue> exactZerosIn(final Range window) {
        return Zeros.ofParts(this, window, allFactors().toList());
    }

    /**
     * {@return the exact values of the product when it is a polynomial (every factor a polynomial or a
     * constant), using {@link PolynomialFunction#getRange()}, or a constant c times one other
     * function f, whose values are those of f scaled by c: 3 · √x gives [0, ∞) and -2 · sin x
     * gives [-2, 2]} Any other product is worked out with calculus when f'(x) = 0 can be solved
     * exactly: from its turning points and its limits at the ends of its domain, so x·e^(-x) gives
     * (-∞, e^(-1)] and x·ln(x) gives [-e^(-1), ∞).
     * @throws UnsupportedOperationException for any other product, such as x · sin x
     */
    @Override
    public RealSet getRange() {
        final Factors factors = this.splitFactors();
        if (factors.others().isEmpty()) {
            return factors.polynomial().getRange();
        }
        final OptionalDouble scale = factors.constantScale();
        if (factors.others().size() == 1 && scale.isPresent()) {
            return RealSet.of(factors.others().get(0).getRange().getIntervals().stream()
                    .map(range -> Range.multiply(range, scale.getAsDouble()))
                    .toList());
        }
        return CalculusRange.of(this).map(CalculusRange.Result::range).orElseThrow(() ->
                new UnsupportedOperationException("getRange of a product is only implemented for polynomials,"
                + " a constant times one other function, or when f'(x) = 0 can be solved exactly; got "
                + this.toString()));
    }

    /** {@inheritDoc} The factors' exact domain bounds are kept, so 2·√(x² - 2) has the bounds ±√2. */
    @Override
    public Map<Double, ExactNumber> exactDomainValues() {
        return ExactBounds.of(getDomain(), ExactBounds.domainValuesOf(allFactors().toList()));
    }

    /**
     * {@inheritDoc} For a constant times one other function, that function's exact range bounds
     * times the constant are kept, so 2·√(2 - x²) has the range [0, 2√2].
     */
    @Override
    public Map<Double, ExactValue> exactRangeValues() {
        final Factors factors = this.splitFactors();
        if (!factors.others().isEmpty() && (factors.others().size() > 1 || factors.constantScale().isEmpty())) {
            return CalculusRange.of(this).map(CalculusRange.Result::exactValues).orElseThrow(() ->
                    new UnsupportedOperationException("getRange is not known for " + this));
        }
        final RealSet range = getRange();
        final List<ExactValue> known = new ArrayList<>();
        if (factors.others().isEmpty()) {
            known.addAll(factors.polynomial().exactRangeValues().values());
        } else {
            ExactNumber.recognize(factors.constantScale().orElseThrow()).ifPresent(scale -> factors.others().get(0)
                    .exactRangeValues().values()
                    .forEach(value -> ExactArithmetic.multiply(value, scale).ifPresent(known::add)));
        }
        return ExactBounds.valuesOf(range, known);
    }

    /**
     * The product as a single polynomial, when every factor is a polynomial or a constant.
     * @return the product, or empty when another kind of factor is present
     */
    public Optional<PolynomialFunction> asPolynomial() {
        final Factors factors = this.splitFactors();
        return factors.others().isEmpty() ? Optional.of(factors.polynomial()) : Optional.empty();
    }

    /**
     * {@return the factors split into the product of the polynomial and constant ones, and the rest}
     * @param polynomial the product of every polynomial and constant factor (1 when there is none)
     * @param others every other factor, in order
     */
    private record Factors(PolynomialFunction polynomial, List<UnivariateFunction> others) {

        /** {@return the polynomial part as a number, when it is a constant} */
        OptionalDouble constantScale() {
            return this.polynomial.getDegree() <= 0
                    ? OptionalDouble.of(this.polynomial.evaluate(0.0))
                    : OptionalDouble.empty();
        }
    }

    private Factors splitFactors() {
        final String variable = this.allFactors().map(UnivariateFunction::getVarName).filter(Objects::nonNull)
                .findFirst().orElse("x");
        PolynomialFunction polynomial = PolynomialFunction.constant(1, this.funcName, variable);
        final List<UnivariateFunction> others = new LinkedList<>();
        for (final UnivariateFunction factor : this.allFactors().toList()) {
            if (factor instanceof ConstantFunction) {
                polynomial = polynomial.multiplyBy(PolynomialFunction.constant(factor.evaluate(0.0), this.funcName, variable));
            } else if (factor instanceof PolynomialFunction polynomialFactor) {
                polynomial = polynomial.multiplyBy(polynomialFactor);
            } else {
                others.add(factor);
            }
        }
        return new Factors(polynomial, others);
    }

    /** {@return the product of every factor's exact value, when each has one and they can be multiplied exactly} */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactNumber x) {
        return exactValueAt((ExactValue) ExactArithmetic.checked(x));
    }

    /** {@return the product of every factor's exact value at x, when each has one and they can be multiplied exactly} */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactValue x) {
        ExactArithmetic.checked(x);
        Optional<ExactValue> product = Optional.of(ExactNumber.ONE);
        for (final UnivariateFunction factor : (Iterable<UnivariateFunction>) allFactors()::iterator) {
            final Optional<ExactValue> value = factor.exactValueAt(x);
            if (value.isEmpty()) {
                return Optional.empty();
            }
            product = product.flatMap(so -> ExactArithmetic.multiply(so, value.get()));
        }
        return product;
    }

    /**
     * Evaluates the product of every factor at the given value.
     * Constant factors and factors of any other function type are included;
     * factor lists that were never set are treated as empty.
     */
    @Override
    public double evaluate(final double x) {
        return allFactors()
                .mapToDouble(func -> func.evaluate(x))
                .reduce(1, (a, b) -> a * b);
    }

    /**
     * Returns every factor of this composite function, across all factor lists.
     */
    private Stream<UnivariateFunction> allFactors() {
        return Stream.of(
                this.constantFunctions,
                this.polynomialFactors,
                this.radicalFactors,
                this.rationalFunctions,
                this.exponentialFunctions,
                this.trigonometricFunctions,
                this.others
                )
                .filter(Objects::nonNull)
                .flatMap(List::stream);
    }

    /**
     * Simplifies every factor, then multiplies the constants together and the polynomials
     * together. A constant is folded into the polynomial when there is one, so 3 · 2x · x gives
     * the single factor 6x². Other factors are kept, simplified. A constant other than 1 is kept
     * as its own factor when there is no polynomial to fold it into, and a product of constants
     * only gives a single constant factor. The result is still a CompositeFunction, so that a sum
     * of products ({@link ComplexFunction}) simplifies term by term. Factors are not cancelled
     * against each other, and a 0 factor does not remove the others, since that would change the
     * domain (0 · 1/x is undefined at 0).
     */
    @Override
    public CompositeFunction simplify() {
        double constant = 1;
        PolynomialFunction polynomial = null;
        final List<UnivariateFunction> others = new LinkedList<>();
        for (final UnivariateFunction factor : this.allFactors().toList()) {
            final UnivariateFunction simplified = factor.simplify();
            if (simplified instanceof ConstantFunction) {
                constant *= simplified.evaluate(0.0);
            } else if (simplified instanceof PolynomialFunction polynomialFactor) {
                polynomial = polynomial == null ? polynomialFactor : polynomial.multiplyBy(polynomialFactor);
            } else {
                others.add(simplified);
            }
        }
        final List<UnivariateFunction> factors = new LinkedList<>();
        if (polynomial != null) {
            // polynomial has degree 1 or more, since a constant polynomial simplified to a
            // ConstantFunction above, so the product is either 0 or still not constant
            final PolynomialFunction product = polynomial
                    .multiplyBy(PolynomialFunction.constant(constant, polynomial.getFuncName(), polynomial.getVarName()));
            if (product.getTerms().isEmpty()) {
                constant = 0;
            } else {
                factors.add(product);
                constant = 1;
            }
        }
        factors.addAll(others);
        if (constant != 1 || factors.isEmpty()) {
            factors.add(ConstantFunction.builder().funcName("combConstant").value(constant).build());
        }
        return new CompositeFunction(this.funcName, factors);
    }

    /**
     * Derivative of a product by the product rule:
     * (f1 · f2 · … · fn)' = f1' · f2 · … · fn + f1 · f2' · … · fn + … + f1 · f2 · … · fn'.
     * The result is a {@link ComplexFunction} (a sum) with one product per factor that is not
     * a constant, since a constant factor's own term is zero. Constant factors stay in every term.
     * When every factor is constant the derivative is the constant 0.
     */
    @Override
    public ComplexFunction derivative() {
        final List<UnivariateFunction> factors = allFactors().collect(Collectors.toList());
        final String derivativeName = this.funcName + "'";
        final List<CompositeFunction> terms = new LinkedList<>();
        for (int i = 0; i < factors.size(); i++) {
            if (factors.get(i) instanceof ConstantFunction) {
                continue;
            }
            // Factors are immutable, so the other factors are shared rather than copied.
            final List<UnivariateFunction> term = new LinkedList<>(factors);
            term.set(i, factors.get(i).derivative());
            terms.add(new CompositeFunction(derivativeName, term));
        }
        if (terms.isEmpty()) {
            terms.add(new CompositeFunction(derivativeName,
                    List.of(ConstantFunction.builder().funcName(derivativeName).value(0).build())));
        }
        return ComplexFunction.builder()
                .funcName(derivativeName)
                .varName(this.varName)
                .functions(terms)
                .build();
    }

    /**
     * Antiderivative of the product, the constant of integration left out, in these cases:
     * <ul>
     *   <li>Every factor is a constant or a polynomial: the factors are multiplied into one
     *   polynomial and integrated.</li>
     *   <li>One factor is of another type, g, and the rest multiply to a constant c (constant
     *   factors, or polynomials of degree 0): ∫c·g = c·∫g, using g's own indefinite integral.</li>
     *   <li>A polynomial P times a root of one term c·x^m, R = ⁿ√(c·x^m): each term a·x^k of P gives
     *   a·x^(k + 1)·R / (k + 1 + m/n), so ∫∛x·(x - 4) = (3/7)x²∛x - 3x∛x; and P times Q/R, for a
     *   polynomial Q, as in {@link RationalFunction#integral()}.</li>
     *   <li>Integration by parts, every inner function linear (ax + b) and P a polynomial of
     *   degree 1 or more (constant factors scale the result):
     *   <ul>
     *     <li>P · g for g an exponential, sine or cosine: repeated parts (the tabular method),
     *     ∫P·g = P·G₁ - P'·G₂ + P''·G₃ - ..., where G₁ = ∫g and Gₖ₊₁ = ∫Gₖ. So
     *     ∫x·eˣ = x·eˣ - eˣ and ∫x·sin x = -x·cos x + sin x.</li>
     *     <li>P · log_B(u) for u = ax + b: with Q = ∫P, ∫P·log_B(u) = Q·log_B(u) - (1/ln B)·∫(a·Q / u),
     *     the last integral by {@link RationalFunction#integral()}. So ∫x·ln x = (x²/2)·ln x - x²/4.</li>
     *     <li>B^(ax+b) · sin(cx+d) or cos(cx+d), with k = a·ln B, by parts twice (the integral
     *     comes back and is solved for): ∫B^u·sin v = B^u·(k·sin v - c·cos v) / (k² + c²) and
     *     ∫B^u·cos v = B^u·(k·cos v + c·sin v) / (k² + c²).</li>
     *   </ul></li>
     * </ul>
     * An exponential, trigonometric or log factor whose inner function is constant counts as a
     * constant. Other products (such as x·tan x, or x·eˣ·sin x) throw; their definite integrals
     * still use the numeric fallback.
     * The result is a CompositeFunction named ∫f (with the polynomial as its only factor in the
     * first case), so that a sum of products ({@link ComplexFunction}) integrates term by term.
     * @throws UnsupportedOperationException for other products, or when g has no indefinite integral
     */
    @Override
    public CompositeFunction integral() {
        final String name = "∫" + this.funcName;
        final String variable = this.allFactors().map(UnivariateFunction::getVarName).filter(Objects::nonNull)
                .findFirst().orElse("x");
        double constant = 1;
        PolynomialFunction polynomial = PolynomialFunction.constant(1, name, variable);
        final List<UnivariateFunction> others = new LinkedList<>();
        for (final UnivariateFunction factor : this.allFactors().toList()) {
            if (factor instanceof ConstantFunction || hasConstantInner(factor)) {
                constant *= factor.evaluate(0.0);
            } else if (factor instanceof PolynomialFunction polynomialFactor) {
                polynomial = polynomial.multiplyBy(polynomialFactor);
            } else {
                others.add(factor);
            }
        }
        if (others.isEmpty()) {
            final PolynomialFunction product = polynomial.multiplyBy(PolynomialFunction.constant(constant, name, variable));
            final PolynomialFunction antiderivative = new PolynomialFunction(
                    ((PolynomialFunction) product.integral()).getTerms(), name, variable);
            return new CompositeFunction(name, List.of(antiderivative));
        }
        if (others.size() == 1 && polynomial.getDegree() <= 0) {
            final double scale = constant * polynomial.evaluate(0.0);
            final UnivariateFunction antiderivative = others.get(0).integral();
            return new CompositeFunction(name, List.of(PolynomialFunction.constant(scale, name, variable), antiderivative));
        }
        final PolynomialFunction scaled = polynomial.multiplyBy(PolynomialFunction.constant(constant, name, variable));
        if (others.size() == 1 && others.get(0) instanceof RadicalFunction root) {
            final Optional<UnivariateFunction> rootPower = RootPowerIntegrals.ofProduct(scaled, root, name);
            if (rootPower.isPresent()) {
                return (CompositeFunction) rootPower.get();
            }
        }
        if (others.size() == 1 && others.get(0) instanceof RationalFunction quotient
                && quotient.getNumerator() instanceof PolynomialFunction top
                && quotient.getDenominator() instanceof RadicalFunction root) {
            final Optional<UnivariateFunction> rootPower = RootPowerIntegrals.ofQuotient(scaled.multiplyBy(top), root, name);
            if (rootPower.isPresent()) {
                return new CompositeFunction(name, List.of(rootPower.get()));
            }
        }
        if (others.size() == 1 && isLinearExponentialOrSineOrCosine(others.get(0))) {
            return tabularIntegral(polynomial, constant, others.get(0), name, variable);
        }
        if (others.size() == 1 && others.get(0) instanceof LogFunction log
                && PolynomialFunction.linearSlope(log.getBody()).isPresent()) {
            return polynomialTimesLogIntegral(polynomial, constant, log, name, variable);
        }
        if (others.size() == 2 && polynomial.getDegree() <= 0) {
            final double scale = constant * polynomial.evaluate(0.0);
            final Optional<CompositeFunction> cyclic = exponentialTimesSineOrCosineIntegral(
                    others.get(0), others.get(1), scale, name, variable)
                    .or(() -> exponentialTimesSineOrCosineIntegral(others.get(1), others.get(0), scale, name, variable));
            if (cyclic.isPresent()) {
                return cyclic.get();
            }
        }
        throw new UnsupportedOperationException(
                "Indefinite integral of a product is only implemented for polynomials, a constant times one other function, "
                        + "a polynomial times an exponential, sine, cosine or log of a linear function, "
                        + "or an exponential times a sine or cosine of linear functions; "
                        + "got " + this.toString());
    }

    /** {@return the inner function of an exponential, trigonometric or log factor; null for other factors} */
    private static UnivariateFunction innerOf(final UnivariateFunction factor) {
        if (factor instanceof ExponentialFunction exponential) {
            return exponential.getExponent();
        } else if (factor instanceof TrigonometricFunction trig) {
            return trig.getInnerFunction();
        } else if (factor instanceof LogFunction log) {
            return log.getBody();
        }
        return null;
    }

    /** {@return whether the factor is an exponential, trigonometric or log of a constant, so a constant itself} */
    private static boolean hasConstantInner(final UnivariateFunction factor) {
        final UnivariateFunction inner = innerOf(factor);
        return inner != null && PolynomialFunction.linearSlope(inner).orElse(Double.NaN) == 0;
    }

    /** {@return whether g is an exponential, sine or cosine of a linear function} */
    private static boolean isLinearExponentialOrSineOrCosine(final UnivariateFunction g) {
        final boolean sineOrCosine = g instanceof TrigonometricFunction trig
                && (trig.getTrigonometricFunctionType() == TrigonometricFunctionType.SINE
                || trig.getTrigonometricFunctionType() == TrigonometricFunctionType.COSINE);
        return (g instanceof ExponentialFunction || sineOrCosine) && PolynomialFunction.linearSlope(innerOf(g)).isPresent();
    }

    /**
     * ∫c·P·g = c·(P·G₁ - P'·G₂ + P''·G₃ - ...), for g an exponential, sine or cosine of ax + b,
     * where Gₖ is the kth repeated antiderivative of g: g / (a·ln B)ᵏ for g = B^(ax+b), and for
     * sin and cos a sine or cosine again, divided by aᵏ, with the sign and type cycling every
     * four steps.
     */
    private static CompositeFunction tabularIntegral(final PolynomialFunction polynomial, final double constant,
                                                     final UnivariateFunction g, final String name, final String variable) {
        final double slope = PolynomialFunction.linearSlope(innerOf(g)).getAsDouble();
        final List<CompositeFunction> terms = new LinkedList<>();
        PolynomialFunction derivative = polynomial;
        for (int k = 0; !derivative.getTerms().isEmpty(); k++) {
            final double sign = k % 2 == 0 ? 1 : -1;
            final UnivariateFunction antiderivative;
            final double scale;
            if (g instanceof ExponentialFunction exponential) {
                if (!(exponential.getBase() > 0)) {
                    throw new ArithmeticException("The base of an exponential function must be positive, but is "
                            + exponential.getBase());
                }
                antiderivative = exponential;
                scale = Math.pow(1 / (slope * Math.log(exponential.getBase())), k + 1);
            } else {
                final TrigonometricFunction trig = (TrigonometricFunction) g;
                // The (k + 1)th antiderivative of sin is -cos, -sin, cos, sin, ... and of cos is
                // sin, -cos, -sin, cos, ...: one step of cos is a step of sin, a quarter turn ahead
                final int step = (k + (trig.getTrigonometricFunctionType() == TrigonometricFunctionType.COSINE ? 3 : 0)) % 4;
                final TrigonometricFunctionType[] types = {TrigonometricFunctionType.COSINE, TrigonometricFunctionType.SINE,
                        TrigonometricFunctionType.COSINE, TrigonometricFunctionType.SINE};
                final double[] signs = {-1, -1, 1, 1};
                antiderivative = TrigonometricFunction.builder()
                        .funcName(trig.getFuncName())
                        .varName(trig.getVarName())
                        .trigonometricFunctionType(types[step])
                        .innerFunction(trig.getInnerFunction())
                        .build();
                scale = signs[step] / Math.pow(slope, k + 1);
            }
            terms.add(new CompositeFunction(name, List.of(
                    PolynomialFunction.constant(constant * sign * scale, name, variable),
                    derivative,
                    antiderivative)));
            derivative = (PolynomialFunction) derivative.derivative();
        }
        return new CompositeFunction(name, List.of(ComplexFunction.builder()
                .funcName(name)
                .varName(variable)
                .functions(terms)
                .build()));
    }

    /**
     * ∫c·P·log_B(u) for u = ax + b: with Q = ∫c·P, parts gives Q·log_B(u) - ∫Q·a / (u·ln B), and
     * the last integral is the rational function a·Q / u over a linear denominator.
     */
    private static CompositeFunction polynomialTimesLogIntegral(final PolynomialFunction polynomial, final double constant,
                                                                final LogFunction log, final String name,
                                                                final String variable) {
        if (!(log.getBase() > 0) || log.getBase() == 1) {
            throw new ArithmeticException("The base of a logarithm must be positive and not 1, but is " + log.getBase());
        }
        final double slope = PolynomialFunction.linearSlope(log.getBody()).getAsDouble();
        final PolynomialFunction q = new PolynomialFunction(((PolynomialFunction) polynomial
                .multiplyBy(PolynomialFunction.constant(constant, name, variable)).integral()).getTerms(), name, variable);
        final UnivariateFunction rest = RationalFunction.builder()
                .funcName(name)
                .varName(variable)
                .numerator(q.multiplyBy(PolynomialFunction.constant(slope, name, variable)))
                .denominator(log.getBody())
                .build()
                .integral();
        return new CompositeFunction(name, List.of(ComplexFunction.builder()
                .funcName(name)
                .varName(variable)
                .functions(List.of(
                        new CompositeFunction(name, List.of(q, log)),
                        new CompositeFunction(name, List.of(
                                PolynomialFunction.constant(-1 / Math.log(log.getBase()), name, variable), rest))))
                .build()));
    }

    /**
     * ∫c·B^(ax+b)·sin(v) and ∫c·B^(ax+b)·cos(v) for v = cx + d, with k = a·ln B:
     * c·B^u·(k·sin v - c·cos v) / (k² + c²) and c·B^u·(k·cos v + c·sin v) / (k² + c²).
     * @return empty unless the first factor is such an exponential and the second a sine or cosine
     */
    private static Optional<CompositeFunction> exponentialTimesSineOrCosineIntegral(
            final UnivariateFunction first, final UnivariateFunction second, final double scale, final String name, final String variable) {
        if (!(first instanceof ExponentialFunction exponential) || !(second instanceof TrigonometricFunction trig)
                || !isLinearExponentialOrSineOrCosine(first) || !isLinearExponentialOrSineOrCosine(second)) {
            return Optional.empty();
        }
        if (!(exponential.getBase() > 0)) {
            throw new ArithmeticException("The base of an exponential function must be positive, but is " + exponential.getBase());
        }
        final double k = PolynomialFunction.linearSlope(exponential.getExponent()).getAsDouble() * Math.log(exponential.getBase());
        final double c = PolynomialFunction.linearSlope(trig.getInnerFunction()).getAsDouble();
        final double denominator = k * k + c * c;
        final boolean sine = trig.getTrigonometricFunctionType() == TrigonometricFunctionType.SINE;
        final TrigonometricFunction other = TrigonometricFunction.builder()
                .funcName(trig.getFuncName())
                .varName(trig.getVarName())
                .trigonometricFunctionType(sine ? TrigonometricFunctionType.COSINE : TrigonometricFunctionType.SINE)
                .innerFunction(trig.getInnerFunction())
                .build();
        return Optional.of(new CompositeFunction(name, List.of(ComplexFunction.builder()
                .funcName(name)
                .varName(variable)
                .functions(List.of(
                        new CompositeFunction(name, List.of(
                                PolynomialFunction.constant(scale * k / denominator, name, variable),
                                exponential,
                                trig)),
                        new CompositeFunction(name, List.of(
                                PolynomialFunction.constant((sine ? -1 : 1) * scale * c / denominator, name, variable),
                                exponential,
                                other))))
                .build())));
    }

    /**
     * Returns the limit as the product of each factor's limit, when every factor has a finite
     * limit. Otherwise (a factor's limit is infinite or does not exist, as in x · 1/x at 0)
     * the product of limits can't be trusted, so this falls back to the default numeric limit
     * of the whole product, which is logged like other numeric fallbacks.
     */
    @Override
    public double limit(double value) {
        try {
            final double[] factorLimits = allFactors()
                    .mapToDouble(func -> func.limit(value))
                    .toArray();
            final double product = Arrays.stream(factorLimits).reduce(1, (a, b) -> a * b);
            if (Double.isFinite(product)) {
                // a finite product means every factor limit is finite: ±∞ times anything is ±∞ or NaN
                return product;
            }
        } catch (final ArithmeticException e) {
            // A factor has no limit on its own; the product may still have one.
        }
        return UnivariateFunction.super.limit(value);
    }

    /**
     * Returns a string representation of the composite function
     */
    public String toString() {
        return this.getFuncName() + "(" + this.getVarName() + ") = " + this.formula();
    }

    /**
     * {@return the product's factors, each in parentheses, such as {@code "( 2x )( sin(x) )"}}
     * Factors written as 1 are left out, and a product with one factor left is written as that
     * factor alone, such as {@code "x²"}. A product whose factors are all 1 is {@code "1"}.
     */
    @Override
    public String formula() {
        final List<String> factors = Stream.of(
                        this.constantFunctions,
                        this.polynomialFactors,
                        this.radicalFactors,
                        this.exponentialFunctions,
                        this.rationalFunctions,
                        this.trigonometricFunctions,
                        this.others)
                .flatMap(List::stream)
                .map(UnivariateFunction::formula)
                .filter(factor -> !factor.equals("1"))
                .toList();
        if (factors.isEmpty()) {
            return "1";
        }
        return factors.size() == 1 ? factors.get(0)
                : factors.stream().map(factor -> "( " + factor + " )").collect(StringUtils.joining(""));
    }

    /**
     * {@return a copy with a new name and copies of every factor: constants, polynomials, radicals,
     * exponentials, fractions, trigonometric functions and any other factors}
     */
    @Override
    public UnivariateFunction withName(final String newFuncName) {
        return CompositeFunction.builder()
                .funcName(newFuncName)
                .varName(this.varName)
                .constantFunctions(this.constantFunctions)
                .polynomialFactors(this.polynomialFactors)
                .radicalFactors(this.radicalFactors)
                .trigonometricFunctions(this.trigonometricFunctions)
                .exponentialFunctions(this.exponentialFunctions)
                .rationalFunctions(this.rationalFunctions)
                .others(this.others)
                .build();
    }

    /**
     * Equal when every kind of factor matches: constants, polynomials, radicals, exponentials,
     * fractions, trigonometric functions and other factors, each compared in order.
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof CompositeFunction that
                && this.constantFunctions.equals(that.constantFunctions)
                && this.polynomialFactors.equals(that.polynomialFactors)
                && this.radicalFactors.equals(that.radicalFactors)
                && this.exponentialFunctions.equals(that.exponentialFunctions)
                && this.rationalFunctions.equals(that.rationalFunctions)
                && this.trigonometricFunctions.equals(that.trigonometricFunctions)
                && this.others.equals(that.others);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.constantFunctions, this.polynomialFactors, this.radicalFactors,
                this.exponentialFunctions, this.rationalFunctions, this.trigonometricFunctions, this.others);
    }

    /**
     * {@return the largest value of the product over its whole domain: the top of {@link #getRange()}, so
     * -2 · sin x gives 2, and x · x gives +∞} When the product only gets close to its top value
     * without reaching it, this is that value anyway (the supremum).
     * @throws UnsupportedOperationException when {@link #getRange()} is not exact for this product
     */
    @Override
    public double getMaxValue() {
        return this.getRange().supremum();
    }

    /**
     * {@return the highest value of the product over a range, found numerically by
     * {@link NumericExtremes#max(UnivariateFunction, Range)}: every piece of the range inside the domain is sampled}
     * @throws ArithmeticException if the range and the domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    @Override
    public double getMaxValue(final Range range) {
        return NumericExtremes.max(this, range);
    }

    /**
     * {@return the smallest value of the product over its whole domain: the bottom of {@link #getRange()}, so
     * -2 · sin x gives -2, and x · x gives 0} When the product only gets close to its bottom value
     * without reaching it, this is that value anyway (the infimum).
     * @throws UnsupportedOperationException when {@link #getRange()} is not exact for this product
     */
    @Override
    public double getMinValue() {
        return this.getRange().infimum();
    }

    /**
     * {@return the lowest value of the product over a range, found numerically by
     * {@link NumericExtremes#min(UnivariateFunction, Range)}: every piece of the range inside the domain is sampled}
     * @throws ArithmeticException if the range and the domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    @Override
    public double getMinValue(final Range range) {
        return NumericExtremes.min(this, range);
    }

    /**
     * Builds a {@link CompositeFunction} one value at a time; see {@link CompositeFunction#builder()}.
     */
    public static class CompositeFunctionBuilder {
        private String funcName;
        private String varName;
        private List<PolynomialFunction> polynomialFactors;
        private List<RadicalFunction> radicalFactors;
        private List<ExponentialFunction> exponentialFunctions;
        private List<RationalFunction> rationalFunctions;
        private List<TrigonometricFunction> trigonometricFunctions;
        private List<UnivariateFunction> others;
        private List<ConstantFunction> constantFunctions;

        CompositeFunctionBuilder() {
        }

        /**
         * Sets the name of the function.
         * @param funcName the name of the function
         * @return this builder
         */
        public CompositeFunctionBuilder funcName(final String funcName) {
            this.funcName = funcName;
            return this;
        }

        /**
         * Sets the name of the variable.
         * @param varName the name of the variable
         * @return this builder
         */
        public CompositeFunctionBuilder varName(final String varName) {
            this.varName = varName;
            return this;
        }

        /**
         * Sets the polynomial factors.
         * @param polynomialFactors the polynomial factors
         * @return this builder
         */
        public CompositeFunctionBuilder polynomialFactors(final List<PolynomialFunction> polynomialFactors) {
            this.polynomialFactors = polynomialFactors;
            return this;
        }

        /**
         * Sets the radical factors.
         * @param radicalFactors the radical factors
         * @return this builder
         */
        public CompositeFunctionBuilder radicalFactors(final List<RadicalFunction> radicalFactors) {
            this.radicalFactors = radicalFactors;
            return this;
        }

        /**
         * Sets the exponential functions.
         * @param exponentialFunctions the exponential functions
         * @return this builder
         */
        public CompositeFunctionBuilder exponentialFunctions(final List<ExponentialFunction> exponentialFunctions) {
            this.exponentialFunctions = exponentialFunctions;
            return this;
        }

        /**
         * Sets the rational functions.
         * @param rationalFunctions the rational functions
         * @return this builder
         */
        public CompositeFunctionBuilder rationalFunctions(final List<RationalFunction> rationalFunctions) {
            this.rationalFunctions = rationalFunctions;
            return this;
        }

        /**
         * Sets the trigonometric functions.
         * @param trigonometricFunctions the trigonometric functions
         * @return this builder
         */
        public CompositeFunctionBuilder trigonometricFunctions(final List<TrigonometricFunction> trigonometricFunctions) {
            this.trigonometricFunctions = trigonometricFunctions;
            return this;
        }

        /**
         * Sets the others.
         * @param others the others
         * @return this builder
         */
        public CompositeFunctionBuilder others(final List<UnivariateFunction> others) {
            this.others = others;
            return this;
        }

        /**
         * Sets the constant functions.
         * @param constantFunctions the constant functions
         * @return this builder
         */
        public CompositeFunctionBuilder constantFunctions(final List<ConstantFunction> constantFunctions) {
            this.constantFunctions = constantFunctions;
            return this;
        }

        /**
         * {@return a new {@link CompositeFunction} with the values set on this builder}
         */
        public CompositeFunction build() {
            return new CompositeFunction(this.funcName, this.varName, this.polynomialFactors, this.radicalFactors, this.exponentialFunctions, this.rationalFunctions, this.trigonometricFunctions, this.others, this.constantFunctions);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static CompositeFunctionBuilder builder() {
        return new CompositeFunctionBuilder();
    }

    /**
     * {@return the name of the function}
     */
    public String getFuncName() {
        return this.funcName;
    }

    /**
     * {@return the polynomial factors}
     */
    public List<PolynomialFunction> getPolynomialFactors() {
        return this.polynomialFactors;
    }

    /**
     * {@return the radical factors}
     */
    public List<RadicalFunction> getRadicalFactors() {
        return this.radicalFactors;
    }

    /**
     * {@return the exponential functions}
     */
    public List<ExponentialFunction> getExponentialFunctions() {
        return this.exponentialFunctions;
    }

    /**
     * {@return the rational functions}
     */
    public List<RationalFunction> getRationalFunctions() {
        return this.rationalFunctions;
    }

    /**
     * {@return the trigonometric functions}
     */
    public List<TrigonometricFunction> getTrigonometricFunctions() {
        return this.trigonometricFunctions;
    }

    /**
     * {@return the others}
     */
    public List<UnivariateFunction> getOthers() {
        return this.others;
    }

    /**
     * {@return the constant functions}
     */
    public List<ConstantFunction> getConstantFunctions() {
        return this.constantFunctions;
    }
}
