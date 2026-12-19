package io.github.mjephter2.mathutils.calculus.multivariate.functions;

import io.github.mjephter2.mathutils.calculus.MultivariateFunction;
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

/**
 * A polynomial in several variables: a sum of terms c · x₁^p₁ · x₂^p₂ · … · xₙ^pₙ, each a
 * coefficient c times variables raised to exponents, such as 3x²y + 2y - 1. It never changes once
 * built: operations such as add, subtract and multiply return a new polynomial.
 */
public final class MultivariatePolynomial implements MultivariateFunction {

    private final String funcName;

    /** The variables of the polynomial. The set cannot be changed. */
    private final Set<Variable> variables;

    /**
     * The terms, in the order first given, with like terms combined and exponents of 0 dropped.
     * The set cannot be changed.
     */
    private final Set<MultivariatePolynomialTerm> terms;

    /**
     * A polynomial with the given terms. Each term is simplified (a variable with exponent 0 is
     * dropped) and like terms are combined, so x·y + 2x·y + 3 is stored as 3x·y + 3. Terms with a
     * coefficient of 0 are kept until {@link #simplify()}.
     * @param funcName the function name
     * @param variableList the variables, in order
     * @param terms the terms
     */
    public MultivariatePolynomial(
            final String funcName,
            final List<Variable> variableList,
            final List<MultivariatePolynomialTerm> terms) {
        this.funcName = checkedName(funcName);
        this.variables = Set.copyOf(variableList);
        Objects.requireNonNull(terms, "terms");
        this.terms = combineLikeTerms(terms);
    }

    /**
     * {@return the name, checked: it cannot be null or empty, and must start with a letter}
     * @throws IllegalArgumentException when the name is null, empty or starts with a digit
     */
    static String checkedName(final String funcName) {
        if (funcName == null || funcName.isEmpty() || Character.isDigit(funcName.charAt(0))) {
            throw new IllegalArgumentException("Function Name cannot be empty and must start with a letter!");
        }
        return funcName;
    }

    @Override
    public String getFuncName() {
        return this.funcName;
    }

    @Override
    public Set<Variable> getVariables() {
        return this.variables;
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
     * {@return the terms, with like terms combined} The set cannot be changed.
     */
    public Set<MultivariatePolynomialTerm> getTerms() {
        return this.terms;
    }

    /**
     * {@return whether some term has the variable}
     * @param variable the variable to look for
     */
    public boolean containsVariable(final Variable variable) {
        return this.terms.stream().anyMatch(term -> term.containsVariable(variable));
    }

    /**
     * {@return whether this is constant}
     */
    public boolean isConstant() {
        return this.terms.stream().allMatch(MultivariatePolynomialTerm::isConstant);
    }

    /**
     * {@return the values each variable can take, given the exponents it is raised to:
     * <ul>
     *   <li>only whole exponents of 0 or more: every real number;</li>
     *   <li>some positive exponent that is not whole (x^0.5): x ≥ 0;</li>
     *   <li>some negative exponent that is not whole (x^-0.5), or a negative whole exponent
     *   together with a positive one that is not whole (x^-1 and x^0.5): x &gt; 0;</li>
     *   <li>some negative whole exponent and none that is not whole (x^-1): every x except 0.</li>
     * </ul>
     * The map cannot be changed}
     */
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
     * {@return the values the polynomial takes, when they are simple to find exactly:
     * <ul>
     *   <li>a constant c (or no terms, which is 0): [c, c];</li>
     *   <li>a polynomial in one variable with whole exponents of 0 or more: the exact range of
     *   that one-variable polynomial, so x² + 1 gives [1, ∞);</li>
     *   <li>a linear polynomial in several variables (whole exponents of 0 or 1, no products of
     *   variables), such as 2x - y + 3: every real number.</li>
     * </ul>}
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

    /** {@return the exponents each variable is raised to in the terms with a nonzero coefficient (never 0, see the constructor)} */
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
     * {@return the same polynomial without its terms whose coefficient is 0, so x·y + 0x + 0 becomes x·y}
     * This polynomial is not changed.
     */
    @Override
    public MultivariatePolynomial simplify() {
        return new MultivariatePolynomial(
                this.getFuncName(),
                this.getVariables().stream().toList(),
                this.terms.stream().filter(term -> term.getCoefficient() != 0.0).toList());
    }

    /**
     * {@return the polynomial with the given variables replaced by their values, as a polynomial of
     * the other variables: 3xy + x at x = 2 is 6y + 2}
     * Terms that become 0 are dropped.
     * @param variableToValuesMap values for some of the variables
     */
    public MultivariatePolynomial partialEvaluate(Map<Variable, Double> variableToValuesMap) {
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
                newTerms
        );
    }

    @Override
    public double evaluate(final Map<Variable, Double> values) {
        double sum = 0;
        for (final MultivariatePolynomialTerm term : this.terms) {
            sum += term.evaluate(values);
        }
        return sum;
    }

    @Override
    public MultivariatePolynomial partialDerivative(Variable variable) {
        return new MultivariatePolynomial(
                this.getFuncName(),
                this.getVariables().stream().toList(),
                this.terms.stream()
                        .map(term -> term.partialDerivative(variable))
                        .toList()
        );
    }

    /**
     * {@return the sum, with like terms combined: (5x·y + x²) + (2x·y) is 7x·y + x²} It uses the
     * variables of both polynomials. Terms whose coefficients cancel stay with a coefficient of
     * 0 (see {@link #simplify()}).
     * @param other the polynomial to combine with
     * @throws UnsupportedOperationException when the other function is not a polynomial
     */
    public MultivariatePolynomial add(final MultivariatePolynomial other) {
        return new MultivariatePolynomial(
                String.format("(%s + %s)", this.getFuncName(), other.getFuncName()),
                Stream.concat(this.getVariables().stream(), other.getVariables().stream()).distinct().toList(),
                Stream.concat(this.terms.stream(), other.terms.stream().filter(term -> term.getCoefficient() != 0.0))
                        .toList()
        );
    }

    /**
     * {@return the difference, with like terms combined} It uses the variables of both polynomials.
     * @param other the polynomial to combine with
     */
    public MultivariatePolynomial subtract(final MultivariatePolynomial other) {
        final MultivariatePolynomial otherFuncNegated = new MultivariatePolynomial(
                other.getFuncName(),
                other.getVariables().stream().toList(),
                other.terms.stream()
                        .map(MultivariatePolynomialTerm::negate)
                        .toList()
        );
        final MultivariatePolynomial newFunc = this.add(otherFuncNegated);
        return new MultivariatePolynomial(
                String.format("(%s - %s)", this.getFuncName(), other.getFuncName()),
                newFunc.getVariables().stream().toList(),
                newFunc.terms.stream().toList()
        );
    }

    /**
     * {@return the product: every term of this polynomial times every term of the other, with like terms
     * combined} It uses the variables of both polynomials.
     * @param other the polynomial to combine with
     */
    public MultivariatePolynomial multiply(final MultivariatePolynomial other) {
        final Set<Variable> newVariables = new HashSet<>(
                Stream.concat(this.getVariables().stream(), other.getVariables().stream())
                        .toList()
        );
        final List<MultivariatePolynomialTerm> newTerms = new ArrayList<>();
        for (final MultivariatePolynomialTerm term1: this.terms) {
            for (final MultivariatePolynomialTerm term2: other.terms) {
                newTerms.add(term1.multiply(term2));
            }
        }
        return new MultivariatePolynomial(
                String.format("(%s x %s)", this.getFuncName(), other.getFuncName()),
                newVariables.stream().toList(),
                newTerms
        );
    }

    /**
     * Divides by a single nonzero term c · x^a · y^b · ...: each term's coefficient is divided by
     * c and each variable's exponent is lowered by the divisor's, so (6x²y + 3xy²) / (3xy) is
     * 2x + y. An exponent that reaches 0 drops the variable, and one below 0 stays (x / x² is x^-1).
     * Terms of the divisor with a coefficient of 0 are ignored.
     * @param other the divisor
     * @return the quotient
     * @throws ArithmeticException when dividing by the zero polynomial
     * @throws UnsupportedOperationException when the divisor has more than one nonzero term
     */
    public MultivariatePolynomial divide(final MultivariatePolynomial other) {
        final List<MultivariatePolynomialTerm> nonZero = other.terms.stream()
                .filter(term -> term.getCoefficient() != 0.0)
                .toList();
        if (nonZero.isEmpty()) {
            throw new ArithmeticException("Division by the zero polynomial " + other.getFuncName());
        }
        if (nonZero.size() > 1) {
            throw new UnsupportedOperationException("Multivariate polynomial division is only supported by a"
                    + " constant or a single term, not by " + other);
        }
        return divideByTerm(nonZero.get(0), other.getFuncName(), other.getVariables());
    }

    /**
     * Divides every coefficient by a nonzero constant.
     * @param other the constant to divide by
     * @return the quotient
     * @throws ArithmeticException when the constant is 0
     */
    public MultivariatePolynomial divide(final MultivariateConstant other) {
        if (other.getValue() == 0.0) {
            throw new ArithmeticException("Division by zero");
        }
        return divideByTerm(new MultivariatePolynomialTerm(Map.of(), other.getValue()), other.getFuncName(), Set.of());
    }

    private MultivariatePolynomial divideByTerm(final MultivariatePolynomialTerm divisor, final String divisorName,
                                                final Set<Variable> divisorVariables) {
        final List<MultivariatePolynomialTerm> quotientTerms = new ArrayList<>();
        for (final MultivariatePolynomialTerm term : this.terms) {
            final Map<Variable, Double> exponents = new TreeMap<>(term.getVariableToExponentMap());
            divisor.getVariableToExponentMap().forEach((variable, exponent) ->
                    exponents.merge(variable, -exponent, Double::sum));
            exponents.values().removeIf(exponent -> exponent == 0.0);
            quotientTerms.add(new MultivariatePolynomialTerm(exponents, term.getCoefficient() / divisor.getCoefficient()));
        }
        return new MultivariatePolynomial(
                String.format("(%s / %s)", this.getFuncName(), divisorName),
                Stream.concat(this.getVariables().stream(), divisorVariables.stream()).distinct().toList(),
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
        return lh + formula();
    }

    /**
     * {@return the polynomial as text, such as x^2 + 2x - 3: its nonzero terms in order, joined with
     * " + " or " - " by sign} With no nonzero terms it is "0".
     */
    public String formula() {
        final StringBuilder text = new StringBuilder();
        for (final MultivariatePolynomialTerm term : this.terms) {
            if (term.getCoefficient() == 0.0) {
                continue;
            }
            final String printed = term.toString();
            if (text.length() == 0) {
                text.append(printed);
            } else if (printed.startsWith("-")) {
                text.append(" - ").append(printed.substring(1));
            } else {
                text.append(" + ").append(printed);
            }
        }
        return text.length() == 0 ? "0" : text.toString();
    }

}
