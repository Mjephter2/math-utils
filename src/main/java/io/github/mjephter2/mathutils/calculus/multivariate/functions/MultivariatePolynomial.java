package io.github.mjephter2.mathutils.calculus.multivariate.functions;

import io.github.mjephter2.mathutils.calculus.multivariate.functions.AbstractMultivariateFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.functions.MultivariateConstant;
import io.github.mjephter2.mathutils.calculus.univariate.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.Range;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.core.Variable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

/** This class implements a multi term multi variate polynomial.
 * Assume the form:
 *               ____
 *              |    c11*x1^p11*x2^p21*...*xn^pn1
 *              |  + c21*x1^p12*x2^p22*...*xn^pn2
 *  f(x) = ---- |  + c31*x1^p13*x2^p23*...*xn^pn3
 *              |  + ...
 *              |  + cm1*x1^p1m*x2^p2m*...*xn^pnm
 *              ____
 *  where c<ij> are coefficients, p<ij> are exponents and x<ij> are independent variables
 *  accounting for n variables and m terms
 * c is the coefficient and p is the exponent of the independent variable x
 */
public final class MultivariatePolynomial extends AbstractMultivariateFunction {

    /**
     * The terms, in the order first given, with like terms combined and exponents of 0 dropped.
     * The set cannot be changed.
     */
    private final Set<MultivariatePolynomialTerm> terms;

    /**
     * A polynomial with the given terms. Each term is simplified (a variable with exponent 0 is
     * dropped) and like terms are combined, so x·y + 2x·y + 3 is stored as 3x·y + 3. Terms with a
     * coefficient of 0 are kept until {@link #simplify()}.
     */
    public MultivariatePolynomial(
            final String funcName,
            final List<Variable> variableList,
            final boolean indefiniteIntegral,
            final List<MultivariatePolynomialTerm> terms) {
        super(funcName, variableList, FunctionType.POLYNOMIAL, indefiniteIntegral);
        Objects.requireNonNull(terms, "terms");
        this.terms = combineLikeTerms(terms);
    }

    private static Set<MultivariatePolynomialTerm> combineLikeTerms(final List<MultivariatePolynomialTerm> terms) {
        final Map<Map<Variable, Double>, Double> coefficients = new LinkedHashMap<>();
        for (final MultivariatePolynomialTerm term : terms) {
            final MultivariatePolynomialTerm simplified = term.simplify();
            coefficients.merge(simplified.getVariableToExponentMap(), simplified.getCoefficient(), Double::sum);
        }
        final Set<MultivariatePolynomialTerm> combined = new LinkedHashSet<>();
        coefficients.forEach((exponents, coefficient) -> combined.add(new MultivariatePolynomialTerm(exponents, coefficient)));
        return Collections.unmodifiableSet(combined);
    }

    /**
     * The terms, with like terms combined. The set cannot be changed.
     */
    public Set<MultivariatePolynomialTerm> getTerms() {
        return this.terms;
    }

    @Override
    public boolean containsVariable(final Variable variable) {
        return this.terms.stream().anyMatch(term -> term.containsVariable(variable));
    }

    @Override
    public boolean isConstant() {
        return this.terms.stream().allMatch(MultivariatePolynomialTerm::isConstant);
    }

    /**
     * The values each variable can take, given the exponents it is raised to:
     * <ul>
     *   <li>only whole exponents of 0 or more: every real number;</li>
     *   <li>some positive exponent that is not whole (x^0.5): x ≥ 0;</li>
     *   <li>some negative exponent that is not whole (x^-0.5), or a negative whole exponent
     *   together with a positive one that is not whole (x^-1 and x^0.5): x &gt; 0;</li>
     *   <li>some negative whole exponent and none that is not whole (x^-1): every x except 0.</li>
     * </ul>
     * The map cannot be changed.
     */
    @Override
    public Map<Variable, RealSet> getDomain() {
        final Map<Variable, RealSet> domain = new TreeMap<>();
        for (final Variable variable : this.getVariables()) {
            domain.put(variable, RealSet.all());
        }
        final Map<Variable, List<Double>> exponents = this.exponentsByVariable();
        for (final Map.Entry<Variable, List<Double>> entry : exponents.entrySet()) {
            final List<Double> powers = entry.getValue();
            final boolean negativeFraction = powers.stream().anyMatch(e -> e < 0 && !isWhole(e));
            final boolean positiveFraction = powers.stream().anyMatch(e -> e > 0 && !isWhole(e));
            final boolean negativeWhole = powers.stream().anyMatch(e -> e < 0 && isWhole(e));
            if (negativeFraction || (negativeWhole && positiveFraction)) {
                domain.put(entry.getKey(), RealSet.of(Range.greaterThan(0)));
            } else if (negativeWhole) {
                domain.put(entry.getKey(), RealSet.ofValues(0).complement());
            } else if (positiveFraction) {
                domain.put(entry.getKey(), RealSet.of(Range.atLeast(0)));
            } else {
                domain.put(entry.getKey(), RealSet.all());
            }
        }
        return Collections.unmodifiableMap(domain);
    }

    /**
     * The values the polynomial takes, when they are simple to find exactly:
     * <ul>
     *   <li>a constant c (or no terms, which is 0): [c, c];</li>
     *   <li>a polynomial in one variable with whole exponents of 0 or more: the exact range of
     *   that one-variable polynomial, so x² + 1 gives [1, ∞);</li>
     *   <li>a linear polynomial in several variables (whole exponents of 0 or 1, no products of
     *   variables), such as 2x - y + 3: every real number.</li>
     * </ul>
     * @throws UnsupportedOperationException for any other polynomial, such as x² + y² or xy
     */
    @Override
    public RealSet getRange() {
        final List<MultivariatePolynomialTerm> nonZero = this.terms.stream()
                .filter(term -> term.getCoefficient() != 0.0)
                .toList();
        final Map<Variable, List<Double>> exponents = this.exponentsByVariable();
        final boolean wholeNonNegative = exponents.values().stream()
                .flatMap(List::stream)
                .allMatch(e -> e >= 0 && isWhole(e));

        if (exponents.isEmpty()) {
            final double constant = nonZero.stream().mapToDouble(MultivariatePolynomialTerm::getCoefficient).sum();
            return RealSet.ofValues(constant);
        }
        if (wholeNonNegative && exponents.size() == 1) {
            final Variable variable = exponents.keySet().iterator().next();
            final LinkedList<PolynomialTerm>
                    univariateTerms = new LinkedList<>();
            for (final MultivariatePolynomialTerm term : nonZero) {
                final double exponent = term.getVariableToExponentMap().getOrDefault(variable, 0.0);
                univariateTerms.add(new PolynomialTerm(
                        term.getCoefficient(), variable.getName(), (int) exponent));
            }
            return new PolynomialFunction(
                    univariateTerms, this.getFuncName(), variable.getName()).getRange();
        }
        final boolean linear = wholeNonNegative && nonZero.stream()
                .allMatch(term -> term.getVariableToExponentMap().size() <= 1
                        && term.getVariableToExponentMap().values().stream().allMatch(e -> e == 1.0));
        if (linear) {
            return RealSet.all();
        }
        throw new UnsupportedOperationException("The range of a multivariate polynomial is only implemented for"
                + " constants, polynomials in one variable and linear polynomials, not " + this);
    }

    /** The exponents each variable is raised to in the terms with a nonzero coefficient (never 0, see the constructor). */
    private Map<Variable, List<Double>> exponentsByVariable() {
        final Map<Variable, List<Double>> exponents = new TreeMap<>();
        for (final MultivariatePolynomialTerm term : this.terms) {
            if (term.getCoefficient() == 0.0) {
                continue;
            }
            term.getVariableToExponentMap().forEach((variable, exponent) ->
                    exponents.computeIfAbsent(variable, v -> new ArrayList<>()).add(exponent));
        }
        return exponents;
    }

    private static boolean isWhole(final double value) {
        return value == Math.rint(value);
    }

    /**
     * The same polynomial without its terms whose coefficient is 0, so x·y + 0x + 0 becomes x·y.
     * This polynomial is not changed.
     */
    @Override
    public MultivariatePolynomial simplify() {
        return new MultivariatePolynomial(
                this.getFuncName(),
                this.getVariables().stream().toList(),
                this.isIndefiniteIntegral(),
                this.terms.stream().filter(term -> term.getCoefficient() != 0.0).toList());
    }

    @Override
    public AbstractMultivariateFunction partialEvaluate(Map<Variable, Double> variableToValuesMap) {
        final List<MultivariatePolynomialTerm> newTerms = this.terms.stream()
                .map(term -> term.partialEvaluate(variableToValuesMap))
                .filter(term -> term.getCoefficient() != 0.0)
                .toList();

        final List<Variable> newVariableList = this.getVariables().stream()
                .filter(variable -> !variableToValuesMap.containsKey(variable))
                .toList();

        return new MultivariatePolynomial(
                this.getFuncName(),
                newVariableList,
                this.isIndefiniteIntegral(),
                newTerms
        );
    }

    @Override
    public double evaluate(final Map<Variable, Double> values) {
        double sum = 0;
        for (final MultivariatePolynomialTerm term : this.terms) {
            sum += term.value(values);
        }
        return sum;
    }

    @Override
    public AbstractMultivariateFunction partialDerivative(Variable variable) {
        return new MultivariatePolynomial(
                this.getFuncName(),
                this.getVariables().stream().toList(),
                this.isIndefiniteIntegral(),
                this.terms.stream()
                        .map(term -> term.partialDerivative(variable))
                        .toList()
        );
    }

    /**
     * The sum, with like terms combined: (5x·y + x²) + (2x·y) is 7x·y + x². It uses the
     * variables of both polynomials. Terms whose coefficients cancel stay with a coefficient of
     * 0 (see {@link #simplify()}).
     * @throws UnsupportedOperationException when the other function is not a polynomial
     */
    @Override
    public AbstractMultivariateFunction add(final AbstractMultivariateFunction other) {
        if (other instanceof MultivariatePolynomial polynomial) {
            return new MultivariatePolynomial(
                    String.format("(%s + %s)", this.getFuncName(), other.getFuncName()),
                    Stream.concat(this.getVariables().stream(), other.getVariables().stream()).distinct().toList(),
                    this.isIndefiniteIntegral(),
                    Stream.concat(this.terms.stream(), polynomial.terms.stream().filter(term -> term.getCoefficient() != 0.0))
                            .toList()
            );
        } else {
            throw new UnsupportedOperationException(
                    "Multivariate polynomial addition with function type " + other.getClass().getName() +  " not supported");
        }
    }

    @Override
    public AbstractMultivariateFunction subtract(final AbstractMultivariateFunction other) {
        if (other instanceof MultivariatePolynomial) {
            final MultivariatePolynomial otherFuncNegated = new MultivariatePolynomial(
                    other.getFuncName(),
                    other.getVariables().stream().toList(),
                    other.isIndefiniteIntegral(),
                    ((MultivariatePolynomial) other).terms.stream()
                            .map(MultivariatePolynomialTerm::negate)
                            .toList()
            );
            final MultivariatePolynomial newFunc = (MultivariatePolynomial) this.add(otherFuncNegated);
            return new MultivariatePolynomial(
                    String.format("(%s - %s)", this.getFuncName(), other.getFuncName()),
                    newFunc.getVariables().stream().toList(),
                    this.isIndefiniteIntegral(),
                    newFunc.terms.stream().toList()
            );
        } else {
            throw new UnsupportedOperationException(
                    String.format("Multivariate polynomial subtraction with function type %s not supported",  other.getClass().getName())
            );
        }
    }

    @Override
    public AbstractMultivariateFunction multiply(final AbstractMultivariateFunction other) {
        if (other instanceof MultivariatePolynomial) {
            final Set<Variable> newVariables = new HashSet<>(
                    Stream.concat(this.getVariables().stream(), other.getVariables().stream())
                            .toList()
            );
            final List<MultivariatePolynomialTerm> newTerms = new ArrayList<>();
            for (final MultivariatePolynomialTerm term1: this.terms) {
                for (final MultivariatePolynomialTerm term2: ((MultivariatePolynomial) other).terms) {
                    newTerms.add(term1.multiply(term2));
                }
            }
            return new MultivariatePolynomial(
                    String.format("(%s x %s)", this.getFuncName(), other.getFuncName()),
                    newVariables.stream().toList(),
                    this.isIndefiniteIntegral(),
                    newTerms
            );
        } else {
            throw new UnsupportedOperationException(
                    String.format("Multivariate polynomial multiplication with function type %s not supported", other.getClass().getName())
            );
        }
    }

    /**
     * Divides by a nonzero constant or by a single nonzero term c · x^a · y^b · ...: each term's
     * coefficient is divided by c and each variable's exponent is lowered by the divisor's, so
     * (6x²y + 3xy²) / (3xy) is 2x + y. An exponent that reaches 0 drops the variable, and one
     * below 0 stays (x / x² is x^-1).
     * @throws ArithmeticException when dividing by 0
     * @throws UnsupportedOperationException when dividing by a polynomial with more than one term,
     * or by a function that is not a polynomial or a constant
     */
    @Override
    public AbstractMultivariateFunction divide(final AbstractMultivariateFunction other) {
        final MultivariatePolynomialTerm divisor;
        if (other instanceof MultivariateConstant constant) {
            divisor = new MultivariatePolynomialTerm(Map.of(), constant.getValue());
        } else if (other instanceof MultivariatePolynomial polynomial) {
            final List<MultivariatePolynomialTerm> nonZero = polynomial.terms.stream()
                    .filter(term -> term.getCoefficient() != 0.0)
                    .toList();
            if (nonZero.isEmpty()) {
                throw new ArithmeticException("Division by the zero polynomial " + other.getFuncName());
            }
            if (nonZero.size() > 1) {
                throw new UnsupportedOperationException("Multivariate polynomial division is only supported by a"
                        + " constant or a single term, not by " + polynomial);
            }
            divisor = nonZero.get(0);
        } else {
            throw new UnsupportedOperationException(
                    String.format("Multivariate polynomial division by function type %s not supported", other.getClass().getName()));
        }
        if (divisor.getCoefficient() == 0.0) {
            throw new ArithmeticException("Division by zero");
        }

        final List<MultivariatePolynomialTerm> quotientTerms = new ArrayList<>();
        for (final MultivariatePolynomialTerm term : this.terms) {
            final Map<Variable, Double> exponents = new TreeMap<>(term.getVariableToExponentMap());
            divisor.getVariableToExponentMap().forEach((variable, exponent) ->
                    exponents.merge(variable, -exponent, Double::sum));
            exponents.values().removeIf(exponent -> exponent == 0.0);
            quotientTerms.add(new MultivariatePolynomialTerm(exponents, term.getCoefficient() / divisor.getCoefficient()));
        }
        return new MultivariatePolynomial(
                String.format("(%s / %s)", this.getFuncName(), other.getFuncName()),
                Stream.concat(this.getVariables().stream(), other.getVariables().stream()).distinct().toList(),
                this.isIndefiniteIntegral(),
                quotientTerms
        );
    }

    @Override
    public String toString() {
        String lh = this.getFuncName() + "(";
        lh += this.getVariables().stream()
                .map(Variable::getName)
                .sorted()
                .reduce((s1, s2) -> s1 + ", " + s2)
                .orElse("");
        lh += ") = ";
        return lh + this.terms.stream()
                .map(MultivariatePolynomialTerm::toString)
                .reduce((s1, s2) -> s1 + " + " + s2)
                .orElse("");
    }

}
