package io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

/**
 * This class implements a composite function.
 * A composite function is a function that is made up of two or more functions as factors.
 */
@Builder
@Getter
@AllArgsConstructor
public class CompositeFunction implements Function {

    private final String funcName;
    private String varName;
    private boolean isIndefiniteIntegral;

    private final List<PolynomialFunction> polynomialFactors;
    private final List<RadicalFunction> radicalFactors;
    private final List<ExponentialFunction> exponentialFunctions;
    private final List<RationalFunction> rationalFunctions;
    private final List<TrigonometricFunction> trigonometricFunctions;
    private List<Function> others;
    private List<ConstantFunction> constantFunctions;

    public CompositeFunction(final String funcName, final List<Function> compositeFactors) {
        this.funcName = funcName;
        this.varName = compositeFactors.get(0).getVarName();

        this.constantFunctions = compositeFactors.stream()
                .filter(ConstantFunction.class::isInstance)
                .map(ConstantFunction.class::cast)
                .collect(Collectors.toList());

        this.polynomialFactors = compositeFactors.stream()
                .filter(PolynomialFunction.class::isInstance)
                .map(PolynomialFunction.class::cast)
                .collect(Collectors.toList());

        this.radicalFactors = compositeFactors.stream()
                .filter(SquareRootFunction.class::isInstance)
                .map(SquareRootFunction.class::cast)
                .collect(Collectors.toList());

        this.exponentialFunctions = compositeFactors.stream()
                .filter(ExponentialFunction.class::isInstance)
                .map(ExponentialFunction.class::cast)
                .collect(Collectors.toList());

        this.rationalFunctions = compositeFactors.stream()
                .filter(RationalFunction.class::isInstance)
                .map(RationalFunction.class::cast)
                .collect(Collectors.toList());

        this.trigonometricFunctions = compositeFactors.stream()
                .filter(TrigonometricFunction.class::isInstance)
                .map(TrigonometricFunction.class::cast)
                .collect(Collectors.toList());

        this.others = compositeFactors.stream()
                .filter(func -> !(
                        func instanceof ConstantFunction ||
                        func instanceof PolynomialFunction ||
                        func instanceof SquareRootFunction ||
                        func instanceof ExponentialFunction ||
                        func instanceof RationalFunction ||
                        func instanceof TrigonometricFunction
                ))
                .collect(Collectors.toList());

        if (constantFunctions.size() + polynomialFactors.size() + radicalFactors.size() + exponentialFunctions.size() + rationalFunctions.size() + trigonometricFunctions.size() + this.others.size() != compositeFactors.size()) {
            throw new IllegalArgumentException("Composite functions is not implemented for requested function types");
        }
        this.reduceConstantFunctions();
    }

    private void reduceConstantFunctions() {
        final double combValue = this.constantFunctions.stream().map(func -> func.getValue()).reduce(1.0, (d1, d2) -> d1 * d2);
        this.constantFunctions = List.of(ConstantFunction.builder()
                        .value(combValue)
                        .funcName("combConstant")
                .build());
    }

    public CompositeFunction(
            final String funcName,
            final List<PolynomialFunction> polynomialFactors,
            final List<RadicalFunction> radicalFactors,
            final List<ExponentialFunction> exponentialFunctions,
            final List<RationalFunction> rationalFunctions,
            final List<TrigonometricFunction> trigonometricFunctions) {
        this.funcName = funcName;
        this.polynomialFactors = polynomialFactors;
        this.radicalFactors = radicalFactors;
        this.exponentialFunctions = exponentialFunctions;
        this.rationalFunctions = rationalFunctions;
        this.trigonometricFunctions = trigonometricFunctions;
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
     * Where every factor is defined: the intersection of the factors' domains.
     * @throws UnsupportedOperationException when a factor's domain is not implemented
     */
    public List<Range> getDomain() {
        return allFactors()
                .map(Function::getDomain)
                .reduce(List.of(Range.all()), Range::intersection);
    }

    /**
     * The exact values of the product when it is a polynomial (every factor a polynomial or a
     * constant), using {@link PolynomialFunction#getRange()}, or a constant c times one other
     * function f, whose values are those of f scaled by c: 3 · √x gives [0, ∞) and -2 · sin x
     * gives [-2, 2].
     * @throws UnsupportedOperationException for any other product, such as x · sin x
     */
    @Override
    public List<Range> getRange() {
        final Factors factors = this.splitFactors();
        if (factors.others().isEmpty()) {
            return factors.polynomial().getRange();
        }
        final OptionalDouble scale = factors.constantScale();
        if (factors.others().size() == 1 && scale.isPresent()) {
            return Range.union(factors.others().get(0).getRange().stream()
                    .map(range -> Range.multiply(range, scale.getAsDouble()))
                    .toList());
        }
        throw new UnsupportedOperationException("getRange of a product is only implemented for polynomials,"
                + " or a constant times one other function; got " + this.printFunc());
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
     * The factors split into the product of the polynomial and constant ones, and the rest.
     * @param polynomial the product of every polynomial and constant factor (1 when there is none)
     * @param others every other factor, in order
     */
    private record Factors(PolynomialFunction polynomial, List<Function> others) {

        /** The polynomial part as a number, when it is a constant. */
        OptionalDouble constantScale() {
            return this.polynomial.getDegree() <= 0
                    ? OptionalDouble.of(this.polynomial.evaluate(0.0))
                    : OptionalDouble.empty();
        }
    }

    private Factors splitFactors() {
        final String variable = this.allFactors().map(Function::getVarName).filter(Objects::nonNull)
                .findFirst().orElse("x");
        PolynomialFunction polynomial = PolynomialFunction.constant(1, this.funcName, variable);
        final List<Function> others = new LinkedList<>();
        for (final Function factor : this.allFactors().toList()) {
            if (factor instanceof ConstantFunction) {
                polynomial = polynomial.multiplyBy(PolynomialFunction.constant(factor.evaluate(), this.funcName, variable));
            } else if (factor instanceof PolynomialFunction polynomialFactor) {
                polynomial = polynomial.multiplyBy(polynomialFactor);
            } else {
                others.add(factor);
            }
        }
        return new Factors(polynomial, others);
    }

    /**
     * Evaluates the product of every factor at the given value.
     * Constant factors and factors of any other function type are included;
     * factor lists that were never set are treated as empty.
     */
    @Override
    public double evaluate(Double... values) {
        return allFactors()
                .mapToDouble(func -> func.evaluate(values))
                .reduce(1, (a, b) -> a * b);
    }

    /**
     * Returns every factor of this composite function, across all factor lists.
     */
    private Stream<Function> allFactors() {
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
        final List<Function> others = new LinkedList<>();
        for (final Function factor : this.allFactors().toList()) {
            final Function simplified = factor.simplify();
            if (simplified instanceof ConstantFunction) {
                constant *= simplified.evaluate();
            } else if (simplified instanceof PolynomialFunction polynomialFactor) {
                polynomial = polynomial == null ? polynomialFactor : polynomial.multiplyBy(polynomialFactor);
            } else {
                others.add(simplified);
            }
        }
        final List<Function> factors = new LinkedList<>();
        if (polynomial != null) {
            final Function product = polynomial
                    .multiplyBy(PolynomialFunction.constant(constant, polynomial.getFuncName(), polynomial.getVarName()))
                    .simplify();
            if (product instanceof ConstantFunction) {
                constant = product.evaluate();
            } else if (((PolynomialFunction) product).getTerms().isEmpty()) {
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
        final List<Function> factors = allFactors().collect(Collectors.toList());
        final String derivativeName = this.funcName + "'";
        final List<CompositeFunction> terms = new LinkedList<>();
        for (int i = 0; i < factors.size(); i++) {
            if (factors.get(i) instanceof ConstantFunction) {
                continue;
            }
            // Factors are immutable, so the other factors are shared rather than copied.
            final List<Function> term = new LinkedList<>(factors);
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
     * Antiderivative of the product, the constant of integration left out, in two cases:
     * <ul>
     *   <li>Every factor is a constant or a polynomial: the factors are multiplied into one
     *   polynomial and integrated.</li>
     *   <li>One factor is of another type, g, and the rest multiply to a constant c (constant
     *   factors, or polynomials of degree 0): ∫c·g = c·∫g, using g's own indefinite integral.</li>
     * </ul>
     * Other products (such as x·sin x, which needs integration by parts) throw; their definite
     * integrals still use the numeric fallback.
     * The result is a CompositeFunction named ∫f (with the polynomial as its only factor in the
     * first case), so that a sum of products ({@link ComplexFunction}) integrates term by term.
     * @throws UnsupportedOperationException for other products, or when g has no indefinite integral
     */
    @Override
    public CompositeFunction integral() {
        final String name = "∫" + this.funcName;
        final String variable = this.allFactors().map(Function::getVarName).filter(Objects::nonNull)
                .findFirst().orElse("x");
        double constant = 1;
        PolynomialFunction polynomial = PolynomialFunction.constant(1, name, variable);
        final List<Function> others = new LinkedList<>();
        for (final Function factor : this.allFactors().toList()) {
            if (factor instanceof ConstantFunction) {
                constant *= factor.evaluate();
            } else if (factor instanceof PolynomialFunction polynomialFactor) {
                polynomial = polynomial.multiplyBy(polynomialFactor);
            } else {
                others.add(factor);
            }
        }
        if (others.isEmpty()) {
            final PolynomialFunction product = polynomial.multiplyBy(PolynomialFunction.constant(constant, name, variable));
            final PolynomialFunction antiderivative = new PolynomialFunction(
                    ((PolynomialFunction) product.integral()).getTerms(), name, variable, true);
            return new CompositeFunction(name, List.of(antiderivative));
        }
        if (others.size() == 1 && polynomial.getDegree() <= 0) {
            final double scale = constant * polynomial.evaluate(0.0);
            final Function antiderivative = others.get(0).integral();
            return new CompositeFunction(name, List.of(PolynomialFunction.constant(scale, name, variable), antiderivative));
        }
        throw new UnsupportedOperationException(
                "Indefinite integral of a product is only implemented for polynomials, or a constant times one other function; "
                        + "got " + this.printFunc());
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
            if (Double.isFinite(product) && Arrays.stream(factorLimits).allMatch(Double::isFinite)) {
                return product;
            }
        } catch (final ArithmeticException e) {
            // A factor has no limit on its own; the product may still have one.
        }
        return Function.super.limit(value);
    }

    /**
     * Returns a string representation of the composite function
     */
    public String toString() {
        return this.printFunc();
    }

    @Override
    public String printBody() {
        final StringBuilder stringBuilder = new StringBuilder();

        if (this.constantFunctions != null && !this.constantFunctions.isEmpty()) {
            for (final ConstantFunction constantFunction : this.constantFunctions) {
                stringBuilder.append("( ").append(constantFunction.printBody()).append(" )");
            }
        }

        if (this.polynomialFactors != null && !this.polynomialFactors.isEmpty()) {
            for (final PolynomialFunction polynomialFunction : this.polynomialFactors) {
                stringBuilder.append("( ").append(polynomialFunction.printBody()).append(" )");
            }
        }

        if (this.radicalFactors != null && !this.radicalFactors.isEmpty()) {
            for (final RadicalFunction radicalFunction : this.radicalFactors) {
                stringBuilder.append(" ").append(radicalFunction.printBody()).append(" )");
            }
        }

        if (this.exponentialFunctions != null && !this.exponentialFunctions.isEmpty()) {
            for (final ExponentialFunction exponentialFunction : this.exponentialFunctions) {
                stringBuilder.append("( ").append(exponentialFunction.printBody()).append(" )");
            }
        }

        if (this.rationalFunctions != null && !this.rationalFunctions.isEmpty()) {
            for (final RationalFunction rationalFunction : this.rationalFunctions) {
                stringBuilder.append("( ").append(rationalFunction.printBody()).append(" )");
            }
        }

        if (this.trigonometricFunctions != null && !this.trigonometricFunctions.isEmpty()) {
            for (final TrigonometricFunction trigonometricFunction : this.trigonometricFunctions) {
                stringBuilder.append("( ").append(trigonometricFunction.printBody()).append(" )");
            }
        }

        if (this.others != null && !this.others.isEmpty()) {
            for (final Function other : this.others) {
                stringBuilder.append("( ").append(other.printBody()).append(" )");
            }
        }

        return stringBuilder.toString();
    }

    @Override
    public Function deepCopy(final String newFuncName) {
        return CompositeFunction.builder()
                .funcName(this.funcName)
                .polynomialFactors(this.polynomialFactors.stream()
                        .map(func -> func.deepCopy(func.getFuncName()))
                        .map(PolynomialFunction.class::cast)
                        .collect(Collectors.toList()))
                .radicalFactors(this.radicalFactors.stream()
                        .map(func -> func.deepCopy(func.getFuncName()))
                        .map(RadicalFunction.class::cast)
                        .collect(Collectors.toList()))
                .trigonometricFunctions(this.trigonometricFunctions.stream()
                        .map(func -> func.deepCopy(func.getFuncName()))
                        .map(TrigonometricFunction.class::cast)
                        .collect(Collectors.toList()))
                .exponentialFunctions(this.exponentialFunctions.stream()
                        .map(func -> func.deepCopy(func.getFuncName()))
                        .map(ExponentialFunction.class::cast)
                        .collect(Collectors.toList()))
                .rationalFunctions(this.rationalFunctions.stream()
                        .map(func -> func.deepCopy(func.getFuncName()))
                        .map(RationalFunction.class::cast)
                        .collect(Collectors.toList()))
                .build();
    }

    @Override
    public boolean equals(final Object other) {
        if (other.hashCode() == this.hashCode()) {
            return true;
        }
        if (other instanceof CompositeFunction) {
            final CompositeFunction otherCompositeFunction = (CompositeFunction) other;
            return this.polynomialFactors.equals(otherCompositeFunction.polynomialFactors) && this.radicalFactors.equals(otherCompositeFunction.radicalFactors);
        }
        return false;
    }

    @Override
    public double getMaxValue() {
        // TODO: Implement getMaxValue for CompositeFunction
        throw new UnsupportedOperationException("Unimplemented function 'getMaxValue'");
    }

    @Override
    public double getMaxValue(final Range range) {
        final Range overlap = range.intersection(this.getDomain().get(0));
        double maxValue = Double.MIN_VALUE;
        for (double i = overlap.getLowerBound(); i <= overlap.getUpperBound(); i += 0.01) {
            final double value = this.evaluate(i);
            if (value > maxValue) {
                maxValue = value;
            }
        }
        return maxValue;
    }

    @Override
    public double getMinValue() {
        // TODO: Implement getMinValue for CompositeFunction
        throw new UnsupportedOperationException("Unimplemented function 'getMinValue'");
    }

    @Override
    public double getMinValue(final Range range) {
        final Range overlap = range.intersection(this.getDomain().get(0));
        double minValue = Double.MAX_VALUE;
        for (double i = overlap.getLowerBound(); i <= overlap.getUpperBound(); i += 0.01) {
            final double value = this.evaluate(i);
            if (value < minValue) {
                minValue = value;
            }
        }
        return minValue;
    }
}
