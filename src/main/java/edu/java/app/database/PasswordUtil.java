package edu.java.app.database;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

public final class PasswordUtil {
    private PasswordUtil() {}
    public static String salt() { byte[] b=new byte[16]; new SecureRandom().nextBytes(b); return Base64.getEncoder().encodeToString(b); }
    public static String hash(String password,String salt) {
        try { PBEKeySpec spec=new PBEKeySpec(password.toCharArray(),Base64.getDecoder().decode(salt),120_000,256);
            return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded());
        } catch(Exception e){throw new IllegalStateException("Не удалось обработать пароль",e);}
    }
    public static boolean matches(String password,String salt,String expected){return java.security.MessageDigest.isEqual(hash(password,salt).getBytes(),expected.getBytes());}
}
