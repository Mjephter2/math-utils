package io.github.mjephter2.mathutils.calculus.univariate.models.linearAlgebra;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class MatrixTests {

    private static Matrix twoByThree() {
        return new Matrix("A", new double[][]{{1, 2, 3}, {4, 5, 6}});
    }

    @Test
    public void constructor_keepsNameBodyAndDimension() {
        final double[][] body = {{1, 2, 3}, {4, 5, 6}};
        final Matrix matrix = new Matrix("A", body);

        assertEquals("A", matrix.getName());
        assertSame(body, matrix.getBody());
        assertEquals(2, matrix.getDimension().getNumRows());
        assertEquals(3, matrix.getDimension().getNumCols());
    }

    @Test
    public void constructor_emptyBody_throws() {
        assertThrows(ArrayIndexOutOfBoundsException.class, () -> new Matrix("E", new double[0][0]));
    }

    @Test
    public void isSquare() {
        assertTrue(new Matrix("S", new double[][]{{1, 2}, {3, 4}}).isSquare());
        assertTrue(new Matrix("S", new double[][]{{7}}).isSquare());
        assertFalse(twoByThree().isSquare());
    }

    @Test
    public void isColumnVector() {
        assertTrue(new Matrix("C", new double[][]{{1}, {2}, {3}}).isColumnVector());
        assertFalse(twoByThree().isColumnVector());
        assertFalse(new Matrix("R", new double[][]{{1, 2, 3}}).isColumnVector());
    }

    @Test
    public void isRowVector() {
        assertTrue(new Matrix("R", new double[][]{{1, 2, 3}}).isRowVector());
        assertFalse(twoByThree().isRowVector());
        assertFalse(new Matrix("C", new double[][]{{1}, {2}, {3}}).isRowVector());
    }

    @Test
    public void oneByOne_isSquareRowAndColumnVector() {
        final Matrix single = new Matrix("x", new double[][]{{5}});

        assertTrue(single.isSquare());
        assertTrue(single.isRowVector());
        assertTrue(single.isColumnVector());
    }

    @Test
    public void negate() {
        final Matrix negated = new Matrix("A", new double[][]{{1, -2}, {0, 4}}).negate();

        assertEquals("-A", negated.getName());
        assertArrayEquals(new double[]{-1, 2}, negated.getBody()[0]);
        assertArrayEquals(new double[]{-0.0, -4}, negated.getBody()[1]);
    }

    @Test
    public void negate_leavesOriginalUnchanged() {
        final Matrix original = twoByThree();
        original.negate();

        assertArrayEquals(new double[]{1, 2, 3}, original.getBody()[0]);
    }

    @Test
    public void add() {
        final Matrix a = twoByThree();
        final Matrix b = new Matrix("B", new double[][]{{10, 20, 30}, {-4, -5, -6}});
        final Matrix sum = a.add(b);

        assertEquals("A + B", sum.getName());
        assertEquals(2, sum.getDimension().getNumRows());
        assertEquals(3, sum.getDimension().getNumCols());
        assertArrayEquals(new double[]{11, 22, 33}, sum.getBody()[0]);
        assertArrayEquals(new double[]{0, 0, 0}, sum.getBody()[1]);
    }

    @Test
    public void add_differentRowCount_throws() {
        final Matrix other = new Matrix("B", new double[][]{{1, 2, 3}});

        final IllegalArgumentException e =
                assertThrows(IllegalArgumentException.class, () -> twoByThree().add(other));
        assertEquals("Matrices must have the same dimensions.", e.getMessage());
    }

    @Test
    public void add_differentColumnCount_throws() {
        final Matrix other = new Matrix("B", new double[][]{{1, 2}, {3, 4}});

        assertThrows(IllegalArgumentException.class, () -> twoByThree().add(other));
    }

    @Test
    public void subtract() {
        final Matrix a = twoByThree();
        final Matrix b = new Matrix("B", new double[][]{{1, 1, 1}, {2, 2, 2}});
        final Matrix difference = a.subtract(b);

        assertEquals("A + -B", difference.getName());
        assertArrayEquals(new double[]{0, 1, 2}, difference.getBody()[0]);
        assertArrayEquals(new double[]{2, 3, 4}, difference.getBody()[1]);
    }

    @Test
    public void subtract_differentDimensions_throws() {
        final Matrix other = new Matrix("B", new double[][]{{1}});

        assertThrows(IllegalArgumentException.class, () -> twoByThree().subtract(other));
    }

    @Test
    public void multiplyByScalar() {
        final Matrix product = twoByThree().multiply(2);

        assertEquals("2.0A", product.getName());
        assertArrayEquals(new double[]{2, 4, 6}, product.getBody()[0]);
        assertArrayEquals(new double[]{8, 10, 12}, product.getBody()[1]);
    }

    @Test
    public void multiplyByZero() {
        final Matrix product = twoByThree().multiply(0);

        assertArrayEquals(new double[]{0, 0, 0}, product.getBody()[0]);
        assertArrayEquals(new double[]{0, 0, 0}, product.getBody()[1]);
    }

    @Test
    public void transpose() {
        final Matrix transposed = twoByThree().transpose();

        assertEquals("A^T", transposed.getName());
        assertEquals(3, transposed.getDimension().getNumRows());
        assertEquals(2, transposed.getDimension().getNumCols());
        assertArrayEquals(new double[]{1, 4}, transposed.getBody()[0]);
        assertArrayEquals(new double[]{2, 5}, transposed.getBody()[1]);
        assertArrayEquals(new double[]{3, 6}, transposed.getBody()[2]);
    }

    @Test
    public void transpose_twice_givesOriginalValues() {
        final Matrix a = twoByThree();

        assertTrue(a.transpose().transpose().equals(a));
    }

    @Test
    public void transpose_rowVectorBecomesColumnVector() {
        final Matrix column = new Matrix("r", new double[][]{{1, 2, 3}}).transpose();

        assertTrue(column.isColumnVector());
        assertFalse(column.isRowVector());
    }

    @Test
    public void equals_sameValues_ignoresName() {
        final Matrix a = twoByThree();
        final Matrix b = new Matrix("B", new double[][]{{1, 2, 3}, {4, 5, 6}});

        assertTrue(a.equals(b));
        assertTrue(b.equals(a));
        assertTrue(a.equals(a));
    }

    @Test
    public void equals_differentRowCount_isFalse() {
        assertFalse(twoByThree().equals(new Matrix("B", new double[][]{{1, 2, 3}})));
    }

    @Test
    public void equals_differentColumnCount_isFalse() {
        assertFalse(twoByThree().equals(new Matrix("B", new double[][]{{1, 2}, {4, 5}})));
    }

    @Test
    public void equals_differentValue_isFalse() {
        assertFalse(twoByThree().equals(new Matrix("B", new double[][]{{1, 2, 3}, {4, 5, 7}})));
        assertFalse(twoByThree().equals(new Matrix("B", new double[][]{{0, 2, 3}, {4, 5, 6}})));
    }

    @Test
    public void toString_listsEachRow() {
        assertEquals("A =\n\t[1.0, 2.0, 3.0]\n\t[4.0, 5.0, 6.0]\n", twoByThree().toString());
    }

    @Test
    public void toString_singleEntry() {
        assertEquals("x =\n\t[5.0]\n", new Matrix("x", new double[][]{{5}}).toString());
    }
}
