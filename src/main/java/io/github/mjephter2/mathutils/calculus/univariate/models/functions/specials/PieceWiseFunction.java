package io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials;

import lombok.Getter;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.ConstantFunction;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.Function;
import io.github.mjephter2.mathutils.calculus.univariate.models.functions.FunctionType;
import io.github.mjephter2.mathutils.calculus.univariate.models.numberUtils.Range;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Class implementing a Piece Wise function.
 */
@Getter
public class PieceWiseFunction implements Function {

    final private String funcName;
    final private String varName;
    final private Map<Function, Range> functionsToRangesMap;
    private final boolean isIndefiniteIntegral;

    @Override
    public String getFuncName() {
        return this.funcName;
    }

    @Override
    public String getVarName() {
        return this.varName;
    }

    public PieceWiseFunction(final String functionName, final String variableName, final Map<Function, Range> funcToRangeMap) {
        this.funcName = functionName;
        this.varName = variableName;
        this.functionsToRangesMap = funcToRangeMap;
        this.isIndefiniteIntegral = false;
        if (funcToRangeMap.isEmpty()) {
            throw new IllegalArgumentException("A piecewise function needs at least one piece");
        }
        if (!validateDomains()) {
            throw new IllegalArgumentException("Overlapping Domains found!");
        }
    }

    public static Function defaultFunction() {
        return new PieceWiseFunction(
                "DefaultPieceWiseFunction",
                "x",
                Map.of(
                        ConstantFunction.defaultFunc(), Range.lessThan(0),
                        ConstantFunction.builder().funcName("ConstantFunc_-1").value(-1).build(), Range.atLeast(0)
                )
        );
    }

    @Override
    public FunctionType getFuncType() {
        return FunctionType.PIECEWISE;
    }

    /**
     * Validates the pieces' ranges: no two ranges may overlap.
     * Every pair of ranges is compared, so this works for any number of pieces;
     * a single piece is always valid. Ranges that only touch at an endpoint
     * included by at most one of them, such as (-∞, 0) and [0, ∞), do not overlap.
     * @return true when no two ranges overlap
     */
    public boolean validateDomains() {
        final Range[] domains = this.functionsToRangesMap.values().toArray(new Range[0]);
        for (int i = 0; i < domains.length; i++) {
            for (int j = i + 1; j < domains.length; j++) {
                if (domains[i].intersection(domains[j]) != null) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public List<Range> getDomain() {
        // TODO: Implement getDomain for PieceWiseFunction
        throw new UnsupportedOperationException("Unimplemented method 'getDomain'");
    }

    @Override
    public List<Range> getRange() {
        // TODO: Implement getRange for PieceWiseFunction
        throw new UnsupportedOperationException("Unimplemented method 'getRange'");
    }

    @Override
    public double evaluate(Double... values) {
        final Optional<Function> funcToEval = functionsToRangesMap.keySet().stream().filter(
                function -> functionsToRangesMap.get(function).includes(values[0])
        ).findFirst();

        if (funcToEval.isPresent()) {
            return funcToEval.get().evaluate(values);
        }

        throw new IllegalArgumentException("This function is not defined for the provided value!");
    }

    @Override
    public Function simplify() {
        // TODO: Implement simplify for PieceWiseFunction
        throw new UnsupportedOperationException("Unimplemented method 'simplify'");
    }

    @Override
    public Function derivative() {
        Map<Function, Range> newFunctionsToRangesMap = this.functionsToRangesMap.entrySet().stream()
                .collect(Collectors.toMap(entry -> entry.getKey().derivative(), Map.Entry::getValue));
        return new PieceWiseFunction(this.funcName + "'", this.varName, newFunctionsToRangesMap);
    }

    @Override
    public Function integral() {
        // TODO: Implement integral for PieceWiseFunction
        throw new UnsupportedOperationException("integral() not yet implemented for PieceWiseFunction");
    }



    @Override
    public String printBody() {
        return this.functionsToRangesMap.entrySet().stream()
                .map(entry ->  entry.getKey().printBody() + "  for " + entry.getValue().toString())
                .collect(Collectors.joining(", "));
    }

    @Override
    public Function deepCopy(final String newFuncName) {
        return new PieceWiseFunction(
                newFuncName,
                this.varName,
                this.functionsToRangesMap.entrySet().stream()
                        .collect(Collectors.toMap(entry -> entry.getKey().deepCopy(entry.getKey().getFuncName()), Map.Entry::getValue)));
    }

    @Override
    public double getMaxValue() {
        return this.functionsToRangesMap.keySet().stream()
                .mapToDouble(Function::getMaxValue).max().orElse(Double.MAX_VALUE);
    }

    @Override
    public double getMaxValue(Range range) {
        double maxValue = Double.MIN_VALUE;
        for ( double i = range.getLowerBound(); i <= range.getUpperBound(); i++ ) {
            double value = this.evaluate(i);
            if (value > maxValue) {
                maxValue = value;
            }
        }
        return maxValue;
    }

    @Override
    public double getMinValue() {
        return this.functionsToRangesMap.keySet().stream()
                .mapToDouble(Function::getMinValue).min().orElse(Double.MIN_VALUE);
    }

    @Override
    public double getMinValue(Range range) {
        double minValue = Double.MAX_VALUE;
        for ( double i = range.getLowerBound(); i <= range.getUpperBound(); i++ ) {
            double value = this.evaluate(i);
            if (value < minValue) {
                minValue = value;
            }
        }
        return minValue;
    }
}
