package skillbarter;

import java.sql.*;

/** Read-only startup check, using the same JDBC settings as the application. */
public final class DatabaseCheck {
 public static void main(String[] args) {
  String password=System.getenv("DB_PASSWORD");
  if(password==null || password.isBlank()) {
   System.out.println("No database password entered."); System.exit(2);
  }
  try {
   DriverManager.setLoginTimeout(10);
   try(Connection c=DriverManager.getConnection(
       "jdbc:mysql://localhost:3306/skillbarter?connectTimeout=10000&socketTimeout=10000",
       "skillbarter_user",password);
       Statement s=c.createStatement(); ResultSet r=s.executeQuery("SELECT 1")) {
    if(!r.next()) throw new SQLException("Connection check returned no result.");
    System.out.println("Database connected. Opening SkillBarter...");
   }
  } catch(SQLException ex) {
   if(ex.getErrorCode()==1045) {
    System.out.println("MySQL rejected this password for skillbarter_user. This is NOT your student or root password.");
    System.exit(2);
   } else {
    System.out.println("Database connection failed. Check MySQL is running and the skillbarter database is available.");
    System.out.println("MySQL error code: "+ex.getErrorCode()+"; SQL state: "+ex.getSQLState());
    System.exit(3);
   }
  }
 }
}
