package skillbarter;

import java.sql.*;
import java.util.HashSet;
import java.util.Set;

/** Additive schema upgrade: old student accounts and request history are preserved. */
public final class Schema {
    private static final Set<String> ready = new HashSet<>();
    public static synchronized void ensure(Connection connection) throws SQLException {
        String database = connection.getMetaData().getURL() + "/" + connection.getCatalog();
        if (ready.contains(database)) return;
        // A named lock also protects upgrades if two copies of the desktop app start together.
        try (PreparedStatement lock = connection.prepareStatement("SELECT GET_LOCK(?, 15)")) {
            lock.setString(1, "skillbarter-schema-" + connection.getCatalog());
            try (ResultSet row = lock.executeQuery()) {
                if (!row.next() || row.getInt(1) != 1) throw new SQLException("Another application is upgrading the schema. Retry shortly.");
            }
        }
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS student_skills (
                    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                    student_id BIGINT NOT NULL,
                    skill_name VARCHAR(80) NOT NULL,
                    skill_key VARCHAR(80) NOT NULL,
                    kind ENUM('TEACH','LEARN') NOT NULL,
                    knowledge_level VARCHAR(20) NOT NULL DEFAULT 'NOT_SET',
                    UNIQUE KEY uq_student_skill_kind (student_id,skill_key,kind),
                    FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """);
            try (PreparedStatement check = connection.prepareStatement("""
                    SELECT COUNT(*) FROM information_schema.columns
                    WHERE table_schema = DATABASE() AND table_name = 'student_skills'
                      AND column_name = 'knowledge_level'
                    """ ); ResultSet row = check.executeQuery()) {
                row.next();
                if (row.getInt(1) == 0) statement.executeUpdate(
                    "ALTER TABLE student_skills ADD COLUMN knowledge_level VARCHAR(20) NOT NULL DEFAULT 'NOT_SET'");
            }
            // Legacy requests remain intact and are shown as history without invented skills.
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS barter_requests (
                    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                    sender_id BIGINT NOT NULL, receiver_id BIGINT NOT NULL,
                    status ENUM('PENDING','ACCEPTED','REJECTED') NOT NULL DEFAULT 'PENDING',
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    UNIQUE KEY unique_request (sender_id,receiver_id),
                    FOREIGN KEY (sender_id) REFERENCES students(id),
                    FOREIGN KEY (receiver_id) REFERENCES students(id)
                ) ENGINE=InnoDB
                """);
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS exchange_requests (
                    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                    sender_id BIGINT NOT NULL, receiver_id BIGINT NOT NULL,
                    sender_skill VARCHAR(80) NOT NULL, receiver_skill VARCHAR(80) NOT NULL,
                    sender_key VARCHAR(80) NOT NULL, receiver_key VARCHAR(80) NOT NULL,
                    sender_level VARCHAR(20) NOT NULL, receiver_level VARCHAR(20) NOT NULL,
                    status ENUM('PENDING','ACCEPTED','REJECTED') NOT NULL DEFAULT 'PENDING',
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    INDEX participants (sender_id,receiver_id),
                    FOREIGN KEY (sender_id) REFERENCES students(id),
                    FOREIGN KEY (receiver_id) REFERENCES students(id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """);
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS exchange_contacts (
                    request_kind VARCHAR(10) NOT NULL,
                    request_id BIGINT NOT NULL,
                    student_id BIGINT NOT NULL,
                    contact_type VARCHAR(20) NOT NULL,
                    contact_value VARCHAR(300) NOT NULL,
                    PRIMARY KEY (request_kind,request_id,student_id),
                    FOREIGN KEY (student_id) REFERENCES students(id)
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """);
            ready.add(database);
        } finally {
            try (PreparedStatement release = connection.prepareStatement("SELECT RELEASE_LOCK(?)")) {
                release.setString(1, "skillbarter-schema-" + connection.getCatalog());
                release.executeQuery().close();
            }
        }
    }
    private Schema() {}
}
