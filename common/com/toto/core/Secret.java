package com.toto.core;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.Charset;
import java.security.KeyStore;
import java.security.MessageDigest;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** The pairing code. It is the only secret: no topic, no key, nothing else is shipped in the APK. */
public final class Secret {
  private static final String KS = "AndroidKeyStore";
  private static final String ALIAS = "toto_code_v1";
  private static final String P = "code_wrapped";
  private static final String PLAIN = "code_plain";

  public static String code() {
    SharedPreferences sp = Core.prefs();
    String w = sp.getString(P, "");
    if (w.length() == 0) return sp.getString(PLAIN, "");
    try {
      byte[] all = Base64.decode(w, Base64.NO_WRAP);
      byte[] iv = new byte[12];
      System.arraycopy(all, 0, iv, 0, 12);
      byte[] ct = new byte[all.length - 12];
      System.arraycopy(all, 12, ct, 0, ct.length);
      Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
      c.init(Cipher.DECRYPT_MODE, ksKey(), new GCMParameterSpec(128, iv));
      return new String(c.doFinal(ct), Charset.forName("UTF-8"));
    } catch (Throwable t) {
      return sp.getString(PLAIN, "");
    }
  }

  public static boolean ready() { return code().length() >= 6; }

  public static String normalize(String raw) {
    if (raw == null) return "";
    StringBuilder b = new StringBuilder();
    String s = raw.trim().toUpperCase();
    for (int i = 0; i < s.length(); i++) {
      char ch = s.charAt(i);
      if ((ch >= 'A' && ch <= 'Z') || (ch >= '0' && ch <= '9')) b.append(ch);
    }
    return b.toString();
  }

  public static boolean valid(String raw) { return normalize(raw).length() >= 6; }

  /** a new random code: 8 chars, no look-alikes (no O/0/I/1). */
  public static String fresh() {
    String abc = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    java.security.SecureRandom r = new java.security.SecureRandom();
    StringBuilder b = new StringBuilder();
    for (int i = 0; i < 8; i++) b.append(abc.charAt(r.nextInt(abc.length())));
    return b.toString();
  }

  /** first two characters then dots: the only form the code may ever appear on screen. */
  public static String masked() {
    String c = code();
    if (c.length() < 3) return "\u2022\u2022\u2022\u2022\u2022\u2022";
    return c.substring(0, 2) + "\u2022\u2022\u2022\u2022\u2022\u2022";
  }

  public static boolean save(String raw) {
    String c = normalize(raw);
    if (c.length() < 6) return false;
    SharedPreferences sp = Core.prefs();
    try {
      byte[] iv = new byte[12];
      new java.security.SecureRandom().nextBytes(iv);
      Cipher ci = Cipher.getInstance("AES/GCM/NoPadding");
      ci.init(Cipher.ENCRYPT_MODE, ksKey(), new GCMParameterSpec(128, iv));
      byte[] ct = ci.doFinal(c.getBytes("UTF-8"));
      byte[] out = new byte[12 + ct.length];
      System.arraycopy(iv, 0, out, 0, 12);
      System.arraycopy(ct, 0, out, 12, ct.length);
      sp.edit().putString(P, Base64.encodeToString(out, Base64.NO_WRAP)).remove(PLAIN).apply();
      return true;
    } catch (Throwable t) {
      sp.edit().putString(PLAIN, c).apply();
      return true;
    }
  }

  public static void clear() {
    Core.prefs().edit().remove(P).remove(PLAIN).remove("lastMsg").apply();
  }

  public static String topic() { return "toto-" + hex(sha256("toto-topic|" + code())).substring(0, 20); }

  public static byte[] key() { return sha256("toto-aes-v1|" + code()); }

  private static SecretKey ksKey() throws Exception {
    KeyStore ks = KeyStore.getInstance(KS);
    ks.load(null);
    if (ks.containsAlias(ALIAS)) return ((KeyStore.SecretKeyEntry) ks.getEntry(ALIAS, null)).getSecretKey();
    KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KS);
    kg.init(new KeyGenParameterSpec.Builder(ALIAS,
        KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256).build());
    return kg.generateKey();
  }

  public static byte[] sha256(String s) {
    try {
      MessageDigest d = MessageDigest.getInstance("SHA-256");
      return d.digest(s.getBytes("UTF-8"));
    } catch (Throwable t) { return new byte[32]; }
  }

  public static String hex(byte[] b) {
    StringBuilder s = new StringBuilder();
    for (int i = 0; i < b.length; i++) {
      int v = b[i] & 0xFF;
      if (v < 16) s.append('0');
      s.append(Integer.toHexString(v));
    }
    return s.toString();
  }
  private Secret() {}
}
