/**
 * math-utils: a Java library for mathematical computation.
 *
 * <p>It reads math written as text, evaluates functions, solves equations and inequalities, finds
 * derivatives and integrals of functions of one or several variables, finds roots and Taylor
 * polynomials, and covers set theory, counting and primes, and linear algebra.
 *
 * <p>Every package is exported except {@code io.github.mjephter2.mathutils.internal}, which holds
 * numeric helpers the library uses itself and is not part of the public API.
 */
module io.github.mjephter2.mathutils {
    requires java.logging;
    requires static lombok;

    exports io.github.mjephter2.mathutils.calculus;
    exports io.github.mjephter2.mathutils.calculus.multivariate;
    exports io.github.mjephter2.mathutils.calculus.multivariate.combinations;
    exports io.github.mjephter2.mathutils.calculus.multivariate.models.functions;
    exports io.github.mjephter2.mathutils.calculus.multivariate.models.functions.polynomials;
    exports io.github.mjephter2.mathutils.calculus.univariate.models.equations;
    exports io.github.mjephter2.mathutils.calculus.univariate.models.equations.log;
    exports io.github.mjephter2.mathutils.calculus.univariate.models.equations.polynomial;
    exports io.github.mjephter2.mathutils.calculus.univariate.models.functions;
    exports io.github.mjephter2.mathutils.calculus.univariate.models.functions.combinations;
    exports io.github.mjephter2.mathutils.calculus.univariate.models.functions.logarithmic;
    exports io.github.mjephter2.mathutils.calculus.univariate.models.functions.polynomials;
    exports io.github.mjephter2.mathutils.calculus.univariate.models.functions.radicals;
    exports io.github.mjephter2.mathutils.calculus.univariate.models.functions.specials;
    exports io.github.mjephter2.mathutils.calculus.univariate.models.functions.trigonometric;
    exports io.github.mjephter2.mathutils.calculus.univariate.models.inequalities;
    exports io.github.mjephter2.mathutils.calculus.univariate.roots;
    exports io.github.mjephter2.mathutils.core;
    exports io.github.mjephter2.mathutils.geometry.shapes.curves;
    exports io.github.mjephter2.mathutils.geometry.shapes.polygons;
    exports io.github.mjephter2.mathutils.geometry.shapes.polygons.quadrilaterals;
    exports io.github.mjephter2.mathutils.linalg;
    exports io.github.mjephter2.mathutils.parser;
    exports io.github.mjephter2.mathutils.sets;
}
