package game;

import java.util.List;
import java.util.Random;

/** All simulations use Board.copy() and Board.playMove(), not a second game engine. */
public final class ComputerPlayer {
    public enum Difficulty { EASY, MEDIUM, HARD }
    private final Random random;
    public ComputerPlayer() { this(new Random()); }
    public ComputerPlayer(Random random) { this.random = random; }

    public Board.Cell chooseMove(Board board, Difficulty difficulty) {
        List<Board.Cell> legal = board.legalMoves();
        if (legal.isEmpty()) throw new IllegalStateException("No legal moves remain.");
        Player me = board.getNextPlayer();
        return switch (difficulty) {
            case EASY -> legal.get(random.nextInt(legal.size()));
            case MEDIUM -> medium(board, legal, me);
            case HARD -> hard(board, legal, me);
        };
    }

    private Board.Cell medium(Board board, List<Board.Cell> legal, Player me) {
        // Win immediately, then avoid giving the opponent an immediate win.
        for (Board.Cell cell : legal) if (after(board, cell).getWinner() == me) return cell;
        List<Board.Cell> safe = legal.stream().filter(cell -> {
            Board next = after(board,cell);
            return next.legalMoves().stream().noneMatch(reply -> after(next,reply).getWinner() != null);
        }).toList();
        List<Board.Cell> options = safe.isEmpty() ? legal : safe;
        Board.Cell center = new Board.Cell(1,1);
        if (options.contains(center)) return center;
        List<Board.Cell> corners = options.stream().filter(c -> c.row()!=1 && c.col()!=1).toList();
        return corners.isEmpty() ? options.get(random.nextInt(options.size()))
                : corners.get(random.nextInt(corners.size()));
    }

    private Board.Cell hard(Board board, List<Board.Cell> legal, Player me) {
        int best = Integer.MIN_VALUE;
        Board.Cell move = legal.getFirst();
        for (Board.Cell cell : legal) {
            int score = minimax(after(board,cell), me, 1, Integer.MIN_VALUE, Integer.MAX_VALUE);
            if (score > best) { best=score; move=cell; }
        }
        return move;
    }

    private int minimax(Board board, Player me, int depth, int alpha, int beta) {
        Player winner = board.getWinner();
        if (winner != null) return winner == me ? 10-depth : depth-10;
        if (board.isFull()) return 0;
        boolean maximize = board.getNextPlayer() == me;
        int best = maximize ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        for (Board.Cell cell : board.legalMoves()) {
            int score = minimax(after(board,cell),me,depth+1,alpha,beta);
            if (maximize) { best=Math.max(best,score); alpha=Math.max(alpha,best); }
            else { best=Math.min(best,score); beta=Math.min(beta,best); }
            if (beta<=alpha) break;
        }
        return best;
    }

    private Board after(Board board, Board.Cell cell) {
        Board next = board.copy();
        if (next.playMove(next.getNextPlayer(),cell.row(),cell.col()) != Board.MoveResult.SUCCESS)
            throw new IllegalStateException("Invalid simulated move.");
        return next;
    }
}
