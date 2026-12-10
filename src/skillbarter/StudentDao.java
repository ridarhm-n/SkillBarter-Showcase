package skillbarter;
import java.sql.*;
import java.util.Locale;
/** JDBC access; prepared statements keep user input separate from SQL. */
public final class StudentDao {
 private Connection connect() throws SQLException {
  String p=System.getenv("DB_PASSWORD");
  if(p==null || p.isBlank()) throw new SQLException("Database password missing. Use run.ps1.");
  return DriverManager.getConnection("jdbc:mysql://localhost:3306/skillbarter","skillbarter_user",p);
 }
 public Student login(String email,char[] password) throws Exception {
  try(Connection c=connect(); PreparedStatement q=c.prepareStatement("SELECT id,name,email,department,study_year,password_hash FROM students WHERE email=?")) {
   q.setString(1,email.strip().toLowerCase(Locale.ROOT));
   try(ResultSet r=q.executeQuery()) {
    if(!r.next() || !Passwords.matches(password,r.getString("password_hash"))) return null;
    return new Student(r.getLong("id"),r.getString("name"),r.getString("email"),r.getString("department"),r.getInt("study_year"));
   }
  }
 }
 public void register(String name,String email,String department,int year,char[] password) throws Exception {
  String hash=Passwords.hash(password);
  try(Connection c=connect(); PreparedStatement q=c.prepareStatement("INSERT INTO students (name,email,department,study_year,password_hash) VALUES (?,?,?,?,?)")) {
   q.setString(1,name.strip()); q.setString(2,email.strip().toLowerCase(Locale.ROOT));
   q.setString(3,department.strip()); q.setInt(4,year); q.setString(5,hash); q.executeUpdate();
  }
 }
}
