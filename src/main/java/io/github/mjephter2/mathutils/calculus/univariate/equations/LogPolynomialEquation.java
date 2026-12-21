package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * An equation that is a polynomial of degree 2 or more in one logarithm L, such as
 * ln(x)² - 3ln(x) + 2 = 0: with u = L it is a polynomial equation in u, whose solutions r each
 * give the equation L = r, solved as a logarithm equation. Here u = 1 and u = 2 give x = e and x = e².
 */
final class LogPolynomialEquation {

    /** The name of the unknown that stands for the logarithm in the steps. */
    private static final String UNKNOWN = "u";

    private final LogFunction log;
    private final PolynomialFunction polynomial;

    private LogPolynomialEquation(final LogFunction log, final PolynomialFunction polynomial) {
        this.log = log;
        this.polynomial = polynomial;
    }

    /**
     * {@return the equation left = right as a polynomial in a logarithm, when every term of both
     * sides is a number times a power of the same logarithm (the power counted by how many times
     * the logarithm is a factor), the logarithm's body is a polynomial, and some power is 2 or
     * more; terms whose other factors cancel to a number, such as x²·(1/x)·(1/x), count as that
     * number}
     * @param left the left side
     * @param right the right side
     * @param varName the variable of the equation
     */
    static Optional<LogPolynomialEquation> of(final UnivariateFunction left, final UnivariateFunction right,
            final String varName) {
        final Map<Integer, Double> coefficients = new TreeMap<>();
        final LogFunction[] log = new LogFunction[1];
        if (!addTerms(left, 1, varName, coefficients, log) || !addTerms(right, -1, varName, coefficients, log)
                || log[0] == null || GeneralEquation.asPolynomial(log[0].getBody(), varName).isEmpty()) {
            return Optional.empty();
        }
        final List<PolynomialTerm> terms = new LinkedList<>();
        coefficients.forEach((power, coefficient) -> terms.add(new PolynomialTerm(coefficient, UNKNOWN, power)));
        final PolynomialFunction polynomial = new PolynomialFunction(terms, "p", UNKNOWN);
        return polynomial.getDegree() < 2 ? Optional.empty()
                : Optional.of(new LogPolynomialEquation(log[0], polynomial));
    }

    /**
     * Adds the side's terms, times the sign, to the coefficients of the powers of the logarithm.
     * @return whether every term is a number times a power of the one logarithm
     */
    private static boolean addTerms(final UnivariateFunction side, final int sign, final String varName,
            final Map<Integer, Double> coefficients, final LogFunction[] log) {
        final List<? extends UnivariateFunction> terms = side instanceof ComplexFunction sum ? sum.getFunctions() : List.of(side);
        for (final UnivariateFunction term : terms) {
            final List<UnivariateFunction> factors = new ArrayList<>();
            double coefficient = term instanceof LogFunction ? 1 : 0;
            if (term instanceof LogFunction single) {
                factors.add(single);
            } else if (term instanceof CompositeFunction product) {
                coefficient = ZeroProduct.flatten(product, factors);
            } else {
                final Optional<Double> number = GeneralEquation.numberValueOf(term, varName);
                if (number.isEmpty()) {
                    return false;
                }
                coefficient = number.get();
            }
            int power = 0;
            final List<UnivariateFunction> rest = new ArrayList<>();
            for (final UnivariateFunction factor : factors) {
                if (factor instanceof LogFunction factorLog && (log[0] == null || log[0].equals(factorLog))) {
                    log[0] = factorLog;
                    power++;
                } else {
                    rest.add(factor);
                }
            }
            if (!rest.isEmpty()) {
                final Optional<Double> number = GeneralEquation.numberValueOf(new CompositeFunction("t", rest), varName);
                if (number.isEmpty()) {
                    return false;
                }
                coefficient *= number.get();
            }
            coefficients.merge(power, sign * coefficient, Double::sum);
        }
        return true;
    }

    /** {@return the solutions of L = r for every solution r of the polynomial equation in u = L} */
    EquationSolution solve() {
        final EquationSolution values = valuesOfLog();
        final Map<Double, Integer> multiplicities = new TreeMap<>();
        final Map<Double, ExactValue> exactValues = new LinkedHashMap<>();
        values.roots().forEach((value, multiplicity) -> {
            final EquationSolution solutions = GeneralEquation.builder().leftSide(this.log)
                    .rightSide(new ConstantFunction("c", value)).build().solve();
            solutions.roots().forEach((root, rootMultiplicity) -> {
                multiplicities.merge(root, multiplicity * rootMultiplicity, Integer::sum);
                final ExactValue exact = solutions.exactValues().get(root);
                if (exact != null) {
                    exactValues.putIfAbsent(root, exact);
                }
            });
        });
        final Map<ExactValue, Integer> exact = new LinkedHashMap<>();
        final Map<Double, Integer> approximate = new TreeMap<>();
        multiplicities.forEach((root, multiplicity) -> {
            if (exactValues.containsKey(root)) {
                exact.put(exactValues.get(root), multiplicity);
            } else {
                approximate.put(root, multiplicity);
            }
        });
        return EquationSolution.ofExactValuesAndRoots(exact, approximate);
    }

    /** {@return the solutions of the polynomial equation in u, the values the logarithm must take} */
    private EquationSolution valuesOfLog() {
        return new PolynomialEquation(this.polynomial, PolynomialFunction.constant(0, "z", UNKNOWN)).solve();
    }

    /**
     * {@return the steps: {@code logPolynomial.substitute} (value {@code unknown}, the u), giving
     * what u stands for and the polynomial equation in u; the steps of a
     * linear or quadratic polynomial equation; then {@code logPolynomial.solutions} (value
     * {@code unknown}), giving the values of the logarithm and the solutions they lead to}
     * @param answer the solution of the equation
     * @param varName the variable of the equation
     */
    List<Step> steps(final EquationSolution answer, final String varName) {
        final List<Step> steps = new ArrayList<>();
        final PolynomialFunction zero = PolynomialFunction.constant(0, "z", UNKNOWN);
        steps.add(Step.of("logPolynomial.substitute", UNKNOWN + " = " + GeneralEquation.sideLatex(this.log, varName)
                + ": \\quad " + this.polynomial.toLatex() + " = 0", Map.of("unknown", UNKNOWN)));
        steps.addAll(GeneralEquation.polynomialSteps(this.polynomial, zero));
        steps.add(Step.of("logPolynomial.solutions", UNKNOWN + " \\in " + GeneralEquation.pointsLatex(valuesOfLog())
                + ", \\quad " + Latex.variable(varName) + " \\in " + GeneralEquation.pointsLatex(answer),
                Map.of("unknown", UNKNOWN)));
        return steps;
    }
}
