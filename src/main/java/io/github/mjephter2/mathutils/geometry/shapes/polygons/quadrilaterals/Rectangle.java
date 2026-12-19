package io.github.mjephter2.mathutils.geometry.shapes.polygons.quadrilaterals;

import io.github.mjephter2.mathutils.geometry.shapes.polygons.Polygon;

/**
 * Class to represent a rectangle.
 */
public class Rectangle implements Polygon {

    /**
     * The length of the rectangle.
     */
    private final double length;

    /**
     * The width of the rectangle.
     */
    private final double width;

    /**
     * A rectangle with the given length and width.
     * @param length the length
     * @param width the width
     */
    public Rectangle(final double length, final double width) {
        this.length = length;
        this.width = width;
    }

    @Override
    public double area() {
        return this.length * this.width;
    }

    @Override
    public double perimeter() {
        return 2 * (this.length + this.width);
    }

    @Override
    public double[] sides() {
        return new double[] {this.length, this.width, this.length, this.width};
    }

    @Override
    public double[] angles() {
        return new double[] {90, 90, 90, 90};
    }
}
