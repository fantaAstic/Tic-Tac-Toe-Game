package game;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MatchTest {
    private void moves(Match m,int... cells){for(int c:cells) assertEquals(Board.MoveResult.SUCCESS,m.move(c/3,c%3));}
    @Test void scoreRematchRestartAndConfigure(){
        Match m=new Match();
        moves(m,0,3,1,4,2);assertEquals(1,m.xWins());assertEquals(0,m.oWins());
        assertEquals(Board.MoveResult.GAME_OVER,m.move(2,2));assertEquals(1,m.xWins());
        m.rematch();assertEquals(2,m.round());assertEquals(0,m.board().getMoves());assertEquals(1,m.xWins());
        moves(m,0,3);m.restart();assertEquals(2,m.round());assertEquals(0,m.board().getMoves());assertEquals(1,m.xWins());
        moves(m,0,3,1,4,8,5);assertEquals(1,m.oWins());m.rematch();
        moves(m,0,1,2,4,3,5,7,6,8);assertEquals(1,m.draws());assertEquals(1,m.xWins());assertEquals(1,m.oWins());
        m.configure(Match.Mode.LOCAL,ComputerPlayer.Difficulty.EASY,'X',"A","B");
        assertEquals(0,m.xWins());assertEquals(0,m.oWins());assertEquals(0,m.draws());assertEquals(1,m.round());
    }
    @Test void computerMovesBothMarksAndRematches() {
        Match m=new Match();
        for(var difficulty:ComputerPlayer.Difficulty.values()){
            m.configure(Match.Mode.COMPUTER,difficulty,'X',"Human","Ignored");
            assertEquals("Computer",m.o().getName());moves(m,4);assertEquals(2,m.board().getMoves());assertEquals('X',m.board().getNextPlayer().getMark());
            m.configure(Match.Mode.COMPUTER,difficulty,'O',"Ignored","Human");
            assertEquals("Computer",m.x().getName());assertEquals(1,m.board().getMoves());assertEquals('O',m.board().getNextPlayer().getMark());
            m.rematch();assertEquals(1,m.board().getMoves());assertEquals('O',m.board().getNextPlayer().getMark());
        }
    }
    @Test void rejectsBadConfigurationWithoutChangingPreviousGame() {
        Match m=new Match();moves(m,0,1);
        assertThrows(IllegalArgumentException.class,()->m.configure(Match.Mode.LOCAL,ComputerPlayer.Difficulty.HARD,'X'," ","B"));
        assertEquals(2,m.board().getMoves());assertEquals("Player One",m.x().getName());
    }
}
