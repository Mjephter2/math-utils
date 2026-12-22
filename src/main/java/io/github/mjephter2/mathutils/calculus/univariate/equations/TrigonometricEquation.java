package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.internal.ExactArithmetic;
import io.github.mjephter2.mathutils.steps.Solution;
import io.github.mjephter2.mathutils.steps.Step;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * sin, cos or tan of a linear a·x + b equal to a number c. sin and cos are only ever between -1 and
 * 1, so there is no solution for any other c. Otherwise the angle u = a·x + b takes one value α in
 * a first turn, and the others come from the symmetry and the period of the function: sin u = c
 * for u = α + 2kπ and u = π - α + 2kπ, cos u = c for u = ±α + 2kπ, and tan u = c for u = α + kπ,
 * for every whole number k. So sin x = 1/2 gives x = π/6 + 2kπ or x = 5π/6 + 2kπ. α is exact for
 * the values of the special angles (0, ±1/2, ±√2/2, ±√3/2 and ±1, or 0, ±√3/3, ±1 and ±√3 for
 * tan); for any other c it is a decimal.
 */
final class TrigonometricEquation {

    /** How close c must be to the value of a special angle to count as that value. */
    private static final double SAME = 1e-12;

    private final TrigonometricFunction function;
    private final double slope;
    private final double intercept;
    private final double number;

    private TrigonometricEquation(final TrigonometricFunction function, final double slope, final double intercept,
                                  final double number) {
        this.function = function;
        this.slope = slope;
        this.intercept = intercept;
        this.number = number;
    }

    /**
     * {@return the equation as sin, cos or tan of a linear a·x + b equal to a number, when one side
     * is such a function and the other a number}
     * @param left the left side
     * @param right the right side
     * @param varName the variable of the equation
     */
    static Optional<TrigonometricEquation> of(final UnivariateFunction left, final UnivariateFunction right,
                                              final String varName) {
        final Optional<TrigonometricEquation> leftFirst = of(left, right, varName, 0);
        return leftFirst.isPresent() ? leftFirst : of(right, left, varName, 0);
    }

    private static Optional<TrigonometricEquation> of(final UnivariateFunction side, final UnivariateFunction other,
                                                      final String varName, final int unusedOrder) {
        if (!(side instanceof TrigonometricFunction trig)) {
            return Optional.empty();
        }
        final TrigonometricFunctionType type = trig.getTrigonometricFunctionType();
        if (type != TrigonometricFunctionType.SINE && type != TrigonometricFunctionType.COSINE
                && type != TrigonometricFunctionType.TANGENT) {
            return Optional.empty();
        }
        final Optional<PolynomialFunction> angle = GeneralEquation.asPolynomial(trig.getInnerFunction(), varName);
        if (angle.isEmpty() || angle.get().getDegree() != 1) {
            return Optional.empty();
        }
        double a = 0;
        double b = 0;
        for (final PolynomialTerm term : angle.get().getTerms()) {
            if (term.getExponent() == 1) {
                a += term.getCoefficient();
            } else {
                b += term.getCoefficient();
            }
        }
        final double slope = a;
        final double intercept = b;
        return GeneralEquation.numberValueOf(other, varName)
                .map(number -> new TrigonometricEquation(trig, slope, intercept, number));
    }

    private TrigonometricFunctionType type() {
        return this.function.getTrigonometricFunctionType();
    }

    /** {@return whether the function can never take the number: sin or cos of a number beyond ±1} */
    private boolean outOfRange() {
        return type() != TrigonometricFunctionType.TANGENT && Math.abs(this.number) > 1;
    }

    /** A special value of sin, cos or tan, and the angle r·π in the first turn that has it. */
    private record Special(ExactNumber value, ExactNumber angle) {
    }

    private static ExactNumber surd(final long n, final long d) {
        return ExactNumber.of(n).sqrt().orElseThrow().divide(ExactNumber.of(d));
    }

    private static Special special(final ExactNumber value, final long top, final long bottom) {
        return new Special(value, ExactNumber.fraction(top, bottom));
    }

    /** {@return the special angle whose sine, cosine or tangent is the number, when there is one} */
    private Optional<Special> specialAngle() {
        final ExactNumber half = ExactNumber.fraction(1, 2);
        final ExactNumber one = ExactNumber.ONE;
        final List<Special> table = switch (type()) {
            case SINE -> List.of(special(ExactNumber.ZERO, 0, 1), special(half, 1, 6), special(surd(2, 2), 1, 4),
                    special(surd(3, 2), 1, 3), special(one, 1, 2));
            case COSINE -> List.of(special(one, 0, 1), special(surd(3, 2), 1, 6), special(surd(2, 2), 1, 4),
                    special(half, 1, 3), special(ExactNumber.ZERO, 1, 2), special(half.negate(), 2, 3),
                    special(surd(2, 2).negate(), 3, 4), special(surd(3, 2).negate(), 5, 6), special(one.negate(), 1, 1));
            default -> List.of(special(ExactNumber.ZERO, 0, 1), special(surd(3, 3), 1, 6), special(one, 1, 4),
                    special(surd(3, 1), 1, 3));
        };
        for (final Special row : table) {
            if (Math.abs(this.number - row.value().doubleValue()) <= SAME) {
                return Optional.of(row);
            }
            // sin and tan are odd: the negative value has the negative angle
            if (type() != TrigonometricFunctionType.COSINE && row.value().signum() != 0
                    && Math.abs(this.number + row.value().doubleValue()) <= SAME) {
                return Optional.of(new Special(row.value().negate(), row.angle().negate()));
            }
        }
        return Optional.empty();
    }

    /** {@return the angle α in the first turn whose sine, cosine or tangent is the number, as a double} */
    private double angle() {
        return switch (type()) {
            case SINE -> Math.asin(this.number);
            case COSINE -> Math.acos(this.number);
            default -> Math.atan(this.number);
        };
    }

    /**
     * {@return the families of the angle u, as multiples of π when exact: α + 2kπ together with
     * π - α + 2kπ for sin or -α + 2kπ for cos, merged into one family of period π when they are π
     * apart, and α + kπ for tan}
     */
    private List<RootFamily> angleFamilies() {
        final Optional<ExactNumber> special = specialAngle().map(Special::angle);
        final List<double[]> multiples = new ArrayList<>();
        // each entry is {first, period}, in units of π when exact and of radians otherwise
        final double alpha = special.map(ExactNumber::doubleValue).orElseGet(this::angle);
        final double turn = special.isPresent() ? 2 : 2 * Math.PI;
        final double half = turn / 2;
        if (type() == TrigonometricFunctionType.TANGENT) {
            multiples.add(new double[] {alpha, half});
        } else {
            final double other = type() == TrigonometricFunctionType.SINE ? half - alpha : -alpha;
            final double apart = Math.abs(Math.IEEEremainder(other - alpha, turn));
            if (apart <= SAME) {
                multiples.add(new double[] {alpha, turn});
            } else if (Math.abs(apart - half) <= SAME) {
                multiples.add(new double[] {alpha, half});
            } else {
                multiples.add(new double[] {alpha, turn});
                multiples.add(new double[] {other, turn});
            }
        }
        final List<RootFamily> families = new ArrayList<>();
        for (final double[] multiple : multiples) {
            if (special.isPresent()) {
                final ExactNumber first = special.get();
                final ExactNumber start = multiple[0] == alpha ? first
                        : type() == TrigonometricFunctionType.SINE ? ExactNumber.ONE.add(first.negate()) : first.negate();
                families.add(RootFamily.of(piTimes(start), piTimes(ExactNumber.of((long) multiple[1]))));
            } else {
                families.add(RootFamily.of(multiple[0], piTimes(ExactNumber.of(multiple[1] == half ? 1 : 2))));
            }
        }
        return families;
    }

    /** The largest denominator of a fraction read from a coefficient of the angle. */
    private static final BigInteger SIMPLE_DENOMINATOR = BigInteger.valueOf(1_000_000);

    /**
     * {@return a coefficient's exact value when it is a simple fraction (denominator up to a million)
     * or such a fraction of π or e; nothing for a long decimal such as √5 read as 2.2360679774997896}
     */
    private static Optional<ExactValue> simple(final double value) {
        return ExactArithmetic.constant(value).filter(exact -> !(exact instanceof ExactNumber number)
                || number.denominator().compareTo(SIMPLE_DENOMINATOR) <= 0);
    }

    private static ExactValue piTimes(final ExactNumber fraction) {
        return fraction.signum() == 0 ? ExactNumber.ZERO : ExactPower.pi().multiply(fraction);
    }

    /** {@return the families of x = (u - b)/a for each family of the angle u} */
    private List<RootFamily> families(final List<RootFamily> angles) {
        final Optional<ExactValue> a = simple(this.slope);
        final Optional<ExactValue> b = simple(this.intercept);
        final List<RootFamily> families = new ArrayList<>();
        for (final RootFamily angle : angles) {
            final double period = angle.period() / Math.abs(this.slope);
            final double first = (angle.first() - this.intercept) / this.slope;
            Optional<RootFamily> exact = Optional.empty();
            if (a.isPresent()) {
                final Optional<ExactValue> exactPeriod = ExactArithmetic.divide(angle.exactPeriod().orElseThrow(),
                        this.slope < 0 ? ExactArithmetic.negate(a.get()) : a.get());
                final Optional<ExactValue> exactFirst = b.isPresent() && angle.exactFirst().isPresent()
                        ? ExactArithmetic.add(angle.exactFirst().get(), ExactArithmetic.negate(b.get()))
                                .flatMap(top -> ExactArithmetic.divide(top, a.get()))
                        : Optional.empty();
                if (exactPeriod.isPresent()) {
                    exact = Optional.of(exactFirst.isPresent() ? RootFamily.of(exactFirst.get(), exactPeriod.get())
                            : RootFamily.of(first, exactPeriod.get()));
                }
            }
            families.add(exact.orElseGet(() -> RootFamily.of(first, period)));
        }
        return families;
    }

    /** {@return the families of roots, or no solution when the number is out of the function's range} */
    EquationSolution solve() {
        return outOfRange() ? EquationSolution.none() : EquationSolution.ofFamilies(families(angleFamilies()));
    }

    /**
     * {@return the solutions with their steps: {@code trigonometricEquation.outOfRange} (values
     * {@code function} and {@code number}) when sin or cos is set equal to a number beyond ±1;
     * otherwise {@code trigonometricEquation.angles} (values {@code function} and {@code number})
     * giving every angle, then {@code trigonometricEquation.solveForX} when the angle is not x
     * alone, and {@code trigonometricEquation.solutions} giving the families}
     * @param varName the variable of the equation
     */
    Solution<EquationSolution> solveWithSteps(final String varName) {
        final String name = TrigonometricFunctionType.toShortName(type());
        final Optional<ExactNumber> exactNumber = specialAngle().map(Special::value);
        final String numberText = exactNumber.map(ExactNumber::toString).orElseGet(() -> Latex.plainNumber(this.number));
        final String numberLatex = exactNumber.map(ExactNumber::toLatex).orElseGet(() -> Latex.number(this.number));
        final Map<String, String> values = Map.of("function", name, "number", numberText);
        final String angle = GeneralEquation.sideLatex(this.function.getInnerFunction(), varName);
        final String left = GeneralEquation.sideLatex(this.function, varName) + " = " + numberLatex;
        final List<Step> steps = new ArrayList<>();
        if (outOfRange()) {
            steps.add(Step.of("trigonometricEquation.outOfRange", left, values));
            return new Solution<>(EquationSolution.none(), steps);
        }
        final List<RootFamily> angles = angleFamilies();
        steps.add(Step.of("trigonometricEquation.angles", left + " \\iff " + alternatives(angle, angles), values));
        final List<RootFamily> families = families(angles);
        final String variable = Latex.variable(varName);
        if (!(this.slope == 1 && this.intercept == 0)) {
            steps.add(Step.of("trigonometricEquation.solveForX", alternatives(variable, families)));
        }
        final EquationSolution answer = EquationSolution.ofFamilies(families);
        steps.add(Step.of("trigonometricEquation.solutions", variable + " \\in \\{"
                + answer.families().stream().map(RootFamily::toLatex).collect(Collectors.joining(", "))
                + "\\}, \\quad k \\in \\mathbb{Z}"));
        return new Solution<>(answer, steps);
    }

    /** {@return "u = first + k·period" for each family, joined by "or"} */
    private static String alternatives(final String unknown, final List<RootFamily> families) {
        return families.stream().sorted(Comparator.comparingDouble(RootFamily::first))
                .map(family -> unknown + " = " + family.toLatex())
                .collect(Collectors.joining(" \\text{ or } "));
    }
}
