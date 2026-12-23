package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.differential.FormulaSum.Atom;
import io.github.mjephter2.mathutils.differential.FormulaSum.Call;
import io.github.mjephter2.mathutils.differential.FormulaSum.Group;
import io.github.mjephter2.mathutils.differential.FormulaSum.Product;
import io.github.mjephter2.mathutils.parser.ExpressionParser;
import io.github.mjephter2.mathutils.parser.LatexPrinter;
import io.github.mjephter2.mathutils.parser.MathFunction;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Solves a linear differential equation of order 1, a(x)·y' + b(x)·y = c(x). Divided by a, it is y' + p·y = q. Times
 * the integrating factor μ = e^(∫p dx), the left side is the derivative of μ·y, so y = (∫μ·q dx + C)/μ.
 */
final class IntegratingFactorSolver implements EquationSolver {

    private final DifferentialEquation equation;
    private final String variable;
    private final Variable constant;
    private final FormulaSum p;
    private final FormulaSum q;
    /** The antiderivative of p. */
    private final FormulaSum exponent;
    /** The integrating factor, with sums that have a whole power not multiplied out. */
    private final FormulaSum factor;
    private final FormulaSum inverse;
    /** The antiderivative of μ·q. */
    private final FormulaSum integral;
    /** The solution for C = 0. */
    private final FormulaSum particular;

    /**
     * @param equation the equation
     * @param a the coefficient of y'
     * @param b the coefficient of y
     * @param c the right side
     * @param constant the name of the constant in the general solution
     * @throws UnsupportedOperationException when an integral has no formula that can be found
     */
    IntegratingFactorSolver(final DifferentialEquation equation, final FormulaSum a, final FormulaSum b,
                            final FormulaSum c, final Variable constant) {
        this.equation = equation;
        this.variable = equation.variableName();
        this.constant = constant;
        this.p = NormalForm.shorter(b.times(a.inverse()), this.variable);
        this.q = NormalForm.shorter(c.times(a.inverse()), this.variable);
        this.exponent = integrated(this.p);
        final Product product = factor(this.exponent);
        this.factor = FormulaSum.term(product, ExactNumber.ONE);
        final Map<Atom, ExactNumber> powers = new LinkedHashMap<>();
        product.powers().forEach((atom, power) -> powers.put(atom, power.negate()));
        this.inverse = FormulaSum.ONE.times(FormulaSum.term(new Product(powers,
                product.exponent().times(ExactNumber.of(-1))), ExactNumber.ONE));
        final FormulaSum anyIntegral = integrated(product());
        final FormulaSum anySolution = NormalForm.shorter(anyIntegral.times(this.inverse), this.variable);
        // a part of the solution that is a number times 1/μ belongs to C/μ
        final ExactNumber extra = this.inverse.single().map(term -> anySolution.terms().getOrDefault(term.getKey(),
                ExactNumber.ZERO).divide(term.getValue())).orElse(ExactNumber.ZERO);
        this.integral = anyIntegral.minus(FormulaSum.number(extra));
        this.particular = anySolution.minus(this.inverse.times(extra));
    }

    /** {@return μ·q} */
    private FormulaSum product() {
        return NormalForm.shorter(this.q.times(this.factor), this.variable);
    }

    private FormulaSum integrated(final FormulaSum formula) {
        return Antiderivative.of(formula, this.variable).orElseThrow(() -> new UnsupportedOperationException(
                "Solving this equation needs the integral of " + formula + ", for which no formula was found: "
                        + this.equation));
    }

    /**
     * {@return e to the power of a formula, where e^(k·ln|u|) is u^k} For a whole k, this leaves out at most a minus
     * sign, and an integrating factor may have either sign. For a fraction k, it means that u is above 0.
     */
    static Product factor(final FormulaSum exponent) {
        Product product = Product.EMPTY;
        FormulaSum rest = FormulaSum.ZERO;
        for (final Map.Entry<Product, ExactNumber> term : exponent.terms().entrySet()) {
            final Optional<Atom> base = Optional.of(term.getKey()).filter(key -> key.exponent().isZero()
                    && key.powers().size() == 1 && term.getValue().isRational()).flatMap(IntegratingFactorSolver::base);
            if (base.isPresent()) {
                product = product.times(base.get(), term.getValue());
            } else {
                rest = rest.plus(FormulaSum.term(term.getKey(), term.getValue()));
            }
        }
        return new Product(product.powers(), rest);
    }

    /** {@return u, when a product is ln(u) or ln|u|} */
    private static Optional<Atom> base(final Product product) {
        final Map.Entry<Atom, ExactNumber> only = product.powers().entrySet().iterator().next();
        if (!only.getValue().equals(ExactNumber.ONE) || !(only.getKey() instanceof Call call)
                || call.function() != MathFunction.LN) {
            return Optional.empty();
        }
        final FormulaSum u = Signs.withoutAbsoluteValue(call.argument());
        return u.terms().size() > 1 ? Optional.of(new Group(u)) : Signs.onlyAtom(u);
    }

    @Override
    public DifferentialSolution general() {
        return solution(formula(), List.of(this.constant));
    }

    private FormulaSum formula() {
        return FormulaSum.symbol(this.constant.getName()).times(this.inverse).plus(this.particular);
    }

    private DifferentialSolution solution(final FormulaSum formula, final List<Variable> constants) {
        return new DifferentialSolution(ExpressionParser.parseRelation(this.equation.functionName() + " = " + formula),
                constants);
    }

    @Override
    public DifferentialSolution starting(final InitialConditions conditions) {
        return solution(formula(constant(conditions)), List.of());
    }

    private FormulaSum formula(final FormulaSum value) {
        return NormalForm.shorter(this.inverse.times(value).plus(this.particular), this.variable);
    }

    /** {@return the value of C for which the solution has the starting value} */
    private FormulaSum constant(final InitialConditions conditions) {
        final FormulaSum point = FormulaSum.number(conditions.point());
        try {
            final FormulaSum difference = FormulaSum.number(conditions.values().get(0))
                    .minus(this.particular.at(this.variable, point));
            return difference.times(this.inverse.at(this.variable, point).inverse());
        } catch (ArithmeticException e) {
            // the solution is not defined there, or C is multiplied by 0
            throw new ArithmeticException("The value at " + this.variable + " = " + conditions.point()
                    + " does not give the constant in " + general());
        }
    }

    @Override
    public List<Step> steps() {
        final List<Step> steps = new ArrayList<>();
        final String name = this.equation.functionName();
        final FormulaSum function = FormulaSum.symbol(name);
        final FormulaSum derivative = FormulaSum.symbol(EquationReader.mark(1));
        final String left = this.p.terms().size() > 1 ? derivative + " + (" + this.p + ")*" + name
                : derivative.plus(this.p.times(function)).toString();
        final String standard = EquationReader.withDerivatives(latex(left) + " = " + latex(this.q), name);
        if (!standard.equals(this.equation.toLatex())) {
            steps.add(Step.of("differential.divideByCoefficient", standard, Map.of("y", name, "x", this.variable)));
        }
        final String differential = " \\, d" + this.variable;
        final String result = general().toLatex();
        if (this.p.isZero()) {
            steps.add(Step.of("differential.integrate", Latex.variable(name) + " = \\int " + bracketed(this.q)
                    + differential + result.substring(result.indexOf(" = "))));
            return steps;
        }
        final String power = "e^{" + latex(this.exponent) + "}";
        final String factorLatex = latex(this.factor);
        steps.add(Step.of("differential.integratingFactor", "\\mu = e^{\\int " + bracketed(this.p) + differential + "} = "
                + power + (power.equals(factorLatex) ? "" : " = " + factorLatex), Map.of("p", this.p.toString())));
        final String product = latex(joined(this.factor) + "*" + name);
        steps.add(Step.of("differential.productRule", "\\left(" + product + "\\right)' = " + latex(product())));
        steps.add(Step.of("differential.integrate", product + " = " + (this.q.isZero() ? "" : "\\int "
                + bracketed(product()) + differential + " = " + latex(this.integral) + " + ")
                + Latex.variable(this.constant.getName())));
        steps.add(Step.of("differential.solveForFunction", result, Map.of("y", name)));
        return steps;
    }

    @Override
    public List<Step> steps(final InitialConditions conditions) {
        final List<Step> steps = steps();
        final FormulaSum constant = constant(conditions);
        final String name = this.constant.getName();
        final String value = latex(FormulaSum.number(conditions.values().get(0)));
        final String equation = latex(formula().at(this.variable, FormulaSum.number(conditions.point()))) + " = " + value;
        final String solved = latex(FormulaSum.symbol(name)) + " = " + latex(constant);
        steps.add(Step.of("differential.startingValue", equation));
        if (!equation.equals(solved)) {
            steps.add(Step.of("differential.constant", solved, Map.of("C", name)));
        }
        steps.add(Step.of("differential.solution", starting(conditions).toLatex()));
        return steps;
    }

    /** {@return the LaTeX of a formula, in parentheses when it is a sum} */
    private static String bracketed(final FormulaSum formula) {
        return formula.terms().size() > 1 ? "\\left(" + latex(formula) + "\\right)" : latex(formula);
    }

    /** {@return the text of a formula as a factor} */
    private static String joined(final FormulaSum formula) {
        return formula.toString().contains("/") ? "(" + formula + ")" : formula.toString();
    }

    private static String latex(final Object text) {
        return LatexPrinter.print(ExpressionParser.parse(text.toString()));
    }
}
