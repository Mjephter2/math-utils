package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.ExpressionParser;
import io.github.mjephter2.mathutils.parser.LatexPrinter;
import io.github.mjephter2.mathutils.parser.Relation;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Solves y' = f(x)·g(y) by separating the variables: ∫dy/g(y) = ∫f(x) dx + C. The result G(y) = F(x) + C is solved for
 * y where that is possible.
 */
final class SeparableSolver implements EquationSolver {

    private final DifferentialEquation equation;
    private final String variable;
    private final String function;
    private final Variable constant;
    private final Separation separation;
    /** The antiderivative of 1/g. */
    private final FormulaSum left;
    /** The antiderivative of f. */
    private final FormulaSum right;
    private final Optional<SolvedForm> solved;
    /** The zeros of g that the formula does not give. */
    private final List<FormulaSum> constantValues;

    /**
     * @param equation the equation
     * @param separation f and g
     * @param constant the name of the constant in the general solution
     * @throws UnsupportedOperationException when an integral has no formula that can be found
     */
    SeparableSolver(final DifferentialEquation equation, final Separation separation, final Variable constant) {
        this.equation = equation;
        this.variable = equation.variableName();
        this.function = equation.functionName();
        this.constant = constant;
        this.separation = separation;
        this.left = Antiderivative.required(separation.inFunction().inverse(), this.function, equation);
        this.right = Antiderivative.required(separation.inVariable(), this.variable, equation);
        this.solved = SolvedForm.of(this.left, this.right, this.variable, this.function);
        final List<FormulaSum> given = this.solved.map(SeparableSolver::valuesForZero).orElse(List.of());
        this.constantValues = separation.zeros(this.function).stream().filter(value -> !given.contains(value)).toList();
    }

    /** {@return what the formulas give for C = 0, simplified} */
    private static List<FormulaSum> valuesForZero(final SolvedForm form) {
        return form.values(FormulaSum.ZERO).stream().map(value -> FormulaSum.ONE.times(value)).toList();
    }

    @Override
    public DifferentialSolution general() {
        final FormulaSum symbol = FormulaSum.symbol(this.constant.getName());
        final List<Relation> formulas = this.solved.map(form -> explicit(form.values(symbol)))
                .orElseGet(() -> List.of(relation(this.left + " = " + sum(symbol))));
        return new DifferentialSolution(formulas, explicit(this.constantValues), List.of(this.constant),
                this.solved.isEmpty());
    }

    /** {@return F + C} */
    private FormulaSum sum(final FormulaSum value) {
        return this.right.plus(value);
    }

    private List<Relation> explicit(final List<FormulaSum> values) {
        return values.stream().map(value -> relation(this.function + " = " + value)).toList();
    }

    private static Relation relation(final String text) {
        return ExpressionParser.parseRelation(text);
    }

    @Override
    public DifferentialSolution starting(final InitialConditions conditions) {
        if (isConstant(conditions)) {
            return new DifferentialSolution(explicit(List.of(value(conditions))), List.of(), List.of(), false);
        }
        final FormulaSum value = constant(conditions);
        if (this.solved.isEmpty()) {
            return new DifferentialSolution(List.of(relation(this.left + " = " + sum(value))), List.of(), List.of(), true);
        }
        final List<FormulaSum> values = this.solved.get().values(value);
        return new DifferentialSolution(explicit(this.solved.get().branch(conditions.values().get(0))
                .map(index -> List.of(values.get(index))).orElse(values)), List.of(), List.of(), false);
    }

    private static FormulaSum value(final InitialConditions conditions) {
        return FormulaSum.number(conditions.values().get(0));
    }

    /** {@return whether g is 0 at the starting value, so that y can keep that value} */
    private boolean isConstant(final InitialConditions conditions) {
        return this.separation.isZero(this.function, value(conditions));
    }

    private FormulaSum constant(final InitialConditions conditions) {
        final FormulaSum x0 = FormulaSum.number(conditions.point());
        final FormulaSum y0 = value(conditions);
        try {
            return this.solved.map(form -> form.constant(x0, y0)).orElseGet(() -> this.left.at(this.function, y0)
                    .minus(this.right.at(this.variable, x0)));
        } catch (ArithmeticException e) {
            throw new ArithmeticException("The starting value " + conditions + " does not give the constant in " + general());
        }
    }

    @Override
    public List<Step> steps() {
        final List<Step> steps = new ArrayList<>();
        final FormulaSum f = this.separation.inVariable();
        final FormulaSum g = this.separation.inFunction();
        final String product = f.equals(FormulaSum.ONE) ? g.toString() : f.terms().size() == 1 && g.terms().size() == 1
                ? f.times(g).toString() : factor(f) + "*" + factor(g);
        final String form = EquationReader.withDerivatives(latex(EquationReader.mark(1)) + " = " + latex(product), this.function);
        if (!form.equals(this.equation.toLatex())) {
            steps.add(Step.of("differential.separable", form, names()));
        }
        final String dy = " \\, d" + this.function;
        final String dx = " \\, d" + this.variable;
        steps.add(Step.of("differential.separate", bracketed(g.inverse()) + dy + " = " + bracketed(f) + dx, names()));
        final String integrated = latex(this.left) + " = " + latex(sum(FormulaSum.symbol(this.constant.getName())));
        steps.add(Step.of("differential.integrate", "\\int " + bracketed(g.inverse()) + dy + " = \\int " + bracketed(f) + dx
                + " \\quad \\Rightarrow \\quad " + integrated));
        final DifferentialSolution solution = general();
        final String formulas = solution.formulas().stream().map(LatexPrinter::print)
                .collect(Collectors.joining(" \\text{ or } "));
        if (this.solved.isPresent()) {
            steps.add(Step.of("differential.solveSeparated", formulas, Map.of("y", this.function, "C", this.constant.getName())));
        }
        if (!this.constantValues.isEmpty()) {
            steps.add(Step.of("differential.constantSolutions", solution.toLatex(), Map.of("g", g.toString())));
        }
        return steps;
    }

    private Map<String, String> names() {
        return Map.of("x", this.variable, "y", this.function);
    }

    @Override
    public List<Step> steps(final InitialConditions conditions) {
        final String solution = starting(conditions).toLatex();
        if (isConstant(conditions)) {
            return List.of(Step.of("differential.staysConstant", solution, Map.of("y", this.function, "value",
                    value(conditions).toString())));
        }
        final List<Step> steps = steps();
        steps.add(Step.of("differential.startingConstant", latex(FormulaSum.symbol(this.constant.getName())) + " = "
                + latex(constant(conditions)), Map.of("C", this.constant.getName())));
        steps.add(Step.of("differential.solution", solution));
        return steps;
    }

    private static String factor(final FormulaSum formula) {
        return formula.terms().size() > 1 || formula.toString().contains("/") ? "(" + formula + ")" : formula.toString();
    }

    private static String bracketed(final FormulaSum formula) {
        return IntegratingFactorSolver.bracketed(formula);
    }

    private static String latex(final Object text) {
        return IntegratingFactorSolver.latex(text);
    }
}
