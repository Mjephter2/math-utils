package io.github.mjephter2.mathutils.statistics;

import java.util.function.DoubleUnaryOperator;

/** Areas under smooth curves above 0, and roots of functions of such areas, for the distributions without formulas. */
final class Areas {

    /** The number and the size of the steps to each side when adding up a tail. */
    private static final int TAIL_STEPS = 84;
    private static final double TAIL_STEP = 3 / 64.0;

    /** The points and weights of Gauss-Legendre integration with 16 points; the other 8 mirror these. */
    private static final double[] POINTS = {0.09501250983763744, 0.28160355077925891, 0.45801677765722739,
        0.61787624440264375, 0.75540440835500303, 0.86563120238783174, 0.94457502307323258, 0.98940093499164993};
    private static final double[] WEIGHTS = {0.18945061045506850, 0.18260341504492359, 0.16915651939500254,
        0.14959598881657673, 0.12462897125553387, 0.095158511682492785, 0.062253523938647893, 0.027152459411754095};

    /** A Newton step this small, compared to the value, means the next one would change nothing. */
    private static final double SMALL_STEP = 1e-9;

    private Areas() {
    }

    /**
     * {@return the area under e^(−fall(v)) over all v above 0}
     *
     * <p>It is added up at v = scale · e^(π/2 · sinh(s)) for equally spaced s, which reaches very small
     * and very large v in few steps.
     * @param fall a function that grows from 0 on and is 0 there
     * @param scale about how far the curve reaches before it is small
     */
    static double tail(final DoubleUnaryOperator fall, final double scale) {
        double sum = 0;
        for (int i = -TAIL_STEPS; i <= TAIL_STEPS; i++) {
            final double s = i * TAIL_STEP;
            final double v = scale * Math.exp(Math.PI / 2 * Math.sinh(s));
            sum += Math.exp(-fall.applyAsDouble(v)) * v * Math.cosh(s);
        }
        return sum * TAIL_STEP * Math.PI / 2;
    }

    /** {@return the area under a curve from low to low + width, for a curve that changes little there} */
    static double narrow(final DoubleUnaryOperator curve, final double low, final double width) {
        final double half = width / 2;
        final double middle = low + half;
        double sum = 0;
        for (int i = 0; i < POINTS.length; i++) {
            sum += WEIGHTS[i] * (curve.applyAsDouble(middle - half * POINTS[i])
                    + curve.applyAsDouble(middle + half * POINTS[i]));
        }
        return sum * half;
    }

    /** {@return where the steps of Newton's method end, each as the function gives it for the last value} */
    static double newton(final double start, final DoubleUnaryOperator step) {
        double value = start;
        double change;
        do {
            change = step.applyAsDouble(value);
            value += change;
        } while (Math.abs(change) > SMALL_STEP * Math.max(1, Math.abs(value)));
        return value;
    }
}
