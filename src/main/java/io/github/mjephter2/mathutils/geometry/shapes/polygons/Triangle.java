package io.github.mjephter2.mathutils.geometry.shapes.polygons;

import java.util.Arrays;

/**
 * Class to represent a triangle.
 */
public final class Triangle implements Polygon {

    private final double[] sides;
    private final double[] angles;

    /**
     * The triangle with the given side lengths. The array is copied.
     * @param sides the three side lengths
     * @throws IllegalArgumentException when a side is not positive or there are not exactly three
     */
    public Triangle(final double[] sides) {
        if (Arrays.stream(sides).anyMatch(side -> side <= 0)) {
            throw new IllegalArgumentException("Triangle sides must be positive.");
        }
        if (sides.length != 3) {
            throw new IllegalArgumentException("Triangle must have 3 sides.");
        }
        this.sides = sides.clone();
        this.angles = Triangle.calculateAngles(this.sides);
    }

    @Override
    public double area() {
        // use Heron's formula
        // reference: https://en.wikipedia.org/wiki/Heron%27s_formula
        final double s = this.perimeter() / 2;
        return Math.sqrt(s * (s - this.sides[0]) * (s - this.sides[1]) * (s - this.sides[2]));
    }

    /**
     * {@return the perimeter of the triangle}
     */
    @Override
    public double perimeter() {
        return Arrays.stream(this.sides).sum();
    }

    /**
     * {@return a copy of the sides of the triangle}
     */
    @Override
    public double[] sides() {
        return this.sides.clone();
    }

    private static double[] calculateAngles(final double[] sides) {
        // use the law of cosines
        // reference: https://en.wikipedia.org/wiki/Law_of_cosines
        double[] angles = new double[3];
        for (int i = 0; i < sides.length; i++) {
            final double cosine = (Math.pow(sides[(i + 1) % 3], 2) + Math.pow(sides[(i + 2) % 3], 2) - Math.pow(sides[i], 2)) / (2 * sides[(i + 1) % 3] * sides[(i + 2) % 3]);
            angles[i] = Math.toDegrees(Math.acos(cosine));
        }
        return angles;
    }

    /**
     * {@return a copy of the angles of the triangle, in degrees}
     */
    @Override
    public double[] angles() {
        return this.angles.clone();
    }
}
