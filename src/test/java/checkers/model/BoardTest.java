package checkers.model;

import checkers.Pos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BoardTest {

    @Test
    @DisplayName("Запись rows() и fromRows() взаимно обратны")
    void rowsRoundTrip() {
        Board board = new Board(8);
        board.set(Square.parse("a1"), Piece.WHITE_MAN);
        board.set(Square.parse("h8"), Piece.BLACK_KING);
        board.set(Square.parse("d4"), Piece.WHITE_KING);
        List<String> rows = board.rows();
        assertEquals(8, rows.size());
        assertEquals(".......B", rows.get(0));
        assertEquals("w.......", rows.get(7));
        assertEquals(board, Board.fromRows(rows));
    }

    @Test
    @DisplayName("Position.apply возвращает новую позицию и не меняет старую")
    void applyKeepsOriginalIntact() {
        Position before = Pos.of(Color.WHITE, 8, "wc3", "bd4", "bh8");
        Move capture = new Move(List.of(Square.parse("c3"), Square.parse("e5")),
                List.of(Square.parse("d4")), false);
        Position after = before.apply(capture);
        assertEquals(Piece.BLACK_MAN, before.get(Square.parse("d4")));
        assertEquals(Piece.WHITE_MAN, before.get(Square.parse("c3")));
        assertNull(after.get(Square.parse("d4")));
        assertNull(after.get(Square.parse("c3")));
        assertEquals(Piece.WHITE_MAN, after.get(Square.parse("e5")));
        assertEquals(Color.BLACK, after.side());
    }

}
