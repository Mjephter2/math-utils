package io.github.mjephter2.mathutils.calculus.univariate.functions.combinations;

import io.github.mjephter2.mathutils.internal.Domains;
import io.github.mjephter2.mathutils.internal.Zeros;
import io.github.mjephter2.mathutils.internal.CalculusRange;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import io.github.mjephter2.mathutils.core.ExactValue;
import java.util.ArrayList;
import java.util.Map;
import io.github.mjephter2.mathutils.internal.ExactBounds;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.internal.NumericExtremes;

import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Class implementing a Complex function.
 * By Complex function we mean a function that is the sum of several functions.
 * It never changes once built.
 */
public final class ComplexFunction implements UnivariateFunction {

    private final String funcName;
    private final String varName;
    /** The terms of the sum, in a list that cannot be changed. */
    private final List<CompositeFunction> functions;

    /**
     * The sum of the given functions.
     * @param funcName the function's name
     * @param varName the variable's name
     * @param functions the terms of the sum; they are copied into a list that cannot be changed,
     * so changing the given list later leaves this function alone (null means no terms)
     */
    public ComplexFunction(final String funcName, final String varName, final List<CompositeFunction> functions) {
        this.funcName = funcName;
        this.varName = varName;
        this.functions = functions == null ? List.of() : List.copyOf(functions);
    }

    @Override
    public String getFuncName() {
        return this.funcName;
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
     * {@return where every term is defined: the intersection of the terms' domains}
     * @throws UnsupportedOperationException when a term's domain is not implemented
     */
    public RealSet getDomain() {
        return this.functions.stream()
                .map(UnivariateFunction::getDomain)
                .reduce(RealSet.all(), RealSet::intersection);
    }

    /** {@inheritDoc} The gaps each term has in the window are taken out too. */
    @Override
    public RealSet getDomain(final Range window) {
        return Domains.ofParts(window, this.functions);
    }

    /** {@inheritDoc} The exact values of its parts' gaps in the window are kept too. */
    @Override
    public Map<Double, ExactValue> exactDomainValues(final Range window) {
        return Domains.exactWithin(this, window, this.functions);
    }

    /** {@inheritDoc} These are the exact zeros of its parts where the whole is 0. */
    @Override
    public Map<Double, ExactValue> exactZerosIn(final Range window) {
        return Zeros.ofParts(this, window, this.functions);
    }

    /**
     * {@return the exact values of the sum when it is a polynomial (every term a product of polynomials
     * and constants), using {@link PolynomialFunction#getRange()}, or a constant plus one other
     * term, whose values are that term's shifted by the constant: 1 + sin x gives [0, 2]}
     * @throws UnsupportedOperationException for any other sum, such as x + sin x
     */
    @Override
    public RealSet getRange() {
        final String variable = this.varName == null ? "x" : this.varName;
        PolynomialFunction polynomial = PolynomialFunction.constant(0, this.funcName, variable);
        final List<CompositeFunction> others = new LinkedList<>();
        for (final CompositeFunction term : this.functions) {
            final Optional<PolynomialFunction> asPolynomial = term.asPolynomial();
            if (asPolynomial.isPresent()) {
                polynomial = polynomial.add(asPolynomial.get());
            } else {
                others.add(term);
            }
        }
        if (others.isEmpty()) {
            return polynomial.getRange();
        }
        if (others.size() == 1 && polynomial.getDegree() <= 0) {
            final double shift = polynomial.evaluate(0.0);
            return RealSet.of(others.get(0).getRange().getIntervals().stream()
                    .map(range -> Range.add(range, shift))
                    .toList());
        }
        return CalculusRange.of(this).map(CalculusRange.Result::range).orElseThrow(() ->
                new UnsupportedOperationException("getRange of a sum is only implemented for polynomials,"
                + " a constant plus one other term, or when f'(x) = 0 can be solved exactly; got " + this.toString()));
    }

    /** {@inheritDoc} The terms' exact domain bounds are kept, so √(x² - 2) + 1 has the bounds ±√2. */
    @Override
    public Map<Double, ExactNumber> exactDomainValues() {
        return ExactBounds.of(getDomain(), ExactBounds.domainValuesOf(this.functions));
    }

    /**
     * {@inheritDoc} For a constant plus one other term, that term's exact range bounds plus the
     * constant are kept, so √(2 - x²) + 1 has the range [1, 1 + √2].
     */
    @Override
    public Map<Double, ExactValue> exactRangeValues() {
        final RealSet range = getRange();
        final List<ExactValue> known = new ArrayList<>();
        PolynomialFunction polynomial = PolynomialFunction.constant(0, this.funcName, this.varName == null ? "x" : this.varName);
        final List<CompositeFunction> others = new ArrayList<>();
        for (final CompositeFunction term : this.functions) {
            final Optional<PolynomialFunction> asPolynomial = term.asPolynomial();
            if (asPolynomial.isPresent()) {
                polynomial = polynomial.add(asPolynomial.get());
            } else {
                others.add(term);
            }
        }
        if (others.size() > 1 || !others.isEmpty() && polynomial.getDegree() > 0) {
            return CalculusRange.of(this).map(CalculusRange.Result::exactValues).orElseThrow();
        }
        if (others.isEmpty()) {
            known.addAll(polynomial.exactRangeValues().values());
        } else {
            final Optional<ExactNumber> shift = ExactNumber.recognize(polynomial.evaluate(0.0));
            shift.ifPresent(value -> others.get(0).exactRangeValues().values()
                    .forEach(bound -> ExactArithmetic.add(bound, value).ifPresent(known::add)));
        }
        return ExactBounds.valuesOf(range, known);
    }

    /** {@return the sum of every part's exact value, when each has one and they can be added exactly} */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactNumber x) {
        return exactValueAt((ExactValue) ExactArithmetic.checked(x));
    }

    /** {@return the sum of every part's exact value at x, when each has one and they can be added exactly} */
    @Override
    public Optional<ExactValue> exactValueAt(final ExactValue x) {
        ExactArithmetic.checked(x);
        Optional<ExactValue> sum = Optional.of(ExactNumber.ZERO);
        for (final CompositeFunction part : this.functions) {
            final Optional<ExactValue> value = part.exactValueAt(x);
            if (value.isEmpty()) {
                return Optional.empty();
            }
            sum = sum.flatMap(so -> ExactArithmetic.add(so, value.get()));
        }
        return sum;
    }

    @Override
    public double evaluate(final double x) {
        return functions.stream()
                .mapToDouble(func -> func.evaluate(x))
                .sum();
    }

    @Override
    public UnivariateFunction simplify() {
        return ComplexFunction.builder()
                .funcName(this.funcName)
                .varName(this.varName)
                .functions(this.functions.stream()
                        .map(CompositeFunction::simplify)
                        .map(CompositeFunction.class::cast)
                        .collect(Collectors.toList()))
                .build();
    }

    @Override
    public ComplexFunction derivative() {
        return ComplexFunction.builder()
                .funcName(this.funcName)
                .varName(this.varName)
                .functions(this.functions.stream()
                        .map(CompositeFunction::derivative)
                        .flatMap(sum -> sum.getFunctions().stream())
                        .collect(Collectors.toList()))
                .build();
    }

    @Override
    public ComplexFunction integral() {
        return ComplexFunction.builder()
                .funcName(this.funcName)
                .varName(this.varName)
                .functions(this.functions.stream()
                        .map(CompositeFunction::integral).collect(Collectors.toList()))
                .build();
    }

    @Override
    public double integral(double lowerBound, double upperBound) {
        return functions.stream()
                .mapToDouble(func -> func.integral(lowerBound, upperBound))
                .sum();
    }

    @Override
    public double limit(double value) {
        return functions.stream()
                .mapToDouble(func -> func.limit(value))
                .sum();
    }

    /**
     * {@return the terms joined with + signs, or with a - sign before a term that starts with one,
     * such as {@code "x² - 3x + ( 2 )( sin(x) )"}}
     */
    @Override
    public String formula() {
        final StringBuilder text = new StringBuilder();
        for (final CompositeFunction function : functions) {
            final String term = function.formula();
            if (text.isEmpty()) {
                text.append(term);
            } else if (term.startsWith("-")) {
                text.append(" - ").append(term.substring(1).stripLeading());
            } else {
                text.append(" + ").append(term);
            }
        }
        return text.toString();
    }

    @Override
    public UnivariateFunction withName(final String newFuncName) {
        return ComplexFunction.builder()
                .funcName(newFuncName)
                .varName(this.varName)
                .functions(this.functions)
                .build();
    }

    public String toString() {
        return this.getFuncName() + "(" + this.getVarName() + ") = " + this.formula();
    }

    @Override
    public boolean equals(final Object other) {
        return other instanceof ComplexFunction that
                && this.functions.equals(that.functions);
    }

    @Override
    public int hashCode() {
        return this.functions.hashCode();
    }

    /**
     * {@return the largest value of the sum over its whole domain: the top of {@link #getRange()}, so
     * 1 + sin x gives 2, and x² + 1 gives +∞} When the sum only gets close to its top value
     * without reaching it, this is that value anyway (the supremum).
     * @throws UnsupportedOperationException when {@link #getRange()} is not exact for this sum
     */
    @Override
    public double getMaxValue() {
        return this.getRange().supremum();
    }

    /**
     * {@return the highest value of the sum over a range, found numerically by
     * {@link NumericExtremes#max(UnivariateFunction, Range)}: every piece of the range inside the domain is sampled}
     * @throws ArithmeticException if the range and the domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    @Override
    public double getMaxValue(final Range range) {
        return NumericExtremes.max(this, range);
    }

    /**
     * {@return the smallest value of the sum over its whole domain: the bottom of {@link #getRange()}, so
     * 1 + sin x gives 0, and x² + 1 gives 1} When the sum only gets close to its bottom value
     * without reaching it, this is that value anyway (the infimum).
     * @throws UnsupportedOperationException when {@link #getRange()} is not exact for this sum
     */
    @Override
    public double getMinValue() {
        return this.getRange().infimum();
    }

    /**
     * {@return the lowest value of the sum over a range, found numerically by
     * {@link NumericExtremes#min(UnivariateFunction, Range)}: every piece of the range inside the domain is sampled}
     * @throws ArithmeticException if the range and the domain share no value
     * @throws UnsupportedOperationException if the part of the range in the domain is unbounded
     */
    @Override
    public double getMinValue(final Range range) {
        return NumericExtremes.min(this, range);
    }

    /**
     * Builds a {@link ComplexFunction} one value at a time; see {@link ComplexFunction#builder()}.
     */
    public static class ComplexFunctionBuilder {
        private String funcName;
        private String varName;
        private List<CompositeFunction> functions;

        ComplexFunctionBuilder() {
        }

        /**
         * Sets the name of the function.
         * @param funcName the name of the function
         * @return this builder
         */
        public ComplexFunctionBuilder funcName(final String funcName) {
            this.funcName = funcName;
            return this;
        }

        /**
         * Sets the name of the variable.
         * @param varName the name of the variable
         * @return this builder
         */
        public ComplexFunctionBuilder varName(final String varName) {
            this.varName = varName;
            return this;
        }

        /**
         * Sets the terms of the sum.
         * @param functions the terms of the sum; they are copied into a list that cannot be changed,
         * so changing the given list later leaves this function alone (null means no terms)
         * @return this builder
         */
        public ComplexFunctionBuilder functions(final List<CompositeFunction> functions) {
            this.functions = functions;
            return this;
        }

        /**
         * {@return a new {@link ComplexFunction} with the values set on this builder}
         */
        public ComplexFunction build() {
            return new ComplexFunction(this.funcName, this.varName, this.functions);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static ComplexFunctionBuilder builder() {
        return new ComplexFunctionBuilder();
    }

    /**
     * {@return the terms of the sum, in a list that cannot be changed}
     */
    public List<CompositeFunction> getFunctions() {
        return this.functions;
    }
}
