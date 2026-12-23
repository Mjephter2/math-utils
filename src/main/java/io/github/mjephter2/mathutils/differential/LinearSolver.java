package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.LinearEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.differential.CharacteristicRoots.Root;
import io.github.mjephter2.mathutils.differential.ParticularSolution.Part;
import io.github.mjephter2.mathutils.differential.SolutionText.WrittenTerm;
import io.github.mjephter2.mathutils.differential.StartingValues.Found;
import io.github.mjephter2.mathutils.internal.ExactComplex;
import io.github.mjephter2.mathutils.parser.ExpressionParser;
import io.github.mjephter2.mathutils.parser.LatexPrinter;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Solves a linear differential equation with constant coefficients, a_n·y⁽ⁿ⁾ + … + a_0·y = f(x), and shows the
 * work the way it is done by hand.
 */
final class LinearSolver {

    /** The most unknown coefficients of a guess that are written out as letters. */
    private static final int MAX_UNKNOWNS = 8;

    /** Stands between two things on the same line of a step. */
    private static final String GAP = ", \\quad ";

    private final DifferentialEquation equation;
    private final String variable;
    /** The unknown of the characteristic equation. */
    private final String root;
    private final List<ExactNumber> coefficients;
    private final ExponentialPolynomial rightSide;
    private final List<Variable> constants;
    private final List<Root> roots;
    private final List<Part> parts;
    private final ExponentialPolynomial particular;

    /**
     * @param equation the equation
     * @param coefficients a_0 to a_n
     * @param rightSide f
     * @param constants the names of the constants in the general solution
     * @throws ArithmeticException when two different square roots meet
     */
    LinearSolver(final DifferentialEquation equation, final List<ExactNumber> coefficients,
                 final ExponentialPolynomial rightSide, final List<Variable> constants) {
        this.equation = equation;
        this.variable = equation.variableName();
        this.root = Stream.of("r", "s", "m").filter(letter -> !letter.equals(this.variable)
                && !letter.equals(equation.functionName())).findFirst().orElseThrow();
        this.coefficients = coefficients;
        this.rightSide = rightSide;
        this.constants = constants;
        this.roots = CharacteristicRoots.of(coefficients);
        this.parts = ParticularSolution.parts(coefficients, rightSide);
        this.particular = this.parts.stream().map(Part::particular).reduce(ExponentialPolynomial.ZERO,
                ExponentialPolynomial::plus);
    }

    /** {@return the general solution} */
    DifferentialSolution general() {
        return solution(SolutionText.plus(homogeneous(), this.particular, this.variable), this.constants);
    }

    /** {@return the solution with the given starting values} */
    DifferentialSolution starting(final InitialConditions conditions) {
        return solution(StartingValues.find(this.roots, this.particular, conditions, this.variable).formula(), List.of());
    }

    private DifferentialSolution solution(final String formula, final List<Variable> names) {
        return new DifferentialSolution(ExpressionParser.parseRelation(this.equation.functionName() + " = " + formula),
                names);
    }

    private String homogeneous() {
        return SolutionText.homogeneous(this.roots, this.constants, this.variable);
    }

    /** {@return the steps to the general solution} */
    List<Step> steps() {
        final List<Step> steps = new ArrayList<>();
        final String left = leftSide(EquationReader::mark, this.equation.functionName());
        final String standard = EquationReader.withDerivatives(latex(left) + " = "
                + latex(SolutionText.sum(SolutionText.terms(this.rightSide, this.variable))), this.equation.functionName());
        if (!standard.equals(this.equation.toLatex())) {
            steps.add(Step.of("differential.standardForm", standard));
        }
        if (!this.parts.isEmpty()) {
            steps.add(Step.of("differential.withoutRightSide",
                    EquationReader.withDerivatives(latex(left), this.equation.functionName()) + " = 0"));
        }
        steps.add(Step.of("differential.characteristic", latex(leftSide(order -> SolutionText.power(this.root, order), ""))
                + " = 0", Map.of("r", this.root, "x", this.variable)));
        steps.add(new Step("differential.roots", rootsLatex(), Map.of(), rootSteps()));
        addSolutions(steps, "differential.realRoots", root -> root.value().isReal() && root.multiplicity() == 1);
        addSolutions(steps, "differential.repeatedRoots", root -> root.value().isReal() && root.multiplicity() > 1);
        addSolutions(steps, "differential.complexRoots", root -> !root.value().isReal() && root.multiplicity() == 1);
        addSolutions(steps, "differential.repeatedComplexRoots",
                root -> !root.value().isReal() && root.multiplicity() > 1);
        final String name = functionLatex();
        steps.add(Step.of("differential.general", name + (this.parts.isEmpty() ? "" : "_{h}") + " = "
                + latex(homogeneous())));
        if (!this.parts.isEmpty()) {
            steps.add(new Step("differential.particular", name + "_{p} = "
                    + latex(SolutionText.sum(SolutionText.terms(this.particular, this.variable))), Map.of(),
                    this.parts.stream().flatMap(part -> partSteps(part).stream()).toList()));
            steps.add(Step.of("differential.add", general().toLatex()));
        }
        return steps;
    }

    /** {@return the steps to the solution with the given starting values} */
    List<Step> steps(final InitialConditions conditions) {
        final List<Step> steps = steps();
        final Found found = StartingValues.find(this.roots, this.particular, conditions, this.variable);
        final String name = functionLatex();
        if (conditions.point().signum() != 0) {
            steps.add(Step.of("differential.shift", name + " = " + latex(SolutionText.plus(
                    SolutionText.homogeneous(this.roots, this.constants, found.shifted()), this.particular, this.variable)),
                    Map.of("point", this.variable + " = " + conditions.point())));
        }
        final List<String> names = this.constants.stream().map(Variable::getName).toList();
        final String values = IntStream.range(0, names.size()).mapToObj(i -> latex(names.get(i)) + " = "
                + latex(SolutionText.sum(found.constants().get(i)))).collect(Collectors.joining(GAP));
        if (found.matrix().isEmpty()) {
            steps.add(Step.of("differential.decimalConstants", values));
        } else {
            final String equations = system(IntStream.range(0, names.size())
                    .mapToObj(row -> latex(combination(found.matrix().get(row), names)) + " = "
                            + latex(SolutionText.sum(SolutionText.terms(found.right().get(row), "")))).toList());
            steps.add(Step.of("differential.startingValues", equations));
            if (!equations.equals(values)) {
                steps.add(Step.of("differential.constants", values));
            }
        }
        steps.add(Step.of("differential.solution", name + " = " + latex(found.formula())));
        return steps;
    }

    /**
     * {@return the left side, highest order first}
     * @param derivative the text for the derivative of each order from 1 on
     * @param function the text for the function itself, empty for the number 1
     */
    private String leftSide(final IntFunction<String> derivative, final String function) {
        final List<WrittenTerm> terms = new ArrayList<>();
        for (int order = this.coefficients.size() - 1; order >= 0; order--) {
            if (this.coefficients.get(order).signum() != 0) {
                terms.add(new WrittenTerm(this.coefficients.get(order), order == 0 ? function : derivative.apply(order)));
            }
        }
        return SolutionText.sum(terms);
    }

    /** {@return the roots, such as r = 1 (×2), r = -1 ± 2i} */
    private String rootsLatex() {
        return this.roots.stream().map(root -> {
            final String value = root.value().toLatex();
            final String written = root.value().isReal() ? value : root.value().real() == 0 ? "\\pm " + value
                    : value.replaceFirst(" \\+ ", " \\\\pm ");
            return this.root + " = " + written + (root.multiplicity() == 1 ? "" : "\\ (\\times " + root.multiplicity() + ")");
        }).collect(Collectors.joining(GAP));
    }

    /**
     * {@return the steps that solve the characteristic equation when its degree is 1 or 2, and none above}
     * They would write square roots among the coefficients as decimals, so there are none for those either.
     */
    private List<Step> rootSteps() {
        if (!this.coefficients.stream().allMatch(ExactNumber::isRational)) {
            return List.of();
        }
        final PolynomialFunction left = CharacteristicRoots.polynomial(this.coefficients, this.root);
        final PolynomialFunction zero = CharacteristicRoots.polynomial(List.of(ExactNumber.ZERO), this.root);
        return switch (this.coefficients.size()) {
            case 2 -> new LinearEquation(left, zero).solveWithSteps().steps();
            case 3 -> new QuadraticEquation(left, zero).solveComplexWithSteps().steps();
            default -> List.of();
        };
    }

    /** Adds a step with the solutions that one kind of root gives, when there is a root of that kind. */
    private void addSolutions(final List<Step> steps, final String rule, final Predicate<Root> kind) {
        final List<Root> chosen = this.roots.stream().filter(kind).toList();
        if (!chosen.isEmpty()) {
            steps.add(Step.of(rule, SolutionText.products(chosen, this.variable).stream()
                    .map(product -> latex(product.isEmpty() ? "1" : product)).collect(Collectors.joining(GAP)),
                    Map.of("r", this.root, "x", this.variable)));
        }
    }

    /** {@return the steps that find the solution for some terms of the right side} */
    private List<Step> partSteps(final Part part) {
        final String terms = latex(SolutionText.sum(SolutionText.terms(part.rightSide(), this.variable)));
        final String solution = latex(SolutionText.sum(SolutionText.terms(part.particular(), this.variable)));
        final int size = part.right().size();
        final boolean isWave = part.frequency().signum() > 0;
        final int count = isWave ? 2 * size : size;
        if (count > MAX_UNKNOWNS) {
            return List.of(Step.of("differential.longPart", terms + " \\ \\longrightarrow\\  " + solution,
                    Map.of("count", String.valueOf(count))));
        }
        // the coefficient of the highest power first, and the cosine before the sine
        final List<String> letters = Stream.of("A", "B", "D", "E", "F", "G", "H", "J", "L", "M")
                .filter(letter -> !letter.equals(this.variable) && !letter.equals(this.equation.functionName())
                        && !letter.equals(this.constants.get(0).getName())).limit(count).toList();
        final List<Step> steps = new ArrayList<>();
        final String guess = terms + " \\ \\longrightarrow\\  " + latex(guess(part, letters));
        final int multiplicity = part.multiplicity();
        steps.add(multiplicity == 0 ? Step.of("differential.guess", guess) : Step.of("differential.guessTimes", guess,
                Map.of("factor", SolutionText.power(this.variable, multiplicity))));
        final String equations = system(comparisons(part, letters));
        final String values = IntStream.range(0, count).mapToObj(i -> {
            final ExactComplex value = part.solution().get(multiplicity + size - 1 - i % size);
            return letters.get(i) + " = " + latex(SolutionText.number(i < size ? value.re() : value.im().negate()));
        }).collect(Collectors.joining(GAP));
        steps.add(Step.of("differential.compare", equations));
        if (!equations.equals(values)) {
            steps.add(Step.of("differential.unknowns", values));
        }
        steps.add(Step.of("differential.part", solution));
        return steps;
    }

    /** {@return the form of the solution, such as (A·x + B)·e^x} */
    private String guess(final Part part, final List<String> letters) {
        final int size = part.right().size();
        final List<String> factors = new ArrayList<>();
        for (int first = 0; first < letters.size(); first += size) {
            final List<WrittenTerm> polynomial = new ArrayList<>();
            for (int i = 0; i < size; i++) {
                final String power = SolutionText.power(this.variable, part.multiplicity() + size - 1 - i);
                polynomial.add(new WrittenTerm(ExactNumber.ONE, SolutionText.joined(letters.get(first + i), power)));
            }
            factors.add(size == 1 ? SolutionText.sum(polynomial) : "(" + SolutionText.sum(polynomial) + ")");
        }
        return SolutionText.wave(factors, part.rate(), part.frequency(), this.variable);
    }

    /** {@return the equations for the unknowns, one for each kind of term on the right side} */
    private List<String> comparisons(final Part part, final List<String> letters) {
        final int size = part.right().size();
        final boolean isWave = letters.size() > size;
        final List<String> equations = new ArrayList<>();
        for (int j = size - 1; j >= 0; j--) {
            final ExactNumber[] cosine = new ExactNumber[letters.size()];
            final ExactNumber[] sine = new ExactNumber[letters.size()];
            for (int i = 0; i < size; i++) {
                // the unknown of the power x^(j + k)
                final int k = part.multiplicity() + size - 1 - i - j;
                final ExactComplex factor = k < part.multiplicity() || k >= part.expanded().size() ? ExactComplex.ZERO
                        : part.expanded().get(k).multiply(ParticularSolution.derivativeFactor(j, k));
                // (p + qi)(A - Bi) = pA + qB - (pB - qA)i
                cosine[i] = factor.re();
                sine[i] = factor.im().negate();
                if (isWave) {
                    cosine[size + i] = factor.im();
                    sine[size + i] = factor.re();
                }
            }
            equations.add(latex(combination(List.of(cosine), letters)) + " = " + latex(SolutionText.number(
                    part.right().get(j).re())));
            if (isWave) {
                equations.add(latex(combination(List.of(sine), letters)) + " = " + latex(SolutionText.number(
                        part.right().get(j).im().negate())));
            }
        }
        return equations;
    }

    /** {@return the sum of the names, each times its number} */
    private static String combination(final List<ExactNumber> numbers, final List<String> names) {
        return SolutionText.sum(IntStream.range(0, names.size()).filter(i -> numbers.get(i).signum() != 0)
                .mapToObj(i -> new WrittenTerm(numbers.get(i), names.get(i))).toList());
    }

    /** {@return equations written below each other, with a brace when there are several} */
    private static String system(final List<String> equations) {
        return equations.size() == 1 ? equations.get(0)
                : "\\begin{cases} " + String.join(" \\\\ ", equations) + " \\end{cases}";
    }

    private String functionLatex() {
        return Latex.variable(this.equation.functionName());
    }

    private static String latex(final String text) {
        return LatexPrinter.print(ExpressionParser.parse(text));
    }
}
