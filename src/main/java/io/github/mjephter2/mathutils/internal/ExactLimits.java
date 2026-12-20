package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.core.ExactValue;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Exact limits: an exact candidate is kept only when it agrees with the numeric limit, so a
 * candidate never stands in for a limit that does not exist.
 */
public final class ExactLimits {

    /** The most times a quotient whose top and bottom are both 0 is differentiated (L'Hôpital's rule). */
    static final int MAX_DERIVATIVES = 8;

    private ExactLimits() {
    }

    /**
     * {@return the candidate, when the numeric limit of f at the point exists, is finite and agrees
     * with it within 1e-6 (relative to values above 1)}
     * @param f         the function
     * @param point     the point approached
     * @param candidate works out the exact candidate; it may throw
     *                  {@link UnsupportedOperationException} or {@link ArithmeticException},
     *                  which give nothing
     * @throws IllegalArgumentException when the point is null
     */
    public static Optional<ExactValue> agreeing(final UnivariateFunction f, final ExactNumber point,
                                                final Supplier<Optional<ExactValue>> candidate) {
        ExactArithmetic.checked(point);
        try {
            final double numeric = f.limit(point.doubleValue());
            if (!Double.isFinite(numeric)) {
                return Optional.empty();
            }
            return candidate.get().filter(value -> Math.abs(value.doubleValue() - numeric)
                    <= 1e-6 * Math.max(1, Math.abs(numeric)));
        } catch (UnsupportedOperationException | ArithmeticException e) {
            // no limit, or no derivative known for the candidate
            return Optional.empty();
        }
    }

    /**
     * {@return the exact value of top / bottom at the point, using L'Hôpital's rule while both are
     * exactly 0 there: top' / bottom', then top'' / bottom'', and so on; nothing when a value has
     * no exact form, the bottom is 0 while the top is not, or both are still 0 after
     * {@value #MAX_DERIVATIVES} derivatives}
     * @param top    the numerator
     * @param bottom the denominator
     * @param point  the point approached
     */
    public static Optional<ExactValue> quotient(final UnivariateFunction top, final UnivariateFunction bottom,
                                                final ExactNumber point) {
        UnivariateFunction p = top;
        UnivariateFunction q = bottom;
        for (int k = 0; k <= MAX_DERIVATIVES; k++) {
            final Optional<ExactValue> pValue = p.exactValueAt(point);
            final Optional<ExactValue> qValue = q.exactValueAt(point);
            if (pValue.isEmpty() || qValue.isEmpty()) {
                return Optional.empty();
            }
            if (qValue.get().signum() != 0) {
                return ExactArithmetic.divide(pValue.get(), qValue.get());
            }
            if (pValue.get().signum() != 0) {
                return Optional.empty();
            }
            p = p.derivative();
            q = q.derivative();
        }
        return Optional.empty();
    }
}
