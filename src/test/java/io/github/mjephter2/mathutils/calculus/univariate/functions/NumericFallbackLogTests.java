package io.github.mjephter2.mathutils.calculus.univariate.functions;

import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric.TrigonometricFunctionType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests that the numeric fallback for definite integrals is logged so callers know
 * which implementation produced a value.
 */
@Isolated
public class NumericFallbackLogTests {

    private final Logger logger = Logger.getLogger(NumericFallbackLog.LOGGER_NAME);
    private final List<LogRecord> records = Collections.synchronizedList(new ArrayList<>());
    private Level previousLevel;

    private final Handler capture = new Handler() {
        @Override
        public void publish(final LogRecord record) {
            records.add(record);
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    };

    @BeforeEach
    void attachHandler() {
        NumericFallbackLog.reset();
        previousLevel = logger.getLevel();
        logger.setLevel(Level.FINE);
        capture.setLevel(Level.ALL);
        logger.addHandler(capture);
    }

    @AfterEach
    void detachHandler() {
        logger.removeHandler(capture);
        logger.setLevel(previousLevel);
        NumericFallbackLog.reset();
    }

    private static PolynomialFunction x() {
        return new PolynomialFunction(new LinkedList<>(List.of(new PolynomialTerm(1, "x", 1))), "p", "x");
    }

    private static TrigonometricFunction sine(final String name) {
        return TrigonometricFunction.builder()
                .funcName(name)
                .varName("x")
                .trigonometricFunctionType(TrigonometricFunctionType.SINE)
                .innerFunction(x())
                .build();
    }

    private static ExponentialFunction exponential() {
        return ExponentialFunction.builder()
                .funcName("g")
                .varName("x")
                .base(Math.E)
                .exponent(x())
                .build();
    }

    private List<LogRecord> at(final Level level) {
        synchronized (records) {
            return records.stream().filter(r -> r.getLevel().equals(level)).collect(Collectors.toList());
        }
    }

    private static String text(final LogRecord record) {
        return record.getMessage();
    }

    @Test
    void firstUseLogsInfoNamingTheFunctionClassAndMethod() {
        sine("f").integral(0, 1);

        final List<LogRecord> info = at(Level.INFO);
        assertEquals(1, info.size());
        final String message = text(info.get(0));
        assertTrue(message.contains("TrigonometricFunction"), message);
        assertTrue(message.contains("numeric integration"), message);
        assertTrue(message.contains("Simpson's rule"), message);
    }

    @Test
    void infoIsLoggedOnlyOncePerFunctionClass() {
        sine("f").integral(0, 1);
        sine("f").integral(1, 2);
        sine("h").integral(-1, 0);

        assertEquals(1, at(Level.INFO).size());
    }

    @Test
    void eachFunctionClassGetsItsOwnInfoMessage() {
        sine("f").integral(0, 1);
        exponential().integral(0, 1);
        sine("f").integral(0, 1);

        final List<LogRecord> info = at(Level.INFO);
        assertEquals(2, info.size());
        assertTrue(text(info.get(0)).contains("TrigonometricFunction"));
        assertTrue(text(info.get(1)).contains("ExponentialFunction"));
    }

    @Test
    void everyCallLogsFineWithFunctionNameAndBounds() {
        sine("f").integral(0, 1);
        sine("f").integral(-2.5, 3);

        final List<LogRecord> fine = at(Level.FINE);
        assertEquals(2, fine.size());
        assertTrue(text(fine.get(0)).contains("f"));
        assertTrue(text(fine.get(1)).contains("-2.5"), text(fine.get(1)));
        assertTrue(text(fine.get(1)).contains("3"), text(fine.get(1)));
    }

    @Test
    void messagesAreCompleteTextWithoutPlaceholders() {
        sine("f").integral(-2.5, 3);
        sine("f").limit(1.0);

        assertEquals("TrigonometricFunction has no exact definite integral; using numeric integration "
                + "(adaptive Simpson's rule, absolute error about 1e-10). "
                + "This message is shown once per function type.", text(at(Level.INFO).get(0)));
        assertEquals("Numeric definite integral of f over [-2.5, 3.0]", text(at(Level.FINE).get(0)));
        assertEquals("Numeric limit of f at 1.0", text(at(Level.FINE).get(1)));
        for (final LogRecord record : records) {
            assertNull(record.getParameters(), record.getMessage());
        }
    }

    @Test
    void fineIsSkippedWhenLoggerLevelIsInfo() {
        logger.setLevel(Level.INFO);
        sine("f").integral(0, 1);
        sine("f").integral(0, 1);

        assertEquals(1, at(Level.INFO).size());
        assertEquals(0, at(Level.FINE).size());
    }

    @Test
    void exactOverridesDoNotLog() {
        x().integral(0, 1);
        ConstantFunction.builder().funcName("c").value(2).build().integral(0, 1);

        assertTrue(records.isEmpty(), "exact integrals should not log, got " + records.size() + " records");
    }

    @Test
    void stillLogsWhenTheIntegralFails() {
        // Logged before the numeric step runs, so callers can see which path failed.
        assertThrows(IllegalArgumentException.class, () -> sine("f").integral(0, Double.POSITIVE_INFINITY));
        assertEquals(1, at(Level.INFO).size());
    }

    @Test
    void loggingDoesNotChangeTheResult() {
        assertEquals(2.0, sine("f").integral(0, Math.PI), 1e-8);
    }

    @Test
    void resetMakesTheInfoMessageAppearAgain() {
        sine("f").integral(0, 1);
        NumericFallbackLog.reset();
        sine("f").integral(0, 1);

        assertEquals(2, at(Level.INFO).size());
    }

    // ---------- limits ----------

    @Test
    void limitFallbackLogsInfoOnceAndFineEveryCall() {
        sine("f").limit(0.5);
        sine("f").limit(1.0);

        final List<LogRecord> info = at(Level.INFO);
        assertEquals(1, info.size());
        final String message = text(info.get(0));
        assertTrue(message.contains("TrigonometricFunction"), message);
        assertTrue(message.contains("numeric limit"), message);

        final List<LogRecord> fine = at(Level.FINE);
        assertEquals(2, fine.size());
        assertTrue(text(fine.get(1)).contains("Numeric limit of f at 1"), text(fine.get(1)));
    }

    @Test
    void limitAndIntegralAreAnnouncedSeparately() {
        sine("f").integral(0, 1);
        sine("f").limit(0.5);
        sine("f").integral(0, 1);
        sine("f").limit(0.5);

        final List<LogRecord> info = at(Level.INFO);
        assertEquals(2, info.size());
        assertTrue(text(info.get(0)).contains("definite integral"));
        assertTrue(text(info.get(1)).contains("limit"));
    }

    @Test
    void exactLimitsDoNotLog() {
        x().limit(2);
        ConstantFunction.builder().funcName("c").value(2).build().limit(1);

        assertTrue(records.isEmpty(), "exact limits should not log, got " + records.size() + " records");
    }

    @Test
    void limitStillLogsWhenItFails() {
        assertThrows(IllegalArgumentException.class, () -> sine("f").limit(Double.NaN));
        assertEquals(1, at(Level.INFO).size());
    }
}
