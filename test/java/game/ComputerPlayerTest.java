package game;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Random;

class ComputerPlayerTest {
    private final Player x=new Player('X'),o=new Player('O');
    private final ComputerPlayer ai=new ComputerPlayer(new Random(23));
    private Board board(int... cells) {
        Board b=new Board(x,o);
        for(int cell:cells) assertEquals(Board.MoveResult.SUCCESS,b.playMove(b.getNextPlayer(),cell/3,cell%3));
        return b;
    }
    @Test void everyDifficultyMakesLegalMoveWithoutChangingBoard() {
        Board b=board(0,4,8);
        for(var d:ComputerPlayer.Difficulty.values()) for(int n=0;n<12;n++){
            assertTrue(b.legalMoves().contains(ai.chooseMove(b,d)));assertEquals(3,b.getMoves());
        }
    }
    @Test void mediumWinsAndBlocks() {
        assertEquals(new Board.Cell(0,2),ai.chooseMove(board(0,3,1,4),ComputerPlayer.Difficulty.MEDIUM));
        assertEquals(new Board.Cell(0,2),ai.chooseMove(board(0,4,1),ComputerPlayer.Difficulty.MEDIUM));
    }
    @Test void hardWinsImmediately() {
        assertEquals(new Board.Cell(0,2),ai.chooseMove(board(0,3,1,4),ComputerPlayer.Difficulty.HARD));
    }
    @Test void noMoveOnCompletedBoard() {
        assertThrows(IllegalStateException.class,()->ai.chooseMove(board(0,3,1,4,2),ComputerPlayer.Difficulty.HARD));
    }
    @Test void minimaxCannotLoseAsX() { int terminals=everyOpponentMove(board(),x);assertTrue(terminals>0);System.out.println("Unbeaten as X across "+terminals+" terminal games"); }
    @Test void minimaxCannotLoseAsO() { int terminals=everyOpponentMove(board(),o);assertTrue(terminals>0);System.out.println("Unbeaten as O across "+terminals+" terminal games"); }
    private int everyOpponentMove(Board b,Player aiPlayer) {
        if(b.isFinished()) { assertTrue(b.getWinner()==null||b.getWinner()==aiPlayer);return 1; }
        if(b.getNextPlayer()==aiPlayer) {
            var cell=ai.chooseMove(b,ComputerPlayer.Difficulty.HARD);
            Board next=b.copy();assertEquals(Board.MoveResult.SUCCESS,next.playMove(aiPlayer,cell.row(),cell.col()));
            return everyOpponentMove(next,aiPlayer);
        }
        int count=0;
        for(var cell:b.legalMoves()) {
            Board next=b.copy();assertEquals(Board.MoveResult.SUCCESS,next.playMove(next.getNextPlayer(),cell.row(),cell.col()));
            count+=everyOpponentMove(next,aiPlayer);
        }
        return count;
    }
}
