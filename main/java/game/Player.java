package game;

/** Original player abstraction, with immutable, validated mark. */
public class Player {
    private final char mark;

    public Player(char mark) {
        if (mark != 'X' && mark != 'O') throw new IllegalArgumentException("Mark must be X or O.");
        this.mark = mark;
    }

    public char getMark() { return mark; }
    public String getName() { return "Player " + mark; }
}
