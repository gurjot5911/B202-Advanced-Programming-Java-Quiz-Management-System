package com.quizmanagement.service;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.*;
import java.util.*;
public final class Passwords{
 private Passwords(){}
 public static String hash(char[] password){byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);return Base64.getEncoder().encodeToString(salt)+":"+Base64.getEncoder().encodeToString(derive(password,salt));}
 public static boolean verify(char[] password,String stored){String[] parts=stored.split(":");return MessageDigest.isEqual(derive(password,Base64.getDecoder().decode(parts[0])),Base64.getDecoder().decode(parts[1]));}
 private static byte[] derive(char[] password,byte[] salt){PBEKeySpec spec=new PBEKeySpec(password,salt,210000,256);try{return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();}catch(GeneralSecurityException e){throw new IllegalStateException(e);}finally{spec.clearPassword();}}
}
