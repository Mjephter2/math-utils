package io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials;

import lombok.NonNull;
import io.github.mjephter2.mathutils.calculus.multivariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.Variable;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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

    @Override
    public Map<Variable, Range> computeDomain() {
        // TODO: Implement domain computation for multivariate PolynomialFunction
        return Map.of();
    }

    @Override
    public List<Range> computeRange() {
        // TODO: Implement range computation for multivariate PolynomialFunction
        return List.of();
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

    @Override
    public Function divide(final Function other) {
        // TODO: Implement Multivariate polynomial division
        throw new UnsupportedOperationException("Multivariate polynomial division not supported");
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
