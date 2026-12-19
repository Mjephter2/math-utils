package io.github.mjephter2.mathutils.internal;

import io.github.mjephter2.mathutils.calculus.univariate.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.UnivariateFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.ComplexFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.CompositeFunction;
import io.github.mjephter2.mathutils.calculus.univariate.functions.combinations.RationalFunction;
import lombok.experimental.UtilityClass;

import java.util.LinkedList;
import java.util.List;

/**
 * Utility class for calculating derivatives of functions.
 */
@UtilityClass
public class DerivativeUtils {

    /**
     * The variable of f and g together. A ConstantFunction has no variable (null), so it takes
     * the other function's; two constants give null.
     * @throws IllegalArgumentException when both functions have a variable and they differ
     */
    private static String sharedVarName(final UnivariateFunction f, final UnivariateFunction g) {
        final String fVar = f.getVarName();
        final String gVar = g.getVarName();
        if (fVar != null && gVar != null && !fVar.equals(gVar)) {
            throw new IllegalArgumentException("Function variables must be the same");
        }
        return fVar != null ? fVar : gVar;
    }

    /**
     * Calculates the derivative of the product of two functions.
     * Either function may be a ConstantFunction, which has no variable.
     * @param f first function
     * @param g second function
     * @return the derivative of f * g
     */
    public static UnivariateFunction productRule(final UnivariateFunction f, final UnivariateFunction g) {
        final String varName = sharedVarName(f, g);

        final UnivariateFunction fPrime = f.derivative();
        final UnivariateFunction gPrime = g.derivative();

        return ComplexFunction.builder()
                .funcName("(" + f.getFuncName() + " * " + g.getFuncName() + ")'")
                .varName(varName)
                .functions(new LinkedList<>(){{
                    add(new CompositeFunction(fPrime.getFuncName() + " * " + g.getFuncName(), List.of(fPrime, g)));
                    add(new CompositeFunction(f.getFuncName() + " * " + gPrime.getFuncName(), List.of(f, gPrime)));
                }})
        .build();
    }

    /**
     * Calculates the derivative of the quotient of two functions: (f / g)' = (f'g - fg') / g².
     * Either function may be a ConstantFunction, which has no variable.
     * @param f numerator
     * @param g denominator
     * @return the derivative of f / g
     */
    public static UnivariateFunction quotientRule(final UnivariateFunction f, final UnivariateFunction g) {
        final String varName = sharedVarName(f, g);

        final UnivariateFunction fPrime = f.derivative();
        final UnivariateFunction gPrime = g.derivative();
        final ConstantFunction minusOne = ConstantFunction.builder().funcName("-1").value(-1).build();

        // f'g - fg': the second product carries a factor of -1, since ComplexFunction is a sum
        final UnivariateFunction numerator = ComplexFunction.builder()
                .funcName(fPrime.getFuncName() + " * " + g.getFuncName() + " - " + f.getFuncName() + " * " + gPrime.getFuncName())
                .varName(varName)
                .functions(new LinkedList<>(){{
                    add(new CompositeFunction(fPrime.getFuncName() + " * " + g.getFuncName(), List.of(fPrime, g)));
                    add(new CompositeFunction("-" + f.getFuncName() + " * " + gPrime.getFuncName(), List.of(minusOne, f, gPrime)));
                }})
        .build();
        final UnivariateFunction denominator = new CompositeFunction(g.getFuncName() + " ^ 2", List.of(g, g));
        final UnivariateFunction rationalFunc = RationalFunction.builder()
                .numerator(numerator)
                .denominator(denominator)
                .build();

        return ComplexFunction.builder()
                .funcName("(" + f.getFuncName() + " / " + g.getFuncName() + ")'")
                .varName(varName)
                .functions(new LinkedList<>(){{
                    add(new CompositeFunction("( " + numerator.getFuncName() + " / " + denominator.getFuncName() + " )'", List.of(rationalFunc)));
                }})
                .build();
    }
}
