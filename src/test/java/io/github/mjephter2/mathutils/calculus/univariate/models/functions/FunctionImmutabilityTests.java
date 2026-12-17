package io.github.mjephter2.mathutils.calculus.univariate.models.functions;

import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.ExponentialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations.RationalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.LogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic.NaturalLogFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials.PolynomialTerm;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.RadicalFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals.SquareRootFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.AbsoluteValueFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials.PieceWiseFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.ArcTangentFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric.TrigonometricFunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberutils.Range;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that functions never change once built: every instance field is final, and the lists
 * and maps a function holds are its own copies that cannot be changed.
 */
public class FunctionImmutabilityTests {

    private static final String PACKAGE = "io.github.mjephter2.mathutils.calculus.univariate.models.functions.";

    /** x */
    private static PolynomialFunction x() {
        return new PolynomialFunction(new ArrayList<>(List.of(new PolynomialTerm(1, "x", 1))), "p", "x");
    }

    /** x + 1 */
    private static PolynomialFunction xPlusOne() {
        return new PolynomialFunction(
                new ArrayList<>(List.of(new PolynomialTerm(1, "x", 1), new PolynomialTerm(1, "x", 0))), "q", "x");
    }

    @Nested
    class FinalFields {

        @ParameterizedTest
        @ValueSource(strings = {
                "ConstantFunction",
                "polynomials.PolynomialFunction",
                "radicals.RadicalFunction",
                "radicals.SquareRootFunction",
                "logarithmic.LogFunction",
                "logarithmic.NaturalLogFunction",
                "combinations.ExponentialFunction",
                "combinations.ComplexFunction",
                "combinations.RationalFunction",
                "combinations.CompositeFunction",
                "specials.AbsoluteValueFunction",
                "specials.PieceWiseFunction",
                "trigonometric.TrigonometricFunction",
                "trigonometric.ArcTangentFunction"
        })
        void everyInstanceFieldIsFinal(final String className) throws ClassNotFoundException {
            Class<?> type = Class.forName(PACKAGE + className);
            // Walk up to Object so fields inherited from a parent function (SquareRoot, NaturalLog) count too
            while (type != null && type != Object.class) {
                for (final Field field : type.getDeclaredFields()) {
                    if (field.isSynthetic() || Modifier.isStatic(field.getModifiers())) {
                        continue;
                    }
                    assertTrue(Modifier.isFinal(field.getModifiers()),
                            type.getSimpleName() + "." + field.getName() + " should be final");
                }
                type = type.getSuperclass();
            }
        }
    }

    @Nested
    class ComplexFunctionLists {

        @Test
        void changingTheGivenListLeavesTheSumAlone() {
            final List<CompositeFunction> terms = new ArrayList<>();
            terms.add(new CompositeFunction("t", List.of(x())));
            final ComplexFunction sum = ComplexFunction.builder().funcName("s").varName("x").functions(terms).build();

            terms.add(new CompositeFunction("u", List.of(xPlusOne())));
            terms.clear();

            assertEquals(1, sum.getFunctions().size());
            // s(2) = 2
            assertEquals(2.0, sum.evaluate(2.0), 1e-12);
        }

        @Test
        void theListOfTermsCannotBeChanged() {
            final ComplexFunction sum = ComplexFunction.builder().funcName("s").varName("x")
                    .functions(List.of(new CompositeFunction("t", List.of(x())))).build();
            final List<CompositeFunction> terms = sum.getFunctions();

            assertThrows(UnsupportedOperationException.class, () -> terms.add(new CompositeFunction("u", List.of(x()))));
            assertThrows(UnsupportedOperationException.class, () -> terms.remove(0));
            assertThrows(UnsupportedOperationException.class, terms::clear);
        }

        @Test
        void noTermsGivesAnEmptyListThatCannotBeChanged() {
            final ComplexFunction sum = ComplexFunction.builder().funcName("s").varName("x").build();

            assertTrue(sum.getFunctions().isEmpty());
            assertThrows(UnsupportedOperationException.class,
                    () -> sum.getFunctions().add(new CompositeFunction("t", List.of(x()))));
        }
    }

    @Nested
    class CompositeFunctionLists {

        @Test
        void changingTheGivenFactorListLeavesTheProductAlone() {
            final List<Function> factors = new ArrayList<>(List.of(x(), xPlusOne()));
            final CompositeFunction product = new CompositeFunction("f", factors);

            factors.clear();

            // f(2) = 2·3 = 6
            assertEquals(6.0, product.evaluate(2.0), 1e-12);
            assertEquals(2, product.getPolynomialFactors().size());
        }

        @Test
        void changingTheListsGivenToTheBuilderLeavesTheProductAlone() {
            final List<PolynomialFunction> polynomials = new ArrayList<>(List.of(x()));
            final List<ConstantFunction> constants = new ArrayList<>(List.of(new ConstantFunction("c", 3, false)));
            final List<Function> others = new ArrayList<>(List.of(AbsoluteValueFunction.builder().funcName("a").varName("x").innerFunction(x()).build()));
            final CompositeFunction product = CompositeFunction.builder()
                    .funcName("f").varName("x")
                    .polynomialFactors(polynomials)
                    .constantFunctions(constants)
                    .others(others)
                    .build();

            polynomials.add(xPlusOne());
            constants.clear();
            others.clear();

            // f(-2) = (-2)·3·|-2| = -12
            assertEquals(-12.0, product.evaluate(-2.0), 1e-12);
            assertEquals(1, product.getPolynomialFactors().size());
            assertEquals(1, product.getConstantFunctions().size());
            assertEquals(1, product.getOthers().size());
        }

        @Test
        void everyFactorListCannotBeChanged() {
            final CompositeFunction product = new CompositeFunction("f", List.of(
                    x(),
                    new ConstantFunction("c", 2, false),
                    new SquareRootFunction("r", "x", xPlusOne()),
                    ExponentialFunction.builder().funcName("e").varName("x").base(Math.E).exponent(x()).build(),
                    AbsoluteValueFunction.builder().funcName("a").varName("x").innerFunction(x()).build()));

            for (final List<?> list : List.of(
                    product.getPolynomialFactors(), product.getRadicalFactors(), product.getExponentialFunctions(),
                    product.getRationalFunctions(), product.getTrigonometricFunctions(), product.getOthers(),
                    product.getConstantFunctions())) {
                assertThrows(UnsupportedOperationException.class, list::clear);
            }
        }

        @Test
        void missingListsBecomeEmptyLists() {
            final CompositeFunction product = CompositeFunction.builder().funcName("f").varName("x")
                    .polynomialFactors(List.of(x())).build();

            assertTrue(product.getRadicalFactors().isEmpty());
            assertTrue(product.getExponentialFunctions().isEmpty());
            assertTrue(product.getRationalFunctions().isEmpty());
            assertTrue(product.getTrigonometricFunctions().isEmpty());
            assertTrue(product.getOthers().isEmpty());
            assertTrue(product.getConstantFunctions().isEmpty());
            assertEquals(3.0, product.evaluate(3.0), 1e-12);
        }

        @Test
        void operationsLeaveTheOriginalAlone() {
            final CompositeFunction product = new CompositeFunction("f", List.of(x(), xPlusOne()));

            product.derivative();
            product.simplify();
            product.deepCopy("g");

            // f(2) = 2·3 = 6
            assertEquals(6.0, product.evaluate(2.0), 1e-12);
            assertEquals(2, product.getPolynomialFactors().size());
        }
    }

    @Nested
    class PieceWiseFunctionMap {

        @Test
        void changingTheGivenMapLeavesThePiecewiseFunctionAlone() {
            final Map<Function, Range> pieces = new LinkedHashMap<>();
            pieces.put(x(), Range.lessThan(0));
            pieces.put(new ConstantFunction("c", 5, false), Range.atLeast(0));
            final PieceWiseFunction piecewise = new PieceWiseFunction("f", "x", pieces);

            pieces.clear();

            assertEquals(2, piecewise.getPieces().size());
            assertEquals(-3.0, piecewise.evaluate(-3.0), 1e-12);
            assertEquals(5.0, piecewise.evaluate(3.0), 1e-12);
        }

        @Test
        void theListOfPiecesCannotBeChanged() {
            final Map<Function, Range> pieces = new LinkedHashMap<>();
            pieces.put(x(), Range.lessThan(0));
            pieces.put(new ConstantFunction("c", 5, false), Range.atLeast(0));
            final List<PieceWiseFunction.Piece> held = new PieceWiseFunction("f", "x", pieces).getPieces();

            assertThrows(UnsupportedOperationException.class,
                    () -> held.add(new PieceWiseFunction.Piece(new ConstantFunction("c", 1, false), Range.all())));
            assertThrows(UnsupportedOperationException.class, held::clear);
        }

        @Test
        void changingTheGivenListOfPiecesLeavesThePiecewiseFunctionAlone() {
            final List<PieceWiseFunction.Piece> pieces = new ArrayList<>(List.of(
                    new PieceWiseFunction.Piece(x(), Range.lessThan(0)),
                    new PieceWiseFunction.Piece(x(), Range.atLeast(0))));
            final PieceWiseFunction piecewise = new PieceWiseFunction("f", "x", pieces);

            pieces.clear();

            assertEquals(2, piecewise.getPieces().size());
            assertEquals(3.0, piecewise.evaluate(3.0), 1e-12);
        }

        @Test
        void piecesKeepTheirOrder() {
            final Map<Function, Range> pieces = new LinkedHashMap<>();
            final PolynomialFunction first = x();
            final ConstantFunction second = new ConstantFunction("c", 5, false);
            pieces.put(first, Range.lessThan(0));
            pieces.put(second, Range.atLeast(0));

            final List<Function> order = new PieceWiseFunction("f", "x", pieces).getPieces().stream()
                    .map(PieceWiseFunction.Piece::function).toList();

            assertEquals(List.of(first, second), order);
        }
    }

    @Nested
    class OtherFunctions {

        @Test
        void rationalOperationsLeaveTheOriginalAlone() {
            // (x + 1) / x
            final RationalFunction rational = RationalFunction.builder().funcName("r").varName("x").numerator(xPlusOne()).denominator(x()).build();

            rational.derivative();
            rational.simplify();

            assertEquals(1.5, rational.evaluate(2.0), 1e-12);
        }

        @Test
        void logAndRadicalOperationsLeaveTheOriginalAlone() {
            final LogFunction log = new NaturalLogFunction("l", "x", xPlusOne());
            final RadicalFunction cubeRoot = RadicalFunction.builder().funcName("c").varName("x").rootIndex(3).body(xPlusOne()).build();
            final TrigonometricFunction sine = TrigonometricFunction.builder().funcName("s").varName("x")
                    .trigonometricFunctionType(TrigonometricFunctionType.SINE)
                    .innerFunction(x()).build();
            final ArcTangentFunction arctan = ArcTangentFunction.builder().funcName("t").varName("x").innerFunction(x()).build();

            log.derivative();
            cubeRoot.derivative();
            sine.derivative();
            arctan.derivative();

            assertEquals(Math.log(3.0), log.evaluate(2.0), 1e-12);
            assertEquals(2.0, cubeRoot.evaluate(7.0), 1e-12);
            assertEquals(Math.sin(2.0), sine.evaluate(2.0), 1e-12);
            assertEquals(Math.atan(2.0), arctan.evaluate(2.0), 1e-12);
        }
    }
}
