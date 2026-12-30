package game;

/** A match owns round state and the running scoreboard. X starts every round. */
public final class Match {
    public enum Mode { LOCAL, COMPUTER }
    private final ComputerPlayer computer = new ComputerPlayer();
    private Mode mode;
    private ComputerPlayer.Difficulty difficulty;
    private char humanMark;
    private Player x,o;
    private Board board;
    private int xWins,oWins,draws,round;
    private boolean counted;

    public Match() { configure(Mode.LOCAL, ComputerPlayer.Difficulty.HARD, 'X', "Player One", "Player Two"); }

    public void configure(Mode mode, ComputerPlayer.Difficulty difficulty, char humanMark, String xName, String oName) {
        if (mode==null || difficulty==null || (humanMark!='X' && humanMark!='O'))
            throw new IllegalArgumentException("Invalid game configuration.");
        Player newX = new NamedPlayer('X', mode==Mode.COMPUTER && humanMark=='O' ? "Computer" : xName);
        Player newO = new NamedPlayer('O', mode==Mode.COMPUTER && humanMark=='X' ? "Computer" : oName);
        this.mode=mode; this.difficulty=difficulty; this.humanMark=humanMark; x=newX; o=newO;
        xWins=oWins=draws=0; round=0;
        rematch();
    }

    public void rematch() { round++; board=new Board(x,o); counted=false; computerTurn(); }
    public void restart() { if (board.isFinished()) { rematch(); return; } board=new Board(x,o); counted=false; computerTurn(); }
    public Board.MoveResult move(int row,int col) {
        Board.MoveResult result=board.playMove(board.getNextPlayer(),row,col);
        if (result==Board.MoveResult.SUCCESS) { recordResult(); computerTurn(); }
        return result;
    }
    private void computerTurn() {
        if (mode==Mode.COMPUTER && !board.isFinished() && board.getNextPlayer().getMark()!=humanMark) {
            Board.Cell cell=computer.chooseMove(board,difficulty);
            board.playMove(board.getNextPlayer(),cell.row(),cell.col());
            recordResult();
        }
    }
    private void recordResult() {
        if (!counted && board.isFinished()) {
            Player winner=board.getWinner();
            if (winner==null) draws++;
            else if (winner.getMark()=='X') xWins++;
            else oWins++;
            counted=true;
        }
    }
    public Board board() { return board; }
    public Player x() { return x; }
    public Player o() { return o; }
    public int xWins() { return xWins; }
    public int oWins() { return oWins; }
    public int draws() { return draws; }
    public int round() { return round; }
    public Mode mode() { return mode; }
    public ComputerPlayer.Difficulty difficulty() { return difficulty; }
    public char humanMark() { return humanMark; }
}
