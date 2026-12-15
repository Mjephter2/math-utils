package io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.utils.DerivativeUtils;

import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.LinkedList;
import java.util.List;

/**
 * Class implementing a Rational function
 */
@Getter
@AllArgsConstructor
@Builder
public class RationalFunction implements Function {

    final Function numerator;
    final Function denominator;
    final String funcName;
    final String varName;
    private boolean isIndefiniteIntegral;

    public static Function defaultFunc() {
        return RationalFunction.builder()
                .funcName("DefaultRationalFunction")
                .numerator(ConstantFunction.defaultFunc())
                .denominator(PolynomialFunction.defaultFunc())
                .varName("x")
                .build();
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
        return FunctionType.RATIONAL;
    }

    @Override
    /**
     * Where both the numerator and the denominator are defined, minus the zeros of the
     * denominator. Those zeros are found for a polynomial or constant denominator (see
     * {@link PolynomialFunction#realRoots}); a denominator that is 0 everywhere leaves an empty
     * domain.
     * @throws UnsupportedOperationException when the denominator is any other kind of function
     */
    public List<Range> getDomain() {
        final List<Double> zeros;
        if (this.denominator instanceof ConstantFunction) {
            if (((ConstantFunction) this.denominator).getValue() == 0) {
                return List.of();
            }
            zeros = List.of();
        } else if (this.denominator instanceof PolynomialFunction) {
            if (((PolynomialFunction) this.denominator).isZeroFunction()) {
                return List.of();
            }
            zeros = PolynomialFunction.realRoots((PolynomialFunction) this.denominator);
        } else {
            throw new UnsupportedOperationException("getDomain needs the zeros of the denominator, which are only found"
                    + " for polynomial and constant denominators, not " + this.denominator.getFuncType());
        }

        List<Range> domain = Range.intersection(this.numerator.getDomain(), this.denominator.getDomain());
        for (final double zero : zeros) {
            domain = domain.stream()
                    .flatMap(range -> Range.rangeExcept(zero, range).stream())
                    .filter(range -> range.getLowerBound() < range.getUpperBound()
                            || (range.isIncludeLowerBound() && range.isIncludeUpperBound()))
                    .toList();
        }
        return domain;
    }

    @Override
    public List<Range> getRange() {
        // TODO: Implement range for RationalFunction
        throw new UnsupportedOperationException("Unimplemented method 'getRange'");
    }

    @Override
    public double evaluate(Double... values) {
        return numerator.evaluate(values) / denominator.evaluate(values);
    }

    @Override
    /**
     * Simplifies the numerator and the denominator. When both are constants the result is the
     * ConstantFunction of their quotient (±∞ or NaN for a zero denominator, as evaluate gives);
     * when only the denominator is the constant 1 the result is the numerator. Otherwise the
     * result is the quotient of the simplified parts. Common factors are not cancelled, since
     * that would change the domain.
     */
    public Function simplify() {
        final Function simplifiedNumerator = this.numerator.simplify();
        final Function simplifiedDenominator = this.denominator.simplify();
        if (simplifiedDenominator instanceof ConstantFunction) {
            final double denominatorValue = simplifiedDenominator.evaluate();
            if (simplifiedNumerator instanceof ConstantFunction) {
                return ConstantFunction.builder()
                        .funcName(this.funcName)
                        .value(simplifiedNumerator.evaluate() / denominatorValue)
                        .build();
            }
            if (denominatorValue == 1) {
                return simplifiedNumerator;
            }
        }
        return RationalFunction.builder()
                .funcName(this.funcName)
                .varName(this.varName)
                .numerator(simplifiedNumerator)
                .denominator(simplifiedDenominator)
                .build();
    }

    @Override
    public Function derivative() {
        return DerivativeUtils.quotientRule(this.numerator, this.denominator);
    }

    /**
     * Antiderivative of P / (ax + b) for a polynomial (or constant) numerator P and a linear
     * (or constant) denominator, the constant of integration left out.
     * <ul>
     *   <li>a ≠ 0: dividing P by x - r, where r = -b/a is the root of the denominator, gives
     *   P = (x - r)·Q + P(r), so P / (ax + b) = Q / a + P(r) / (ax + b) and
     *   ∫ = (1/a)·∫Q + (P(r) / a)·ln|ax + b|. The log term is left out when P(r) = 0.</li>
     *   <li>a = 0: the denominator is the constant b, and ∫ = (1/b)·∫P.</li>
     * </ul>
     * Other numerators and denominators (such as 1 / (x² + 1)) throw; their definite integrals
     * still use the numeric fallback.
     * @throws UnsupportedOperationException when the numerator is not a polynomial or the
     * denominator is not linear
     * @throws ArithmeticException when the denominator is the constant 0
     */
    @Override
    public Function integral() {
        final double slope = PolynomialFunction.linearSlope(this.denominator).orElseThrow(() -> new UnsupportedOperationException(
                "Indefinite integral of a rational function is only implemented for a linear denominator (ax + b)"));
        final double[] numeratorCoefficients = coefficientsLowToHigh(this.numerator);
        final String name = "∫" + this.funcName;
        final double intercept = this.denominator.evaluate(0.0);
        if (slope == 0) {
            if (intercept == 0) {
                throw new ArithmeticException("The denominator is the constant 0: " + this.printFunc());
            }
            return integralOf(numeratorCoefficients, 1 / intercept, name);
        }
        final double root = -intercept / slope;
        // Synthetic division of P by (x - root): quotient[k] is the coefficient of x^k in Q.
        final int degree = numeratorCoefficients.length - 1;
        final double[] quotient = new double[Math.max(degree, 0)];
        double carry = 0;
        for (int k = degree; k >= 1; k--) {
            carry = numeratorCoefficients[k] + carry * root;
            quotient[k - 1] = carry;
        }
        final double remainder = numeratorCoefficients.length == 0 ? 0 : numeratorCoefficients[0] + carry * root;
        final PolynomialFunction polynomialPart = integralOf(quotient, 1 / slope, name);
        if (remainder == 0) {
            return polynomialPart;
        }
        final CompositeFunction logPart = new CompositeFunction(name, List.of(
                PolynomialFunction.constant(remainder / slope, name, this.varName),
                NaturalLogFunction.lnOfAbs(this.denominator.deepCopy(this.denominator.getFuncName()), this.varName)));
        if (polynomialPart.getTerms().isEmpty()) {
            return logPart;
        }
        return ComplexFunction.builder()
                .funcName(name)
                .varName(this.varName)
                .functions(List.of(new CompositeFunction(name, List.of(polynomialPart)), logPart))
                .build();
    }

    /**
     * The coefficients of a polynomial or constant numerator, indexed by exponent.
     * @throws UnsupportedOperationException for any other numerator
     */
    private static double[] coefficientsLowToHigh(final Function numerator) {
        if (numerator instanceof ConstantFunction) {
            return new double[]{numerator.evaluate()};
        }
        if (!(numerator instanceof PolynomialFunction polynomial)) {
            throw new UnsupportedOperationException(
                    "Indefinite integral of a rational function is only implemented for a polynomial numerator");
        }
        final int degree = polynomial.getTerms().stream().mapToInt(PolynomialTerm::getExponent).max().orElse(0);
        final double[] coefficients = new double[degree + 1];
        for (final PolynomialTerm term : polynomial.getTerms()) {
            if (term.getExponent() < 0) {
                throw new UnsupportedOperationException(
                        "Indefinite integral of a rational function is only implemented for a polynomial numerator");
            }
            coefficients[term.getExponent()] += term.getCoefficient();
        }
        return coefficients;
    }

    /** scale · ∫ of the polynomial with the given coefficients (indexed by exponent). */
    private PolynomialFunction integralOf(final double[] coefficients, final double scale, final String name) {
        final List<PolynomialTerm> terms = new LinkedList<>();
        for (int k = coefficients.length - 1; k >= 0; k--) {
            if (coefficients[k] != 0) {
                terms.add(new PolynomialTerm(scale * coefficients[k] / (k + 1), this.varName, k + 1));
            }
        }
        return new PolynomialFunction(terms, name, this.varName, true);
    }


    public String toString() {
        return this.printFunc();
    }

    @Override
    public String printBody() {
        return "( " + this.numerator.printBody() + " ) / ( " + this.denominator.printBody() + " )";
    }

    @Override
    public Function deepCopy(final String newFuncName) {
        return new RationalFunction(
                this.numerator.deepCopy(this.numerator.getFuncName()),
                this.denominator.deepCopy(this.denominator.getFuncName()),
                newFuncName,
                this.varName,
                this.isIndefiniteIntegral);
    }

    @Override
    public boolean equals(final Object other) {
        if (other instanceof RationalFunction) {
            final RationalFunction otherRationalFunction = (RationalFunction) other;
            return this.numerator.equals(otherRationalFunction.numerator) && this.denominator.equals(otherRationalFunction.denominator);
        }
        return false;
    }

    @Override
    public double getMaxValue() {
        // TODO: Implement getMaxValue for RationalFunction
        throw new UnsupportedOperationException("Unimplemented function 'getMaxValue'");
    }

    @Override
    public double getMaxValue(Range range) {
        // Sampled every 0.01 over each part of the range inside the domain, skipping excluded points
        double maxValue = Double.NEGATIVE_INFINITY;
        for (final Range part : Range.intersection(List.of(range), this.getDomain())) {
            for (double i = part.getLowerBound(); i <= part.getUpperBound(); i += 0.01) {
                if (!part.includes(i)) {
                    continue;
                }
                final double value = this.evaluate(i);
                if (value > maxValue) {
                    maxValue = value;
                }
            }
        }
        return maxValue;
    }

    @Override
    public double getMinValue() {
        // TODO: Implement getMinValue for RationalFunction
        throw new UnsupportedOperationException("Unimplemented function 'getMinValue'");
    }

    @Override
    public double getMinValue(Range range) {
        // Sampled every 0.01 over each part of the range inside the domain, skipping excluded points
        double minValue = Double.POSITIVE_INFINITY;
        for (final Range part : Range.intersection(List.of(range), this.getDomain())) {
            for (double i = part.getLowerBound(); i <= part.getUpperBound(); i += 0.01) {
                if (!part.includes(i)) {
                    continue;
                }
                final double value = this.evaluate(i);
                if (value < minValue) {
                    minValue = value;
                }
            }
        }
        return minValue;
    }
}
