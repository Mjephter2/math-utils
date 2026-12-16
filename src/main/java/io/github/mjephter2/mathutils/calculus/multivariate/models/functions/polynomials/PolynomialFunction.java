package io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials;

import lombok.NonNull;
import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.Variable;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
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
public class PolynomialFunction extends Function {

    @NonNull private final Set<PolynomialTerm> terms;

    public PolynomialFunction(
            @NonNull final String funcName,
            final List<Variable> variableList,
            final Boolean isIndefiniteIntegral,
            @NonNull final List<PolynomialTerm> terms) {
        super(funcName, variableList, FunctionType.POLYNOMIAL, isIndefiniteIntegral);
        this.terms = new HashSet<>(terms);
        this.simplify();
    }

    public PolynomialFunction(
            @NonNull final String funcName,
            final List<Variable> variableList,
            final Boolean isIndefiniteIntegral,
            @NonNull List<PolynomialTerm> terms,
            final Map<Variable, Double> evalValues) {
        super(funcName, variableList, FunctionType.POLYNOMIAL, isIndefiniteIntegral, evalValues);
        this.terms = new HashSet<>(terms);
        this.simplify();
    }

    @Override
    public boolean containsVariable(final Variable variable) {
        return this.terms.stream().anyMatch(term -> term.containsVariable(variable));
    }

    @Override
    public boolean isConstant() {
        return this.terms.stream().allMatch(PolynomialTerm::isConstant);
    }

    /**
     * The values each variable can take, given the exponents it is raised to:
     * <ul>
     *   <li>only whole exponents of 0 or more: every real number;</li>
     *   <li>some positive exponent that is not whole (x^0.5): x ≥ 0;</li>
     *   <li>some negative exponent that is not whole (x^-0.5): x &gt; 0.</li>
     * </ul>
     * @throws UnsupportedOperationException when a variable has a negative whole exponent and no
     * exponent that is not whole (x^-1), since every x except 0 is not a single range
     */
    @Override
    public Map<Variable, Range> computeDomain() {
        final Map<Variable, Range> domain = new TreeMap<>();
        for (final Variable variable : this.getVariableSet()) {
            domain.put(variable, Range.all());
        }
        final Map<Variable, List<Double>> exponents = this.exponentsByVariable();
        for (final Map.Entry<Variable, List<Double>> entry : exponents.entrySet()) {
            final List<Double> powers = entry.getValue();
            final boolean negativeFraction = powers.stream().anyMatch(e -> e < 0 && !isWhole(e));
            final boolean positiveFraction = powers.stream().anyMatch(e -> e > 0 && !isWhole(e));
            final boolean negativeWhole = powers.stream().anyMatch(e -> e < 0 && isWhole(e));
            if (negativeFraction) {
                domain.put(entry.getKey(), Range.greaterThan(0));
            } else if (negativeWhole && positiveFraction) {
                domain.put(entry.getKey(), Range.greaterThan(0));
            } else if (negativeWhole) {
                throw new UnsupportedOperationException("The domain of " + entry.getKey().getName()
                        + " is every number except 0, which is not a single range");
            } else if (positiveFraction) {
                domain.put(entry.getKey(), Range.atLeast(0));
            } else {
                domain.put(entry.getKey(), Range.all());
            }
        }
        return domain;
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
    public List<Range> computeRange() {
        final List<PolynomialTerm> nonZero = this.terms.stream()
                .filter(term -> term.getCoefficient() != 0.0)
                .toList();
        final Map<Variable, List<Double>> exponents = this.exponentsByVariable();
        final boolean wholeNonNegative = exponents.values().stream()
                .flatMap(List::stream)
                .allMatch(e -> e >= 0 && isWhole(e));

        if (exponents.isEmpty()) {
            final double constant = nonZero.stream().mapToDouble(PolynomialTerm::getCoefficient).sum();
            return List.of(Range.singleton(constant));
        }
        if (wholeNonNegative && exponents.size() == 1) {
            final Variable variable = exponents.keySet().iterator().next();
            final LinkedList<io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm>
                    univariateTerms = new LinkedList<>();
            for (final PolynomialTerm term : nonZero) {
                final double exponent = term.getVariableToExponentMap().getOrDefault(variable, 0.0);
                univariateTerms.add(new io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm(
                        term.getCoefficient(), variable.getName(), (int) exponent));
            }
            return new io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction(
                    univariateTerms, this.getFuncName(), variable.getName()).getRange();
        }
        final boolean linear = wholeNonNegative && nonZero.stream()
                .allMatch(term -> variablesIn(term) <= 1 && term.getVariableToExponentMap().values().stream()
                        .allMatch(e -> e == 0.0 || e == 1.0));
        if (linear) {
            return List.of(Range.all());
        }
        throw new UnsupportedOperationException("The range of a multivariate polynomial is only implemented for"
                + " constants, polynomials in one variable and linear polynomials, not " + this);
    }

    /** The exponents each variable is raised to in the terms with a nonzero coefficient, leaving out 0. */
    private Map<Variable, List<Double>> exponentsByVariable() {
        final Map<Variable, List<Double>> exponents = new TreeMap<>();
        for (final PolynomialTerm term : this.terms) {
            if (term.getCoefficient() == 0.0) {
                continue;
            }
            term.getVariableToExponentMap().forEach((variable, exponent) -> {
                if (exponent != 0.0) {
                    exponents.computeIfAbsent(variable, v -> new ArrayList<>()).add(exponent);
                }
            });
        }
        return exponents;
    }

    /** How many variables appear in a term with an exponent other than 0. */
    private static long variablesIn(final PolynomialTerm term) {
        return term.getVariableToExponentMap().values().stream().filter(e -> e != 0.0).count();
    }

    private static boolean isWhole(final double value) {
        return value == Math.rint(value);
    }

    @Override
    public void simplify() {
        this.terms.forEach(PolynomialTerm::simplify);
    }

    @Override
    public Function partialEvaluate(Map<Variable, Double> variableToValuesMap) {
        final List<PolynomialTerm> newTerms = this.terms.stream()
                .map(term -> term.partialEvaluate(variableToValuesMap))
                .filter(term -> term.getCoefficient() != 0.0)
                .toList();

        final List<Variable> newVariableList = this.getVariableSet().stream()
                .filter(variable -> !variableToValuesMap.containsKey(variable))
                .toList();

        PolynomialFunction newPolynomialFunction = new PolynomialFunction(
                this.getFuncName(),
                newVariableList,
                this.getIsIndefiniteIntegral(),
                newTerms,
                variableToValuesMap
        );
        newPolynomialFunction.simplify();

        return newPolynomialFunction;
    }

    @Override
    public Double evaluate(final Map<Variable, Double> values) {
        return terms.stream().map(term -> term.evaluate(values)).reduce(0.0, Double::sum);
    }

    @Override
    public Function partialDerivative(Variable variable) {
        return new PolynomialFunction(
                this.getFuncName(),
                this.getVariableSet().stream().toList(),
                this.getIsIndefiniteIntegral(),
                this.terms.stream()
                        .map(term -> term.partialDerivative(variable))
                        .toList()
        );
    }

    @Override
    public Function add(final Function other) {
        if (other instanceof PolynomialFunction) {
            PolynomialFunction sum = new PolynomialFunction(
                    this.getFuncName(),
                    Stream.concat(this.getVariableSet().stream(), other.getVariableSet().stream())
                            .toList(),
                    this.getIsIndefiniteIntegral(),
                    this.terms.stream()
                            .map(PolynomialTerm::copy)
                            .toList()
            );

            for (final PolynomialTerm term: ((PolynomialFunction) other).terms) {
                sum = sum.addTerm(term, this.getFuncName());
            }

            return new PolynomialFunction(
                    String.format("(%s + %s)", this.getFuncName(), other.getFuncName()),
                    sum.getVariableSet().stream().toList(),
                    this.getIsIndefiniteIntegral(),
                    sum.terms.stream().toList()
            );
        } else {
            throw new UnsupportedOperationException(
                    "Multivariate polynomial addition with function type " + other.getClass().getName() +  " not supported");
        }
    }

    private PolynomialFunction addTerm(final PolynomialTerm newTerm, final String funcName) {
        if (newTerm.getCoefficient() == 0.0) {
            return this;
        }

        // Split the terms into the one like the new term (at most one, since like terms are always combined) and the rest
        final Map<Boolean, List<PolynomialTerm>> termsByLikeness = this.terms.stream()
                .collect(Collectors.partitioningBy(term -> term.isLikeTerm(newTerm)));
        final List<PolynomialTerm> likeTerms = termsByLikeness.get(true);

        if (likeTerms.isEmpty()) {
            return new PolynomialFunction(
                    funcName,
                    this.getVariableSet().stream().toList(),
                    this.getIsIndefiniteIntegral(),
                    Stream.concat(this.terms.stream(), Stream.of(newTerm))
                            .toList()
            );
        }

        final List<PolynomialTerm> otherTerms = termsByLikeness.get(false).stream()
                .map(PolynomialTerm::copy)
                .toList();
        return new PolynomialFunction(
                funcName,
                Stream.concat(this.getVariableSet().stream(), newTerm.getVariableToExponentMap().keySet().stream())
                        .toList(),
                this.getIsIndefiniteIntegral(),
                Stream.concat(otherTerms.stream(), Stream.of(likeTerms.get(0).add(newTerm).get(0)))
                        .toList()
        );
    }

    @Override
    public Function substract(final Function other) {
        if (other instanceof PolynomialFunction) {
            final PolynomialFunction otherFuncNegated = new PolynomialFunction(
                    other.getFuncName(),
                    other.getVariableSet().stream().toList(),
                    other.getIsIndefiniteIntegral(),
                    ((PolynomialFunction) other).terms.stream()
                            .map(PolynomialTerm::negate)
                            .toList()
            );
            final PolynomialFunction newFunc = (PolynomialFunction) this.add(otherFuncNegated);
            return new PolynomialFunction(
                    String.format("(%s - %s)", this.getFuncName(), other.getFuncName()),
                    newFunc.getVariableSet().stream().toList(),
                    this.getIsIndefiniteIntegral(),
                    newFunc.terms.stream().toList()
            );
        } else {
            throw new UnsupportedOperationException(
                    String.format("Multivariate polynomial subtraction with function type %s not supported",  other.getClass().getName())
            );
        }
    }

    @Override
    public Function multiply(final Function other) {
        if (other instanceof PolynomialFunction) {
            final Set<Variable> newVariables = new HashSet<>(
                    Stream.concat(this.getVariableSet().stream(), other.getVariableSet().stream())
                            .toList()
            );
            final List<PolynomialTerm> newTerms = new ArrayList<>();
            for (final PolynomialTerm term1: this.terms) {
                for (final PolynomialTerm term2: ((PolynomialFunction) other).terms) {
                    newTerms.add(term1.multiply(term2));
                }
            }
            return new PolynomialFunction(
                    String.format("(%s x %s)", this.getFuncName(), other.getFuncName()),
                    newVariables.stream().toList(),
                    this.getIsIndefiniteIntegral(),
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
    public Function divide(final Function other) {
        final PolynomialTerm divisor;
        if (other instanceof ConstantFunction constant) {
            divisor = new PolynomialTerm(Map.of(), constant.getValue());
        } else if (other instanceof PolynomialFunction polynomial) {
            final List<PolynomialTerm> nonZero = polynomial.terms.stream()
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

        final List<PolynomialTerm> quotientTerms = new ArrayList<>();
        for (final PolynomialTerm term : this.terms) {
            final Map<Variable, Double> exponents = new TreeMap<>(term.getVariableToExponentMap());
            divisor.getVariableToExponentMap().forEach((variable, exponent) ->
                    exponents.merge(variable, -exponent, Double::sum));
            exponents.values().removeIf(exponent -> exponent == 0.0);
            quotientTerms.add(new PolynomialTerm(exponents, term.getCoefficient() / divisor.getCoefficient()));
        }
        return new PolynomialFunction(
                String.format("(%s / %s)", this.getFuncName(), other.getFuncName()),
                Stream.concat(this.getVariableSet().stream(), other.getVariableSet().stream()).distinct().toList(),
                this.getIsIndefiniteIntegral(),
                quotientTerms
        );
    }

    @Override
    public String toString() {
        String lh = this.getFuncName() + "(";
        if (this.getIsEval()) {
            lh += Stream.concat(this.getVariableSet().stream(), this.getEvalValues().keySet().stream())
                    .sorted(Comparator.comparing(Variable::getName))
                    .map(variable -> {
                        final String valueString = this.getEvalValues().get(variable) == null ? "" : "=" + this.getEvalValues().get(variable).toString();
                        return variable.getName() + valueString;
                    })
                    .reduce((s1, s2) -> s1 + ", " + s2)
                    .orElse("");
        } else {
            lh += this.getVariableSet().stream()
                    .map(Variable::getName)
                    .reduce((s1, s2) -> s1 + ", " + s2)
                    .orElse("");
        }
        lh += ") = ";
        return lh + this.terms.stream()
                .map(PolynomialTerm::toString)
                .reduce((s1, s2) -> s1 + " + " + s2)
                .orElse("");
    }

}
