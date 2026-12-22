package io.github.mjephter2.mathutils.calculus.univariate.equations;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactPower;
import io.github.mjephter2.mathutils.core.ExactValue;
import io.github.mjephter2.mathutils.core.Latex;
import io.github.mjephter2.mathutils.core.Range;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The roots first + k·period for every whole number k, such as π/6 + 2kπ, which an equation like
 * sin x = 1/2 has infinitely many of. It is immutable; the first root is the smallest one that is
 * 0 or above, so the family π/6 + 2kπ is never written as 13π/6 + 2kπ or -11π/6 + 2kπ.
 */
public final class RootFamily {

    /** The most roots {@link #rootsIn(Range)} lists. */
    public static final int MAX_LISTED = 100_000;

    private final double first;
    private final double period;
    private final ExactValue exactFirst;
    private final ExactValue exactPeriod;

    private RootFamily(final double first, final double period, final ExactValue exactFirst,
                       final ExactValue exactPeriod) {
        this.first = first;
        this.period = period;
        this.exactFirst = exactFirst;
        this.exactPeriod = exactPeriod;
    }

    /**
     * {@return the family first + k·period, known only as doubles}
     * @param first any root of the family
     * @param period the gap between two roots next to each other
     * @throws IllegalArgumentException when a value is not finite or the period is not above 0
     */
    public static RootFamily of(final double first, final double period) {
        requireValid(first, period);
        return new RootFamily(first - Math.floor(first / period) * period + 0.0, period, null, null);
    }

    /**
     * {@return the family first + k·period with an exact period, such as 0.3398… + 2kπ for sin x = 1/3}
     * @param first any root of the family
     * @param period the gap between two roots next to each other
     * @throws IllegalArgumentException when a value is null or not finite, or the period is not above 0
     */
    public static RootFamily of(final double first, final ExactValue period) {
        if (period == null) {
            throw new IllegalArgumentException("The period cannot be null");
        }
        final RootFamily family = of(first, period.doubleValue());
        return new RootFamily(family.first, family.period, null, period);
    }

    /**
     * {@return the family first + k·period, known exactly, such as π/6 + 2kπ}
     * @param first any root of the family
     * @param period the gap between two roots next to each other
     * @throws IllegalArgumentException when a value is null or not finite, or the period is not above 0
     */
    public static RootFamily of(final ExactValue first, final ExactValue period) {
        if (first == null || period == null) {
            throw new IllegalArgumentException("The first root and the period cannot be null");
        }
        requireValid(first.doubleValue(), period.doubleValue());
        final long turns = (long) Math.floor(first.doubleValue() / period.doubleValue());
        final Optional<ExactValue> smallest = turns == 0 ? Optional.of(first)
                : period.times(ExactNumber.of(-turns)).flatMap(first::plus);
        if (smallest.isEmpty()) {
            return of(first.doubleValue(), period.doubleValue());
        }
        return new RootFamily(smallest.get().doubleValue() + 0.0, period.doubleValue(), smallest.get(), period);
    }

    private static void requireValid(final double first, final double period) {
        if (!Double.isFinite(first) || !Double.isFinite(period) || !(period > 0)) {
            throw new IllegalArgumentException("A family needs a finite first root and a period above 0, not "
                    + first + " and " + period);
        }
    }

    /** {@return the smallest root of the family that is 0 or above} */
    public double first() {
        return this.first;
    }

    /** {@return the gap between two roots next to each other} */
    public double period() {
        return this.period;
    }

    /** {@return the exact value of {@link #first()}, when it is known} */
    public Optional<ExactValue> exactFirst() {
        return Optional.ofNullable(this.exactFirst);
    }

    /** {@return the exact value of {@link #period()}, when it is known} */
    public Optional<ExactValue> exactPeriod() {
        return Optional.ofNullable(this.exactPeriod);
    }

    /**
     * {@return the roots of the family in a window, smallest first, such as -11π/6, π/6 and 13π/6
     * (as doubles) for π/6 + 2kπ over [-6, 7]}
     * @param window the values to look at
     * @throws IllegalArgumentException when the window is null or holds more than
     *     {@value #MAX_LISTED} roots
     */
    public List<Double> rootsIn(final Range window) {
        if (window == null) {
            throw new IllegalArgumentException("The window cannot be null");
        }
        final double from = Math.ceil((window.getLowerBound() - this.first) / this.period);
        final double to = Math.floor((window.getUpperBound() - this.first) / this.period);
        if (to - from + 1 > MAX_LISTED) {
            throw new IllegalArgumentException(this + " has more than " + MAX_LISTED + " roots in " + window);
        }
        final List<Double> roots = new ArrayList<>();
        for (double k = from; k <= to; k++) {
            final double root = this.first + k * this.period;
            if (window.includes(root)) {
                roots.add(root + 0.0);
            }
        }
        return roots;
    }

    /**
     * {@return the exact value of the root first + k·period, when the family is known exactly and
     * the sum can be held exactly}
     * @param k which root, 0 for the first one
     */
    public Optional<ExactValue> exactRoot(final long k) {
        if (this.exactFirst == null) {
            return Optional.empty();
        }
        return k == 0 ? Optional.of(this.exactFirst)
                : this.exactPeriod.times(ExactNumber.of(k)).flatMap(this.exactFirst::plus);
    }

    /**
     * {@return whether the other object is a family with the same first root and period}
     * Exact values do not count, since they only name the same values more precisely.
     * @param other the object to compare with
     */
    @Override
    public boolean equals(final Object other) {
        return other instanceof RootFamily that && this.first == that.first && this.period == that.period;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.first, this.period);
    }

    /**
     * {@return the family as text, such as {@code π/6 + 2kπ}, {@code kπ} or {@code 0.3398… + 2kπ}}
     * A first root known only as a double is rounded to 4 places and marked with "…", and so is
     * such a period, as in {@code k·6.2832…}.
     */
    @Override
    public String toString() {
        final String steps = this.exactPeriod == null ? "k·" + Latex.rounded(this.period) + "…"
                : piSteps(false).orElseGet(() -> "k·" + this.exactPeriod);
        if (this.first == 0) {
            return steps;
        }
        return (this.exactFirst != null ? this.exactFirst.toString() : Latex.rounded(this.first) + "…") + " + " + steps;
    }

    /** {@return the family as LaTeX, such as {@code \frac{\pi}{6} + 2k\pi}} */
    public String toLatex() {
        final String steps = this.exactPeriod == null ? "k \\cdot " + Latex.rounded(this.period) + "\\ldots"
                : piSteps(true).orElseGet(() -> "k \\cdot " + this.exactPeriod.toLatex());
        if (this.first == 0) {
            return steps;
        }
        return (this.exactFirst != null ? this.exactFirst.toLatex() : Latex.rounded(this.first) + "\\ldots") + " + " + steps;
    }

    /**
     * {@return k times a period that is a fraction r or r·π, written with k after the numerator,
     * such as 2k, 2kπ or kπ/2}
     */
    private Optional<String> piSteps(final boolean latex) {
        final Optional<ExactNumber> fraction;
        final String unit;
        if (this.exactPeriod instanceof ExactPower power) {
            fraction = power.piMultiple();
            unit = latex ? "\\pi" : "π";
        } else if (this.exactPeriod instanceof ExactNumber number && number.rootCoefficient().signum() == 0) {
            fraction = Optional.of(number);
            unit = "";
        } else {
            return Optional.empty();
        }
        return fraction.map(multiple -> {
            final BigInteger top = multiple.wholePart();
            final BigInteger bottom = multiple.denominator();
            final String numerator = (top.equals(BigInteger.ONE) ? "" : top.toString()) + "k" + unit;
            if (bottom.equals(BigInteger.ONE)) {
                return numerator;
            }
            return latex ? "\\frac{" + numerator + "}{" + bottom + "}" : numerator + "/" + bottom;
        });
    }
}
