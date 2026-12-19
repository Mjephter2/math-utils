/**
 * Reading math written as text, such as {@code "x^2 + sin(x*y)"}.
 *
 * <p>{@link io.github.mjephter2.mathutils.parser.ExpressionParser} reads the text into a syntax
 * tree, an {@link io.github.mjephter2.mathutils.parser.Expression}, whose every node records the
 * part of the text it was read from. Text that is not a valid expression gives a
 * {@link io.github.mjephter2.mathutils.parser.ParseException} that says what is wrong and where.
 */
package io.github.mjephter2.mathutils.parser;
