package checkers.model;

import checkers.Pos;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BoardTest {

    @Test
    @DisplayName("Шашку нельзя поставить на светлую клетку")
    void rejectsLightSquare() {
        Board board = new Board(8);
        assertThrows(IllegalArgumentException.class, () -> board.set(Square.parse("b1"), Piece.WHITE_MAN));
    }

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
    @DisplayName("fromRows отвергает не квадрат и чужие символы")
    void fromRowsValidates() {
        assertThrows(IllegalArgumentException.class, () -> Board.fromRows(List.of("..", ".")));
        assertThrows(IllegalArgumentException.class, () -> Board.fromRows(List.of("x.", "..")));
        assertThrows(IllegalArgumentException.class, () -> Board.fromRows(List.of(".w", "..")));
    }

    @Test
    @DisplayName("Копия доски независима, равенство — по содержимому")
    void copyAndEquals() {
        Board board = new Board(8);
        board.set(Square.parse("c3"), Piece.WHITE_MAN);
        Board copy = board.copy();
        assertEquals(board, copy);
        copy.set(Square.parse("c3"), null);
        assertNotEquals(board, copy);
        assertEquals(Piece.WHITE_MAN, board.get(Square.parse("c3")));
    }

    @Test
    @DisplayName("count() и squaresOf() считают шашки по цветам")
    void counting() {
        Position p = Pos.of(Color.WHITE, 8, "wc3", "Wa1", "bd4");
        assertEquals(2, p.pieces(Color.WHITE).count());
        assertEquals(1, p.pieces(Color.BLACK).count());
    }

    @Test
    @DisplayName("Символы шашек: известные находятся, неизвестные отвергаются")
    void pieceSymbols() {
        assertEquals(Piece.BLACK_KING, Piece.fromSymbol('B'));
        assertEquals(Piece.WHITE_KING, Piece.WHITE_MAN.promoted());
        assertThrows(IllegalArgumentException.class, () -> Piece.fromSymbol('?'));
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

    @Test
    @DisplayName("Ход без шашки на начальной клетке отвергается")
    void applyRejectsEmptyOrForeignOrigin() {
        Position p = Pos.of(Color.WHITE, 8, "wc3", "bd4");
        Move fromEmpty = new Move(List.of(Square.parse("a1"), Square.parse("b2")), List.of(), false);
        Move fromForeign = new Move(List.of(Square.parse("d4"), Square.parse("c3")), List.of(), false);
        assertThrows(IllegalArgumentException.class, () -> p.apply(fromEmpty));
        assertThrows(IllegalArgumentException.class, () -> p.apply(fromForeign));
    }

    @Test
    @DisplayName("Путь хода короче двух клеток недопустим")
    void moveNeedsTwoSquares() {
        assertThrows(IllegalArgumentException.class,
                () -> new Move(List.of(Square.parse("a1")), List.of(), false));
    }
}
