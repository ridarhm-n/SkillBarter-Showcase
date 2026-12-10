package skillbarter;
import java.security.*;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
public final class Passwords {
 public static String hash(char[] password) throws Exception {
  byte[] salt=new byte[16]; new SecureRandom().nextBytes(salt);
  return HexFormat.of().formatHex(salt)+HexFormat.of().formatHex(derive(password,salt));
 }
 public static boolean matches(char[] password,String stored) throws Exception {
  if(stored==null || stored.length()!=96) return false;
  try { byte[] b=HexFormat.of().parseHex(stored);
   return MessageDigest.isEqual(Arrays.copyOfRange(b,16,48),derive(password,Arrays.copyOf(b,16)));
  } catch(IllegalArgumentException e) { return false; }
 }
 private static byte[] derive(char[] password,byte[] salt) throws Exception {
  PBEKeySpec s=new PBEKeySpec(password,salt,310000,256);
  try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(s).getEncoded(); }
  finally { s.clearPassword(); }
 }
}
