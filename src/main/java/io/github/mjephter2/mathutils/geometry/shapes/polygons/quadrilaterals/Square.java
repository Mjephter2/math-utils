package io.github.mjephter2.mathutils.geometry.shapes.polygons.quadrilaterals;

/**
 * Class to represent a square.
 * A square is a rectangle with all sides equal.
 */
public final class Square extends Rectangle {

    /**
     * A square with the given side length.
     * @param sideLength the length of each side
     */
    public Square(final double sideLength) {
        super(sideLength, sideLength);
    }
}
