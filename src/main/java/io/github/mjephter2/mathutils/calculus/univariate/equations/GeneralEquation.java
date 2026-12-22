package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.equations.log.LogEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.LinearEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.InequalityType;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.PolynomialInequality;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactLogarithm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.core.RealSet;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.LinkedList;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * An equation between any two functions, solved by handing it to the solver for its kind:
 * <ul>
 *   <li>both sides equal: every x in the domain of the sides;</li>
 *   <li>both sides polynomials, constants or products of those: {@link PolynomialEquation};</li>
 *   <li>a logarithm on either side: {@link LogEquation}, which solves log = constant and
 *   log = log of the same base;</li>
 *   <li>a square root on either side: {@link SquareRootEquation};</li>
 *   <li>a cube root or other nth root of a polynomial on either side, and a polynomial or the
 *   same root of a polynomial on the other: both sides are raised to the nth power, so ∛x = 2 gives
 *   8; for an even n only the solutions where the side without the root is 0 or more are kept;</li>
 *   <li>a fraction of polynomials on one side and a polynomial or constant on the other:
 *   both sides are multiplied by the denominator, the polynomial equation left is solved, and
 *   any solution that makes the denominator 0 is thrown out.</li>
 * </ul>
 * Numbers added to a logarithm, square root or fraction, and a number multiplying it, are moved
 * to the other side first, so ln(x) - 2 = 0 is solved as ln(x) = 2 and 3√x + 1 = 7 as √x = 2.
 * The solution lists each root with its multiplicity, and the intervals where every x is a
 * solution.
 */
public final class GeneralEquation implements Equation {

    private final UnivariateFunction leftSide;
    private final UnivariateFunction rightSide;

    /**
     * @throws UnsupportedOperationException for any other pair of sides, or when the chosen solver
     * does not support them
     */
    @Override
    public EquationSolution solve() {
        // Both sides equal: any value where they are defined is a solution
        if (this.leftSide.equals(this.rightSide)) {
            return EquationSolution.everywhereOn(this.leftSide.getDomain());
        }

        final String varName = varName();
        final Optional<PolynomialFunction> left = asPolynomial(this.leftSide, varName);
        final Optional<PolynomialFunction> right = asPolynomial(this.rightSide, varName);
        if (left.isPresent() && right.isPresent()) {
            return new PolynomialEquation(left.get(), right.get()).solve();
        }
        final Optional<ZeroProduct> product = zeroProduct(left, right, varName);
        if (product.isPresent()) {
            return product.get().solve();
        }
        final Optional<LogPolynomialEquation> logPolynomial = LogPolynomialEquation.of(this.leftSide, this.rightSide, varName);
        if (logPolynomial.isPresent()) {
            return logPolynomial.get().solve();
        }
        final Optional<AbsoluteValueEquation> absolute = AbsoluteValueEquation.of(this.leftSide, this.rightSide, varName);
        if (absolute.isPresent()) {
            return absolute.get().solve();
        }
        final Optional<TrigonometricEquation> trigonometric = TrigonometricEquation.of(this.leftSide, this.rightSide, varName);
        if (trigonometric.isPresent()) {
            return trigonometric.get().solve();
        }
        final Optional<GeneralEquation> isolated = isolated(varName);
        final Optional<PowerRootEquation> powerRoot = powerRoot(varName);
        final Optional<FractionEquation> fraction = fraction(left, right, varName);
        if (powerRoot.isPresent()) {
            return powerRoot.get().solve();
        } else if (isolated.isPresent()) {
            return whereDefined(isolated.get().solve());
        } else if (fraction.isPresent()) {
            return fraction.get().solve();
        } else if (this.leftSide instanceof LogFunction log) {
            return LogEquation.builder().leftSide(log).rightSide(this.rightSide).build().solve();
        } else if (this.rightSide instanceof LogFunction log) {
            return LogEquation.builder().leftSide(log).rightSide(this.leftSide).build().solve();
        } else if (this.leftSide instanceof SquareRootFunction root) {
            return SquareRootEquation.builder().leftSide(root).rightSide(this.rightSide).build().solve();
        } else if (this.rightSide instanceof SquareRootFunction root) {
            return SquareRootEquation.builder().leftSide(root).rightSide(this.leftSide).build().solve();
        } else if (rootEquation(varName).isPresent()) {
            return rootEquation(varName).get().solve();
        } else if (this.leftSide instanceof ExponentialFunction power && hasPositiveBase(power) && right.filter(side -> side.getDegree() <= 0).isPresent()) {
            return powerEquals(power, right.get().evaluate(0.0));
        } else if (this.rightSide instanceof ExponentialFunction power && hasPositiveBase(power) && left.filter(side -> side.getDegree() <= 0).isPresent()) {
            return powerEquals(power, left.get().evaluate(0.0));
        } else {
            throw new UnsupportedOperationException("GeneralEquation does not support this type of equation: "
                    + this.leftSide.getClass().getSimpleName() + " = " + this.rightSide.getClass().getSimpleName());
        }
    }

    /**
     * Solves the equation as {@link #solve()} does and records the steps of the solver it hands the
     * equation to:
     * <ul>
     *   <li>polynomials: {@code equation.expand} first when a side is a product, such as
     *   (x - 1)(x + 3), giving both sides multiplied out; then the steps of
     *   {@link LinearEquation#solveWithSteps()} for degree 0 or 1, or
     *   {@link QuadraticEquation#solveWithSteps()} for degree 2. A higher degree has no further
     *   steps;</li>
     *   <li>a logarithm: the steps of {@link LogEquation#solveWithSteps()};</li>
     *   <li>a square root: the steps of {@link SquareRootEquation#solveWithSteps()};</li>
     *   <li>an nth root, n &ge; 3: {@code rootEquation.raiseOdd} or {@code rootEquation.raiseEven}
     *   (value {@code index}, the n), giving both sides raised to the nth power; then the steps of
     *   that polynomial equation, as for polynomials; then, for an even n,
     *   {@code rootEquation.solutions}, giving the solutions kept. When the raised equation holds
     *   for every x, the step after the first is {@code rootEquation.identity}, giving where the
     *   original holds;</li>
     *   <li>a fraction: {@code fractionEquation.clearDenominator}, giving both sides multiplied by
     *   the denominator; the steps of the polynomial equation left, as for polynomials; then, when
     *   a solution makes the denominator 0, {@code fractionEquation.excluded} for each such
     *   solution and {@code fractionEquation.solutions}. When the polynomial equation holds for
     *   every x, {@code fractionEquation.solutions} gives every x where the denominator is not 0;</li>
     *   <li>any other pair of equal sides: no steps.</li>
     * </ul>
     * When numbers are moved to the other side first, the steps start with
     * {@code equation.isolate}, giving the logarithm, square root or fraction alone on the left.
     * When one side is 0 and the other a product, such as 2x·e^(x² + 1), the one step is
     * {@code equation.zeroProduct}, giving the solutions; when the other side is a sum whose terms
     * share a power, such as e^(-x) - x·e^(-x), the steps are {@code equation.commonPower}, giving
     * the polynomial left once the power is taken out (1 - x = 0), then that polynomial's steps.
     * @return the solution and its steps
     * @throws UnsupportedOperationException when {@link #solve()} does
     */
    public Solution<EquationSolution> solveWithSteps() {
        final EquationSolution answer = solve();
        final String varName = varName();
        final Optional<PolynomialFunction> left = asPolynomial(this.leftSide, varName);
        final Optional<PolynomialFunction> right = asPolynomial(this.rightSide, varName);
        if (left.isPresent() && right.isPresent()) {
            final List<Step> steps = new ArrayList<>();
            if (this.leftSide instanceof CompositeFunction || this.rightSide instanceof CompositeFunction) {
                steps.add(Step.of("equation.expand", left.get().toLatex() + " = " + right.get().toLatex()));
            }
            steps.addAll(polynomialSteps(left.get(), right.get()));
            return new Solution<>(answer, steps);
        } else if (this.leftSide.equals(this.rightSide)) {
            return new Solution<>(answer, List.of());
        }
        final Optional<ZeroProduct> product = zeroProduct(left, right, varName);
        if (product.isPresent()) {
            final PolynomialFunction rest = product.get().afterCommonPower();
            final List<Step> steps = new ArrayList<>();
            if (rest != null) {
                final PolynomialFunction zero = PolynomialFunction.constant(0, "z", varName);
                steps.add(Step.of("equation.commonPower", rest.toLatex() + " = 0"));
                steps.addAll(polynomialSteps(rest, zero));
            } else {
                steps.add(Step.of("equation.zeroProduct", Latex.variable(varName) + " \\in " + pointsLatex(answer)));
            }
            return new Solution<>(answer, steps);
        }
        final Optional<LogPolynomialEquation> logPolynomial = LogPolynomialEquation.of(this.leftSide, this.rightSide, varName);
        if (logPolynomial.isPresent()) {
            return new Solution<>(answer, logPolynomial.get().steps(answer, varName));
        }
        final Optional<AbsoluteValueEquation> absolute = AbsoluteValueEquation.of(this.leftSide, this.rightSide, varName);
        if (absolute.isPresent()) {
            return absolute.get().solveWithSteps(varName);
        }
        final Optional<TrigonometricEquation> trigonometric = TrigonometricEquation.of(this.leftSide, this.rightSide, varName);
        if (trigonometric.isPresent()) {
            return trigonometric.get().solveWithSteps(varName);
        }
        final Optional<PowerRootEquation> powerRoot = powerRoot(varName);
        if (powerRoot.isPresent()) {
            return new Solution<>(answer, powerRoot.get().steps(answer));
        }
        final Optional<GeneralEquation> isolated = isolated(varName);
        if (isolated.isPresent()) {
            final GeneralEquation alone = isolated.get();
            final List<Step> steps = new ArrayList<>();
            steps.add(Step.of("equation.isolate", sideLatex(alone.leftSide, varName) + " = "
                    + Latex.number(((ConstantFunction) alone.rightSide).getValue())));
            final Solution<EquationSolution> aloneSolution = alone.solveWithSteps();
            steps.addAll(aloneSolution.steps());
            if (!aloneSolution.result().equals(answer)) {
                steps.add(Step.of("equation.whereDefined", Latex.variable(varName) + " \\in " + pointsLatex(answer)));
            }
            return new Solution<>(answer, steps);
        }
        final Optional<FractionEquation> fraction = fraction(left, right, varName);
        if (fraction.isPresent()) {
            return fraction.get().solveWithSteps();
        } else if (this.leftSide instanceof LogFunction log) {
            return LogEquation.builder().leftSide(log).rightSide(this.rightSide).build().solveWithSteps();
        } else if (this.rightSide instanceof LogFunction log) {
            return LogEquation.builder().leftSide(log).rightSide(this.leftSide).build().solveWithSteps();
        } else if (this.leftSide instanceof SquareRootFunction root) {
            return SquareRootEquation.builder().leftSide(root).rightSide(this.rightSide).build().solveWithSteps();
        }
        if (this.rightSide instanceof SquareRootFunction root) {
            return SquareRootEquation.builder().leftSide(root).rightSide(this.leftSide).build().solveWithSteps();
        }
        final Optional<RootEquation> root = rootEquation(varName);
        if (root.isPresent()) {
            return new Solution<>(answer, root.get().steps(answer));
        }
        // solve() has already turned away every other pair, so a power equals a number
        return powerSteps(answer, varName);
    }

    /**
     * Solves the equation over the complex numbers, when both sides are polynomials or sums, products
     * and quotients of them: x² + 1 = 0 gives -i and i, and so does 1/x = -x. Both sides are
     * multiplied by the denominators, the polynomial equation left is solved as
     * {@link PolynomialEquation#solveComplex()} does, and any root that makes a denominator 0 is
     * thrown out. {@link #solve()} gives the real solutions alone, for more kinds of equations.
     * @return the solution
     * @throws UnsupportedOperationException when a side has anything else in it, such as a root,
     * a power with the variable in its exponent or a logarithm, or when the solution is every number
     * but the zeros of a denominator, as for x/x = 1
     * @since 2.0.0
     */
    public ComplexSolution solveComplex() {
        return complexEquation().solve();
    }

    /**
     * Solves the equation as {@link #solveComplex()} does and records its steps:
     * <ul>
     *   <li>polynomials: {@code equation.expand} first when a side is a product, giving both sides
     *   multiplied out; then the steps of {@link QuadraticEquation#solveComplexWithSteps()} up to
     *   degree 2. A higher degree has no further steps;</li>
     *   <li>fractions: {@code fractionEquation.clearDenominator}, giving both sides multiplied by the
     *   denominators; the steps of the polynomial equation left; then, when a root makes a
     *   denominator 0, {@code fractionEquation.excluded} for each such root and
     *   {@code fractionEquation.solutions}.</li>
     * </ul>
     * @return the solution and its steps
     * @throws UnsupportedOperationException when {@link #solveComplex()} does
     * @since 2.0.0
     */
    public Solution<ComplexSolution> solveComplexWithSteps() {
        final Solution<ComplexSolution> solved = complexEquation().solveWithSteps();
        final Optional<PolynomialFunction> left = asPolynomial(this.leftSide, varName());
        final Optional<PolynomialFunction> right = asPolynomial(this.rightSide, varName());
        if (left.isEmpty() || right.isEmpty()
                || !(this.leftSide instanceof CompositeFunction || this.rightSide instanceof CompositeFunction)) {
            return solved;
        }
        final List<Step> steps = new ArrayList<>();
        steps.add(Step.of("equation.expand", left.get().toLatex() + " = " + right.get().toLatex()));
        steps.addAll(solved.steps());
        return new Solution<>(solved.result(), steps);
    }

    /** {@return the equation as one between fractions of polynomials} */
    private ComplexFractionEquation complexEquation() {
        return ComplexFractionEquation.of(this.leftSide, this.rightSide, varName())
                .orElseThrow(() -> new UnsupportedOperationException(
                        "Complex solutions are only found when both sides are made of polynomials and fractions of them: "
                                + this));
    }

    /** {@return the variable of the equation: a constant has none, so it takes the other side's, or x} */
    private String varName() {
        return this.leftSide.getVarName() != null ? this.leftSide.getVarName()
                : this.rightSide.getVarName() != null ? this.rightSide.getVarName() : "x";
    }

    /**
     * {@return the steps of b^g(x) = c, a power equal to a number: none when c is not above 0
     * ({@code equation.neverTrue}); otherwise {@code power.takeLog} (value {@code base}), giving
     * g(x) = log_b(c), and {@code power.solveExponent}, giving the solutions}
     */
    private Solution<EquationSolution> powerSteps(final EquationSolution answer, final String varName) {
        final boolean powerOnLeft = this.leftSide instanceof ExponentialFunction;
        final ExponentialFunction power = (ExponentialFunction) (powerOnLeft ? this.leftSide : this.rightSide);
        final double number = (powerOnLeft ? this.rightSide : this.leftSide).evaluate(0.0);
        final String base = power.getBase() == Math.E ? "e" : Latex.number(power.getBase());
        final String exponent = exponentLatex(power, varName);
        final List<Step> steps = new ArrayList<>();
        if (number <= 0) {
            steps.add(Step.of("equation.neverTrue", powerLatex(power, varName) + " = " + Latex.number(number)));
            return new Solution<>(answer, steps);
        }
        final String logarithm = power.getBase() == Math.E ? "\\ln" : "\\log_{" + base + "}";
        steps.add(Step.of("power.takeLog", exponent + " = " + logarithm + "\\left(" + Latex.number(number) + "\\right)",
                Map.of("base", power.getBase() == Math.E ? "e" : Latex.plainNumber(power.getBase()))));
        steps.add(Step.of("power.solveExponent", Latex.variable(varName) + " \\in " + pointsLatex(answer)));
        return new Solution<>(answer, steps);
    }

    /**
     * {@return the function as a polynomial when it is a polynomial, a constant, a product of those,
     * or a sum of those}
     */
    static Optional<PolynomialFunction> asPolynomial(final UnivariateFunction function, final String varName) {
        if (function instanceof PolynomialFunction polynomial) {
            return Optional.of(polynomial);
        } else if (function instanceof ConstantFunction constant) {
            return Optional.of(PolynomialFunction.constant(constant.getValue(), constant.getFuncName(), varName));
        } else if (function instanceof CompositeFunction product) {
            final Optional<PolynomialFunction> direct = product.asPolynomial();
            if (direct.isPresent() || !product.getRadicalFactors().isEmpty() || !product.getExponentialFunctions().isEmpty()
                    || !product.getRationalFunctions().isEmpty() || !product.getTrigonometricFunctions().isEmpty()) {
                return direct;
            }
            // products inside the product, such as x·(1·x)
            PolynomialFunction total = PolynomialFunction.constant(1, "p", varName);
            for (final ConstantFunction constant : product.getConstantFunctions()) {
                total = total.multiplyBy(PolynomialFunction.constant(constant.getValue(), "p", varName));
            }
            for (final PolynomialFunction polynomial : product.getPolynomialFactors()) {
                total = total.multiplyBy(polynomial);
            }
            for (final UnivariateFunction other : product.getOthers()) {
                final Optional<PolynomialFunction> polynomial = asPolynomial(other, varName);
                if (polynomial.isEmpty()) {
                    return Optional.empty();
                }
                total = total.multiplyBy(polynomial.get());
            }
            return Optional.of(total);
        } else if (function instanceof ComplexFunction sum) {
            PolynomialFunction total = PolynomialFunction.constant(0, "p", varName);
            for (final CompositeFunction term : sum.getFunctions()) {
                final Optional<PolynomialFunction> polynomial = asPolynomial(term, varName);
                if (polynomial.isEmpty()) {
                    return Optional.empty();
                }
                total = total.add(polynomial.get());
            }
            return Optional.of(total);
        }
        return Optional.empty();
    }

    /**
     * {@return the side that is not 0 as a product to solve one factor at a time, when the other
     * side is 0 and it is a product, a power, a fraction whose numerator is not a polynomial, or a
     * sum whose terms share a power}
     * @param left the left side as a polynomial, when it is one
     * @param right the right side as a polynomial, when it is one
     * @param varName the variable of the equation
     */
    private Optional<ZeroProduct> zeroProduct(final Optional<PolynomialFunction> left,
                                              final Optional<PolynomialFunction> right, final String varName) {
        if (right.isPresent() && right.get().isZeroFunction()) {
            return ZeroProduct.of(this.leftSide, varName);
        } else if (left.isPresent() && left.get().isZeroFunction()) {
            return ZeroProduct.of(this.rightSide, varName);
        }
        return Optional.empty();
    }

    /**
     * {@return the equation as a fraction equal to a polynomial, when one side is a fraction and the
     * other a polynomial or constant}
     * @param left the left side as a polynomial, when it is one
     * @param right the right side as a polynomial, when it is one
     * @param varName the variable of the equation
     */
    private Optional<FractionEquation> fraction(final Optional<PolynomialFunction> left,
                                                final Optional<PolynomialFunction> right, final String varName) {
        if (this.leftSide instanceof RationalFunction fraction && right.isPresent()) {
            return Optional.of(new FractionEquation(fraction, right.get(), varName));
        } else if (this.rightSide instanceof RationalFunction fraction && left.isPresent()) {
            return Optional.of(new FractionEquation(fraction, left.get(), varName));
        }
        return Optional.empty();
    }

    /** {@return the steps of a polynomial equation: those of a linear or quadratic equation, none for a higher degree} */
    static List<Step> polynomialSteps(final PolynomialFunction left, final PolynomialFunction right) {
        final int degree = new PolynomialEquation(left, right).getDegree();
        if (degree <= 1) {
            return new LinearEquation(left, right).solveWithSteps().steps();
        } else if (degree == 2) {
            return new QuadraticEquation(left, right).solveWithSteps().steps();
        }
        return List.of();
    }

    /**
     * The equation with its numbers moved to the other side, when a side is a sum or a product and,
     * of all the terms on both sides, exactly one has the variable in it, and that term is one
     * function times a number other than 0: ln(x) - 2 = 0 becomes ln(x) = 2, 3√x + 1 = 7 becomes
     * √x = 2, and 3e^x = 6 becomes e^x = 2.
     * @param varName the variable of the equation
     * @return the term's function on the left and the number it must equal on the right, or empty
     * when the equation is not of this kind
     */
    private Optional<GeneralEquation> isolated(final String varName) {
        return isolatedFactors(varName).filter(alone -> alone.factors().size() == 1)
                .map(alone -> new GeneralEquation(alone.factors().get(0), new ConstantFunction("c", alone.number())));
    }

    /**
     * {@return the equation as a power of x times a root of a power of x equal to a number, such as
     * x·∛x = 16, when it is one once its numbers are moved to the other side}
     * @param varName the variable of the equation
     */
    private Optional<PowerRootEquation> powerRoot(final String varName) {
        return isolatedFactors(varName).filter(alone -> alone.factors().size() == 2)
                .flatMap(alone -> PowerRootEquation.of(alone.factors(), alone.number(), varName));
    }

    /** The factors of the one term with the variable in it, and the number that their product must equal. */
    private record IsolatedFactors(List<UnivariateFunction> factors, double number) { }

    /**
     * {@return the one term with the variable in it as its factors, with every number moved to the
     * other side and the term's own number divided out, when a side is a sum or a product and, of
     * all the terms on both sides, exactly one has the variable in it}
     * @param varName the variable of the equation
     */
    private Optional<IsolatedFactors> isolatedFactors(final String varName) {
        if (!(this.leftSide instanceof ComplexFunction || this.leftSide instanceof CompositeFunction)
                && !(this.rightSide instanceof ComplexFunction || this.rightSide instanceof CompositeFunction)) {
            return Optional.empty();
        }
        final List<UnivariateFunction> variableTerms = new ArrayList<>();
        final double leftNumber = splitTerms(this.leftSide, varName, variableTerms);
        final int leftCount = variableTerms.size();
        final double rightNumber = splitTerms(this.rightSide, varName, variableTerms);
        if (variableTerms.size() != 1) {
            return Optional.empty();
        }
        final double number = leftCount == 1 ? rightNumber - leftNumber : leftNumber - rightNumber;
        final UnivariateFunction term = variableTerms.get(0);
        if (!(term instanceof CompositeFunction product)) {
            return Optional.of(new IsolatedFactors(List.of(term), number));
        }
        // products inside the product, such as 1·(1·e^x), count as their factors
        final List<UnivariateFunction> factors = new ArrayList<>();
        final double coefficient = ZeroProduct.flatten(product, factors);
        if (coefficient == 0) {
            return Optional.empty();
        }
        return Optional.of(new IsolatedFactors(factors, number / coefficient));
    }

    /** {@return whether the power's base is above 0 and not 1, so that it takes each positive value once} */
    private static boolean hasPositiveBase(final ExponentialFunction power) {
        return power.getBase() > 0 && power.getBase() != 1;
    }

    /**
     * {@return the solution of b^g(x) = c: none when c is not above 0, else the solution of
     * g(x) = log_b(c), which is exact when log_b(c) is a short number, such as e^x = 1 giving x = 0}
     * @param power the power b^g(x)
     * @param number the number c it equals
     */
    private static EquationSolution powerEquals(final ExponentialFunction power, final double number) {
        if (number <= 0) {
            return EquationSolution.none();
        }
        final double exponent = Math.log(number) / Math.log(power.getBase());
        final Optional<ExactNumber> simple = ExactNumber.recognize(exponent);
        if (simple.isEmpty() && power.getBase() == Math.E) {
            final Optional<EquationSolution> logarithm = linearLogarithmRoot(power.getExponent(), number);
            if (logarithm.isPresent()) {
                return logarithm.get();
            }
        }
        final double target = simple.map(ExactNumber::doubleValue).orElse(exponent);
        return new GeneralEquation(power.getExponent(), new ConstantFunction("c", target)).solve();
    }

    /**
     * {@return the solution of a·x + b = ln(c), (ln(c) - b)/a, when a, b and c are fractions known
     * exactly, such as x = ln(2) for e^x = 2 and x = -ln(2)/2 for e^(-2x) = 2}
     */
    private static Optional<EquationSolution> linearLogarithmRoot(final UnivariateFunction exponent, final double number) {
        final Optional<PolynomialFunction> line = asPolynomial(exponent, exponent.getVarName()).filter(p -> p.getDegree() == 1);
        final Optional<ExactNumber> c = ExactNumber.recognize(number).filter(ExactNumber::isRational);
        if (line.isEmpty() || c.isEmpty()) {
            return Optional.empty();
        }
        final Optional<ExactNumber> a = ExactNumber.recognize(line.get().derivative().evaluate(0.0)).filter(ExactNumber::isRational);
        final Optional<ExactNumber> b = ExactNumber.recognize(line.get().evaluate(0.0)).filter(ExactNumber::isRational);
        if (a.isEmpty() || b.isEmpty()) {
            return Optional.empty();
        }
        // c is a fraction other than 1, as e^(a·x + b) = 1 has the short root -b/a
        final ExactLogarithm logarithm = (ExactLogarithm) ExactLogarithm.ln(c.get()).orElseThrow();
        final ExactValue root = logarithm.add(b.get().negate()).divide(a.get());
        return Optional.of(EquationSolution.ofExactValues(Map.of(root, 1)));
    }

    /**
     * Adds the terms of a side that have the variable in them to the list, and adds up the rest.
     * @param side a sum of terms, or a single term
     * @param varName the variable of the equation
     * @param variableTerms the list the terms with the variable are added to
     * @return the sum of the terms that are numbers
     */
    private static double splitTerms(final UnivariateFunction side, final String varName,
                                     final List<UnivariateFunction> variableTerms) {
        final List<? extends UnivariateFunction> terms = side instanceof ComplexFunction sum
                ? sum.getFunctions() : List.of(side);
        double number = 0;
        for (final UnivariateFunction term : terms) {
            final Optional<Double> value = numberValueOf(term, varName);
            if (value.isPresent()) {
                number += value.get();
            } else {
                variableTerms.add(term);
            }
        }
        return number;
    }

    /**
     * {@return the number a term equals wherever it is defined: a constant, or a product of
     * polynomials and fractions of polynomials whose variable parts cancel, such as x·(1/x) = 1}
     * @param term the term
     * @param varName the variable of the equation
     */
    static Optional<Double> numberValueOf(final UnivariateFunction term, final String varName) {
        final Optional<PolynomialFunction> polynomial = asPolynomial(term, varName);
        if (polynomial.isPresent()) {
            return polynomial.get().getDegree() == 0 ? Optional.of(polynomial.get().evaluate(0.0)) : Optional.empty();
        }
        if (!(term instanceof CompositeFunction product)) {
            return Optional.empty();
        }
        final List<UnivariateFunction> others = new ArrayList<>();
        others.addAll(product.getRadicalFactors());
        others.addAll(product.getExponentialFunctions());
        others.addAll(product.getTrigonometricFunctions());
        others.addAll(product.getOthers());
        if (!others.isEmpty()) {
            return Optional.empty();
        }
        PolynomialFunction top = PolynomialFunction.constant(1, "p", varName);
        PolynomialFunction bottom = PolynomialFunction.constant(1, "q", varName);
        for (final ConstantFunction constant : product.getConstantFunctions()) {
            top = top.multiplyBy(PolynomialFunction.constant(constant.getValue(), "c", varName));
        }
        for (final PolynomialFunction factor : product.getPolynomialFactors()) {
            top = top.multiplyBy(factor);
        }
        for (final RationalFunction fraction : product.getRationalFunctions()) {
            final Optional<PolynomialFunction> numerator = asPolynomial(fraction.getNumerator(), varName);
            final Optional<PolynomialFunction> denominator = asPolynomial(fraction.getDenominator(), varName);
            if (numerator.isEmpty() || denominator.isEmpty()) {
                return Optional.empty();
            }
            top = top.multiplyBy(numerator.get());
            bottom = bottom.multiplyBy(denominator.get());
        }
        // top / bottom is a number c exactly when top - c·bottom is the zero polynomial
        if (top.isZeroFunction() || top.getDegree() != bottom.getDegree()) {
            return top.isZeroFunction() ? Optional.of(0.0) : Optional.empty();
        }
        final double ratio = leadingCoefficient(top) / leadingCoefficient(bottom);
        final PolynomialFunction difference =
                top.subtract(bottom.multiplyBy(PolynomialFunction.constant(ratio, "c", varName)));
        return difference.isZeroFunction() ? Optional.of(ratio) : Optional.empty();
    }

    /** {@return the coefficient of the highest power of a polynomial that is not zero} */
    private static double leadingCoefficient(final PolynomialFunction polynomial) {
        double coefficient = 0;
        for (final PolynomialTerm term : polynomial.getTerms()) {
            if (term.getExponent() == polynomial.getDegree()) {
                coefficient += term.getCoefficient();
            }
        }
        return coefficient;
    }

    /**
     * {@return the solution with only the roots and intervals where both sides are defined}
     * @param solution the solution of an equation with the same variable
     */
    private EquationSolution whereDefined(final EquationSolution solution) {
        // the sides of an equation that is isolated are made of parts whose domains are known
        final RealSet domain = this.leftSide.getDomain().intersection(this.rightSide.getDomain());
        // families only come from sin, cos and tan of a linear angle, which are defined at each of their roots
        if (!solution.families().isEmpty()) {
            return solution;
        }
        if (!solution.intervals().isEmpty()) {
            return EquationSolution.everywhereOn(solution.intervals().intersection(domain));
        }
        final Map<ExactValue, Integer> exact = new LinkedHashMap<>();
        final Map<Double, Integer> approximate = new TreeMap<>();
        solution.roots().forEach((root, multiplicity) -> {
            if (domain.contains(root)) {
                final ExactValue value = solution.exactValues().get(root);
                if (value != null) {
                    exact.put(value, multiplicity);
                } else {
                    approximate.put(root, multiplicity);
                }
            }
        });
        return EquationSolution.ofExactValuesAndRoots(exact, approximate);
    }

    /** {@return the roots of a solution as a LaTeX set, each written exactly when it is known exactly} */
    static String pointsLatex(final EquationSolution solution) {
        if (!solution.families().isEmpty()) {
            return solution.families().stream().map(RootFamily::toLatex)
                    .collect(Collectors.joining(", ", "\\{", "\\}"));
        }
        if (solution.roots().isEmpty()) {
            return "\\varnothing";
        }
        final List<String> points = new ArrayList<>();
        solution.roots().keySet().forEach(root -> {
            final ExactValue exact = solution.exactValues().get(root);
            points.add(exact != null ? exact.toLatex() : Latex.number(root));
        });
        return "\\{" + String.join(", ", points) + "\\}";
    }

    /** {@return a power b^g(x) as LaTeX, such as e^{2x + 1}} */
    private static String powerLatex(final ExponentialFunction power, final String varName) {
        final String base = power.getBase() == Math.E ? "e" : Latex.number(power.getBase());
        return base + "^{" + exponentLatex(power, varName) + "}";
    }

    /** {@return the exponent of a power as LaTeX: a polynomial written out, anything else as its text} */
    private static String exponentLatex(final ExponentialFunction power, final String varName) {
        return asPolynomial(power.getExponent(), varName).map(PolynomialFunction::toLatex)
                .orElseGet(() -> power.getExponent().toString());
    }

    /**
     * {@return a polynomial, or a logarithm, square root, power, fraction or absolute value whose
     * parts are polynomials, written as LaTeX}
     * @param side the function, which {@link #solve()} has already accepted
     * @param varName the variable of the equation
     */
    static String sideLatex(final UnivariateFunction side, final String varName) {
        final Optional<PolynomialFunction> polynomial = asPolynomial(side, varName);
        if (polynomial.isPresent()) {
            return polynomial.get().toLatex();
        } else if (side instanceof AbsoluteValueFunction absolute) {
            return "\\left|" + sideLatex(absolute.getInnerFunction(), varName) + "\\right|";
        } else if (side instanceof LogFunction log) {
            final String body = asPolynomial(log.getBody(), varName).orElseThrow().toLatex();
            final String name = log instanceof NaturalLogFunction ? "\\ln"
                    : log.getBase() == 10 ? "\\log" : "\\log_{" + Latex.number(log.getBase()) + "}";
            return name + "\\left(" + body + "\\right)";
        } else if (side instanceof SquareRootFunction root) {
            return "\\sqrt{" + asPolynomial(root.getBody(), varName).orElseThrow().toLatex() + "}";
        } else if (side instanceof ExponentialFunction power) {
            return powerLatex(power, varName);
        } else if (side instanceof RadicalFunction root) {
            return RootEquation.rootLatex(root, varName);
        } else if (side instanceof TrigonometricFunction trig) {
            return "\\" + TrigonometricFunctionType.toShortName(trig.getTrigonometricFunctionType()) + "\\left("
                    + sideLatex(trig.getInnerFunction(), varName) + "\\right)";
        }
        final RationalFunction fraction = (RationalFunction) side;
        return "\\frac{" + asPolynomial(fraction.getNumerator(), varName).orElseThrow().toLatex() + "}{"
                + asPolynomial(fraction.getDenominator(), varName).orElseThrow().toLatex() + "}";
    }

    /**
     * {@return the equation as an nth root of a polynomial, n &ge; 3, equal to a polynomial or to the
     * same root of a polynomial, when it is one}
     */
    private Optional<RootEquation> rootEquation(final String varName) {
        // a square root on either side has already gone to SquareRootEquation
        final boolean rootOnLeft = this.leftSide instanceof RadicalFunction;
        final UnivariateFunction rootSide = rootOnLeft ? this.leftSide : this.rightSide;
        final UnivariateFunction other = rootOnLeft ? this.rightSide : this.leftSide;
        if (!(rootSide instanceof RadicalFunction root)) {
            return Optional.empty();
        }
        final Optional<PolynomialFunction> body = asPolynomial(root.getBody(), varName);
        if (body.isEmpty()) {
            return Optional.empty();
        }
        final int index = (int) root.getRootIndex();
        final Optional<PolynomialFunction> otherPolynomial = asPolynomial(other, varName).map(RootEquation::snapped);
        if (otherPolynomial.isPresent()) {
            return Optional.of(new RootEquation(root, body.get(), otherPolynomial.get().power(index),
                    otherPolynomial.get(), varName));
        }
        if (other instanceof RadicalFunction otherRoot && otherRoot.getRootIndex() == root.getRootIndex()) {
            return asPolynomial(otherRoot.getBody(), varName)
                    .map(otherBody -> new RootEquation(root, body.get(), otherBody, body.get(), varName));
        }
        return Optional.empty();
    }

    /**
     * An nth root of a polynomial p, n &ge; 3, equal to a polynomial q, solved as p = qⁿ; or equal to
     * the nth root of a polynomial r, solved as p = r. An odd root takes each value once, so every
     * solution of the raised equation solves the original. An even root is never negative, so only
     * the solutions where q (or p, for two roots) is 0 or more are kept.
     */
    private static final class RootEquation {

        private static final double TOLERANCE = 1e-9;

        private final RadicalFunction root;
        private final PolynomialFunction body;
        private final PolynomialFunction raised;
        private final PolynomialFunction mustBeNonNegative;
        private final String varName;
        private final boolean even;

        RootEquation(final RadicalFunction root, final PolynomialFunction body, final PolynomialFunction raised,
                final PolynomialFunction mustBeNonNegative, final String varName) {
            this.root = root;
            this.body = body;
            this.raised = raised;
            this.mustBeNonNegative = mustBeNonNegative;
            this.varName = varName;
            this.even = root.getRootIndex() % 2 == 0;
        }

        EquationSolution solve() {
            if (this.body.subtract(this.raised).isZeroFunction()) {
                return EquationSolution.everywhereOn(this.even ? nonNegative() : RealSet.all());
            }
            final EquationSolution candidates = new PolynomialEquation(this.body, this.raised).solve();
            if (!this.even) {
                return candidates;
            }
            final Map<ExactValue, Integer> exact = new LinkedHashMap<>();
            final Map<Double, Integer> approximate = new TreeMap<>();
            candidates.roots().forEach((candidate, multiplicity) -> {
                final ExactValue value = candidates.exactValues().get(candidate);
                if (kept(candidate, candidates.exactRoots().get(candidate))) {
                    if (value != null) {
                        exact.put(value, multiplicity);
                    } else {
                        approximate.put(candidate, multiplicity);
                    }
                }
            });
            return EquationSolution.ofExactValuesAndRoots(exact, approximate);
        }

        /** {@return whether a solution of the raised equation keeps the side without the root at 0 or more} */
        private boolean kept(final double candidate, final ExactNumber exact) {
            if (exact != null) {
                return this.mustBeNonNegative.evaluateExactly(exact).signum() >= 0;
            }
            final double value = this.mustBeNonNegative.evaluate(candidate);
            return value >= -TOLERANCE * Math.max(1, Math.abs(candidate));
        }

        /** {@return where the side that must not be negative is 0 or more} */
        private RealSet nonNegative() {
            return new PolynomialInequality(InequalityType.GREATER_THAN_OR_EQUAL_TO, this.mustBeNonNegative,
                    PolynomialFunction.constant(0, "zero", this.varName)).solve();
        }

        List<Step> steps(final EquationSolution answer) {
            final int index = (int) this.root.getRootIndex();
            final List<Step> steps = new ArrayList<>();
            final String x = Latex.variable(this.varName);
            steps.add(Step.of(this.even ? "rootEquation.raiseEven" : "rootEquation.raiseOdd",
                    this.body.toLatex() + " = " + this.raised.toLatex(), Map.of("index", String.valueOf(index))));
            if (this.body.subtract(this.raised).isZeroFunction()) {
                steps.add(Step.of("rootEquation.identity", x + " \\in " + Latex.set(answer.solutionSet())));
                return steps;
            }
            steps.addAll(polynomialSteps(this.body, this.raised));
            if (this.even) {
                steps.add(Step.of("rootEquation.solutions", x + " \\in " + pointsLatex(answer)));
            }
            return steps;
        }

        /**
         * {@return the polynomial, or the number it is when it is a number known exactly as a fraction:
         * a number worked out as 5/(5/3) can come out an ulp or two from 3, and raising it to the nth
         * power would carry that error into the solutions}
         */
        static PolynomialFunction snapped(final PolynomialFunction polynomial) {
            if (polynomial.getDegree() > 0) {
                return polynomial;
            }
            final double value = polynomial.evaluate(0.0);
            return ExactNumber.recognize(value).filter(ExactNumber::isRational)
                    .map(number -> PolynomialFunction.constant(number.doubleValue(), "c", polynomial.getVarName()))
                    .orElse(polynomial);
        }

        /** {@return the root with its polynomial body written as LaTeX, such as \sqrt[3]{x + 1}} */
        static String rootLatex(final RadicalFunction root, final String varName) {
            return "\\sqrt[" + (int) root.getRootIndex() + "]{" + asPolynomial(root.getBody(), varName).orElseThrow().toLatex()
                    + "}";
        }
    }

    /**
     * A power of x times a root of a power of x equal to a number, x^k·ⁿ√(x^m) = c,
     * solved by raising both sides to the nth power: x^(k·n + m) = cⁿ. An odd n takes each value
     * once, so every solution of the raised equation solves the original; for an even n only the
     * solutions that make the original true are kept, as raising -c and c gives the same cⁿ.
     * For example x·∛x = 16 becomes x⁴ = 4096, whose solutions -8 and 8 both solve it, and
     * x·√x = 2 becomes x³ = 4.
     */
    private static final class PowerRootEquation {

        private static final double TOLERANCE = 1e-9;
        /** The largest cⁿ worked with as a polynomial equation: above 2^53 not every whole number is a double. */
        private static final double MAX_RAISED = 0x1p53;

        private final int power;
        private final RadicalFunction root;
        private final int index;
        private final double number;
        private final PolynomialFunction raised;
        private final PolynomialFunction raisedNumber;
        private final String varName;

        private PowerRootEquation(final int power, final RadicalFunction root, final int[] rootPower, final double number,
                final String varName) {
            this.power = power;
            this.root = root;
            this.index = rootPower[1];
            this.number = number;
            this.varName = varName;
            this.raised = new PolynomialFunction(new LinkedList<>(List.of(
                    new PolynomialTerm(1, varName, power * this.index + rootPower[0]))), "p", varName);
            this.raisedNumber = PolynomialFunction.constant(number, "c", varName).power(this.index);
        }

        /**
         * {@return the equation a·x^k·ⁿ√(x^m) = c as x^k·ⁿ√(x^m) = c/a, when the two factors are a
         * power of x (a one-term polynomial), in either order, and a root of a power of x}
         * @param factors the two factors, as {@link ZeroProduct#flatten} lists them
         * @param number the number c that their product equals
         * @param varName the variable of the equation
         */
        static Optional<PowerRootEquation> of(final List<UnivariateFunction> factors, final double number,
                final String varName) {
            for (int i = 0; i < 2; i++) {
                final UnivariateFunction first = factors.get(i);
                final UnivariateFunction second = factors.get(1 - i);
                final Optional<int[]> rootPower = ZeroProduct.rootPowerOfVariable(second, varName);
                if (rootPower.isPresent() && first instanceof PolynomialFunction monomial
                        && monomial.getTerms().size() == 1) {
                    final PolynomialTerm term = monomial.getTerms().get(0);
                    final double target = RootEquation.snapped(
                            PolynomialFunction.constant(number / term.getCoefficient(), "c", varName)).evaluate(0.0);
                    return Optional.of(new PowerRootEquation(term.getExponent(), (RadicalFunction) second,
                            rootPower.get(), target, varName));
                }
            }
            return Optional.empty();
        }

        /** {@return whether x^k·ⁿ√(x^m) at the candidate is the number, so the candidate solves the original} */
        private boolean solvesOriginal(final double candidate) {
            final double value = Math.pow(candidate, this.power) * this.root.evaluate(candidate);
            return Math.abs(value - this.number) <= TOLERANCE * Math.max(1, Math.abs(this.number));
        }

        /** {@return whether cⁿ is small enough to solve x^(k·n + m) = cⁿ as a polynomial equation} */
        private boolean raisable() {
            return Math.abs(this.raisedNumber.evaluate(0.0)) <= MAX_RAISED;
        }

        EquationSolution solve() {
            if (!raisable()) {
                // x is |c|^(1/(k + m/n)) or its negative, worked out without the huge cⁿ
                final double size = Math.pow(Math.abs(this.number),
                        (double) this.index / this.raised.getDegree());
                final Map<Double, Integer> roots = new TreeMap<>();
                for (final double candidate : new double[] {-size, size}) {
                    if (solvesOriginal(candidate)) {
                        roots.put(candidate, 1);
                    }
                }
                return EquationSolution.ofExactValuesAndRoots(Map.of(), roots);
            }
            final EquationSolution candidates = new PolynomialEquation(this.raised, this.raisedNumber).solve();
            final Map<ExactValue, Integer> exact = new LinkedHashMap<>();
            final Map<Double, Integer> approximate = new TreeMap<>();
            candidates.roots().forEach((candidate, multiplicity) -> {
                if (solvesOriginal(candidate)) {
                    final ExactValue value = candidates.exactValues().get(candidate);
                    if (value != null) {
                        exact.put(value, multiplicity);
                    } else {
                        approximate.put(candidate, multiplicity);
                    }
                }
            });
            return EquationSolution.ofExactValuesAndRoots(exact, approximate);
        }

        List<Step> steps(final EquationSolution answer) {
            final boolean even = this.index % 2 == 0;
            final List<Step> steps = new ArrayList<>();
            final String x = Latex.variable(this.varName);
            final String powerLatex = this.power == 1 ? x : x + "^{" + this.power + "}";
            final String body = asPolynomial(this.root.getBody(), this.varName).orElseThrow().toLatex();
            final String rootLatex = this.index == 2 ? "\\sqrt{" + body + "}" : "\\sqrt[" + this.index + "]{" + body + "}";
            steps.add(Step.of("equation.isolate", powerLatex + " " + rootLatex + " = " + Latex.number(this.number)));
            if (!raisable()) {
                return steps;
            }
            steps.add(Step.of(even ? "rootEquation.raiseEven" : "rootEquation.raiseOdd",
                    this.raised.toLatex() + " = " + this.raisedNumber.toLatex(), Map.of("index", String.valueOf(this.index))));
            steps.addAll(polynomialSteps(this.raised, this.raisedNumber));
            if (even) {
                steps.add(Step.of("powerRootEquation.solutions", x + " \\in " + pointsLatex(answer)));
            }
            return steps;
        }
    }

    /**
     * A fraction of polynomials p / q equal to a polynomial r, solved as p = r·q with every
     * solution that makes q zero thrown out.
     */
    private static final class FractionEquation {

        private final PolynomialFunction numerator;
        private final PolynomialFunction denominator;
        private final PolynomialFunction other;
        private final RationalFunction fraction;
        private final String varName;

        FractionEquation(final RationalFunction fraction, final PolynomialFunction other, final String varName) {
            this.fraction = fraction;
            this.numerator = asPolynomial(fraction.getNumerator(), varName).orElseThrow(() -> unsupported(fraction));
            this.denominator = asPolynomial(fraction.getDenominator(), varName).orElseThrow(() -> unsupported(fraction));
            this.other = other;
            this.varName = varName;
        }

        private static UnsupportedOperationException unsupported(final RationalFunction fraction) {
            return new UnsupportedOperationException(
                    "GeneralEquation only solves fractions whose numerator and denominator are polynomials: "
                            + fraction.formula());
        }

        /** {@return the right side of p = r·q, with r·q multiplied out} */
        private PolynomialFunction cleared() {
            return this.other.multiplyBy(this.denominator);
        }

        /** {@return whether x makes the denominator zero, checked exactly when x is known exactly} */
        private boolean makesDenominatorZero(final double x, final ExactValue exact) {
            if (exact instanceof ExactNumber number) {
                return this.denominator.evaluateExactly(number).signum() == 0;
            }
            return Math.abs(this.denominator.evaluate(x)) <= 1e-9;
        }

        EquationSolution solve() {
            final EquationSolution cleared = new PolynomialEquation(this.numerator, cleared()).solve();
            if (!cleared.intervals().isEmpty()) {
                return EquationSolution.everywhereOn(cleared.intervals().intersection(this.fraction.getDomain()));
            }
            final Map<ExactValue, Integer> exact = new LinkedHashMap<>();
            final Map<Double, Integer> approximate = new TreeMap<>();
            cleared.roots().forEach((root, multiplicity) -> {
                final ExactValue value = cleared.exactValues().get(root);
                if (makesDenominatorZero(root, value)) {
                    return;
                }
                if (value != null) {
                    exact.put(value, multiplicity);
                } else {
                    approximate.put(root, multiplicity);
                }
            });
            return EquationSolution.ofExactValuesAndRoots(exact, approximate);
        }

        Solution<EquationSolution> solveWithSteps() {
            final EquationSolution answer = solve();
            final List<Step> steps = new ArrayList<>();
            final PolynomialFunction cleared = cleared();
            steps.add(Step.of("fractionEquation.clearDenominator",
                    this.numerator.toLatex() + " = " + cleared.toLatex()));
            steps.addAll(polynomialSteps(this.numerator, cleared));
            final EquationSolution candidates = new PolynomialEquation(this.numerator, cleared).solve();
            final String x = Latex.variable(this.varName);
            boolean excluded = false;
            for (final double root : candidates.roots().keySet()) {
                final ExactValue value = candidates.exactValues().get(root);
                if (makesDenominatorZero(root, value)) {
                    excluded = true;
                    final String shown = value != null ? value.toLatex() : Latex.rounded(root);
                    steps.add(Step.of("fractionEquation.excluded",
                            x + " = " + shown + " \\Rightarrow " + this.denominator.toLatex() + " = 0",
                            Map.of("variable", this.varName,
                                    "candidate", value != null ? value.toString() : Latex.rounded(root))));
                }
            }
            if (excluded || !candidates.intervals().isEmpty()) {
                steps.add(Step.of("fractionEquation.solutions", x + " \\in " + Latex.set(answer.solutionSet())));
            }
            return new Solution<>(answer, steps);
        }
    }

    GeneralEquation(final UnivariateFunction leftSide, final UnivariateFunction rightSide) {
        this.leftSide = leftSide;
        this.rightSide = rightSide;
    }

    /**
     * Builds a {@link GeneralEquation} one value at a time; see {@link GeneralEquation#builder()}.
     */
    public static class GeneralEquationBuilder {
        private UnivariateFunction leftSide;
        private UnivariateFunction rightSide;

        GeneralEquationBuilder() {
        }

        /**
         * Sets the left side.
         * @param leftSide the left side
         * @return this builder
         */
        public GeneralEquationBuilder leftSide(final UnivariateFunction leftSide) {
            this.leftSide = leftSide;
            return this;
        }

        /**
         * Sets the right side.
         * @param rightSide the right side
         * @return this builder
         */
        public GeneralEquationBuilder rightSide(final UnivariateFunction rightSide) {
            this.rightSide = rightSide;
            return this;
        }

        /**
         * {@return a new {@link GeneralEquation} with the values set on this builder}
         */
        public GeneralEquation build() {
            return new GeneralEquation(this.leftSide, this.rightSide);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static GeneralEquationBuilder builder() {
        return new GeneralEquationBuilder();
    }

    /**
     * {@return the left side}
     */
    public UnivariateFunction getLeftSide() {
        return this.leftSide;
    }

    /**
     * {@return the right side}
     */
    public UnivariateFunction getRightSide() {
        return this.rightSide;
    }

    @Override
    public String toString() {
        return this.getLeftSide().formula() + " = " + this.getRightSide().formula();
    }
}
