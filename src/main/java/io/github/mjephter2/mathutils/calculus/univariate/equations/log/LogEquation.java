package io.github.mjephter2.mathutils.calculus.univariate.equations.log;

import io.github.mjephter2.mathutils.calculus.univariate.equations.Equation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.EquationSolution;
import io.github.mjephter2.mathutils.calculus.univariate.equations.GeneralEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.PolynomialEquation;
import io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial.QuadraticEquation;
import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.InequalityType;
import io.github.mjephter2.mathutils.calculus.univariate.inequalities.PolynomialInequality;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Collectors;

/**
 * An equation log_b(p) = right side, solved by undoing the logarithm:
 * <ul>
 *   <li>log_b(p) = c, for a constant c: p = b^c;</li>
 *   <li>log_b(p) = log_b(q), with the same base: p = q.</li>
 * </ul>
 * Every candidate is checked in the original equation and kept only when both sides are defined
 * there (each logarithm's body is positive) and equal: ln(x²) = ln(2 - x) gives -2 and 1, while
 * ln(x - 5) = ln(2x - 7) gives nothing, since its only candidate 2 makes x - 5 negative.
 * <p>
 * The bodies can be polynomials, constants or products of those. The solution lists each root
 * with its multiplicity. When p = q holds for every x, the solution is the intervals where
 * p &gt; 0, as in {@link GeneralEquation}.
 * </p>
 */
public class LogEquation implements Equation {

    /** The largest denominator of a fraction that b^c, worked out with doubles, is taken to be. */
    private static final long SIMPLE_DENOMINATOR = 1_000_000;


    private final LogFunction leftSide;
    private final UnivariateFunction rightSide;

    /**
     * @throws UnsupportedOperationException for a base that is not positive or is 1, logarithms
     * of different bases, a right side that is neither a constant nor a logarithm, or a body that
     * is not a polynomial, a constant or a product of those
     */
    @Override
    public EquationSolution solve() {
        final double base = this.leftSide.getBase();
        if (!(base > 0) || base == 1) {
            throw new UnsupportedOperationException("A logarithm needs a positive base other than 1, not " + base);
        }
        final String varName = this.leftSide.getVarName();
        final PolynomialFunction body = asPolynomial(this.leftSide.getBody(), varName);

        final PolynomialFunction other;
        if (this.rightSide instanceof LogFunction rightLog) {
            if (rightLog.getBase() != base) {
                throw new UnsupportedOperationException("LogEquation only solves logarithms of the same base, not "
                        + base + " and " + rightLog.getBase());
            }
            // log_b(p) = log_b(q)  ⇔  p = q with p > 0
            other = asPolynomial(rightLog.getBody(), varName);
        } else {
            // log_b(p) = c  ⇔  p = b^c
            final PolynomialFunction right = asPolynomial(this.rightSide, varName);
            if (right.getDegree() > 0) {
                throw new UnsupportedOperationException("LogEquation only solves a logarithm equal to a constant or to"
                        + " another logarithm, not to " + this.rightSide.formula());
            }
            other = PolynomialFunction.constant(power(base, right.evaluate(0.0)), "b^c", varName);
        }

        final boolean holdsEverywhere = body.subtract(other).isZeroFunction();
        if (holdsEverywhere) {
            final PolynomialInequality positive = new PolynomialInequality(InequalityType.GREATER_THAN,
                    body, PolynomialFunction.constant(0, "zero", varName));
            return EquationSolution.everywhereOn(positive.solve());
        }

        final EquationSolution candidates = new PolynomialEquation(body, other).solve();
        final Map<Double, ExactNumber> exactCandidates = exactCandidates(candidates);
        final Map<Double, Integer> roots = new HashMap<>();
        final Map<ExactNumber, Integer> exactRoots = new HashMap<>();
        candidates.roots().forEach((root, multiplicity) -> {
            final ExactNumber exact = exactCandidates.get(root);
            final Optional<ExactNumber> bodyValue = exactBody(body, exact);
            if (bodyValue.map(value -> value.signum() > 0).orElseGet(() -> this.holdsAt(root))) {
                roots.put(root, multiplicity);
                if (exact != null) {
                    exactRoots.put(exact, multiplicity);
                }
            }
        });
        if (exactRoots.size() == roots.size()) {
            return EquationSolution.ofExactRoots(exactRoots);
        }
        // Only a body a·x + k or a·xⁿ gets power roots, and they are always kept, since there p = b^c > 0
        final List<ExactValue> powerRoots = powerRoots(body);
        if (powerRoots.isEmpty()) {
            return EquationSolution.ofRoots(roots);
        }
        final Map<ExactValue, Integer> exactValues = new HashMap<>();
        powerRoots.forEach(root -> exactValues.put(root, 1));
        return EquationSolution.ofExactValues(exactValues);
    }

    /**
     * Solves the equation as {@link #solve()} does and records each step, written as LaTeX.
     * The steps, each named by its rule:
     * <ol>
     *   <li>{@code logEquation.undoLog}: log_b(p) = c becomes p = b^c (values {@code base},
     *   {@code exponent}, {@code power}); or {@code logEquation.equalBodies}: log_b(p) = log_b(q)
     *   becomes p = q;</li>
     *   <li>{@code logEquation.solveBodies}: the candidates, the solutions of that polynomial
     *   equation; its substeps are the steps of {@link QuadraticEquation#solveWithSteps()} when it
     *   has degree 2 or less;</li>
     *   <li>for each candidate, from smallest to largest, {@code logEquation.checkKept} when p is
     *   positive there, or {@code logEquation.checkUndefined} when it is not, so the logarithm is
     *   undefined (values {@code candidate} and {@code body});</li>
     *   <li>{@code logEquation.solutions}: the candidates that passed the check.</li>
     * </ol>
     * When p = q holds for every x, the second step is {@code logEquation.identity} instead,
     * showing p &gt; 0, where both logarithms are defined, and no candidates are checked.
     * Step values are plain text; the LaTeX is in each step's {@code latex}.
     * @return the solution and its steps
     * @throws UnsupportedOperationException as {@link #solve()} does
     */
    public Solution<EquationSolution> solveWithSteps() {
        final EquationSolution answer = solve();
        final String varName = this.leftSide.getVarName();
        final String x = Latex.variable(varName);
        final PolynomialFunction body = asPolynomial(this.leftSide.getBody(), varName);
        final List<Step> steps = new ArrayList<>();

        final PolynomialFunction other;
        if (this.rightSide instanceof LogFunction rightLog) {
            other = asPolynomial(rightLog.getBody(), varName);
            steps.add(Step.of("logEquation.equalBodies", body.toLatex() + " = " + other.toLatex()));
        } else {
            final double base = this.leftSide.getBase();
            final double exponent = asPolynomial(this.rightSide, varName).evaluate(0.0);
            final double power = power(base, exponent);
            other = PolynomialFunction.constant(power, "b^c", varName);
            final String baseText = this.leftSide instanceof NaturalLogFunction ? "e" : Latex.number(base);
            // A right side such as ln(4) is read as 1.3862943611198906, so it is written as the logarithm again
            // power(...) gives a whole number for such an exponent, so the exponent is the logarithm of that number
            final boolean logOfWhole = exponent != Math.rint(exponent) && power == Math.rint(power);
            final boolean natural = this.leftSide instanceof NaturalLogFunction;
            final Map<String, String> values = new LinkedHashMap<>();
            values.put("base", baseText);
            values.put("exponent", logOfWhole ? logText(natural, base, power) : Latex.plainNumber(exponent));
            final Optional<ExactValue> exactPower = logOfWhole ? Optional.empty() : exactPower();
            final String powerLatex;
            if (exactPower.isPresent() && !(exactPower.get() instanceof ExactNumber)) {
                // A power such as e² has no simpler exact form, so it is given rounded
                values.put("power", Latex.about(power));
                powerLatex = " \\approx " + Latex.rounded(power);
            } else {
                final ExactValue exactValue = exactPower.orElse(null);
                values.put("power", exactValue != null ? exactValue.toString() : Latex.plainNumber(power));
                powerLatex = " = " + (exactValue != null ? exactValue.toLatex() : Latex.number(power));
            }
            final String exponentLatex = logOfWhole ? logLatex(natural, base, power) : Latex.number(exponent);
            // b^1 is written as b itself, followed by its rounded value when b is not a fraction, as for e
            final String powerOfBase = exponent == 1 ? baseText
                    + (exactPower.orElse(null) instanceof ExactNumber ? "" : powerLatex)
                    : baseText + "^{" + exponentLatex + "}" + powerLatex;
            steps.add(Step.of("logEquation.undoLog", body.toLatex() + " = " + powerOfBase, values));
        }

        if (body.subtract(other).isZeroFunction()) {
            steps.add(Step.of("logEquation.identity", body.toLatex() + " > 0"));
            steps.add(Step.of("logEquation.solutions", x + " \\in " + Latex.set(answer.solutionSet())));
            return new Solution<>(answer, steps);
        }

        final PolynomialEquation bodies = new PolynomialEquation(body, other);
        final EquationSolution bodySolution = bodies.solve();
        // A body a·xⁿ above degree 2 is solved by taking a root, as is one whose roots are not all exact
        final boolean powers = !bodySolution.roots().isEmpty()
                && (bodySolution.exactRoots().size() < bodySolution.roots().size() || bodies.getDegree() > 2)
                && !powerRoots(body).isEmpty();
        final List<Double> candidates = powers ? List.copyOf(answer.roots().keySet())
                : bodySolution.roots().keySet().stream().sorted().toList();
        final Map<Double, ExactValue> exact = powers || !answer.exactValues().keySet().containsAll(answer.roots().keySet())
                ? answer.exactValues() : bodySolution.exactValues();
        final List<Step> bodySteps = powers ? powerRootSteps(body, x, answer.exactValues().values())
                : bodies.getDegree() <= 2 ? new QuadraticEquation(body, other).solveWithSteps().steps()
                : List.of();
        steps.add(new Step("logEquation.solveBodies", x + " \\in " + pointSet(candidates, exact), Map.of(),
                bodySteps));

        for (final double candidate : candidates) {
            final Optional<ExactValue> exactBody = exact.get(candidate) instanceof ExactNumber number
                    ? exactBody(body, number).map(ExactValue.class::cast)
                    : exactPower().filter(power -> exact.containsKey(candidate));
            final Map<String, String> values = new LinkedHashMap<>();
            values.put("variable", varName);
            final String candidateLatex;
            final double bodyValue = exactBody.map(ExactValue::doubleValue).orElseGet(() -> body.evaluate(candidate));
            final boolean kept;
            if (exactBody.isPresent()) {
                values.put("candidate", Latex.approximate(exact.get(candidate)));
                candidateLatex = " = " + Latex.approximateLatex(exact.get(candidate));
                kept = exactBody.get().signum() > 0;
            } else {
                values.put("candidate", Latex.about(candidate));
                candidateLatex = (Latex.isShort(candidate) ? " = " : " \\approx ") + Latex.rounded(candidate);
                kept = holdsAt(candidate);
            }
            if (!kept) {
                values.put("body", Latex.about(bodyValue));
                steps.add(Step.of("logEquation.checkUndefined",
                        x + candidateLatex + ": \\quad " + Latex.rounded(bodyValue) + " \\le 0", values));
                continue;
            }
            // Both sides of the original equation at the candidate: the left logarithm of p's value, and the
            // right side, which is c, or the same logarithm of q's value
            final String[] left = logOf(exactBody.<Object>map(value -> value).orElse(bodyValue));
            final boolean exactly = exactBody.isPresent();
            final String[] right;
            if (this.rightSide instanceof LogFunction) {
                right = logOf(exact.get(candidate) instanceof ExactNumber number
                        ? other.evaluateExactly(number) : (Object) other.evaluate(candidate));
            } else {
                right = rightSideText();
            }
            // An exact candidate solves p = b^c with b^c known exactly, so c is known exactly too
            final boolean equal = exactly;
            values.put("check", left[0] + (equal ? " = " : " \u2248 ") + right[0]);
            steps.add(Step.of("logEquation.checkKept",
                    x + candidateLatex + ": \\quad " + left[1] + (equal ? " = " : " \\approx ") + right[1], values));
        }
        steps.add(Step.of("logEquation.solutions",
                x + " \\in " + pointSet(answer.roots().keySet().stream().sorted().toList(), answer.exactValues())));
        return new Solution<>(answer, steps);
    }

    /**
     * {@return the left logarithm of a value, as plain text and as LaTeX, such as ln(e^2) and
     * \ln\left(e^{2}\right)} A double is written rounded.
     */
    private String[] logOf(final Object value) {
        final boolean natural = this.leftSide instanceof NaturalLogFunction;
        final double base = this.leftSide.getBase();
        final String name = logName(natural, base);
        final String latexName = natural ? "\\ln" : base == 10 ? "\\log" : "\\log_{" + Latex.number(base) + "}";
        if (value instanceof ExactValue exactValue) {
            return new String[] {name + "(" + exactValue + ")",
                    latexName + "\\left(" + exactValue.toLatex() + "\\right)"};
        }
        final String rounded = Latex.rounded((Double) value);
        return new String[] {name + "(" + rounded + ")", latexName + "\\left(" + rounded + "\\right)"};
    }

    /**
     * {@return the exact candidates among the solutions of p = q (log_b(p) = log_b(q)) or
     * p = b^c (log_b(p) = c): all of them, unless b^c is neither known exactly as a fraction nor
     * within a rounding error of a fraction with a denominator up to {@value #SIMPLE_DENOMINATOR};
     * then the polynomial equation saw only a decimal that nobody typed, and none of its exact
     * solutions are kept, so e^1.532088886237956 = 4.62783375090951 is not written as a fraction}
     */
    private Map<Double, ExactNumber> exactCandidates(final EquationSolution candidates) {
        if (this.rightSide instanceof LogFunction || exactPower().filter(ExactValue::isRational).isPresent()) {
            return candidates.exactRoots();
        }
        final double c = asPolynomial(this.rightSide, this.leftSide.getVarName()).evaluate(0.0);
        return simplePower(c).isPresent() ? candidates.exactRoots() : Map.of();
    }

    /**
     * {@return b^c as a fraction, when the double b^c is within a rounding error of a fraction
     * with a denominator up to {@value #SIMPLE_DENOMINATOR}}
     */
    private Optional<ExactNumber> simplePower(final double c) {
        return ExactNumber.recognize(power(this.leftSide.getBase(), c))
                .filter(power -> power.denominator().compareTo(BigInteger.valueOf(SIMPLE_DENOMINATOR)) <= 0);
    }

    /**
     * {@return the constant right side c as plain text and as LaTeX: as the logarithm of a whole
     * number (ln(4)) or a fraction when it is one, otherwise rounded}
     */
    private String[] rightSideText() {
        final double c = asPolynomial(this.rightSide, this.leftSide.getVarName()).evaluate(0.0);
        final Optional<ExactNumber> exponent = ExactNumber.recognize(c);
        if (exponent.isPresent()) {
            return new String[] {exponent.get().toString(), exponent.get().toLatex()};
        }
        // c is the logarithm of b^c, such as ln(4) or ln(5/2), when b^c is known exactly
        return simplePower(c).map(this::logOf)
                .orElseGet(() -> new String[] {Latex.rounded(c), Latex.rounded(c)});
    }

    /** {@return the logarithm of a whole number as plain text, such as ln(4), log(4) or log₂(4)} */
    private static String logText(final boolean natural, final double base, final double number) {
        return logName(natural, base) + "(" + Latex.number(number) + ")";
    }

    /** {@return the name of a logarithm as plain text: ln, log for base 10, log₂, or log_2.5} */
    private static String logName(final boolean natural, final double base) {
        if (natural) {
            return "ln";
        } else if (base == 10) {
            return "log";
        }
        final String baseText = Latex.number(base);
        final StringBuilder subscript = new StringBuilder();
        for (final char digit : baseText.toCharArray()) {
            if (!Character.isDigit(digit)) {
                return "log_" + baseText;
            }
            subscript.append((char) ('\u2080' + (digit - '0')));
        }
        return "log" + subscript;
    }

    /** {@return the logarithm of a whole number as LaTeX, such as \ln 4, \log 4 or \log_{2} 4} */
    private static String logLatex(final boolean natural, final double base, final double number) {
        final String name = natural ? "\\ln" : base == 10 ? "\\log" : "\\log_{" + Latex.number(base) + "}";
        return name + " " + Latex.number(number);
    }

    /**
     * {@return b^c, or the whole number whose base-b logarithm is exactly c when b^c misses it only by
     * rounding} A right side such as ln(4) is read as the number 1.3862943611198906, and e to that
     * power is 3.9999999999999996, so the whole number 4 is checked for first.
     */
    private static double power(final double base, final double exponent) {
        final double estimate = Math.pow(base, exponent);
        final double rounded = Math.rint(estimate);
        return rounded > 0 && Math.log(rounded) / Math.log(base) == exponent ? rounded : estimate;
    }

    /**
     * {@return a finite set of numbers written as LaTeX, such as \{-1, 2\} or \{-\sqrt{2}\}, or
     * \varnothing; a number is written exactly when its exact value is known}
     */
    private static String pointSet(final List<Double> points, final Map<Double, ? extends ExactValue> exact) {
        if (points.isEmpty()) {
            return "\\varnothing";
        }
        return points.stream().map(point -> exact.containsKey(point) ? exact.get(point).toLatex() : Latex.number(point))
                .collect(Collectors.joining(", ", "\\{", "\\}"));
    }

    /**
     * {@return b^c worked out exactly, for log_b(p) = c with b and c known exactly (see
     * {@link ExactNumber#recognize(double)}), such as e², 2^(1/3) or √2; nothing for a right side
     * that is a logarithm, or when b or c is not known exactly}
     */
    private Optional<ExactValue> exactPower() {
        if (this.rightSide instanceof LogFunction) {
            return Optional.empty();
        }
        final String varName = this.leftSide.getVarName();
        final double exponentValue = asPolynomial(this.rightSide, varName).evaluate(0.0);
        final Optional<ExactNumber> exponent = ExactNumber.recognize(exponentValue);
        if (exponent.isEmpty()) {
            // A right side such as ln(4) is no fraction, but b^c is then the whole number 4
            final double power = power(this.leftSide.getBase(), exponentValue);
            return power == Math.rint(power) ? Optional.of(ExactNumber.of(power)) : Optional.empty();
        }
        if (this.leftSide instanceof NaturalLogFunction) {
            return Optional.of(ExactPower.exp(exponent.get()));
        }
        return ExactNumber.recognize(this.leftSide.getBase()).map(base -> ExactPower.power(base, exponent.get()));
    }

    /**
     * {@return the roots of p = b^c worked out exactly, for log_b(p) = c with b and c known exactly
     * and a body p known exactly that is a·x + k (x = (b^c - k) / a) or a·xⁿ with a = rⁿ for a
     * fraction r (x = b^(c/n) / r, and its negative too for an even n), in increasing order; empty
     * for any other body, or when a, k, b or c is not known exactly} Called only once p = b^c has
     * real roots, so a·xⁿ with an even n has a positive a.
     */
    private List<ExactValue> powerRoots(final PolynomialFunction body) {
        final Optional<ExactValue> power = exactPower();
        final int degree = body.getDegree();
        final Optional<ExactNumber> lead = ExactNumber.recognize(coefficient(body, degree));
        if (power.isEmpty() || lead.isEmpty()) {
            return List.of();
        }
        if (degree == 1) {
            final Optional<ExactNumber> intercept = ExactNumber.recognize(coefficient(body, 0));
            return intercept.map(k -> List.of(divide(add(power.get(), k.negate()), lead.get()))).orElse(List.of());
        }
        if (IntStream.range(0, degree).anyMatch(k -> coefficient(body, k) != 0)) {
            return List.of();
        }
        final boolean even = degree % 2 == 0;
        final Optional<ExactNumber> r = rationalRoot(lead.get(), degree);
        if (r.isEmpty()) {
            return List.of();
        }
        final ExactValue root = divide(root(power.get(), degree), r.get());
        if (!even) {
            return List.of(root);
        }
        return List.of(divide(root, ExactNumber.of(-1)), root);
    }

    /** {@return the n-th root of b^c, known exactly: the n-th root of a fraction, or else b^(c/n)} */
    private ExactValue root(final ExactValue power, final int n) {
        if (power.isRational()) {
            return ExactPower.power((ExactNumber) power, ExactNumber.fraction(1, n));
        }
        final ExactNumber exponent = ExactNumber.recognize(asPolynomial(this.rightSide, this.leftSide.getVarName())
                .evaluate(0.0)).orElseThrow().divide(ExactNumber.of(n));
        return this.leftSide instanceof NaturalLogFunction ? ExactPower.exp(exponent)
                : ExactPower.power(ExactNumber.recognize(this.leftSide.getBase()).orElseThrow(), exponent);
    }

    /**
     * {@return the fraction r with rⁿ = a, its sign that of a for an odd n; nothing when there is
     * no such fraction}
     */
    private static Optional<ExactNumber> rationalRoot(final ExactNumber a, final int n) {
        final ExactValue magnitude = ExactPower.power(a.signum() < 0 ? a.negate() : a, ExactNumber.fraction(1, n));
        if (!magnitude.isRational()) {
            return Optional.empty();
        }
        final ExactNumber r = (ExactNumber) magnitude;
        return Optional.of(a.signum() < 0 ? r.negate() : r);
    }

    private static ExactValue add(final ExactValue value, final ExactNumber fraction) {
        return value instanceof ExactNumber number ? number.add(fraction) : ((ExactPower) value).add(fraction);
    }

    private static ExactValue divide(final ExactValue value, final ExactNumber fraction) {
        return value instanceof ExactNumber number ? number.divide(fraction) : ((ExactPower) value).divide(fraction);
    }

    /**
     * {@return the steps solving p = b^c for x, written with b^c exactly} For p = a·x + k: k moved to
     * the right ({@code linear.moveConstant} or {@code linear.addConstant}, when k is not 0), then
     * both sides divided by a ({@code linear.divide}, when a is not 1). For p = a·xⁿ: both sides
     * divided by a ({@code linear.divide}, when a is not 1), then the n-th root taken
     * ({@code power.oddRoot}, or {@code power.evenRoot} giving ± for an even n; value {@code root},
     * such as "square root").
     */
    private List<Step> powerRootSteps(final PolynomialFunction body, final String x, final Collection<ExactValue> roots) {
        final int degree = body.getDegree();
        final ExactNumber lead = ExactNumber.of(coefficient(body, degree));
        final ExactValue largest = roots.stream().max(Comparator.comparingDouble(ExactValue::doubleValue)).orElseThrow();
        final List<Step> steps = new ArrayList<>();
        if (degree == 1) {
            final ExactNumber intercept = ExactNumber.of(coefficient(body, 0));
            if (intercept.signum() != 0) {
                final PolynomialFunction term = body.subtract(PolynomialFunction.constant(coefficient(body, 0), "k",
                        body.getVarName()));
                steps.add(Step.of(intercept.signum() > 0 ? "linear.moveConstant" : "linear.addConstant",
                        term.toLatex() + " = " + add(exactPower().orElseThrow(), intercept.negate()).toLatex(),
                        Map.of("c", (intercept.signum() < 0 ? intercept.negate() : intercept).toString())));
            }
            if (!lead.equals(ExactNumber.ONE)) {
                steps.add(Step.of("linear.divide", x + " = " + largest.toLatex(), Map.of("a", lead.toString())));
            }
            return steps;
        }
        final String xn = x + "^{" + degree + "}";
        if (!lead.equals(ExactNumber.ONE)) {
            steps.add(Step.of("linear.divide", xn + " = " + divide(exactPower().orElseThrow(), lead).toLatex(),
                    Map.of("a", lead.toString())));
        }
        final String name = degree == 2 ? "square root" : degree == 3 ? "cube root" : degree + "th root";
        if (degree % 2 == 0) {
            steps.add(Step.of("power.evenRoot", x + " = \\pm " + largest.toLatex(), Map.of("root", name)));
        } else {
            steps.add(Step.of("power.oddRoot", x + " = " + largest.toLatex(), Map.of("root", name)));
        }
        return steps;
    }

    /** {@return the sum of the coefficients of the polynomial's terms with the given exponent} */
    private static double coefficient(final PolynomialFunction polynomial, final int exponent) {
        return polynomial.getTerms().stream()
                .filter(term -> term.getExponent() == exponent)
                .mapToDouble(PolynomialTerm::getCoefficient)
                .sum();
    }

    /**
     * {@return the body of the logarithm at a candidate, worked out exactly; nothing when the
     * candidate is not known exactly}
     */
    private static Optional<ExactNumber> exactBody(final PolynomialFunction body, final ExactNumber candidate) {
        return candidate == null ? Optional.empty() : Optional.of(body.evaluateExactly(candidate));
    }

    /**
     * {@return whether the equation holds at a candidate x} The candidate solves p = q (or p = b^c), so the
     * two sides agree wherever the left logarithm is defined, that is where p(x) &gt; 0.
     */
    private boolean holdsAt(final double x) {
        return Double.isFinite(this.leftSide.evaluate(x));
    }

    /** {@return the function as a polynomial: a polynomial, a constant, or a product of those} */
    private static PolynomialFunction asPolynomial(final UnivariateFunction function, final String varName) {
        if (function instanceof PolynomialFunction polynomial) {
            return polynomial;
        } else if (function instanceof ConstantFunction constant) {
            return PolynomialFunction.constant(constant.getValue(), constant.getFuncName(), varName);
        } else if (function instanceof CompositeFunction product) {
            final Optional<PolynomialFunction> polynomial = product.asPolynomial();
            if (polynomial.isPresent()) {
                return polynomial.get();
            }
        }
        throw new UnsupportedOperationException("LogEquation only solves logarithms of polynomials, constants and their"
                + " products, not of " + function.getClass().getSimpleName());
    }

    LogEquation(final LogFunction leftSide, final UnivariateFunction rightSide) {
        this.leftSide = leftSide;
        this.rightSide = rightSide;
    }

    /**
     * Builds a {@link LogEquation} one value at a time; see {@link LogEquation#builder()}.
     */
    public static class LogEquationBuilder {
        private LogFunction leftSide;
        private UnivariateFunction rightSide;

        LogEquationBuilder() {
        }

        /**
         * Sets the left side.
         * @param leftSide the left side
         * @return this builder
         */
        public LogEquationBuilder leftSide(final LogFunction leftSide) {
            this.leftSide = leftSide;
            return this;
        }

        /**
         * Sets the right side.
         * @param rightSide the right side
         * @return this builder
         */
        public LogEquationBuilder rightSide(final UnivariateFunction rightSide) {
            this.rightSide = rightSide;
            return this;
        }

        /**
         * {@return a new {@link LogEquation} with the values set on this builder}
         */
        public LogEquation build() {
            return new LogEquation(this.leftSide, this.rightSide);
        }
    }

    /**
     * {@return a new builder, with every value unset}
     */
    public static LogEquationBuilder builder() {
        return new LogEquationBuilder();
    }

    /**
     * {@return the left side}
     */
    public LogFunction getLeftSide() {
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
