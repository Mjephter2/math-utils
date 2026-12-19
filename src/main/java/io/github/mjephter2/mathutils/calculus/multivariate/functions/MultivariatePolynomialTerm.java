package io.github.mjephter2.mathutils.calculus.multivariate.functions;

import io.github.mjephter2.mathutils.core.Variable;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * An immutable term c · x^a · y^b · ... of a multivariate polynomial. Every operation returns a
 * new term.
 */
public final class MultivariatePolynomialTerm {
    /**
     * Each variable's exponent, sorted by variable name. The map cannot be changed.
     */
    private final Map<Variable, Double> variableToExponentMap;
    private final Double coefficient;
    /** The variables and their exponents as arrays, in the map's order, for a fast evaluate. */
    private final Variable[] variables;
    private final double[] exponents;

    public MultivariatePolynomialTerm(final Map<Variable, Double> variableToExponentMap, final Double coefficient) {
        this.variableToExponentMap = Collections.unmodifiableSortedMap(new TreeMap<>(variableToExponentMap));
        this.coefficient = coefficient;
        this.variables = this.variableToExponentMap.keySet().toArray(new Variable[0]);
        this.exponents = this.variableToExponentMap.values().stream().mapToDouble(Double::doubleValue).toArray();
    }

    public boolean isConstant() {
        return variableToExponentMap.isEmpty();
    }

    public static MultivariatePolynomialTerm defaultPolynomialTerm() {
        return new MultivariatePolynomialTerm(
                new TreeMap<>(Map.of(
                        Variable.defaultVariable(), 1.0,
                        new Variable("y"), 1.0
                )),
                1.0
        );
    }

    public boolean containsVariable(final Variable variable) {
        return this.getVariableToExponentMap().containsKey(variable);
    }

    public MultivariatePolynomialTerm simplify() {
        final Map<Variable, Double> newVariableToExponentMap = new LinkedHashMap<>();
        for (Map.Entry<Variable, Double> entry : this.variableToExponentMap.entrySet()) {
            if (entry.getValue() != 0.0) {
                newVariableToExponentMap.put(entry.getKey(), entry.getValue());
            }
        }
        return new MultivariatePolynomialTerm(newVariableToExponentMap, this.coefficient);
    }

    public MultivariatePolynomialTerm partialEvaluate(final Map<Variable, Double> inputVariableToValueMap) {
        Double newCoefficient = this.coefficient;
        for (Map.Entry<Variable, Double> entry : inputVariableToValueMap.entrySet()) {
            if (variableToExponentMap.containsKey(entry.getKey())) {
                newCoefficient *= Math.pow(entry.getValue(), variableToExponentMap.get(entry.getKey()));
            }
        }
        final Map<Variable, Double> newVariableToExponentMap = new LinkedHashMap<>();
        for(Map.Entry<Variable, Double> entry : variableToExponentMap.entrySet()) {
            if (!inputVariableToValueMap.containsKey(entry.getKey())) {
                newVariableToExponentMap.put(entry.getKey(), entry.getValue());
            }
        }
        return new MultivariatePolynomialTerm(newVariableToExponentMap, newCoefficient);
    }

    /**
     * The term's value: the coefficient times each of the term's variables raised to its
     * exponent. Values for variables the term does not have are ignored, so 3x² at
     * (x = 2, y = 5) is 12.
     * @throws IllegalArgumentException when a variable of the term has no value
     */
    public Double evaluate(final Map<Variable, Double> inputVariableToValueMap) {
        return this.value(inputVariableToValueMap);
    }

    /** {@link #evaluate} without boxing the result, for {@link MultivariatePolynomial#evaluate}. */
    double value(final Map<Variable, Double> values) {
        double product = this.coefficient;
        for (int i = 0; i < this.variables.length; i++) {
            final Double value = values.get(this.variables[i]);
            if (value == null) {
                verifyCompleteInputValues(values);
                throw new IllegalArgumentException("No value for " + this.variables[i].getName());
            }
            product *= power(value, this.exponents[i]);
        }
        return product;
    }

    /** x^n, multiplying directly for the small whole exponents that most terms have. */
    private static double power(final double x, final double n) {
        if (n == 1) {
            return x;
        } else if (n == 2) {
            return x * x;
        } else if (n == 3) {
            return x * x * x;
        }
        return Math.pow(x, n);
    }

    public void verifyCompleteInputValues(final Map<Variable, Double> values) {
        final Set<Variable> missingVariableValues = this.variableToExponentMap.keySet().stream().filter(variable -> !values.containsKey(variable))
                .collect(Collectors.toSet());
        if (!missingVariableValues.isEmpty()) {
            throw new IllegalArgumentException("\nMissing variable values: " + String.join(", ", missingVariableValues.stream().map(Variable::getName).toList()));
        }
    }

    public MultivariatePolynomialTerm multiply(final MultivariatePolynomialTerm other) {
        final Set<Variable> newVarSet = Stream
                .concat(this.variableToExponentMap.keySet().stream(), other.variableToExponentMap.keySet().stream())
                .collect(Collectors.toSet());
        final Map<Variable, Double> newVarToExponentMap = new HashMap<>();
        for (final Variable variable: newVarSet) {
            newVarToExponentMap.put(variable, this.variableToExponentMap.getOrDefault(variable, 0.0) + other.variableToExponentMap.getOrDefault(variable, 0.0));
        }

        return new MultivariatePolynomialTerm(newVarToExponentMap, this.coefficient * other.getCoefficient());
    }

    public List<MultivariatePolynomialTerm> add(final MultivariatePolynomialTerm other) {
        if (this.isLikeTerm(other)) {
            return List.of(new MultivariatePolynomialTerm(this.variableToExponentMap, this.coefficient + other.coefficient));
        }
        return List.of(this, other);
    }

    public boolean isLikeTerm(final MultivariatePolynomialTerm other) {
        return this.variableToExponentMap.equals(other.getVariableToExponentMap());
    }

    /**
     * The term's partial derivative with respect to {@code variable}: c · x^p becomes c·p · x^(p-1),
     * and the variable is dropped when its new exponent is 0, so ∂/∂x (3x·y) is 3y. A term without
     * the variable is constant in it, so its derivative is the zero term.
     */
    public MultivariatePolynomialTerm partialDerivative(final Variable variable) {
        if (!this.variableToExponentMap.containsKey(variable)) {
            return new MultivariatePolynomialTerm(Map.of(), 0.0);
        }
        final Map<Variable, Double> newVariableToExponentMap = new HashMap<>(this.variableToExponentMap);
        final double exponent = newVariableToExponentMap.get(variable);
        final Double newCoefficient = this.coefficient * exponent;
        if (exponent == 1.0) {
            newVariableToExponentMap.remove(variable);
        } else {
            newVariableToExponentMap.put(variable, exponent - 1.0);
        }
        return new MultivariatePolynomialTerm(newVariableToExponentMap, newCoefficient);
    }

    public MultivariatePolynomialTerm negate() {
        return new MultivariatePolynomialTerm(this.variableToExponentMap, -this.coefficient);
    }

    /**
     * Two terms are equal when they have the same coefficient and the same exponent for each
     * variable. A variable with exponent 0 counts, so x^0 · y is not equal to y; see
     * {@link #simplify()}. Coefficients compare by value, so -0.0 equals 0.0.
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof MultivariatePolynomialTerm term
                && Double.valueOf(this.coefficient + 0.0).equals(term.coefficient + 0.0)
                && this.variableToExponentMap.equals(term.variableToExponentMap);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.coefficient + 0.0, this.variableToExponentMap);
    }

    public String toString() {
        if (isConstant()) {
            return coefficient.toString();
        }
        if (coefficient == 0.0) {
            return "0";
        }

        return (coefficient == 1.0 ? "" : coefficient.toString()) + (coefficient == 1.0 ? "" : " * ") +
                variableToExponentMap.entrySet().stream()
                        .filter(entry -> entry.getValue() != 0.0)
                        .map(entry -> entry.getKey().getName() + "^" + entry.getValue())
                        .reduce((s1, s2) -> s1 + " * " + s2)
                        .orElse("");
    }

    /**
     * Each variable's exponent, sorted by variable name. The map cannot be changed.
     */
    public Map<Variable, Double> getVariableToExponentMap() {
        return this.variableToExponentMap;
    }

    public Double getCoefficient() {
        return this.coefficient;
    }
}
