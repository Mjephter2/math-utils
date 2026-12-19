package io.github.mjephter2.mathutils.parser;

import io.github.mjephter2.mathutils.core.Variable;
import io.github.mjephter2.mathutils.parser.Expression.BinaryOperation;
import io.github.mjephter2.mathutils.parser.Expression.NumberLiteral;
import io.github.mjephter2.mathutils.parser.Expression.VariableReference;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RelationTests {

    private static final Expression X = new VariableReference(new Variable("x"), 0, 1);

    private static ParseException error(final String text) {
        return assertThrows(ParseException.class, () -> ExpressionParser.parseRelation(text));
    }

    @Nested
    class Parsing {

        @ParameterizedTest
        @EnumSource(RelationOperator.class)
        void eachSign(final RelationOperator operator) {
            final String text = "x " + operator.symbol() + " 2";
            final int right = text.length() - 1;
            assertEquals(new Relation(X, operator, 2, new NumberLiteral(2, right, right + 1)),
                    ExpressionParser.parseRelation(text));
        }

        @Test
        void signsWithoutSpaces() {
            assertEquals(RelationOperator.LESS_THAN_OR_EQUAL_TO, ExpressionParser.parseRelation("x<=2").operator());
            assertEquals(RelationOperator.GREATER_THAN, ExpressionParser.parseRelation("x>-2").operator());
            assertEquals(RelationOperator.EQUAL_TO, ExpressionParser.parseRelation("2x=4").operator());
        }

        @Test
        void sidesAreWholeExpressions() {
            final String text = "x^2 - 4 = 2(x + 1)";
            final Relation relation = ExpressionParser.parseRelation(text);
            assertEquals("x^2 - 4", text.substring(relation.left().start(), relation.left().end()));
            assertEquals("2(x + 1)", text.substring(relation.right().start(), relation.right().end()));
            assertEquals(8, relation.operatorIndex());
            assertInstanceOf(BinaryOperation.class, relation.right());
        }

        @Test
        void missingSignThrows() {
            final ParseException e = error("x + 1");
            assertEquals(5, e.getIndex());
            assertEquals("Expected '=', '<', '<=', '>' or '>=' but found the end of the expression at index 5 "
                    + "in \"x + 1\"", e.getMessage());
            assertEquals(2, error("x ) = 1").getIndex());
        }

        @Test
        void twoSignsThrow() {
            final ParseException e = error("1 < x < 2");
            assertEquals(6, e.getIndex());
            assertEquals("Unexpected '<' at index 6 in \"1 < x < 2\"", e.getMessage());
            assertEquals(3, error("x =< 2").getIndex());
            assertEquals(3, error("x == 2").getIndex());
            assertEquals(3, error("x >> 2").getIndex());
        }

        @Test
        void missingSideThrows() {
            assertEquals(0, error("= 2").getIndex());
            assertEquals(3, error("x =").getIndex());
            assertEquals(3, error("x <").getIndex());
        }

        @Test
        void extraTextAfterTheRightSideThrows() {
            assertEquals(6, error("x = 2 )").getIndex());
        }

        @Test
        void emptyAndNullTextThrow() {
            final ParseException e = error(" ");
            assertEquals("The equation is empty at index 0 in \" \"", e.getMessage());
            assertThrows(NullPointerException.class, () -> ExpressionParser.parseRelation(null));
        }

        @Test
        @Timeout(5)
        void longSides() {
            final String side = "x" + " + x".repeat(50_000);
            final Relation relation = ExpressionParser.parseRelation(side + " <= " + side);
            assertEquals(side.length() + 1, relation.operatorIndex());
            assertEquals(2 * side.length() + 4, relation.right().end());
        }
    }

    @Nested
    class Records {

        @Test
        void sidesAndSignMustNotBeNull() {
            final Expression two = new NumberLiteral(2, 4, 5);
            assertThrows(NullPointerException.class, () -> new Relation(null, RelationOperator.EQUAL_TO, 2, two));
            assertThrows(NullPointerException.class, () -> new Relation(X, null, 2, two));
            assertThrows(NullPointerException.class, () -> new Relation(X, RelationOperator.EQUAL_TO, 2, null));
        }

        @ParameterizedTest
        @ValueSource(ints = {0, 4})
        void signMustBeBetweenTheSides(final int index) {
            final Expression two = new NumberLiteral(2, 4, 5);
            assertThrows(IllegalArgumentException.class,
                    () -> new Relation(X, RelationOperator.LESS_THAN_OR_EQUAL_TO, index, two));
        }

        @Test
        void signMayTouchTheSides() {
            final Expression two = new NumberLiteral(2, 3, 4);
            assertEquals(1, new Relation(X, RelationOperator.LESS_THAN_OR_EQUAL_TO, 1, two).operatorIndex());
        }

        @Test
        void operatorsBySymbol() {
            for (final RelationOperator operator : RelationOperator.values()) {
                assertEquals(Optional.of(operator), RelationOperator.fromSymbol(operator.symbol()));
            }
            assertEquals(">=", RelationOperator.GREATER_THAN_OR_EQUAL_TO.symbol());
            assertEquals(Optional.empty(), RelationOperator.fromSymbol("=="));
        }
    }
}
