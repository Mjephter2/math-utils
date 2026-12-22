package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactExponential;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.IntStream;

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
            final ExactValue logValue = values.exactValues().get(value);
            final boolean withRoot = logValue != null && !logValue.isRational();
            final List<ExactValue> powers = withRoot ? powerRoots(logValue) : List.of();
            solutions.roots().forEach((root, rootMultiplicity) -> {
                multiplicities.merge(root, multiplicity * rootMultiplicity, Integer::sum);
                // the logarithm equation only sees the decimal of a value r with a square root, so
                // its exact values for such r are guesses from that decimal: only powers of e count
                final ExactValue exact = withRoot ? powers.stream()
                        .filter(candidate -> close(candidate.doubleValue(), root)).findFirst().orElse(null)
                        : solutions.exactValues().get(root);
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

    /**
     * {@return the solutions of log_B(p) = r for a value r of the logarithm with a square root,
     * such as √2 or (-3 + √5)/2, or that is a power such as 2^(1/3), as powers of the base B (e, or a fraction such as 10): x = (B^r - b)/a
     * for a body p = a·x + b, and x = ±B^(r/n)/s for a body p = a·xⁿ with a = sⁿ for a fraction s
     * (the negative one only for an even n); empty when the base is no fraction, or the body has
     * another form}
     * @param r the exact value of the logarithm, a number with a square root or a power
     */
    private List<ExactValue> powerRoots(final ExactValue r) {
        final Optional<ExactNumber> base = this.log instanceof NaturalLogFunction ? Optional.empty()
                : ExactNumber.recognize(this.log.getBase());
        if (!(this.log instanceof NaturalLogFunction) && base.isEmpty()) {
            return List.of();
        }
        final PolynomialFunction body = GeneralEquation.asPolynomial(this.log.getBody(), this.log.getVarName()).orElseThrow();
        final int degree = body.getDegree();
        final Optional<ExactNumber> lead = ExactNumber.recognize(coefficient(body, degree));
        if (lead.isEmpty()) {
            return List.of();
        }
        if (degree == 1) {
            return ExactNumber.recognize(coefficient(body, 0))
                    .flatMap(b -> power(base, r).flatMap(power -> ExactArithmetic.add(power, b.negate())))
                    .flatMap(top -> ExactArithmetic.divide(top, lead.get()))
                    .map(List::of).orElse(List.of());
        }
        if (IntStream.range(0, degree).anyMatch(k -> coefficient(body, k) != 0)) {
            return List.of();
        }
        // a·xⁿ = B^r: x = B^(r/n)/s for a = sⁿ, so only a whose n-th root is a fraction
        final ExactValue scale = ExactPower.power(lead.get().signum() < 0 ? lead.get().negate() : lead.get(), ExactNumber.fraction(1, degree));
        if (!scale.isRational() || degree % 2 == 0 && lead.get().signum() < 0) {
            return List.of();
        }
        final ExactNumber s = lead.get().signum() < 0 ? ((ExactNumber) scale).negate() : (ExactNumber) scale;
        return ExactArithmetic.divide(r, ExactNumber.of(degree)).flatMap(k -> power(base, k))
                .flatMap(power -> ExactArithmetic.divide(power, s))
                .map(root -> degree % 2 == 0 ? List.of(ExactArithmetic.negate(root), root) : List.of(root))
                .orElse(List.of());
    }

    /**
     * {@return B^k for an exponent k with a square root or that is a power such as 2^(1/3): e^k
     * when there is no fraction base B}
     */
    private static Optional<ExactValue> power(final Optional<ExactNumber> base, final ExactValue k) {
        return base.isPresent() ? ExactExponential.power(base.get(), k) : ExactExponential.exp(k);
    }

    /** {@return the coefficient of x^k in the polynomial} */
    private static double coefficient(final PolynomialFunction polynomial, final int k) {
        return polynomial.getTerms().stream().filter(term -> term.getExponent() == k)
                .mapToDouble(PolynomialTerm::getCoefficient).sum();
    }

    /** {@return whether the exact value's double and the numeric root agree to about 1e-9} */
    private static boolean close(final double exact, final double root) {
        return Math.abs(exact - root) <= 1e-9 * Math.max(1, Math.abs(root));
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
