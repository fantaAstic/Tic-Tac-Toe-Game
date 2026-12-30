package game;

import java.util.Scanner;

/** Original console entry point and game loop; board presentation stays here. */
public final class NaughtsAndCrosses {
    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in)) {
            System.out.println("Noughts & Crosses — console mode");
            String x = name(input,"X player name","Player One");
            String o = name(input,"O player name","Player Two");
            if (x==null || o==null) return;
            Match game=new Match();
            game.configure(Match.Mode.LOCAL, ComputerPlayer.Difficulty.HARD,'X',x,o);
            while (true) {
                while (!game.board().isFinished()) {
                    printBoard(game.board());
                    System.out.println(game.board().getNextPlayer().getName()+" ("+game.board().getNextPlayer().getMark()+")");
                    Integer row=readInt(input,"Row (0–2): ");
                    if (row==null) return;
                    Integer col=readInt(input,"Col (0–2): ");
                    if (col==null) return;
                    var result=game.move(row,col);
                    if (result!=Board.MoveResult.SUCCESS) System.out.println("Invalid move: "+result+". Please try again.");
                }
                printBoard(game.board());
                Player winner=game.board().getWinner();
                System.out.println(winner==null?"The game was drawn":"The winner is: "+winner.getName()+" ("+winner.getMark()+")");
                System.out.printf("Score: X %d | O %d | Draws %d%n",game.xWins(),game.oWins(),game.draws());
                System.out.print("Rematch? (y/n): ");
                if (!input.hasNextLine() || !input.nextLine().strip().equalsIgnoreCase("y")) return;
                game.rematch();
            }
        }
    }
    private static String name(Scanner input,String label,String fallback) {
        while (true) {
            System.out.print(label+" ["+fallback+"]: ");
            if (!input.hasNextLine()) return null;
            String value=input.nextLine().strip();
            if(value.isEmpty()) return fallback;
            try { return new NamedPlayer('X',value).getName(); }
            catch (IllegalArgumentException e) { System.out.println(e.getMessage()); }
        }
    }
    private static Integer readInt(Scanner input,String prompt) {
        while(true) {
            System.out.print(prompt);
            if(!input.hasNextLine()) return null;
            try { return Integer.parseInt(input.nextLine().strip()); }
            catch(NumberFormatException e) { System.out.println("Enter a whole number."); }
        }
    }
    public static void printBoard(Board board) {
        System.out.println("    0   1   2");
        for(int row=0;row<3;row++) {
            System.out.print(row+"  ");
            for(int col=0;col<3;col++) {
                Player p=board.getCell(row,col);
                System.out.print(" "+(p==null?' ':p.getMark())+" "+(col<2?"|":""));
            }
            System.out.println();
            if(row<2) System.out.println("   ---+---+---");
        }
    }
}
