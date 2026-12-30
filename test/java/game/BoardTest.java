package game;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;

class BoardTest {
    private final Player x=new NamedPlayer('X',"Alex"),o=new NamedPlayer('O',"Sam");
    private Board board(){ return new Board(x,o); }
    private void play(Board b,int... cells) {
        for(int c:cells) assertEquals(Board.MoveResult.SUCCESS,b.playMove(b.getNextPlayer(),c/3,c%3));
    }
    @Test void allEightWinningLines() {
        int[][] lines={{0,1,2},{3,4,5},{6,7,8},{0,3,6},{1,4,7},{2,5,8},{0,4,8},{2,4,6}};
        for(int[] line:lines) {
            Board b=board();
            var other=java.util.stream.IntStream.range(0,9).filter(i->Arrays.stream(line).noneMatch(l->l==i)).toArray();
            play(b,line[0],other[0],line[1],other[1],line[2]);
            assertSame(x,b.getWinner());
            assertEquals(3,b.getWinningLine().size());
            assertEquals(Set.of(line[0],line[1],line[2]),new HashSet<>(b.getWinningLine().stream().map(c->c.row()*3+c.col()).toList()));
            assertTrue(b.isFinished());
            assertFalse(b.isFull());
        }
    }
    @Test void oWins() { Board b=board();play(b,0,3,1,4,8,5);assertSame(o,b.getWinner()); }
    @Test void draw() {
        Board b=board();play(b,0,1,2,4,3,5,7,6,8);
        assertTrue(b.isFull());assertTrue(b.isFinished());assertNull(b.getWinner());assertEquals(9,b.getMoves());assertTrue(b.legalMoves().isEmpty());
    }
    @Test void invalidCoordinatesAndPlayersDoNotAdvanceTurn() {
        Board b=board();
        for(int[] coord:new int[][]{{-1,0},{0,-1},{3,0},{0,3},{99,99}})
            assertEquals(Board.MoveResult.OUT_OF_BOUNDS,b.playMove(x,coord[0],coord[1]));
        assertEquals(Board.MoveResult.INVALID_PLAYER,b.playMove(null,0,0));
        assertEquals(Board.MoveResult.INVALID_PLAYER,b.playMove(new Player('X'),0,0));
        assertEquals(Board.MoveResult.WRONG_TURN,b.playMove(o,0,0));
        assertEquals(0,b.getMoves());assertSame(x,b.getNextPlayer());
        play(b,0);
        assertEquals(Board.MoveResult.OCCUPIED,b.playMove(o,0,0));
        assertEquals(1,b.getMoves());assertSame(o,b.getNextPlayer());assertSame(x,b.getCell(0,0));
    }
    @Test void disallowMovesAfterWinOrDraw() {
        Board b=board();play(b,0,3,1,4,2);
        assertEquals(Board.MoveResult.GAME_OVER,b.playMove(o,2,2));assertEquals(5,b.getMoves());
        Board draw=board();play(draw,0,1,2,4,3,5,7,6,8);assertEquals(Board.MoveResult.GAME_OVER,draw.playMove(o,0,0));
    }
    @Test void copiesDoNotMutateOriginal() {
        Board b=board();play(b,0,4);Board copy=b.copy();play(copy,1);
        assertNull(b.getCell(0,1));assertEquals(2,b.getMoves());assertEquals(3,copy.getMoves());assertSame(o,copy.getCell(1,1));
    }
    @Test void marksAndNamesValidated() {
        assertThrows(IllegalArgumentException.class,()->new Player('A'));
        assertThrows(IllegalArgumentException.class,()->new NamedPlayer('X'," "));
        assertThrows(IllegalArgumentException.class,()->new NamedPlayer('O',"a".repeat(41)));
        assertThrows(IllegalArgumentException.class,()->new NamedPlayer('O',"a\nb"));
        assertThrows(IllegalArgumentException.class,()->new Board(o,x));
        assertEquals("Alex",x.getName());assertEquals('X',x.getMark());assertEquals("Player O",new Player('O').getName());
    }
}
