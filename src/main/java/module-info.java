/**
 * math-utils: a Java library for mathematical computation.
 *
 * <p>It reads math written as text, evaluates functions, solves equations and inequalities, finds
 * derivatives and integrals of functions of one or several variables, finds roots and Taylor
 * polynomials, solves differential equations, and covers set theory, counting and primes, linear
 * algebra, and statistics.
 *
 * <p>Every package is exported except {@code io.github.mjephter2.mathutils.internal}, which holds
 * numeric helpers the library uses itself and is not part of the public API.
 */
module io.github.mjephter2.mathutils {
    requires java.logging;

    exports io.github.mjephter2.mathutils.calculus;
    exports io.github.mjephter2.mathutils.calculus.multivariate;
    exports io.github.mjephter2.mathutils.calculus.multivariate.combinations;
    exports io.github.mjephter2.mathutils.calculus.multivariate.functions;
    exports io.github.mjephter2.mathutils.calculus.univariate;
    exports io.github.mjephter2.mathutils.calculus.univariate.equations;
    exports io.github.mjephter2.mathutils.calculus.univariate.equations.log;
    exports io.github.mjephter2.mathutils.calculus.univariate.equations.polynomial;
    exports io.github.mjephter2.mathutils.calculus.univariate.functions;
    exports io.github.mjephter2.mathutils.calculus.univariate.functions.combinations;
    exports io.github.mjephter2.mathutils.calculus.univariate.functions.logarithmic;
    exports io.github.mjephter2.mathutils.calculus.univariate.functions.polynomials;
    exports io.github.mjephter2.mathutils.calculus.univariate.functions.radicals;
    exports io.github.mjephter2.mathutils.calculus.univariate.functions.specials;
    exports io.github.mjephter2.mathutils.calculus.univariate.functions.trigonometric;
    exports io.github.mjephter2.mathutils.calculus.univariate.inequalities;
    exports io.github.mjephter2.mathutils.calculus.univariate.roots;
    exports io.github.mjephter2.mathutils.core;
    exports io.github.mjephter2.mathutils.differential;
    exports io.github.mjephter2.mathutils.geometry;
    exports io.github.mjephter2.mathutils.geometry.shapes.curves;
    exports io.github.mjephter2.mathutils.geometry.shapes.polygons;
    exports io.github.mjephter2.mathutils.geometry.shapes.polygons.quadrilaterals;
    exports io.github.mjephter2.mathutils.linalg;
    exports io.github.mjephter2.mathutils.parser;
    exports io.github.mjephter2.mathutils.sets;
    exports io.github.mjephter2.mathutils.statistics;
    exports io.github.mjephter2.mathutils.steps;
}
