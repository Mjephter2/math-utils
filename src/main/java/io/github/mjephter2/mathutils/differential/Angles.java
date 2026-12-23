package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.core.ExactNumber;
import io.github.mjephter2.mathutils.differential.FormulaSum.Atom;
import io.github.mjephter2.mathutils.differential.FormulaSum.Call;
import io.github.mjephter2.mathutils.differential.FormulaSum.Product;
import io.github.mjephter2.mathutils.parser.MathFunction;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Writes sin(2x) and cos(3x) with sin(x) and cos(x), for formulas that hold both. */
final class Angles {

    /** The largest multiple of an angle that is written out. */
    private static final int MAX_MULTIPLE = 10;

    private Angles() {
    }

    /**
     * {@return the formula with every sine and cosine outside of other functions written with one angle, or empty
     * when they are all of one angle already or not all of multiples of one}
     */
    static Optional<FormulaSum> ofOneAngle(final FormulaSum formula) {
        final List<FormulaSum> angles = formula.terms().keySet().stream().flatMap(product -> product.powers().keySet()
                .stream()).filter(Angles::isWave).map(atom -> ((Call) atom).argument()).distinct().toList();
        return angles.size() < 2 ? Optional.empty() : angles.stream().filter(unit -> angles.stream()
                .allMatch(angle -> multiple(angle, unit) > 0)).findFirst().map(unit -> written(formula, unit));
    }

    private static boolean isWave(final Atom atom) {
        return atom instanceof Call call && (call.function() == MathFunction.SIN || call.function() == MathFunction.COS);
    }

    /** {@return the whole number n with angle = n·unit, or 0 when there is none that is small enough} */
    private static int multiple(final FormulaSum angle, final FormulaSum unit) {
        return Factors.ratio(angle, unit).filter(ratio -> ratio.isInteger()
                && ratio.doubleValue() <= MAX_MULTIPLE).map(ratio -> (int) ratio.doubleValue()).orElse(0);
    }

    private static FormulaSum written(final FormulaSum formula, final FormulaSum unit) {
        FormulaSum sum = FormulaSum.ZERO;
        for (final Map.Entry<Product, ExactNumber> term : formula.terms().entrySet()) {
            FormulaSum product = FormulaSum.term(new Product(Map.of(), term.getKey().exponent()), term.getValue());
            for (final Map.Entry<Atom, ExactNumber> factor : term.getKey().powers().entrySet()) {
                product = product.times((isWave(factor.getKey()) ? written((Call) factor.getKey(), unit)
                        : FormulaSum.atom(factor.getKey())).power(factor.getValue()));
            }
            sum = sum.plus(product);
        }
        return sum;
    }

    private static FormulaSum written(final Call wave, final FormulaSum unit) {
        final FormulaSum sine = unit.call(MathFunction.SIN);
        final FormulaSum cosine = unit.call(MathFunction.COS);
        FormulaSum sineOfMultiple = sine;
        FormulaSum cosineOfMultiple = cosine;
        for (int i = multiple(wave.argument(), unit); i > 1; i--) {
            final FormulaSum next = sineOfMultiple.times(cosine).plus(cosineOfMultiple.times(sine));
            cosineOfMultiple = cosineOfMultiple.times(cosine).minus(sineOfMultiple.times(sine));
            sineOfMultiple = next;
        }
        return wave.function() == MathFunction.SIN ? sineOfMultiple : cosineOfMultiple;
    }
}
