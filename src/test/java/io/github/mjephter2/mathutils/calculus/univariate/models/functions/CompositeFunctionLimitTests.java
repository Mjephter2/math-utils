package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Isolated;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link CompositeFunction#limit(double)}: the product of the factors' limits
 * when all are finite, otherwise the numeric limit of the whole product.
 */
@Isolated
public class CompositeFunctionLimitTests {

    /** Largest difference allowed between expected and actual values in assertEquals. */
    private static final double ALLOWED_ERROR = 1e-8;

    // ---------- builders ----------

    private static PolynomialFunction polynomial(final double... coefficientsHighToLow) {
        final List<PolynomialTerm> terms = new LinkedList<>();
        final int degree = coefficientsHighToLow.length - 1;
        for (int i = 0; i < coefficientsHighToLow.length; i++) {
            terms.add(new PolynomialTerm(coefficientsHighToLow[i], "x", degree - i));
        }
        return new PolynomialFunction(terms, "p", "x");
    }

    private static PolynomialFunction x() {
        return polynomial(1, 0);
    }

    private static ConstantFunction constant(final double value) {
        return ConstantFunction.builder().funcName("c").value(value).build();
    }

    private static TrigonometricFunction trig(final TrigonometricFunctionType type, final Function inner) {
        return TrigonometricFunction.builder()
                .funcName("t")
                .varName("x")
                .trigonometricFunctionType(type)
                .innerFunction(inner)
                .build();
    }

    private static RationalFunction rational(final Function numerator, final Function denominator) {
        return RationalFunction.builder()
                .funcName("q")
                .varName("x")
                .numerator(numerator)
                .denominator(denominator)
                .build();
    }

    private static CompositeFunction product(final Function... factors) {
        return new CompositeFunction("f", List.of(factors));
    }

    /** -1 for x < 0, 1 for x ≥ 0: a jump at 0. */
    private static PieceWiseFunction sign() {
        final Map<Function, Range> pieces = new LinkedHashMap<>();
        pieces.put(polynomial(-1), Range.lessThan(0.0));
        pieces.put(polynomial(1), Range.atLeast(0.0));
        return new PieceWiseFunction("s", "x", pieces);
    }

    // ---------- product of factor limits ----------

    @Nested
    class AllFactorsFinite {

        @Test
        void polynomials() {
            // x · (x + 1) at 2 → 6
            assertEquals(6.0, product(x(), polynomial(1, 1)).limit(2), 0.0);
        }

        @Test
        void constantFactorIsIncluded() {
            // 3 · x² at 2 → 12 (the constant used to be ignored)
            assertEquals(12.0, product(constant(3), polynomial(1, 0, 0)).limit(2), ALLOWED_ERROR);
        }

        @Test
        void trigonometricFactorIsIncluded() {
            // x · sin(x) at π/2 → π/2
            assertEquals(Math.PI / 2, product(x(), trig(TrigonometricFunctionType.SINE, x())).limit(Math.PI / 2), ALLOWED_ERROR);
            // x · cos(x) at 0 → 0 (used to give 0 only because cos was ignored and x → 0)
            assertEquals(0.0, product(x(), trig(TrigonometricFunctionType.COSINE, x())).limit(0), ALLOWED_ERROR);
            // x · cos(x) at π → -π (used to give π)
            assertEquals(-Math.PI, product(x(), trig(TrigonometricFunctionType.COSINE, x())).limit(Math.PI), ALLOWED_ERROR);
        }

        @Test
        void exponentialFactorIsIncluded() {
            final ExponentialFunction exp = ExponentialFunction.builder()
                    .funcName("e").varName("x").base(Math.E).exponent(x()).build();
            // x · e^x at 1 → e
            assertEquals(Math.E, product(x(), exp).limit(1), ALLOWED_ERROR);
        }

        @Test
        void otherFactorsAreIncluded() {
            final NaturalLogFunction ln = new NaturalLogFunction("l", "x", x());
            final AbsoluteValueFunction abs = AbsoluteValueFunction.builder()
                    .funcName("a").varName("x").innerFunction(polynomial(1, -3)).build();
            // ln(x) · |x - 3| at e → 3 - e
            assertEquals(3 - Math.E, product(ln, abs).limit(Math.E), ALLOWED_ERROR);
        }

        @Test
        void squareRootFactor() {
            // √x · x at 4 → 8
            assertEquals(8.0, product(new SquareRootFunction("r", "x", x()), x()).limit(4), ALLOWED_ERROR);
        }

        @Test
        void noFactorsIsTheEmptyProduct() {
            assertEquals(1.0, CompositeFunction.builder().funcName("f").varName("x").build().limit(3), 0.0);
        }
    }

    // ---------- fallback to the numeric limit of the whole product ----------

    @Nested
    class Fallback {

        @Test
        void zeroTimesInfinity() {
            // x · 1/x at 0: factor limits are 0 and "does not exist", product → 1
            assertEquals(1.0, product(x(), rational(polynomial(1), x())).limit(0), ALLOWED_ERROR);
        }

        @Test
        void zeroTimesPositiveInfinity() {
            // x² · 1/x² at 0: factor limits are 0 and +∞, product → 1
            assertEquals(1.0, product(polynomial(1, 0, 0), rational(polynomial(1), polynomial(1, 0, 0))).limit(0), ALLOWED_ERROR);
        }

        @Test
        void xTimesOneOverXSquaredHasNoLimit() {
            // x · 1/x² = 1/x at 0: -∞ on the left, +∞ on the right
            assertThrows(ArithmeticException.class,
                    () -> product(x(), rational(polynomial(1), polynomial(1, 0, 0))).limit(0));
        }

        @Test
        void infiniteFactorWithNonZeroFactorIsInfinite() {
            // 2 · 1/x² at 0 → +∞
            assertEquals(Double.POSITIVE_INFINITY,
                    product(polynomial(2), rational(polynomial(1), polynomial(1, 0, 0))).limit(0));
        }

        @Test
        void jumpFactorTimesZero() {
            // x · sign(x) = |x| at 0 → 0, although sign has no limit at 0
            assertEquals(0.0, product(x(), sign()).limit(0), ALLOWED_ERROR);
        }

        @Test
        void jumpFactorWithoutZeroHasNoLimit() {
            // (x + 1) · sign(x) at 0: -1 on the left, 1 on the right
            assertThrows(ArithmeticException.class, () -> product(polynomial(1, 1), sign()).limit(0));
        }

        @Test
        void sinXTimesOneOverX() {
            // sin(x) · 1/x at 0 → 1
            assertEquals(1.0,
                    product(trig(TrigonometricFunctionType.SINE, x()), rational(polynomial(1), x())).limit(0),
                    ALLOWED_ERROR);
        }

        @Test
        void domainBoundaryFollowsTheFactorsOwnLimit() {
            // √x · x at 0: RadicalFunction.limit takes the limit within its domain (x ≥ 0),
            // giving 0, so the exact product of limits is used.
            assertEquals(0.0, product(new SquareRootFunction("r", "x", polynomial(1, 0)), polynomial(1, 0)).limit(0), 0.0);
        }

        @Test
        void undefinedFactorOutsideItsDomainGivesNaNFromItsOwnLimit() {
            // √x · x at -1: RadicalFunction.limit returns NaN outside its domain, so the product
            // of limits is not finite and the numeric fallback reports that the limit does not exist.
            assertThrows(ArithmeticException.class,
                    () -> product(new SquareRootFunction("r", "x", polynomial(1, 0)), polynomial(1, 0)).limit(-1));
        }
    }

    // ---------- logging ----------

    @Nested
    class Logging {

        private final Logger logger = Logger.getLogger(NumericFallbackLog.LOGGER_NAME);
        private final List<LogRecord> records = Collections.synchronizedList(new ArrayList<>());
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
        private Level previousLevel;

        @BeforeEach
        void attach() {
            NumericFallbackLog.reset();
            previousLevel = logger.getLevel();
            logger.setLevel(Level.FINE);
            logger.addHandler(capture);
        }

        @AfterEach
        void detach() {
            logger.removeHandler(capture);
            logger.setLevel(previousLevel);
            NumericFallbackLog.reset();
        }

        private boolean loggedFor(final String className) {
            synchronized (records) {
                return records.stream().anyMatch(r -> r.getLevel().equals(Level.INFO)
                        && r.getParameters() != null
                        && r.getParameters().length > 0
                        && className.equals(r.getParameters()[0]));
            }
        }

        @Test
        void exactProductDoesNotLogForComposite() {
            product(x(), polynomial(1, 1)).limit(2);
            assertTrue(records.isEmpty(), "got " + records.size() + " records");
        }

        @Test
        void fallbackLogsForComposite() {
            product(x(), rational(polynomial(1), x())).limit(0);
            assertTrue(loggedFor("CompositeFunction"));
        }
    }
}
