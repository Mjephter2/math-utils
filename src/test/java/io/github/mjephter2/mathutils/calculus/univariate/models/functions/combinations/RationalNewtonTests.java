package io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/** Tests for {@link RationalFunction#newton}, the refinement of a complex root. */
public class RationalNewtonTests {

    @Test
    void convergesToTheNearestRoot() {
        // x² + 1 from a start near i
        assertArrayEquals(new double[]{0, 1}, RationalFunction.newton(new double[]{1, 0, 1}, 0.1, 0.9), 1e-15);
    }

    @Test
    void startWhereTheSlopeIsZeroIsReturnedUnchanged() {
        // (x² + 1)² = x⁴ + 2x² + 1 and its derivative 4x³ + 4x are both 0 at i, so the step is 0/0
        assertArrayEquals(new double[]{0, 1}, RationalFunction.newton(new double[]{1, 0, 2, 0, 1}, 0, 1));
    }
}
