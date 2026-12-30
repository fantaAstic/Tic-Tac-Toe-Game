package game;

/** Original subclass, now used by both interfaces. */
public final class NamedPlayer extends Player {
    private final String name;

    public NamedPlayer(char mark, String name) {
        super(mark);
        if (name == null || name.isBlank() || name.strip().length() > 40
                || name.codePoints().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Enter a name of 1–40 characters.");
        this.name = name.strip();
    }

    @Override public String getName() { return name; }
}
