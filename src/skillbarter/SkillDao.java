package skillbarter;

import java.sql.*;
import java.util.*;

/** Prepared JDBC queries for the signed-in student's skills and exact mutual exchanges. */
public class SkillDao {
    private final Database.Connections connections;
    public SkillDao() { this(Database::open); }
    SkillDao(Database.Connections connections) { this.connections = connections; }

    public List<Skill> list(long studentId) throws SQLException {
        try (Connection connection = connections.open()) {
            Schema.ensure(connection);
            try (PreparedStatement query = connection.prepareStatement(
                    "SELECT id,skill_name,kind,knowledge_level FROM student_skills WHERE student_id=? ORDER BY skill_name,id")) {
                query.setLong(1, studentId);
                try (ResultSet rows = query.executeQuery()) {
                    List<Skill> result = new ArrayList<>();
                    while (rows.next()) result.add(new Skill(rows.getLong(1), rows.getString(2),
                        Skill.Kind.valueOf(rows.getString(3)), Skill.Level.valueOf(rows.getString(4))));
                    return result;
                }
            }
        }
    }
    public void add(long studentId, String rawName, Skill.Kind kind, Skill.Level level) throws SQLException {
        String name = cleanName(rawName);
        if (name.isBlank() || name.length() > 80 || kind == null || level == null || level == Skill.Level.NOT_SET)
            throw new IllegalArgumentException("Enter a skill (1-80 characters), its type and your level.");
        try (Connection connection = connections.open()) {
            Schema.ensure(connection);
            try (PreparedStatement query = connection.prepareStatement("""
                    INSERT INTO student_skills (student_id,skill_name,skill_key,kind,knowledge_level)
                    VALUES (?,?,?,?,?)
                    """)) {
                query.setLong(1, studentId); query.setString(2, name); query.setString(3, key(name));
                query.setString(4, kind.name()); query.setString(5, level.name()); query.executeUpdate();
            }
        }
    }
    public void updateLevel(long studentId, long skillId, Skill.Level level) throws SQLException {
        if (level == null || level == Skill.Level.NOT_SET) throw new IllegalArgumentException("Choose your level.");
        try (Connection connection = connections.open()) {
            Schema.ensure(connection);
            try (PreparedStatement query = connection.prepareStatement(
                    "UPDATE student_skills SET knowledge_level=? WHERE id=? AND student_id=?")) {
                query.setString(1, level.name()); query.setLong(2, skillId); query.setLong(3, studentId);
                if (query.executeUpdate() != 1) throw new SQLException("Skill no longer available. Refresh your list.");
            }
        }
    }
    public void remove(long studentId, long skillId) throws SQLException {
        try (Connection connection = connections.open()) {
            Schema.ensure(connection);
            try (PreparedStatement query = connection.prepareStatement("DELETE FROM student_skills WHERE id=? AND student_id=?")) {
                query.setLong(1, skillId); query.setLong(2, studentId); query.executeUpdate();
            }
        }
    }
    public List<ExchangeMatch> findExchanges(long studentId) throws SQLException {
        try (Connection connection = connections.open()) {
            Schema.ensure(connection);
            return findExchanges(connection, studentId, null, null);
        }
    }
    /** Also used inside the send transaction, so stale match cards cannot invent exchanges. */
    static List<ExchangeMatch> findExchanges(Connection connection, long studentId,
                                            Long offeredId, Long wantedId) throws SQLException {
        String sql = """
            SELECT s.id,s.name,s.email,s.department,s.study_year,
                   mine.id AS my_id,mine.skill_name AS my_skill,mine.knowledge_level AS my_level,
                   theirs.id AS their_id,theirs.skill_name AS their_skill,theirs.knowledge_level AS their_level,
                   my_goal.knowledge_level AS my_current,their_goal.knowledge_level AS their_current
            FROM student_skills mine
            JOIN student_skills their_goal ON their_goal.skill_key=mine.skill_key AND their_goal.kind='LEARN'
            JOIN students s ON s.id=their_goal.student_id
            JOIN student_skills theirs ON theirs.student_id=s.id AND theirs.kind='TEACH'
            JOIN student_skills my_goal ON my_goal.student_id=mine.student_id
                AND my_goal.kind='LEARN' AND my_goal.skill_key=theirs.skill_key
            WHERE mine.student_id=? AND mine.kind='TEACH' AND s.id<>?
            """;
        if (offeredId != null) sql += " AND mine.id=? AND theirs.id=?";
        sql += " ORDER BY s.name,s.id,mine.skill_name,theirs.skill_name";
        try (PreparedStatement query = connection.prepareStatement(sql)) {
            query.setLong(1, studentId); query.setLong(2, studentId);
            if (offeredId != null) { query.setLong(3, offeredId); query.setLong(4, wantedId); }
            try (ResultSet rows = query.executeQuery()) {
                List<ExchangeMatch> result = new ArrayList<>();
                while (rows.next()) result.add(new ExchangeMatch(
                    new Student(rows.getLong("id"), rows.getString("name"), rows.getString("email"),
                        rows.getString("department"), rows.getInt("study_year")),
                    new Skill(rows.getLong("my_id"), rows.getString("my_skill"), Skill.Kind.TEACH, Skill.Level.valueOf(rows.getString("my_level"))),
                    new Skill(rows.getLong("their_id"), rows.getString("their_skill"), Skill.Kind.TEACH, Skill.Level.valueOf(rows.getString("their_level"))),
                    Skill.Level.valueOf(rows.getString("my_current")), Skill.Level.valueOf(rows.getString("their_current"))));
                return result;
            }
        }
    }
    public static String cleanName(String raw) { return raw == null ? "" : raw.strip().replaceAll("\\s+", " "); }
    public static String key(String raw) { return cleanName(raw).toLowerCase(Locale.ROOT); }
}
