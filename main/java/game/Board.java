package game;

import java.util.ArrayList;
import java.util.List;

/**
 * The original 3×3 Player[][] board, move counter and parity turn rule.
 * Validation and copy support make the same game engine safe to use via a UI or minimax.
 */
public final class Board {
    public enum MoveResult { SUCCESS, OUT_OF_BOUNDS, OCCUPIED, INVALID_PLAYER, WRONG_TURN, GAME_OVER }
    public record Cell(int row, int col) {}

    private final Player[][] board;
    private int moves;
    private final Player p1;
    private final Player p2;

    public Board(Player p1, Player p2) {
        if (p1 == null || p2 == null || p1.getMark() != 'X' || p2.getMark() != 'O')
            throw new IllegalArgumentException("The first player must be X and the second O.");
        this.p1 = p1;
        this.p2 = p2;
        board = new Player[3][3];
    }

    public MoveResult playMove(Player p, int i, int j) {
        if (i < 0 || j < 0 || i >= 3 || j >= 3) return MoveResult.OUT_OF_BOUNDS;
        if (isFinished()) return MoveResult.GAME_OVER;
        if (p != p1 && p != p2) return MoveResult.INVALID_PLAYER;
        if (p != getNextPlayer()) return MoveResult.WRONG_TURN;
        if (board[i][j] != null) return MoveResult.OCCUPIED;
        board[i][j] = p;
        moves++;
        return MoveResult.SUCCESS;
    }

    public Player getNextPlayer() { return moves % 2 == 0 ? p1 : p2; }

    // Original row, column and two diagonal checks; return their coordinates
    // so the UI can highlight a winning line without duplicating game rules.
    public List<Cell> getWinningLine() {
        for (int i = 0; i < board.length; i++) {
            if (same(board[i][0], board[i][1], board[i][2]))
                return List.of(new Cell(i,0), new Cell(i,1), new Cell(i,2));
            if (same(board[0][i], board[1][i], board[2][i]))
                return List.of(new Cell(0,i), new Cell(1,i), new Cell(2,i));
        }
        if (same(board[0][0], board[1][1], board[2][2]))
            return List.of(new Cell(0,0), new Cell(1,1), new Cell(2,2));
        if (same(board[0][2], board[1][1], board[2][0]))
            return List.of(new Cell(0,2), new Cell(1,1), new Cell(2,0));
        return List.of();
    }
    private boolean same(Player a, Player b, Player c) { return a != null && a == b && b == c; }

    public Player getWinner() {
        List<Cell> line = getWinningLine();
        return line.isEmpty() ? null : board[line.getFirst().row()][line.getFirst().col()];
    }

    // Retains the original null-square scan rather than relying on the move count.
    public boolean isFull() {
        for (Player[] row : board) for (Player p : row) if (p == null) return false;
        return true;
    }
    public boolean isFinished() { return getWinner() != null || isFull(); }
    public int getMoves() { return moves; }
    public Player getCell(int row, int col) { return board[row][col]; }
    public List<Cell> legalMoves() {
        List<Cell> cells = new ArrayList<>();
        if (!isFinished()) for (int i=0;i<3;i++) for (int j=0;j<3;j++)
            if (board[i][j] == null) cells.add(new Cell(i,j));
        return List.copyOf(cells);
    }

    public Board copy() {
        Board copy = new Board(p1,p2);
        for (int i=0;i<3;i++) System.arraycopy(board[i],0,copy.board[i],0,3);
        copy.moves = moves;
        return copy;
    }
}
