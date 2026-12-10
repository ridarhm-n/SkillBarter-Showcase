package skillbarter;

/** TEACH level means proficiency; LEARN level means the student's current knowledge. */
public record Skill(long id, String name, Kind kind, Level level) {
    public Skill(long id, String name, Kind kind) { this(id, name, kind, Level.NOT_SET); }
    public enum Kind {
        TEACH("I can teach"), LEARN("I want to learn");
        private final String label;
        Kind(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }
    public enum Level {
        NOT_SET("Level not set"), BEGINNER("Beginner"), INTERMEDIATE("Intermediate"), ADVANCED("Advanced");
        private final String label;
        Level(String label) { this.label = label; }
        @Override public String toString() { return label; }
        public static Level[] choices() { return new Level[]{BEGINNER, INTERMEDIATE, ADVANCED}; }
    }
}
