/**
 * Differential equations: equations for an unknown function that hold its derivatives, such as
 * y'' + 3y' + 2y = 0.
 *
 * <p>{@link io.github.mjephter2.mathutils.differential.DifferentialEquation} reads one from text and
 * solves it. Answers are exact: the solution of y'' - y' - y = 0 holds (1 + √5)/2, not 1.618.
 * {@link io.github.mjephter2.mathutils.differential.LaplaceTransform} finds Laplace transforms and
 * the functions that have them, and {@link io.github.mjephter2.mathutils.differential.DifferentialSystem}
 * solves several equations for as many functions.
 * Every type here is immutable.
 */
package io.github.mjephter2.mathutils.differential;
