package io.github.mjephter2.mathutils.differential;

import io.github.mjephter2.mathutils.steps.Step;

import java.util.List;

/** Solves one differential equation by one method, and shows the work. */
interface EquationSolver {

    /** {@return the general solution} */
    DifferentialSolution general();

    /** {@return the solution with the given starting values, as many as the order of the equation} */
    DifferentialSolution starting(InitialConditions conditions);

    /** {@return the steps to the general solution} */
    List<Step> steps();

    /** {@return the steps to the solution with the given starting values} */
    List<Step> steps(InitialConditions conditions);
}
