package io.github.mjephter2.mathutils.calculus.univariate.functions;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Logs when a {@link UnivariateFunction} falls back to a numeric approximation instead of an exact result,
 * so callers can tell which implementation produced a value.
 *
 * <p>Covers definite integrals and limits. Uses {@code java.util.logging} under the
 * logger name {@link #LOGGER_NAME}:</p>
 * <ul>
 *     <li>{@link Level#INFO} the first time each function class uses each fallback, so the
 *     message is visible with default logging settings without flooding the log when
 *     integrals are computed in a loop;</li>
 *     <li>{@link Level#FINE} on every call, for callers who want the full detail.</li>
 * </ul>
 */
final class NumericFallbackLog {

    /** Name of the logger used for numeric fallback messages. */
    static final String LOGGER_NAME = NumericFallbackLog.class.getName();

    private static final Logger LOGGER = Logger.getLogger(LOGGER_NAME);

    /** (operation, function class) pairs that have already had their one-time INFO message. */
    private static final Set<String> ANNOUNCED = ConcurrentHashMap.newKeySet();

    private NumericFallbackLog() {
    }

    /**
     * Records that {@code function} is computing a definite integral numerically.
     *
     * @param function   the function being integrated
     * @param lowerBound lower bound of integration
     * @param upperBound upper bound of integration
     */
    static void definiteIntegral(final UnivariateFunction function, final double lowerBound, final double upperBound) {
        final Class<?> type = function.getClass();
        if (ANNOUNCED.add("integral:" + type.getName())) {
            LOGGER.log(Level.INFO,
                    "{0} has no exact definite integral; using numeric integration "
                            + "(adaptive Simpson''s rule, absolute error about 1e-10). "
                            + "This message is shown once per function type.",
                    type.getSimpleName());
        }
        if (LOGGER.isLoggable(Level.FINE)) {
            LOGGER.log(Level.FINE, "Numeric definite integral of {0} over [{1}, {2}]",
                    new Object[] {function.getFuncName(), lowerBound, upperBound});
        }
    }

    /**
     * Records that {@code function} is computing a limit numerically.
     *
     * @param function the function
     * @param point    the point approached
     */
    static void limit(final UnivariateFunction function, final double point) {
        final Class<?> type = function.getClass();
        if (ANNOUNCED.add("limit:" + type.getName())) {
            LOGGER.log(Level.INFO,
                    "{0} has no exact limit; using a numeric limit "
                            + "(both sides approached with Richardson extrapolation, relative error about 1e-9). "
                            + "This message is shown once per function type.",
                    type.getSimpleName());
        }
        if (LOGGER.isLoggable(Level.FINE)) {
            LOGGER.log(Level.FINE, "Numeric limit of {0} at {1}",
                    new Object[] {function.getFuncName(), point});
        }
    }

    /** Forgets which classes were announced. For tests only. */
    static void reset() {
        ANNOUNCED.clear();
    }
}
