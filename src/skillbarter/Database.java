package skillbarter;

import java.sql.*;

/** One place for the database connection; the password stays outside source code. */
public final class Database {
    @FunctionalInterface
    public interface Connections { Connection open() throws SQLException; }
    public static Connection open() throws SQLException {
        String password = System.getenv("DB_PASSWORD");
        if (password == null || password.isBlank())
            throw new SQLException("Database password missing. Start using run.ps1.");
        return DriverManager.getConnection(
            "jdbc:mysql://localhost:3306/skillbarter?connectTimeout=10000&socketTimeout=20000",
            "skillbarter_user", password);
    }
    private Database() {}
}
