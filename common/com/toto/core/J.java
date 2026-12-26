package com.toto.core;

import android.util.Base64;
import java.security.SecureRandom;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class J {
  public static final String[] MONTHS = {"يناير","فبراير","مارس","أبريل","مايو","يونيو","يوليو","أغسطس","سبتمبر","أكتوبر","نوفمبر","ديسمبر"};
  public static final String[] DAYS = {"الأحد","الاتنين","الثلاثاء","الأربعاء","الخميس","الجمعة","السبت"};

  public static String uuid() { return UUID.randomUUID().toString(); }
  public static long now() { return System.currentTimeMillis(); }

  public static String today() { return ymd(Calendar.getInstance()); }

  public static String ymd(Calendar c) {
    int m = c.get(Calendar.MONTH) + 1;
    int d = c.get(Calendar.DAY_OF_MONTH);
    return c.get(Calendar.YEAR) + "-" + (m < 10 ? "0" : "") + m + "-" + (d < 10 ? "0" : "") + d;
  }

  public static Calendar parse(String ymd) {
    Calendar c = Calendar.getInstance();
    try {
      String[] p = ymd.split("-");
      c.set(Integer.parseInt(p[0]), Integer.parseInt(p[1]) - 1, Integer.parseInt(p[2]), 0, 0, 0);
      c.set(Calendar.MILLISECOND, 0);
    } catch (Throwable t) { }
    return c;
  }

  public static Calendar parseTime(String hhmm) {
    Calendar c = Calendar.getInstance();
    try {
      String[] p = hhmm.split(":");
      c.set(Calendar.HOUR_OF_DAY, Integer.parseInt(p[0]));
      c.set(Calendar.MINUTE, Integer.parseInt(p[1]));
      c.set(Calendar.SECOND, 0);
      c.set(Calendar.MILLISECOND, 0);
    } catch (Throwable t) { }
    return c;
  }

  public static long daysBetween(String a, String b) {
    long d = (parse(b).getTimeInMillis() - parse(a).getTimeInMillis()) / 86400000L;
    return d;
  }

  public static String arabicDate(String ymd) {
    Calendar c = parse(ymd);
    return DAYS[c.get(Calendar.DAY_OF_WEEK) - 1] + " " + c.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[c.get(Calendar.MONTH)];
  }

  public static String shortDate(String ymd) {
    Calendar c = parse(ymd);
    return c.get(Calendar.DAY_OF_MONTH) + " " + MONTHS[c.get(Calendar.MONTH)];
  }

  public static String time12(String hhmm) {
    try {
      String[] p = hhmm.split(":");
      int h = Integer.parseInt(p[0]);
      String m = p[1];
      String ap = h < 12 ? "الصبح" : (h < 17 ? "بعد الظهر" : "بالليل");
      int h12 = h % 12; if (h12 == 0) h12 = 12;
      return h12 + ":" + m + " " + ap;
    } catch (Throwable t) { return hhmm; }
  }

  public static String clock(long ms) {
    Calendar c = Calendar.getInstance();
    c.setTimeInMillis(ms);
    int h = c.get(Calendar.HOUR_OF_DAY);
    int m = c.get(Calendar.MINUTE);
    String ap = h < 12 ? "الصبح" : (h < 17 ? "بعد الظهر" : "بالليل");
    int h12 = h % 12; if (h12 == 0) h12 = 12;
    return h12 + ":" + (m < 10 ? "0" : "") + m + " " + ap;
  }

  // AES-GCM, key from Cfg
  public static String enc(String plain) throws Exception {
    byte[] key = Base64.decode(Cfg.KEY_B64, Base64.DEFAULT);
    byte[] iv = new byte[12];
    new SecureRandom().nextBytes(iv);
    Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
    c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
    byte[] ct = c.doFinal(plain.getBytes("UTF-8"));
    byte[] out = new byte[12 + ct.length];
    System.arraycopy(iv, 0, out, 0, 12);
    System.arraycopy(ct, 0, out, 12, ct.length);
    return Base64.encodeToString(out, Base64.NO_WRAP | Base64.URL_SAFE);
  }

  public static String dec(String b64) throws Exception {
    byte[] all = Base64.decode(b64.trim(), Base64.NO_WRAP | Base64.URL_SAFE);
    byte[] iv = new byte[12];
    System.arraycopy(all, 0, iv, 0, 12);
    byte[] ct = new byte[all.length - 12];
    System.arraycopy(all, 12, ct, 0, ct.length);
    byte[] key = Base64.decode(Cfg.KEY_B64, Base64.DEFAULT);
    Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
    c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
    return new String(c.doFinal(ct), "UTF-8");
  }

  public static String n(int v) { return String.valueOf(v); }
  private J() {}
}
